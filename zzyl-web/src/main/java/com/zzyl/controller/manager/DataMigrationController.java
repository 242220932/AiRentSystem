package com.zzyl.controller.manager;

import com.zzyl.service.OssMigrationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/admin/migration") // 建议加个前缀，如果有权限拦截器最好放行或者带上 token
public class DataMigrationController {

    @Autowired
    private OssMigrationService ossMigrationService;

    @GetMapping("/start-oss-to-minio")
    public String startMigration() {
        log.info("接收到迁移指令，准备启动...");

        // 【关键】为什么要用 new Thread 包裹起来？
        // 因为迁移几万张图片可能需要几十分钟。如果直接调用，您的浏览器会一直转圈直到超时报错。
        // 把它扔进一个新的后台线程去跑，接口就能秒回“任务已启动”，您直接看控制台日志就行了。
        new Thread(() -> {
            try {
                ossMigrationService.migrateAliyunToMinioConcurrent();
            } catch (Exception e) {
                log.error("迁移任务因不可抗力中断!", e);
            }
        }, "Migration-Task-Thread").start();

        return "🚀 阿里云 OSS 到 MinIO 的全量图片迁移任务已在后台启动！请打开 IDEA 控制台观察进度日志。";
    }
}