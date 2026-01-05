package org.cgdi.cgdimeeting.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cgdi.cgdimeeting.dto.ChatHistoryResponse;
import org.cgdi.cgdimeeting.dto.ChatMessageEvent;
import org.cgdi.cgdimeeting.dto.SendMessageRequest;
import org.cgdi.cgdimeeting.dto.SystemMessageRequest;
import org.cgdi.cgdimeeting.entity.ChatMessage;
import org.cgdi.cgdimeeting.repository.ChatMessageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 聊天服务
 * 负责聊天消息的业务逻辑处理
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final MessagePublishService messagePublishService;

    /**
     * 发送消息（轻量级 API）
     * 只发布到消息中间件，不直接操作数据库
     */
    public void sendMessage(SendMessageRequest request) {
        log.info("收到发送消息请求: 房间={}, 用户={}, 内容长度={}",
                request.getRoomName(), request.getUserId(), request.getContent().length());

        // 创建聊天消息事件
        ChatMessageEvent event = ChatMessageEvent.createChatMessage(
                request.getRoomName(),
                request.getUserId(),
                request.getUserName(),
                request.getContent(),
                request.getClientMessageId()
        );

        // 发布到消息中间件
        messagePublishService.publishChatMessageEvent(event);

        log.debug("消息已发布到消息中间件: {}", event.getClientMessageId());
    }

    /**
     * 发送系统消息
     */
    public void sendSystemMessage(SystemMessageRequest request) {
        log.info("发送系统消息: 房间={}, 来源={}, 内容长度={}",
                request.getRoomName(), request.getSource(), request.getContent().length());

        ChatMessageEvent event = ChatMessageEvent.createSystemMessage(
                request.getRoomName(),
                request.getContent(),
                request.getSource(),
                request.getClientMessageId()
        );

        messagePublishService.publishChatMessageEvent(event);
    }

    /**
     * 处理聊天消息事件（异步消费）
     * 将消息持久化到数据库
     */
    @Transactional
    public void processChatMessageEvent(ChatMessageEvent event) {
        log.debug("处理聊天消息事件: {}", event);

        try {
            // 检查消息是否已存在（去重）
            if (event.getClientMessageId() != null) {
                Optional<ChatMessage> existing = chatMessageRepository.findByClientMessageId(event.getClientMessageId());
                if (existing.isPresent()) {
                    log.debug("消息已存在，跳过处理: {}", event.getClientMessageId());
                    return;
                }
            }

            // 创建聊天消息实体
            ChatMessage chatMessage = new ChatMessage();
            chatMessage.setRoomName(event.getRoomName());
            chatMessage.setUserId(event.getUserId());
            chatMessage.setUserName(event.getUserName());
            chatMessage.setContent(event.getContent());
            chatMessage.setMessageType(ChatMessage.MessageType.valueOf(event.getMessageType()));
            chatMessage.setTimestamp(event.getTimestamp());
            chatMessage.setClientMessageId(event.getClientMessageId());

            // 保存到数据库
            ChatMessage saved = chatMessageRepository.save(chatMessage);
            log.debug("消息已保存到数据库: ID={}, 房间={}", saved.getId(), saved.getRoomName());

        } catch (Exception e) {
            log.error("处理聊天消息事件失败: {}", e.getMessage(), e);
            throw new RuntimeException("处理聊天消息失败", e);
        }
    }

    /**
     * 获取聊天历史记录
     */
    public ChatHistoryResponse getChatHistory(String roomName, int page, int size) {
        log.debug("获取聊天历史: 房间={}, 页码={}, 大小={}", roomName, page, size);

        Pageable pageable = PageRequest.of(page, size);
        Page<ChatMessage> messagePage = chatMessageRepository.findByRoomNameOrderByTimestampDesc(roomName, pageable);

        List<ChatHistoryResponse.ChatMessageDto> messageDtos = messagePage.getContent()
                .stream()
                .map(ChatHistoryResponse.ChatMessageDto::fromEntity)
                .collect(Collectors.toList());

        return new ChatHistoryResponse(
                messageDtos,
                messagePage.getTotalPages(),
                messagePage.getTotalElements(),
                messagePage.getNumber(),
                messagePage.getSize(),
                messagePage.hasNext(),
                messagePage.hasPrevious()
        );
    }

    /**
     * 获取房间最近的消息
     */
    public List<ChatHistoryResponse.ChatMessageDto> getRecentMessages(String roomName, int limit) {
        log.debug("获取最近消息: 房间={}, 限制={}", roomName, limit);

        Pageable pageable = PageRequest.of(0, limit);
        List<ChatMessage> messages = chatMessageRepository.findRecentMessagesByRoomName(roomName, pageable);

        return messages.stream()
                .map(ChatHistoryResponse.ChatMessageDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 获取房间消息统计
     */
    public long getMessageCount(String roomName) {
        return chatMessageRepository.countByRoomName(roomName);
    }

    /**
     * 清理历史消息（定时任务可调用）
     */
    @Transactional
    public long cleanupOldMessages(int daysToKeep) {
        LocalDateTime cutoffTime = LocalDateTime.now().minusDays(daysToKeep);
        log.info("清理 {} 之前的历史消息", cutoffTime);
        return chatMessageRepository.deleteByTimestampBefore(cutoffTime);

    }
}
