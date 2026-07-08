package com.zzyl.controller.manager;

import cn.hutool.core.lang.UUID;
import com.zzyl.base.ResponseResult;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Slf4j
@RestController
@RequestMapping("/common")
@Api(tags = "通用接口")
public class CommonController {

    // 注入我们之前配置好的 MinioClient
    @Autowired
    private MinioClient minioClient;

    // 获取配置文件中的 endpoint (例如: http://192.168.1.100:9000)
    @Value("${minio.endpoint}")
    private String endpoint;

    // 获取配置文件中的 bucketName
    @Value("${minio.bucketName}")
    private String bucketName;

    @ApiOperation("文件上传")
    @PostMapping("/upload")
    @SneakyThrows // 抑制异常，让全局异常处理器去兜底
    public ResponseResult<String> uploadFile(MultipartFile file) {

        // 1. 获取文件流
        InputStream inputStream = file.getInputStream();

        // 2. 获取文件名并提取原文件后缀
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));

        // 3. 随机字符串 + 原文件后缀
        String fileName = UUID.fastUUID().toString(true) + extension;

        // 4. 构建 MinIO 上传参数
        PutObjectArgs putObjectArgs = PutObjectArgs.builder()
                .bucket(bucketName)
                .object(fileName) // 在 MinIO 中对应的文件名
                .stream(inputStream, file.getSize(), -1)
                .contentType(file.getContentType()) // 设置媒体类型，保证浏览器拿到 URL 是预览而不是直接下载
                .build();

        // 5. 执行上传
        minioClient.putObject(putObjectArgs);

        // 6. 【核心】拼接 MinIO 的永久访问 URL
        // 规则: Endpoint / Bucket名称 / 文件名
        // 结果类似: http://192.168.1.100:9000/test-bucket/a1b2c3d4.jpg
        String url = endpoint + "/" + bucketName + "/" + fileName;

        // 7. 返回统一结果
        return ResponseResult.success(url);
    }
}