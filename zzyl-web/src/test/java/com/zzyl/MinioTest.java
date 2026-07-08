package com.zzyl;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@SpringBootTest
public class MinioTest {

    // 注入我们之前在配置类中声明的 MinioClient
    @Autowired
    private MinioClient minioClient;

    @Test
    public void testMinioConnectionAndUpload() {
        // 您在配置文件中设置的 bucket 名称
        String bucketName = "test";

        try {
            // 1. 测试连接：检查 Bucket 是否存在
            System.out.println("⌛ 正在连接 MinIO 并检查 Bucket...");
            boolean isExist = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());

            if (!isExist) {
                System.out.println("⚠️ Bucket [" + bucketName + "] 不存在，正在自动创建...");
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                System.out.println("✅ Bucket 创建成功！(注意：代码创建的 Bucket 默认是私有的)");
            } else {
                System.out.println("✅ Bucket [" + bucketName + "] 已存在！");
            }

            // 2. 准备测试数据：用一段文本模拟一个文本文件
            String fileContent = "Hello MinIO! 这是一个来自 Spring Boot 测试类的文本文件。";
            InputStream inputStream = new ByteArrayInputStream(fileContent.getBytes(StandardCharsets.UTF_8));

            // 随机生成一个文件名
            String fileName = "test-upload-" + UUID.randomUUID().toString().substring(0, 8) + ".txt";

            // 3. 测试上传操作
            System.out.println("⌛ 正在上传测试文件: " + fileName + " ...");
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(fileName)
                            .stream(inputStream, inputStream.available(), -1)
                            .contentType("text/plain") // 设置文件类型为纯文本
                            .build()
            );

            System.out.println("🎉 测试完美通过！上传成功！");
            System.out.println("👉 现在您可以打开 MinIO 的 9001 控制台，看看是不是多了一个叫 " + fileName + " 的文件。");

        } catch (Exception e) {
            System.err.println("❌ 测试失败！请检查以下异常信息：");
            e.printStackTrace();
        }
    }
}