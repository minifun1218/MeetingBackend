package org.cgdi.cgdimeeting.listener;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.cgdi.cgdimeeting.dto.RecordingCompletedEvent;
import org.cgdi.cgdimeeting.service.RecordingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 录制事件监听器
 * 消费来自消息队列的录制完成事件并处理后续逻辑
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RecordingEventListener {

    private final RecordingService recordingService;
    private final ObjectMapper objectMapper;

    /**
     * 监听录制完成事件
     */
    @RabbitListener(queues = "recording.events")
    @Retryable(
            value = {Exception.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    @Transactional
    public void handleRecordingEvent(@Payload RecordingCompletedEvent event,
                                     @org.springframework.messaging.handler.annotation.Headers Map<String, Object> headers) {
        try {
            String eventType = (String) headers.get("eventType");
            String egressId = (String) headers.get("egressId");
            String roomName = (String) headers.get("roomName");
            String status = (String) headers.get("status");

            log.info("接收到录制事件: type={}, egressId={}, roomName={}, status={}",
                    eventType, egressId, roomName, status);

            // 根据事件类型处理不同的逻辑
            switch (eventType != null ? eventType : event.getEventType()) {
                case "RECORDING_COMPLETED":
                    handleRecordingCompleted(event);
                    break;
                case "RECORDING_FAILED":
                    handleRecordingFailed(event);
                    break;
                case "RECORDING_STATUS_UPDATED":
                    handleRecordingStatusUpdate(event);
                    break;
                case "RECORDING_FILE_PROCESSED":
                    handleRecordingFileProcessed(event);
                    break;
                case "RECORDING_CLEANUP":
                    handleRecordingCleanup(event);
                    break;
                default:
                    log.warn("未知的录制事件类型: {}, egressId={}", eventType, egressId);
                    handleGenericRecordingEvent(event);
                    break;
            }

            log.info("录制事件处理完成: type={}, egressId={}", eventType, egressId);

        } catch (Exception e) {
            log.error("处理录制事件异常: {}", e.getMessage(), e);
            throw e; // 重新抛出异常以触发重试机制
        }
    }

    /**
     * 处理录制完成事件
     */
    private void handleRecordingCompleted(RecordingCompletedEvent event) {
        try {
            log.info("处理录制完成事件: egressId={}, roomName={}",
                    event.getEgressId(), event.getRoomName());

            if (event.isRecordingSuccessful()) {
                // 录制成功，保存或更新录制文件信息
                recordingService.saveRecordingFile(event);
                log.info("录制文件信息已保存: egressId={}, fileName={}",
                        event.getEgressId(), event.getFileName());
            } else {
                // 录制失败，记录失败信息
                recordingService.markRecordingFailed(event.getEgressId(), event.getErrorMessage());
                log.warn("录制失败已记录: egressId={}, error={}",
                        event.getEgressId(), event.getErrorMessage());
            }

        } catch (Exception e) {
            log.error("处理录制完成事件异常: egressId={}, error={}",
                    event.getEgressId(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 处理录制失败事件
     */
    private void handleRecordingFailed(RecordingCompletedEvent event) {
        try {
            log.warn("处理录制失败事件: egressId={}, roomName={}, error={}",
                    event.getEgressId(), event.getRoomName(), event.getErrorMessage());

            recordingService.markRecordingFailed(event.getEgressId(), event.getErrorMessage());

            // 可以在这里添加失败通知逻辑
            // notificationService.notifyRecordingFailed(event);

        } catch (Exception e) {
            log.error("处理录制失败事件异常: egressId={}, error={}",
                    event.getEgressId(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 处理录制状态更新事件
     */
    private void handleRecordingStatusUpdate(RecordingCompletedEvent event) {
        try {
            log.info("处理录制状态更新事件: egressId={}, status={}",
                    event.getEgressId(), event.getStatus());

            recordingService.updateRecordingStatus(event.getEgressId(), event.getStatus());

        } catch (Exception e) {
            log.error("处理录制状态更新事件异常: egressId={}, error={}",
                    event.getEgressId(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 处理录制文件处理完成事件
     */
    private void handleRecordingFileProcessed(RecordingCompletedEvent event) {
        try {
            log.info("处理录制文件处理完成事件: egressId={}, fileName={}",
                    event.getEgressId(), event.getFileName());

            recordingService.updateRecordingFileInfo(event.getEgressId(),
                    event.getFileName(), event.getDownloadUrl());

        } catch (Exception e) {
            log.error("处理录制文件处理事件异常: egressId={}, error={}",
                    event.getEgressId(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 处理录制清理事件
     */
    private void handleRecordingCleanup(RecordingCompletedEvent event) {
        try {
            log.info("处理录制清理事件: egressId={}, reason={}",
                    event.getEgressId(), event.getErrorMessage());

            recordingService.cleanupRecording(event.getEgressId(), event.getErrorMessage());

        } catch (Exception e) {
            log.error("处理录制清理事件异常: egressId={}, error={}",
                    event.getEgressId(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 处理通用录制事件
     */
    private void handleGenericRecordingEvent(RecordingCompletedEvent event) {
        try {
            log.info("处理通用录制事件: type={}, egressId={}",
                    event.getEventType(), event.getEgressId());

            // 如果事件包含原始 webhook 数据，尝试解析并保存
            if (event.getOriginalCallbackData() != null) {
                try {
                    org.cgdi.cgdimeeting.dto.LiveKitWebhookEvent webhookEvent =
                        objectMapper.readValue(event.getOriginalCallbackData(),
                            org.cgdi.cgdimeeting.dto.LiveKitWebhookEvent.class);

                    // 转换为 RecordingCompletedEvent
                    RecordingCompletedEvent convertedEvent = convertWebhookToEvent(webhookEvent);
                    String eventType = convertedEvent.getEventType();

                    log.info("解析后的事件类型: {}, status={}", eventType, convertedEvent.getStatus());

                    // 根据事件类型处理
                    if ("RECORDING_STARTED".equals(eventType)) {
                        // 录制启动事件，只记录日志，不保存到数据库
                        log.info("录制已启动: egressId={}, roomName={}",
                            convertedEvent.getEgressId(), convertedEvent.getRoomName());
                    } else if ("RECORDING_COMPLETED".equals(eventType)) {
                        // 录制成功完成
                        recordingService.saveRecordingFile(convertedEvent);
                        log.info("录制成功完成并保存: egressId={}", convertedEvent.getEgressId());
                    } else if ("RECORDING_FAILED".equals(eventType)) {
                        // 录制失败
                        recordingService.markRecordingFailed(
                            convertedEvent.getEgressId(),
                            convertedEvent.getErrorMessage()
                        );
                        log.warn("录制失败已记录: egressId={}, error={}",
                            convertedEvent.getEgressId(), convertedEvent.getErrorMessage());
                    } else {
                        // 其他事件类型
                        log.info("其他录制事件: type={}, egressId={}", eventType, convertedEvent.getEgressId());
                    }

                    log.info("通用录制事件已处理: egressId={}, eventType={}",
                        convertedEvent.getEgressId(), eventType);
                    return;
                } catch (Exception parseError) {
                    log.warn("解析原始 webhook 数据失败: {}", parseError.getMessage());
                }
            }

            // 记录事件日志
            recordingService.logRecordingEvent(event);

        } catch (Exception e) {
            log.error("处理通用录制事件异常: egressId={}, error={}",
                    event.getEgressId(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 将 LiveKit Webhook 事件转换为 RecordingCompletedEvent
     */
    private RecordingCompletedEvent convertWebhookToEvent(org.cgdi.cgdimeeting.dto.LiveKitWebhookEvent webhookEvent) {
        org.cgdi.cgdimeeting.dto.LiveKitWebhookEvent.EgressInfo egressInfo = webhookEvent.getEgressInfo();

        if (egressInfo == null) {
            log.warn("EgressInfo 为空，无法转换事件");
            throw new IllegalArgumentException("EgressInfo 不能为空");
        }

        String egressId = egressInfo.getEgressId() != null ? egressInfo.getEgressId() : "unknown";
        String roomName = egressInfo.getRoomName() != null ? egressInfo.getRoomName() : "unknown";
        String status = egressInfo.getStatus() != null ? egressInfo.getStatus() : "UNKNOWN";

        return RecordingCompletedEvent.builder()
                .eventType(determineEventType(webhookEvent.getEvent(), status))
                .egressId(egressId)
                .roomName(roomName)
                .status(status)
                .errorMessage(egressInfo.getError())
                .fileName(webhookEvent.getFileName())
                .fileLocation(webhookEvent.getFileLocation())
                .fileSize(webhookEvent.getFileSize())
                .durationSeconds(webhookEvent.getDurationInSeconds())
                .startedAt(webhookEvent.getFormattedStartedAt())
                .endedAt(webhookEvent.getFormattedEndedAt())
                .eventCreatedAt(java.time.LocalDateTime.now())
                .build();
    }

    /**
     * 根据事件和状态确定事件类型
     */
    private String determineEventType(String event, String status) {
        if ("egress_ended".equals(event)) {
            if ("EGRESS_COMPLETE".equals(status)) {
                return "RECORDING_COMPLETED";
            } else if ("EGRESS_FAILED".equals(status) || "EGRESS_ABORTED".equals(status)) {
                return "RECORDING_FAILED";
            }
        }
        return "RECORDING_GENERIC";
    }

    /**
     * 监听录制事件（字符串格式）
     */
    @RabbitListener(queues = "recording.events.json")
    @Retryable(
            value = {Exception.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public void handleRecordingEventString(@Payload String eventJson,
                                           @Header("eventType") String eventType,
                                           @Header(value = "egressId", required = false) String egressId) throws JsonProcessingException {
        try {
            log.info("接收到字符串格式录制事件: type={}, egressId={}", eventType, egressId);

            // 解析JSON字符串为事件对象
            RecordingCompletedEvent event = objectMapper.readValue(eventJson, RecordingCompletedEvent.class);

            // 创建头部信息并处理
            Map<String, Object> headers = new java.util.HashMap<>();
            headers.put("eventType", eventType);
            headers.put("egressId", egressId);

            handleRecordingEvent(event, headers);

        } catch (Exception e) {
            log.error("处理字符串格式录制事件异常: type={}, egressId={}, error={}",
                    eventType, egressId, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 处理死信队列消息
     */
    @RabbitListener(queues = "recording.events.dlq")
    public void handleDeadLetterEvent(@Payload RecordingCompletedEvent event,
                                      @org.springframework.messaging.handler.annotation.Headers Map<String, Object> headers) {
        try {
            log.error("处理死信队列录制事件: egressId={}, eventType={}, headers={}",
                    event.getEgressId(), event.getEventType(), headers);

            // 记录死信事件到数据库或发送告警
            recordingService.logDeadLetterEvent(event, headers);

            // 可以在这里添加告警通知逻辑
            // alertService.sendDeadLetterAlert(event, headers);

        } catch (Exception e) {
            log.error("处理死信队列事件异常: egressId={}, error={}",
                    event.getEgressId(), e.getMessage(), e);
        }
    }

    /**
     * 批量处理录制事件
     */
    @RabbitListener(queues = "recording.events.batch")
    @Transactional
    public void handleBatchRecordingEvents(@Payload java.util.List<RecordingCompletedEvent> events) {
        try {
            log.info("接收到批量录制事件: count={}", events.size());

            for (RecordingCompletedEvent event : events) {
                try {
                    // 创建头部信息并处理单个事件
                    Map<String, Object> headers = new java.util.HashMap<>();
                    headers.put("eventType", event.getEventType());
                    headers.put("egressId", event.getEgressId());

                    handleRecordingEvent(event, headers);

                } catch (Exception e) {
                    log.error("批量处理中单个事件异常: egressId={}, error={}",
                            event.getEgressId(), e.getMessage(), e);
                    // 继续处理其他事件，不中断整个批次
                }
            }

            log.info("批量录制事件处理完成: count={}", events.size());

        } catch (Exception e) {
            log.error("批量处理录制事件异常: error={}", e.getMessage(), e);
            throw e;
        }
    }
}