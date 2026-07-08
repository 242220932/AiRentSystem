package com.zzyl.service;

import cn.hutool.core.lang.UUID;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zzyl.entity.RoomType;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class OssMigrationService {

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private RoomTypeService bizEntityService;

    @Value("${minio.endpoint}")
    private String endpoint;

    @Value("${minio.bucketName}")
    private String bucketName;

    private static final String ALIYUN_DOMAIN = "aliyuncs.com";

    // 1. 【关键】定义一个 IO 密集型专属的线程池 (建议线程数 = CPU核心数 * 2 或更多)
    private final ExecutorService migrationExecutor = Executors.newFixedThreadPool(20);

    public void migrateAliyunToMinioConcurrent() {
        int pageNo = 1;
        int pageSize = 100; // 每一批取 100 条
        // 使用原子类统计总数，保证多线程下的线程安全
        // (在多线程中不能用简单的 int i++)
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        log.info("🚀 开始执行多线程并发 OSS -> MinIO 迁移任务...");

        while (true) {
            Page<RoomType> page = new Page<>(pageNo, pageSize);
            LambdaQueryWrapper<RoomType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.like(RoomType::getPhoto, ALIYUN_DOMAIN);

            List<RoomType> records = bizEntityService.page(page, queryWrapper).getRecords();

            if (records.isEmpty()) {
                break; // 查不到数据了，全表处理完毕
            }

            // 2. 【关键】使用线程安全的集合来存放成功的数据
            // 因为有 20 个线程可能同时往里面 add 数据，普通的 ArrayList 会导致数据丢失或报错
            List<RoomType> updateBatchList = new CopyOnWriteArrayList<>();

            // 存放这一批次的所有异步任务凭证
            List<CompletableFuture<Void>> futures = new ArrayList<>();

            log.info("⏳ 正在并发处理第 {} 页的数据，共 {} 条...", pageNo, records.size());

            // 3. 遍历这一批的 100 条数据，把它们全部丢进线程池里并发执行
            for (RoomType entity : records) {

                // CompletableFuture.runAsync() 表示异步执行一段代码
                CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                    String oldUrl = entity.getPhoto();
                    try {
                        // 1. 安全提取后缀名 (预防有些老 URL 根本没有后缀，比如 /file/123)
                        String extension = "";
                        int dotIndex = oldUrl.lastIndexOf(".");
                        int slashIndex = oldUrl.lastIndexOf("/"); // 防止拿到路径里的点，比如 /api.v1/file

                        if (dotIndex > slashIndex) {
                            extension = oldUrl.substring(dotIndex);
                            // 剔除 URL 参数
                            if (extension.contains("?")) {
                                extension = extension.substring(0, extension.indexOf("?"));
                            }
                        }

                        // 2. 生成新文件名
                        String newFileName = "migrated/" + UUID.fastUUID().toString(true) + extension;

                        // 3. 【核心新增】利用 Java 原生机制动态探测 MIME Type
                        String contentType = java.net.URLConnection.guessContentTypeFromName(newFileName);
                        if (contentType == null) {
                            // 如果无法识别（比如没有后缀），统一视为通用二进制流
                            contentType = "application/octet-stream";
                        }

                        // 4. 执行网络流下载与上传
                        URL url = new URL(oldUrl);
                        try (InputStream inputStream = url.openStream()) {
                            minioClient.putObject(
                                    PutObjectArgs.builder()
                                            .bucket(bucketName)
                                            .object(newFileName)
                                            .stream(inputStream, -1, 10485760) // 分片上传
                                            .contentType(contentType)          // <--- 这里换成了刚才动态获取的值
                                            .build()
                            );
                        }

                        // 5. 修改实体类 URL 并加入到成功列表中
                        // 注意：我看你的代码里写的是 setAvatar，如果你的表字段确实叫 avatar 就用这个
                        entity.setPhoto(endpoint + "/" + bucketName + "/" + newFileName);
                        updateBatchList.add(entity);

                        successCount.incrementAndGet(); // 成功数安全 +1

                    } catch (java.io.FileNotFoundException e) {
                        // 【专属处理 404 死链】
                        failCount.incrementAndGet();
                        log.warn("⚠️ ID [{}] 发现死链 (图片在阿里云已不存在)。已执行兜底策略。URL: {}", entity.getId(), oldUrl);

                        // ⬇️ 请从下面选择一种兜底策略 (不要两个都选) ⬇️

                        // 策略 A：直接将数据库里的这条 url 置空，当做没头像处理，防止下次重复扫描。
                        entity.setPhoto("");
                        updateBatchList.add(entity);

                        // 策略 B：替换为您 MinIO 中的一张默认占位图 (比如默认头像)
                        // entity.setAvatar(endpoint + "/" + bucketName + "/default/default-avatar.png");
                        // updateBatchList.add(entity);

                    } catch (Exception e) {
                        // 【处理其他不可抗力异常】例如网络超时、MinIO宕机等
                        failCount.incrementAndGet();
                        log.error("❌ ID [{}] 迁移遇到未知错误", entity.getId(), e);
                    }
                }, migrationExecutor); // 指定我们刚才创建的 20 核心线程池

                futures.add(future);
            }

            // 4. 【关键】挂起主线程，等待这 100 个任务全部执行完毕！
            // 如果不加这句，主线程会瞬间把所有的页查出来，导致内存直接 OOM
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

            // 这一批 100 个任务都搞定了，统一下发批量更新到数据库
            if (!updateBatchList.isEmpty()) {
                bizEntityService.updateBatchById(updateBatchList);
                log.info("✅ 第 {} 页处理完成，已批量更新数据库。", pageNo);
            }

            pageNo++;
        }

        log.info("🎉 并发迁移任务彻底结束！总成功: {} 条, 总失败: {} 条。", successCount.get(), failCount.get());
    }
}