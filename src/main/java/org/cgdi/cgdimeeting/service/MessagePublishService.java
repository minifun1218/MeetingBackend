package org.cgdi.cgdimeeting.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cgdi.cgdimeeting.dto.ChatMessageEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * 消息发布服务
 * 负责将聊天消息事件发布到消息中间件
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MessagePublishService {

    private final RabbitTemplate rabbitTemplate;

    /**
     * 发布聊天消息事件
     */
    public void publishChatMessageEvent(ChatMessageEvent event) {
        try {
            String routingKey = "chat.message." + event.getEventType().toLowerCase();

            rabbitTemplate.convertAndSend(
                    "chat.events",
                    routingKey,
                    event,
                    message -> {
                        message.getMessageProperties().setHeader("eventType", event.getEventType());
                        message.getMessageProperties().setHeader("roomName", event.getRoomName());
                        return message;
                    }
            );

            log.debug("成功发布聊天消息事件: {}", event);
        } catch (Exception e) {
            log.error("发布聊天消息事件异常: {}", e.getMessage(), e);
            throw new RuntimeException("发布消息事件失败", e);
        }
    }

    /**
     * 发布用户加入事件
     */
    public void publishUserJoinedEvent(String roomName, String userId, String userName) {
        ChatMessageEvent event = ChatMessageEvent.createUserJoinedEvent(roomName, userId, userName);
        publishChatMessageEvent(event);
    }

    /**
     * 发布用户离开事件
     */
    public void publishUserLeftEvent(String roomName, String userId, String userName) {
        ChatMessageEvent event = ChatMessageEvent.createUserLeftEvent(roomName, userId, userName);
        publishChatMessageEvent(event);
    }
}
