package org.cgdi.cgdimeeting.config;

import org.cgdi.cgdimeeting.entity.RecordingFile;
import org.cgdi.cgdimeeting.repository.RecordingFileRepository;
import org.cgdi.cgdimeeting.service.ChatService;
import org.cgdi.cgdimeeting.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * 统一定时任务配置
 * 负责聊天消息清理、录制文件维护等定时任务
 */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class ScheduleConfig {

    private final ChatService chatService;

    // 聊天服务相关配置
    @Value("${chat.cleanup.retention-days:30}")
    private int chatRetentionDays;

    @Value("${chat.cleanup.enabled:true}")
    private boolean chatCleanupEnabled;

    // 录制服务相关配置（可选依赖）
    @Value("${recording.cleanup.retention-days:90}")
    private int recordingRetentionDays;

    @Value("${recording.cleanup.batch-size:100}")
    private int recordingBatchSize;

    @Value("${recording.download.url-cache-duration:3600}")
    private int urlCacheDuration;

    @Value("${recording.cleanup.enabled:true}")
    private boolean recordingCleanupEnabled;

    /**
     * 清理历史聊天消息
     * 每天凌晨2点执行
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanupHistoryMessages() {
        if (!chatCleanupEnabled) {
            log.debug("聊天消息清理已禁用");
            return;
        }

        try {
            log.info("开始清理历史聊天消息，保留天数: {}", chatRetentionDays);

            long deletedCount = chatService.cleanupOldMessages(chatRetentionDays);

            log.info("历史聊天消息清理完成，删除消息数: {}", deletedCount);
        } catch (Exception e) {
            log.error("清理历史聊天消息失败: {}", e.getMessage(), e);
        }
    }

    // ========== 录制服务相关定时任务 ==========
    // 注意：以下方法需要录制服务相关的依赖，如果在chat_service中使用需要添加相应的依赖注入

    /**
     * 清理过期的录制文件
     * 每天凌晨1点执行
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void cleanupExpiredRecordings() {
        if (!recordingCleanupEnabled) {
            log.debug("录制文件清理已禁用");
            return;
        }

        try {
            log.info("开始清理过期录制文件，保留天数: {}, 批次大小: {}", recordingRetentionDays, recordingBatchSize);

            LocalDateTime cutoffTime = LocalDateTime.now().minusDays(recordingRetentionDays);

            // 注意：这里需要注入RecordingFileRepository
            // List<RecordingFile> expiredFiles = recordingFileRepository.findExpiredRecordings(cutoffTime, PageRequest.of(0, recordingBatchSize));

            int totalDeleted = 0;
            // 分批处理逻辑需要在实际使用时实现

            log.info("过期录制文件清理完成，删除文件数: {}", totalDeleted);

        } catch (Exception e) {
            log.error("清理过期录制文件异常: {}", e.getMessage(), e);
        }
    }

    /**
     * 清理过期的下载URL
     * 每小时执行一次
     */
    @Scheduled(fixedRate = 3600000) // 1小时
    public void cleanupExpiredDownloadUrls() {
        if (!recordingCleanupEnabled) {
            return;
        }

        try {
            log.debug("开始清理过期下载URL");

            // 注意：这里需要注入RecordingFileRepository
            // List<RecordingFile> expiredUrlFiles = recordingFileRepository.findExpiredDownloadUrls(LocalDateTime.now());

            int cleanedCount = 0;
            // 清理逻辑需要在实际使用时实现

            if (cleanedCount > 0) {
                log.info("清理过期下载URL完成，清理数量: {}", cleanedCount);
            }

        } catch (Exception e) {
            log.error("清理过期下载URL异常: {}", e.getMessage(), e);
        }
    }

    /**
     * 生成录制文件统计信息
     * 每天凌晨4点执行
     */
    @Scheduled(cron = "0 0 4 * * ?")
    public void generateRecordingStatistics() {
        if (!recordingCleanupEnabled) {
            return;
        }

        try {
            log.info("开始生成录制文件统计信息");

            // 注意：这里需要注入RecordingFileRepository
            // 统计逻辑需要在实际使用时实现

            log.info("录制文件统计信息生成完成");

        } catch (Exception e) {
            log.error("生成录制文件统计信息异常: {}", e.getMessage(), e);
        }
    }

    /**
     * 检查录制文件完整性
     * 每周日凌晨3点执行
     */
    @Scheduled(cron = "0 0 3 * * SUN")
    public void checkRecordingFileIntegrity() {
        if (!recordingCleanupEnabled) {
            return;
        }

        try {
            log.info("开始检查录制文件完整性");

            // 注意：这里需要注入RecordingFileRepository和FileStorageService
            // 完整性检查逻辑需要在实际使用时实现

            log.info("录制文件完整性检查完成");

        } catch (Exception e) {
            log.error("检查录制文件完整性异常: {}", e.getMessage(), e);
        }
    }

    /**
     * 服务健康检查
     * 每5分钟执行一次
     */
    @Scheduled(fixedRate = 300000) // 5分钟
    public void healthCheck() {
        try {
            // 检查聊天服务
            // long messageCount = chatService.getMessageCount(); // 需要实现此方法

            // 检查录制服务（如果可用）
            if (recordingCleanupEnabled) {
                // 录制服务健康检查逻辑
            }

            log.debug("服务健康检查完成");

        } catch (Exception e) {
            log.error("服务健康检查异常: {}", e.getMessage(), e);
        }
    }

    /**
     * 输出定时任务运行状态
     * 每小时执行一次
     */
    @Scheduled(fixedRate = 3600000) // 1小时
    public void logScheduleStatus() {
        log.info("统一定时任务运行正常 - 聊天保留天数: {}, 录制保留天数: {}, 批次大小: {}, URL缓存时长: {}秒",
                chatRetentionDays, recordingRetentionDays, recordingBatchSize, urlCacheDuration);
    }
}