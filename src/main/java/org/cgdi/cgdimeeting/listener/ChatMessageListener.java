package org.cgdi.cgdimeeting.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cgdi.cgdimeeting.dto.ChatMessageEvent;
import org.cgdi.cgdimeeting.service.ChatService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * 聊天消息监听器
 * 负责消费来自消息中间件的聊天消息事件
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ChatMessageListener {

    private final ChatService chatService;

    /**
     * 监听聊天消息事件
     */
    @RabbitListener(queues = "chat.messages")
    public void handleChatMessageEvent(
            @Payload ChatMessageEvent event,
            @Header(value = "eventType", required = false) String eventType,
            @Header(value = "roomName", required = false) String roomName) {

        log.info("收到聊天消息事件: 类型={}, 房间={}, 用户={}",
                event.getEventType(), event.getRoomName(), event.getUserId());

        try {
            // 根据事件类型处理不同的消息
            switch (event.getEventType()) {
                case "CHAT_MESSAGE":
                    chatService.processChatMessageEvent(event);
                    break;

                case "USER_JOINED":
                case "USER_LEFT":
                    // 处理用户加入/离开事件
                    chatService.processChatMessageEvent(event);
                    break;

                default:
                    log.warn("未知的事件类型: {}", event.getEventType());
                    break;
            }

            log.debug("聊天消息事件处理完成: {}", event.getClientMessageId());

        } catch (Exception e) {
            log.error("处理聊天消息事件失败: {}", e.getMessage(), e);
            // 这里可以考虑将失败的消息发送到死信队列
            // 或者实现重试机制
        }
    }
}