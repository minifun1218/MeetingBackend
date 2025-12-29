package org.cgdi.cgdimeeting.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;

/**
 * 聊天消息实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "chat_messages")
public class ChatMessage {

    @Id
    private String id;

    @Indexed
    private String roomName;        // 会议房间名称

    @Indexed
    private String userId;          // 发送者用户ID

    private String userName;        // 发送者用户名

    private String content;         // 消息内容

    private MessageType messageType; // 消息类型

    @Indexed
    private LocalDateTime timestamp; // 发送时间

    private String clientMessageId; // 客户端消息ID（用于去重）

    /**
     * 消息类型枚举
     */
    public enum MessageType {
        TEXT,           // 文本消息
        SYSTEM,         // 系统消息
        USER_JOINED,    // 用户加入
        USER_LEFT       // 用户离开
    }

    /**
     * 构造函数 - 用于创建文本消息
     */
    public ChatMessage(String roomName, String userId, String userName, String content, String clientMessageId) {
        this.roomName = roomName;
        this.userId = userId;
        this.userName = userName;
        this.content = content;
        this.messageType = MessageType.TEXT;
        this.timestamp = LocalDateTime.now();
        this.clientMessageId = clientMessageId;
    }

    /**
     * 构造函数 - 用于创建系统消息
     */
    public ChatMessage(String roomName, String content, MessageType messageType) {
        this.roomName = roomName;
        this.content = content;
        this.messageType = messageType;
        this.timestamp = LocalDateTime.now();
    }
}