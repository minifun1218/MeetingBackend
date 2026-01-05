package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

/**
 * 聊天消息事件 DTO
 * 用于在消息中间件中传递聊天消息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageEvent {

    private String eventType;       // 事件类型：CHAT_MESSAGE, USER_JOINED, USER_LEFT
    private String roomName;        // 房间名称
    private String userId;          // 用户ID
    private String userName;        // 用户名
    private String content;         // 消息内容
    private String messageType;     // 消息类型：TEXT, SYSTEM, USER_JOINED, USER_LEFT
    private LocalDateTime timestamp; // 时间戳
    private String clientMessageId; // 客户端消息ID

    /**
     * 创建聊天消息事件
     */
    public static ChatMessageEvent createChatMessage(String roomName, String userId,
                                                     String userName, String content,
                                                     String clientMessageId) {
        ChatMessageEvent event = new ChatMessageEvent();
        event.setEventType("CHAT_MESSAGE");
        event.setRoomName(roomName);
        event.setUserId(userId);
        event.setUserName(userName);
        event.setContent(content);
        event.setMessageType("TEXT");
        event.setTimestamp(LocalDateTime.now());
        event.setClientMessageId(clientMessageId);
        return event;
    }

    /**
     * 创建系统消息事件
     */
    public static ChatMessageEvent createSystemMessage(String roomName, String content, String source, String clientMessageId) {
        ChatMessageEvent event = new ChatMessageEvent();
        event.setEventType("SYSTEM_MESSAGE");
        event.setRoomName(roomName);
        event.setUserId(source != null ? source : "system");
        event.setUserName(source != null ? source : "System");
        event.setContent(content);
        event.setMessageType("SYSTEM");
        event.setTimestamp(LocalDateTime.now());
        event.setClientMessageId(clientMessageId);
        return event;
    }

    /**
     * 创建用户加入事件
     */
    public static ChatMessageEvent createUserJoinedEvent(String roomName, String userId, String userName) {
        ChatMessageEvent event = new ChatMessageEvent();
        event.setEventType("USER_JOINED");
        event.setRoomName(roomName);
        event.setUserId(userId);
        event.setUserName(userName);
        event.setContent(userName + " 加入了会议");
        event.setMessageType("USER_JOINED");
        event.setTimestamp(LocalDateTime.now());
        return event;
    }

    /**
     * 创建用户离开事件
     */
    public static ChatMessageEvent createUserLeftEvent(String roomName, String userId, String userName) {
        ChatMessageEvent event = new ChatMessageEvent();
        event.setEventType("USER_LEFT");
        event.setRoomName(roomName);
        event.setUserId(userId);
        event.setUserName(userName);
        event.setContent(userName + " 离开了会议");
        event.setMessageType("USER_LEFT");
        event.setTimestamp(LocalDateTime.now());
        return event;
    }
}
