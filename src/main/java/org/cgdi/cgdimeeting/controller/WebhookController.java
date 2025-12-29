package org.cgdi.cgdimeeting.controller;

import org.cgdi.cgdimeeting.dto.LiveKitWebhookEvent;
import org.cgdi.cgdimeeting.dto.RecordingCompletedEvent;
import org.cgdi.cgdimeeting.service.RecordingEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * LiveKit Webhook 控制器
 * 提供轻量级接口接收 LiveKit 回调并立即发布事件到消息队列
 */
@RestController
@RequestMapping("/api/webhook")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final RecordingEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @PostMapping("/livekit/recording")
    public ResponseEntity<Map<String, Object>> handleRecordingWebhook(
            @RequestBody LiveKitWebhookEvent webhookEvent,
            HttpServletRequest request) {

        long startTime = System.currentTimeMillis();
        String requestId = generateRequestId();

        try {
            log.info("[{}] 接收到 LiveKit 录制回调: event={}, egress={}, room={}",
                    requestId, webhookEvent.getEvent(),
                    webhookEvent.getEgressInfo() != null ? webhookEvent.getEgressInfo().getEgressId() : "unknown",
                    webhookEvent.getRoomInfo() != null ? webhookEvent.getRoomInfo().getName() : "unknown");

            if (webhookEvent.getEvent() == null) {
                log.warn("[{}] 无效的 webhook 事件: event 为空", requestId);
                Map<String, Object> resp = new HashMap<>();
                resp.put("success", false);
                resp.put("message", "事件类型不能为空");
                resp.put("requestId", requestId);
                return ResponseEntity.badRequest().body(resp);
            }

            String originalCallbackData = objectMapper.writeValueAsString(webhookEvent);

            if (webhookEvent.isRecordingEvent()) {
                handleRecordingEvent(webhookEvent, originalCallbackData, requestId);
            } else {
                log.info("[{}] 收到非录制事件，忽略处理: event={}", requestId, webhookEvent.getEvent());
            }

            long processingTime = System.currentTimeMillis() - startTime;
            log.info("[{}] LiveKit 回调处理完成: 耗时={}ms", requestId, processingTime);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("message", "回调处理成功");
            resp.put("requestId", requestId);
            resp.put("processingTime", processingTime + "ms");
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("[{}] 处理 LiveKit 回调异常: error={}, 耗时={}ms",
                    requestId, e.getMessage(), processingTime, e);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", false);
            resp.put("message", "回调处理异常: " + e.getMessage());
            resp.put("requestId", requestId);
            resp.put("processingTime", processingTime + "ms");
            return ResponseEntity.ok(resp);
        }
    }

    private void handleRecordingEvent(LiveKitWebhookEvent webhookEvent,
                                      String originalCallbackData, String requestId) {
        try {
            RecordingCompletedEvent recordingEvent = RecordingCompletedEvent.fromLiveKitWebhook(
                    webhookEvent, originalCallbackData);

            log.info("[{}] 创建录制事件: egressId={}, status={}, fileName={}",
                    requestId, recordingEvent.getEgressId(),
                    recordingEvent.getStatus(), recordingEvent.getFileName());

            eventPublisher.publishRecordingCompletedEvent(recordingEvent);

            log.info("[{}] 录制事件已发布到消息队列: egressId={}",
                    requestId, recordingEvent.getEgressId());

        } catch (Exception e) {
            log.error("[{}] 处理录制事件异常: error={}", requestId, e.getMessage(), e);
            try {
                String egressId = webhookEvent.getEgressInfo() != null ?
                        webhookEvent.getEgressInfo().getEgressId() : "unknown";
                String roomName = webhookEvent.getRoomInfo() != null ?
                        webhookEvent.getRoomInfo().getName() : "unknown";

                eventPublisher.publishRecordingFailedEvent(egressId, roomName,
                        "处理 webhook 异常: " + e.getMessage(), originalCallbackData);

            } catch (Exception publishError) {
                log.error("[{}] 发布失败事件异常: error={}", requestId, publishError.getMessage());
            }
        }
    }

    @PostMapping("/livekit/general")
    public ResponseEntity<Map<String, Object>> handleGeneralWebhook(
            @RequestBody Map<String, Object> payload,
            HttpServletRequest request) {

        long startTime = System.currentTimeMillis();
        String requestId = generateRequestId();

        try {
            log.info("[{}] 接收到 LiveKit 通用回调: payload={}", requestId, payload);

            String eventType = (String) payload.get("event");
            String egressId = extractEgressId(payload);
            String roomName = extractRoomName(payload);

            eventPublisher.publishGenericRecordingEvent(eventType, egressId, roomName, payload);

            long processingTime = System.currentTimeMillis() - startTime;
            log.info("[{}] 通用回调处理完成: 耗时={}ms", requestId, processingTime);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("message", "通用回调处理成功");
            resp.put("requestId", requestId);
            resp.put("processingTime", processingTime + "ms");
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("[{}] 处理通用回调异常: error={}, 耗时={}ms",
                    requestId, e.getMessage(), processingTime, e);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", false);
            resp.put("message", "通用回调处理异常: " + e.getMessage());
            resp.put("requestId", requestId);
            resp.put("processingTime", processingTime + "ms");
            return ResponseEntity.ok(resp);
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> resp = new HashMap<>();
        resp.put("status", "UP");
        resp.put("service", "recording-service-webhook");
        resp.put("timestamp", LocalDateTime.now());
        resp.put("version", "1.0.0");
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/livekit/raw")
    public ResponseEntity<Map<String, Object>> handleRawWebhook(
            @RequestBody String rawPayload,
            HttpServletRequest request) {

        long startTime = System.currentTimeMillis();
        String requestId = generateRequestId();

        try {
            log.info("[{}] 接收到原始 LiveKit 回调: payload={}", requestId, rawPayload);

            try {
                LiveKitWebhookEvent webhookEvent = objectMapper.readValue(rawPayload, LiveKitWebhookEvent.class);
                return handleRecordingWebhook(webhookEvent, request);

            } catch (Exception parseError) {
                log.warn("[{}] 无法解析为 LiveKitWebhookEvent，作为通用事件处理: error={}",
                        requestId, parseError.getMessage());
                eventPublisher.publishGenericRecordingEvent("RAW_WEBHOOK", "unknown", "unknown", rawPayload);
            }

            long processingTime = System.currentTimeMillis() - startTime;
            log.info("[{}] 原始回调处理完成: 耗时={}ms", requestId, processingTime);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("message", "原始回调处理成功");
            resp.put("requestId", requestId);
            resp.put("processingTime", processingTime + "ms");
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("[{}] 处理原始回调异常: error={}, 耗时={}ms",
                    requestId, e.getMessage(), processingTime, e);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", false);
            resp.put("message", "原始回调处理异常: " + e.getMessage());
            resp.put("requestId", requestId);
            resp.put("processingTime", processingTime + "ms");
            return ResponseEntity.ok(resp);
        }
    }

    @PostMapping("/test")
    public ResponseEntity<Map<String, Object>> testWebhook(@RequestBody Map<String, Object> payload) {
        String requestId = generateRequestId();

        try {
            log.info("[{}] 接收到测试回调: payload={}", requestId, payload);

            RecordingCompletedEvent testEvent = RecordingCompletedEvent.builder()
                    .eventType("TEST_EVENT")
                    .egressId("test-egress-" + System.currentTimeMillis())
                    .roomName("test-room")
                    .status("COMPLETED")
                    .fileName("test-recording.mp4")
                    .eventCreatedAt(LocalDateTime.now())
                    .build();

            eventPublisher.publishRecordingCompletedEvent(testEvent);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("message", "测试事件已发布");
            resp.put("requestId", requestId);
            resp.put("testEvent", testEvent);
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            log.error("[{}] 测试回调异常: error={}", requestId, e.getMessage(), e);

            Map<String, Object> resp = new HashMap<>();
            resp.put("success", false);
            resp.put("message", "测试回调异常: " + e.getMessage());
            resp.put("requestId", requestId);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(resp);
        }
    }

    private String generateRequestId() {
        return "req-" + System.currentTimeMillis() + "-" +
                Thread.currentThread().getId();
    }

    @SuppressWarnings("unchecked")
    private String extractEgressId(Map<String, Object> payload) {
        try {
            Map<String, Object> egressInfo = (Map<String, Object>) payload.get("egressInfo");
            if (egressInfo != null) {
                return (String) egressInfo.get("egressId");
            }
        } catch (Exception e) {
            log.debug("无法提取 egressId: {}", e.getMessage());
        }
        return "unknown";
    }

    @SuppressWarnings("unchecked")
    private String extractRoomName(Map<String, Object> payload) {
        try {
            Map<String, Object> roomInfo = (Map<String, Object>) payload.get("roomInfo");
            if (roomInfo != null) {
                return (String) roomInfo.get("name");
            }
        } catch (Exception e) {
            log.debug("无法提取 roomName: {}", e.getMessage());
        }
        return "unknown";
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(Exception e, HttpServletRequest request) {
        String requestId = generateRequestId();
        log.error("[{}] Webhook 控制器异常: uri={}, error={}",
                requestId, request.getRequestURI(), e.getMessage(), e);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", false);
        resp.put("message", "服务器内部错误: " + e.getMessage());
        resp.put("requestId", requestId);
        resp.put("timestamp", LocalDateTime.now());

        return ResponseEntity.ok(resp);
    }
}
