package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.cgdi.cgdimeeting.entity.ChatMessage;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 聊天历史响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatHistoryResponse {

    private List<ChatMessageDto> messages;  // 消息列表
    private int totalPages;                 // 总页数
    private long totalElements;             // 总消息数
    private int currentPage;                // 当前页码
    private int pageSize;                   // 页面大小
    private boolean hasNext;                // 是否有下一页
    private boolean hasPrevious;            // 是否有上一页

    /**
     * 聊天消息 DTO
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChatMessageDto {
        private String id;
        private String roomName;
        private String userId;
        private String userName;
        private String content;
        private String messageType;
        private LocalDateTime timestamp;
        private String clientMessageId;

        /**
         * 从实体转换为 DTO
         */
        public static ChatMessageDto fromEntity(ChatMessage entity) {
            return new ChatMessageDto(
                    entity.getId(),
                    entity.getRoomName(),
                    entity.getUserId(),
                    entity.getUserName(),
                    entity.getContent(),
                    entity.getMessageType().name(),
                    entity.getTimestamp(),
                    entity.getClientMessageId()
            );
        }
    }
}
