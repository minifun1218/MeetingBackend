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

                String egressId = webhookEvent.getEgressInfo() != null ? webhookEvent.getEgressInfo().getEgressId() : "unknown";
                String roomName = webhookEvent.getEgressInfo() != null ? webhookEvent.getEgressInfo().getRoomName() : "unknown";
                String status = webhookEvent.getEgressInfo() != null ? webhookEvent.getEgressInfo().getStatus() : "unknown";
                String error = webhookEvent.getEgressInfo() != null ? webhookEvent.getEgressInfo().getError() : null;

                log.info("[{}] 解析成功: event={}, egressId={}, status={}, error={}",
                        requestId, webhookEvent.getEvent(), egressId, status, error);

                // 转发到主 webhook 处理器
                if (webhookEvent.isRecordingEvent()) {
                    // 根据状态判断事件类型
                    String eventType = determineEventType(webhookEvent.getEvent(), status);

                    eventPublisher.publishGenericRecordingEvent(
                            eventType,
                            egressId,
                            roomName,
                            rawPayload
                    );

                    log.info("[{}] 事件已发布到消息队列: eventType={}, egressId={}",
                            requestId, eventType, egressId);
                }

            } catch (Exception parseError) {
                log.warn("[{}] 无法解析为 LiveKitWebhookEvent，作为原始数据处理: error={}",
                        requestId, parseError.getMessage());

                // 作为通用事件发布
                eventPublisher.publishGenericRecordingEvent("RAW_WEBHOOK", "unknown", "unknown", rawPayload);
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
