package org.cgdi.cgdimeeting.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cgdi.cgdimeeting.dto.ChatHistoryResponse;
import org.cgdi.cgdimeeting.dto.SendMessageRequest;
import org.cgdi.cgdimeeting.dto.SystemMessageRequest;
import org.cgdi.cgdimeeting.service.ChatService;
import org.cgdi.cgdimeeting.service.MessagePublishService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 聊天控制器
 * 提供聊天相关的 REST API 接口
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
@Validated
public class ChatController {

    private final ChatService chatService;
    private final MessagePublishService messagePublishService;

    /**
     * 发送消息（轻量级 API）
     */
    @PostMapping("/messages")
    public ResponseEntity<Map<String, String>> sendMessage(
            @Valid @RequestBody SendMessageRequest request,
            @RequestHeader(value = "X-User-ID", required = false) String headerUserId,
            @RequestHeader(value = "X-User-Name", required = false) String headerUserName) {

        log.info("收到发送消息请求: 房间={}, 用户={}", request.getRoomName(), request.getUserId());

        if (headerUserId != null) {
            request.setUserId(headerUserId);
        }
        if (headerUserName != null) {
            request.setUserName(headerUserName);
        }

        try {
            chatService.sendMessage(request);

            Map<String, String> resp = new HashMap<>();
            resp.put("status", "success");
            resp.put("message", "消息已发送");
            resp.put("clientMessageId", request.getClientMessageId());
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            log.error("发送消息失败: {}", e.getMessage(), e);
            Map<String, String> err = new HashMap<>();
            err.put("status", "error");
            err.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(err);
        }
    }

    /**
     * 获取聊天历史记录
     */
    @GetMapping("/messages/{roomName}")
    public ResponseEntity<ChatHistoryResponse> getChatHistory(
            @PathVariable String roomName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        log.info("获取聊天历史: 房间={}, 页码={}, 大小={}", roomName, page, size);

        try {
            ChatHistoryResponse response = chatService.getChatHistory(roomName, page, size);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("获取聊天历史失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 发送系统消息（用于服务间通知）
     */
    @PostMapping("/messages/system")
    public ResponseEntity<Map<String, Object>> sendSystemMessage(
            @Valid @RequestBody SystemMessageRequest request,
            @RequestHeader(value = "X-Source", required = false) String headerSource) {

        if (headerSource != null && !headerSource.isEmpty()) {
            request.setSource(headerSource);
        }

        log.info("收到系统消息请求: 房间={}, 来源={}", request.getRoomName(), request.getSource());

        try {
            chatService.sendSystemMessage(request);

            Map<String, Object> resp = new HashMap<>();
            resp.put("status", "success");
            resp.put("message", "系统消息已广播");
            resp.put("roomName", request.getRoomName());
            resp.put("source", request.getSource());
            resp.put("clientMessageId", request.getClientMessageId());
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            log.error("发送系统消息失败: {}", e.getMessage(), e);
            Map<String, Object> err = new HashMap<>();
            err.put("status", "error");
            err.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(err);
        }
    }

    /**
     * 获取最近的消息
     */
    @GetMapping("/messages/{roomName}/recent")
    public ResponseEntity<List<ChatHistoryResponse.ChatMessageDto>> getRecentMessages(
            @PathVariable String roomName,
            @RequestParam(defaultValue = "20") int limit) {

        log.info("获取最近消息: 房间={}, 限制={}", roomName, limit);

        try {
            List<ChatHistoryResponse.ChatMessageDto> messages = chatService.getRecentMessages(roomName, limit);
            return ResponseEntity.ok(messages);

        } catch (Exception e) {
            log.error("获取最近消息失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 获取房间消息统计
     */
    @GetMapping("/messages/{roomName}/stats")
    public ResponseEntity<Map<String, Object>> getMessageStats(@PathVariable String roomName) {
        log.info("获取消息统计: 房间={}", roomName);

        try {
            long messageCount = chatService.getMessageCount(roomName);

            Map<String, Object> resp = new HashMap<>();
            resp.put("roomName", roomName);
            resp.put("messageCount", messageCount);
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            log.error("获取消息统计失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 用户加入房间通知
     */
    @PostMapping("/rooms/{roomName}/join")
    public ResponseEntity<Map<String, String>> userJoinedRoom(
            @PathVariable String roomName,
            @RequestHeader(value = "X-User-ID") String userId,
            @RequestHeader(value = "X-User-Name") String userName) {

        log.info("用户加入房间: 房间={}, 用户={}", roomName, userId);

        try {
            messagePublishService.publishUserJoinedEvent(roomName, userId, userName);

            Map<String, String> resp = new HashMap<>();
            resp.put("status", "success");
            resp.put("message", "用户加入事件已发送");
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            log.error("发送用户加入事件失败: {}", e.getMessage(), e);
            Map<String, String> err = new HashMap<>();
            err.put("status", "error");
            err.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(err);
        }
    }

    /**
     * 用户离开房间通知
     */
    @PostMapping("/rooms/{roomName}/leave")
    public ResponseEntity<Map<String, String>> userLeftRoom(
            @PathVariable String roomName,
            @RequestHeader(value = "X-User-ID") String userId,
            @RequestHeader(value = "X-User-Name") String userName) {

        log.info("用户离开房间: 房间={}, 用户={}", roomName, userId);

        try {
            messagePublishService.publishUserLeftEvent(roomName, userId, userName);

            Map<String, String> resp = new HashMap<>();
            resp.put("status", "success");
            resp.put("message", "用户离开事件已发送");
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            log.error("发送用户离开事件失败: {}", e.getMessage(), e);
            Map<String, String> err = new HashMap<>();
            err.put("status", "error");
            err.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(err);
        }
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> resp = new HashMap<>();
        resp.put("status", "UP");
        resp.put("service", "chat-service");
        resp.put("timestamp", String.valueOf(System.currentTimeMillis()));
        return ResponseEntity.ok(resp);
    }
}
