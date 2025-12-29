package org.cgdi.cgdimeeting.service;

import io.minio.MinioClient;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 文件存储服务
 * 基于 MinIO 对象存储
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private final MinioClient minioClient;

    @Value("${minio.bucket-name:cgdi-meeting-recordings}")
    private String bucketName;

    @Value("${minio.presigned-url-expire-seconds:3600}")
    private int urlExpirationSeconds;

    /**
     * 生成预签名下载URL
     */
    public String generatePresignedDownloadUrl(String objectKey) {
        try {
            GetPresignedObjectUrlArgs args = GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucketName)
                    .object(objectKey)
                    .expiry(urlExpirationSeconds, TimeUnit.SECONDS)
                    .build();

            String url = minioClient.getPresignedObjectUrl(args);
            log.info("生成MinIO预签名URL成功: objectKey={}, url={}", objectKey, url);
            return url;
        } catch (Exception e) {
            log.error("生成预签名URL失败: objectKey={}, error={}", objectKey, e.getMessage(), e);
            throw new RuntimeException("生成下载URL失败: " + e.getMessage(), e);
        }
    }

    /**
     * 检查文件是否存在
     */
    public boolean fileExists(String objectKey) {
        try {
            StatObjectArgs args = StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .build();

            StatObjectResponse response = minioClient.statObject(args);
            return response != null;
        } catch (Exception e) {
            log.debug("MinIO文件不存在: objectKey={}", objectKey);
            return false;
        }
    }

    /**
     * 获取文件信息
     */
    public FileInfo getFileInfo(String objectKey) {
        try {
            StatObjectArgs args = StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .build();

            StatObjectResponse response = minioClient.statObject(args);

            return FileInfo.builder()
                    .objectKey(objectKey)
                    .size(response.size())
                    .contentType(response.contentType())
                    .lastModified(response.lastModified().toLocalDateTime())
                    .etag(response.etag())
                    .build();
        } catch (Exception e) {
            log.error("获取文件信息失败: objectKey={}, error={}", objectKey, e.getMessage());
            return null;
        }
    }

    /**
     * 计算URL过期时间
     */
    public LocalDateTime calculateUrlExpirationTime() {
        return LocalDateTime.now().plusSeconds(urlExpirationSeconds);
    }

    /**
     * 计算URL过期时间（别名方法）
     */
    public LocalDateTime calculateUrlExpiration() {
        return calculateUrlExpirationTime();
    }

    /**
     * 生成下载URL
     */
    public String generateDownloadUrl(String bucketName, String objectKey) {
        return generatePresignedDownloadUrl(objectKey);
    }

    /**
     * 从文件位置提取对象键
     */
    public String extractObjectKeyFromLocation(String fileLocation) {
        if (fileLocation == null || fileLocation.trim().isEmpty()) {
            return null;
        }

        // 如果是完整的URL，提取路径部分
        if (fileLocation.startsWith("http")) {
            try {
                java.net.URL url = new java.net.URL(fileLocation);
                String path = url.getPath();
                // 移除开头的斜杠和存储桶名称
                if (path.startsWith("/")) {
                    path = path.substring(1);
                }
                // 如果路径包含存储桶名称，移除它
                String currentBucketName = getBucketName();
                if (path.startsWith(currentBucketName + "/")) {
                    path = path.substring(currentBucketName.length() + 1);
                }
                return path;
            } catch (Exception e) {
                log.warn("解析文件位置URL失败: {}", fileLocation);
                return fileLocation;
            }
        }

        // 如果是相对路径，直接返回
        return fileLocation;
    }

    /**
     * 获取存储桶名称
     */
    public String getBucketName() {
        return bucketName;
    }

    /**
     * 获取存储类型
     */
    public String getStorageType() {
        return "minio";
    }

    /**
     * 文件信息类
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class FileInfo {
        private String objectKey;
        private Long size;
        private String contentType;
        private LocalDateTime lastModified;
        private String etag;
    }

    /**
     * 生成缩略图URL（如果支持）
     */
    public String generateThumbnailUrl(String objectKey) {
        // 检查是否有对应的缩略图文件
        String thumbnailKey = generateThumbnailKey(objectKey);

        if (fileExists(thumbnailKey)) {
            return generatePresignedDownloadUrl(thumbnailKey);
        }

        return null;
    }

    /**
     * 生成缩略图对象键
     */
    private String generateThumbnailKey(String originalKey) {
        // 将原始文件的扩展名替换为 .jpg
        int lastDotIndex = originalKey.lastIndexOf('.');
        if (lastDotIndex > 0) {
            String baseName = originalKey.substring(0, lastDotIndex);
            return baseName + "_thumbnail.jpg";
        }
        return originalKey + "_thumbnail.jpg";
    }

    /**
     * 验证对象键格式
     */
    public boolean isValidObjectKey(String objectKey) {
        if (objectKey == null || objectKey.trim().isEmpty()) {
            return false;
        }

        // 检查是否包含非法字符
        return !objectKey.contains("../") && !objectKey.startsWith("/");
    }
}