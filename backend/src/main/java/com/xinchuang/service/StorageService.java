package com.xinchuang.service;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StorageService {

    private final MinioClient minioClient;

    @Value("${minio.bucket}")
    private String bucket;

    public String uploadFile(MultipartFile file, String prefix) {
        try {
            String objectName = prefix + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();
            
            minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build());
            
            log.info("File uploaded: {}", objectName);
            return objectName;
        } catch (Exception e) {
            log.error("File upload failed", e);
            throw new RuntimeException("文件上传失败：" + e.getMessage(), e);
        }
    }

    public InputStream downloadFile(String objectName) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .build());
        } catch (Exception e) {
            log.error("File download failed", e);
            throw new RuntimeException("文件下载失败：" + e.getMessage(), e);
        }
    }

    public void deleteFile(String objectName) {
        try {
            minioClient.removeObject(io.minio.RemoveObjectArgs.builder()
                .bucket(bucket)
                .object(objectName)
                .build());
            log.info("File deleted: {}", objectName);
        } catch (Exception e) {
            log.error("File deletion failed", e);
            throw new RuntimeException("文件删除失败：" + e.getMessage(), e);
        }
    }
}
