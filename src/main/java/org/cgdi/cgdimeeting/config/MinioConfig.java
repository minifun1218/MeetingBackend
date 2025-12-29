package org.cgdi.cgdimeeting.config;
import io.minio.MinioClient;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/**
 * MinIO 配置类
 * 负责配置 MinIO 客户端和相关参数
 */
@Configuration
@Slf4j
public class MinioConfig {

    /**
     * MinIO 配置属性
     */
    @Data
    @ConfigurationProperties(prefix = "minio")
    @Validated
    public static class MinioProperties {

        /**
         * MinIO 服务端点
         */
        @NotBlank(message = "MinIO endpoint 不能为空")
        private String endpoint;

        /**
         * 用户名（访问密钥）
         * 如果为空，将使用accessKey作为后备
         */
        private String username;

        /**
         * 密码（秘密密钥）
         * 如果为空，将使用secretKey作为后备
         */
        private String password;

        /**
         * 访问密钥（已废弃，请使用username）
         */
        @Deprecated
        private String accessKey;

        /**
         * 秘密密钥（已废弃，请使用password）
         */
        @Deprecated
        private String secretKey;

        /**
         * 获取实际的访问密钥
         * 优先使用username，如果为空则使用accessKey（向后兼容）
         */
        public String getActualAccessKey() {
            return username != null && !username.trim().isEmpty() ? username : accessKey;
        }

        /**
         * 获取实际的秘密密钥
         * 优先使用password，如果为空则使用secretKey（向后兼容）
         */
        public String getActualSecretKey() {
            return password != null && !password.trim().isEmpty() ? password : secretKey;
        }

        /**
         * 验证认证信息是否有效
         * 至少需要有一组有效的认证信息（username/password或accessKey/secretKey）
         */
        public void validateCredentials() {
            String actualAccessKey = getActualAccessKey();
            String actualSecretKey = getActualSecretKey();
            
            if (actualAccessKey == null || actualAccessKey.trim().isEmpty()) {
                throw new IllegalArgumentException("MinIO 认证信息无效：用户名(username)或访问密钥(access-key)不能为空");
            }
            
            if (actualSecretKey == null || actualSecretKey.trim().isEmpty()) {
                throw new IllegalArgumentException("MinIO 认证信息无效：密码(password)或秘密密钥(secret-key)不能为空");
            }
        }

        /**
         * 默认存储桶名称
         */
        @NotBlank(message = "MinIO bucketName 不能为空")
        private String bucketName;

        /**
         * 是否使用 HTTPS
         */
        private boolean secure = false;

        /**
         * 连接超时时间（秒）
         */
        @Positive(message = "连接超时时间必须大于0")
        private int connectTimeout = 30;

        /**
         * 写入超时时间（秒）
         */
        @Positive(message = "写入超时时间必须大于0")
        private int writeTimeout = 60;

        /**
         * 读取超时时间（秒）
         */
        @Positive(message = "读取超时时间必须大于0")
        private int readTimeout = 60;

        /**
         * 预签名URL过期时间（秒）
         */
        @Positive(message = "预签名URL过期时间必须大于0")
        private int urlExpiration = 3600;

        /**
         * 文件路径前缀
         */
        private String pathPrefix = "recordings";

        /**
         * 缩略图路径前缀
         */
        private String thumbnailPrefix = "thumbnails";

        /**
         * 是否启用自动创建存储桶
         */
        private boolean autoCreateBucket = true;

        /**
         * 存储桶区域
         */
        private String region = "us-east-1";

        /**
         * 最大文件大小（字节）
         */
        private long maxFileSize = 5L * 1024 * 1024 * 1024; // 5GB

        /**
         * 允许的文件类型
         */
        private String[] allowedContentTypes = {
                "video/mp4", "video/webm", "video/avi", "video/mov", "video/mkv",
                "audio/mp3", "audio/wav", "audio/aac", "audio/ogg",
                "image/jpeg", "image/png", "image/gif", "image/webp"
        };
    }

    /**
     * 注册 MinIO 配置属性 Bean
     */
    @Bean
    public MinioProperties minioProperties() {
        return new MinioProperties();
    }

    /**
     * 创建 MinIO 客户端 Bean
     */
    @Bean
    public MinioClient minioClient(MinioProperties properties) {
        try {
            // 验证认证信息
            properties.validateCredentials();
            
            String actualAccessKey = properties.getActualAccessKey();
            String actualSecretKey = properties.getActualSecretKey();
            
            log.info("初始化 MinIO 客户端: endpoint={}, bucketName={}, secure={}, username={}",
                    properties.getEndpoint(), properties.getBucketName(), properties.isSecure(), actualAccessKey);

            MinioClient client = MinioClient.builder()
                    .endpoint(properties.getEndpoint())
                    .credentials(actualAccessKey, actualSecretKey)
                    .build();

            // 设置超时时间
            client.setTimeout(
                    properties.getConnectTimeout() * 1000L,
                    properties.getWriteTimeout() * 1000L,
                    properties.getReadTimeout() * 1000L
            );

            log.info("MinIO 客户端初始化成功");
            return client;

        } catch (Exception e) {
            log.error("MinIO 客户端初始化失败: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to initialize MinIO client", e);
        }
    }

    /**
     * S3 配置属性（用于兼容 AWS S3）
     */
    @Data
    @ConfigurationProperties(prefix = "aws.s3")
    @Validated
    public static class S3Properties {

        /**
         * 是否启用 S3
         */
        private boolean enabled = false;

