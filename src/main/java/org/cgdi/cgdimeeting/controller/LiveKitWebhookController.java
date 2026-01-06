package org.cgdi.cgdimeeting.controller;

import org.cgdi.cgdimeeting.dto.LiveKitWebhookEvent;
import org.cgdi.cgdimeeting.service.RecordingEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * LiveKit 默认 Webhook 路径控制器
 * 处理 LiveKit 的默认 webhook 路径: /api/livekit/webhook
 */
@RestController
@RequestMapping("/api/livekit")
@RequiredArgsConstructor
@Slf4j
public class LiveKitWebhookController {

    private final RecordingEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    /**
     * 处理 LiveKit 默认 webhook 路径
     * LiveKit 默认会调用这个路径
     */
    @PostMapping("/webhook")
    public ResponseEntity<Map<String, Object>> handleLiveKitWebhook(
            @RequestBody String rawPayload,
            HttpServletRequest request) {

        long startTime = System.currentTimeMillis();
        String requestId = "lk-" + System.currentTimeMillis();

        try {
            log.info("[{}] 接收到 LiveKit webhook 回调: payload={}", requestId, rawPayload);

            // 尝试解析为 LiveKitWebhookEvent
            try {
                LiveKitWebhookEvent webhookEvent = objectMapper.readValue(rawPayload, LiveKitWebhookEvent.class);

                // 安全地获取 egressInfo，避免 NPE
                String egressId = "unknown";
                String roomName = "unknown";
                String status = "unknown";
                String error = null;

                if (webhookEvent.getEgressInfo() != null) {
                    egressId = webhookEvent.getEgressInfo().getEgressId() != null ?
                            webhookEvent.getEgressInfo().getEgressId() : "unknown";
                    roomName = webhookEvent.getEgressInfo().getRoomName() != null ?
                            webhookEvent.getEgressInfo().getRoomName() : "unknown";
                    status = webhookEvent.getEgressInfo().getStatus() != null ?
                            webhookEvent.getEgressInfo().getStatus() : "unknown";
                    error = webhookEvent.getEgressInfo().getError();

                    log.info("[{}] EgressInfo: egressId={}, roomName={}, status={}",
                            requestId, egressId, roomName, status);
                } else {
                    log.debug("[{}] Webhook 事件中没有 egressInfo，这是非录制事件: event={}",
                            requestId, webhookEvent.getEvent());
                }

                log.info("[{}] 解析成功: event={}, egressId={}, status={}, error={}",
                        requestId, webhookEvent.getEvent(), egressId, status, error);

                // 只处理录制相关事件
                if (webhookEvent.isRecordingEvent()) {
                    // 根据状态判断事件类型
                    String eventType = determineEventType(webhookEvent.getEvent(), status);

                    // 对于录制完成事件，直接创建完整的 RecordingCompletedEvent
                    if ("RECORDING_COMPLETED".equals(eventType) || "RECORDING_FAILED".equals(eventType)) {
                        org.cgdi.cgdimeeting.dto.RecordingCompletedEvent recordingEvent =
                                org.cgdi.cgdimeeting.dto.RecordingCompletedEvent.fromLiveKitWebhook(webhookEvent, rawPayload);
                        eventPublisher.publishRecordingCompletedEvent(recordingEvent);
                        log.info("[{}] 录制完成事件已发布: eventType={}, egressId={}, fileName={}, fileSize={}",
                                requestId, eventType, egressId,
                                recordingEvent.getFileName(), recordingEvent.getFileSize());
                    } else {
                        // 其他录制事件使用通用方式发布
                        eventPublisher.publishGenericRecordingEvent(eventType, egressId, roomName, rawPayload);
                        log.info("[{}] 事件已发布到消息队列: eventType={}, egressId={}",
                                requestId, eventType, egressId);
                    }
                }
                // 非录制事件不处理，直接忽略

            } catch (Exception parseError) {
                log.warn("[{}] 解析 LiveKitWebhookEvent 异常: error={}", requestId, parseError.getMessage());
                // 非录制事件解析失败时不发布到队列，避免产生无效消息
            }

            long processingTime = System.currentTimeMillis() - startTime;
            log.info("[{}] LiveKit webhook 处理完成: 耗时={}ms", requestId, processingTime);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("message", "Webhook received");
            resp.put("requestId", requestId);
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("[{}] 处理 LiveKit webhook 异常: error={}, 耗时={}ms",
                    requestId, e.getMessage(), processingTime, e);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", false);
            resp.put("message", "Webhook processing failed: " + e.getMessage());
            resp.put("requestId", requestId);
            return ResponseEntity.ok(resp);
        }
    }

    /**
     * 根据 LiveKit 事件和状态确定内部事件类型
     */
    private String determineEventType(String event, String status) {
        if ("egress_ended".equals(event)) {
            // 根据状态判断是成功、失败还是中止
            if ("EGRESS_COMPLETE".equals(status)) {
                return "RECORDING_COMPLETED";
            } else if ("EGRESS_FAILED".equals(status) || "EGRESS_ABORTED".equals(status)) {
                return "RECORDING_FAILED";
            }
        } else if ("egress_started".equals(event)) {
            return "RECORDING_STARTED";
        } else if ("egress_updated".equals(event)) {
            return "RECORDING_STATUS_UPDATED";
        }
        return "RECORDING_GENERIC";
    }

    /**
     * 健康检查
     */
    @GetMapping("/webhook/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> resp = new HashMap<>();
        resp.put("status", "UP");
        resp.put("service", "livekit-webhook");
        resp.put("path", "/api/livekit/webhook");
        return ResponseEntity.ok(resp);
    }
}