        /**
         * AWS 区域
         */
        private String region = "us-east-1";

        /**
         * 访问密钥
         */
        private String accessKey;

        /**
         * 秘密密钥
         */
        private String secretKey;

        /**
         * 存储桶名称
         */
        private String bucketName;

        /**
         * 自定义端点（用于兼容其他 S3 服务）
         */
        private String endpoint;

        /**
         * 是否使用路径样式访问
         */
        private boolean pathStyleAccess = false;

        /**
         * 预签名URL过期时间（秒）
         */
        @Positive(message = "预签名URL过期时间必须大于0")
        private int urlExpiration = 3600;

        /**
         * 文件路径前缀
         */
        private String pathPrefix = "recordings";

        /**
         * 缩略图路径前缀
         */
        private String thumbnailPrefix = "thumbnails";
    }

    /**
     * 注册 S3 配置属性 Bean
     */
    @Bean
    public S3Properties s3Properties() {
        return new S3Properties();
    }



    /**
     * 存储配置属性（通用存储配置）
     */
    @Data
    @ConfigurationProperties(prefix = "storage")
    @Validated
    public static class StorageProperties {

        /**
         * 存储类型：minio 或 s3
         */
        @NotBlank(message = "存储类型不能为空")
        private String type = "minio";

        /**
         * 是否启用存储服务
         */
        private boolean enabled = true;

        /**
         * 默认存储桶名称
         */
        @NotBlank(message = "默认存储桶名称不能为空")
        private String defaultBucket = "recordings";

        /**
         * 文件上传路径模板
         * 支持变量：{year}, {month}, {day}, {roomName}, {userId}, {egressId}
         */
        private String pathTemplate = "{year}/{month}/{day}/{roomName}/{egressId}";

        /**
         * 缩略图路径模板
         */
        private String thumbnailPathTemplate = "thumbnails/{year}/{month}/{day}/{roomName}/{egressId}";

        /**
         * 是否启用文件压缩
         */
        private boolean compressionEnabled = false;

        /**
         * 压缩质量（0-100）
         */
        private int compressionQuality = 80;

        /**
         * 是否启用文件加密
         */
        private boolean encryptionEnabled = false;

        /**
         * 加密算法
         */
        private String encryptionAlgorithm = "AES256";

        /**
         * 是否启用文件去重
         */
        private boolean deduplicationEnabled = false;

        /**
         * 文件去重算法
         */
        private String deduplicationAlgorithm = "SHA256";

        /**
         * 最大并发上传数
         */
        @Positive(message = "最大并发上传数必须大于0")
        private int maxConcurrentUploads = 10;

        /**
         * 分片上传阈值（字节）
         */
        private long multipartThreshold = 100L * 1024 * 1024; // 100MB

        /**
         * 分片大小（字节）
         */
        private long partSize = 10L * 1024 * 1024; // 10MB

        /**
         * 上传重试次数
         */
        private int uploadRetryCount = 3;

        /**
         * 上传超时时间（秒）
         */
        @Positive(message = "上传超时时间必须大于0")
        private int uploadTimeout = 300;
    }

    /**
     * 注册存储配置属性 Bean
     */
    @Bean
    public StorageProperties storageProperties() {
        return new StorageProperties();
    }

    /**
     * 文件类型配置
     */
    @Data
    @ConfigurationProperties(prefix = "file")
    public static class FileTypeProperties {

        /**
         * 视频文件扩展名
         */
        private String[] videoExtensions = {"mp4", "webm", "avi", "mov", "mkv", "flv", "wmv"};

        /**
         * 音频文件扩展名
         */
        private String[] audioExtensions = {"mp3", "wav", "aac", "ogg", "flac", "m4a"};

        /**
         * 图片文件扩展名
         */
        private String[] imageExtensions = {"jpg", "jpeg", "png", "gif", "webp", "bmp", "svg"};

        /**
         * 允许的视频格式
         */
        private String[] allowedVideoFormats = {"video/mp4", "video/webm", "video/avi", "video/mov"};

        /**
         * 允许的音频格式
         */
        private String[] allowedAudioFormats = {"audio/mp3", "audio/wav", "audio/aac", "audio/ogg"};

        /**
         * 允许的图片格式
         */
        private String[] allowedImageFormats = {"image/jpeg", "image/png", "image/gif", "image/webp"};

        /**
         * 最大文件大小限制（字节）
         */
        private long maxVideoSize = 5L * 1024 * 1024 * 1024; // 5GB
        private long maxAudioSize = 500L * 1024 * 1024; // 500MB
        private long maxImageSize = 50L * 1024 * 1024; // 50MB

        /**
         * 缩略图配置
         */
        private ThumbnailConfig thumbnail = new ThumbnailConfig();

        @Data
        public static class ThumbnailConfig {
            /**
             * 是否启用缩略图生成
             */
            private boolean enabled = true;

            /**
             * 缩略图宽度
             */
            private int width = 320;

            /**
             * 缩略图高度
             */
            private int height = 240;

            /**
             * 缩略图质量（0-100）
             */
            private int quality = 80;

            /**
             * 缩略图格式
             */
            private String format = "jpeg";

            /**
             * 视频缩略图截取时间点（秒）
             */
            private int videoSeekTime = 10;
        }
    }

    /**
     * 注册文件类型配置属性 Bean
     */
    @Bean
    public FileTypeProperties fileTypeProperties() {
        return new FileTypeProperties();
    }
}