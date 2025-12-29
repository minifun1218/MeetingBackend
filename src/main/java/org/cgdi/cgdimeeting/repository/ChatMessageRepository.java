package org.cgdi.cgdimeeting.repository;

import org.cgdi.cgdimeeting.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 聊天消息 Repository
 */
@Repository
public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {

    /**
     * 根据房间名称查询消息（分页）
     */
    Page<ChatMessage> findByRoomNameOrderByTimestampDesc(String roomName, Pageable pageable);

    /**
     * 根据房间名称和时间范围查询消息
     */
    List<ChatMessage> findByRoomNameAndTimestampBetweenOrderByTimestampAsc(
            String roomName, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据房间名称查询最近的消息
     */
    @Query("{'roomName': ?0}")
    List<ChatMessage> findRecentMessagesByRoomName(String roomName, Pageable pageable);

    /**
     * 根据客户端消息ID查询（用于去重）
     */
    Optional<ChatMessage> findByClientMessageId(String clientMessageId);

    /**
     * 根据房间名称和用户ID查询消息
     */
    Page<ChatMessage> findByRoomNameAndUserIdOrderByTimestampDesc(
            String roomName, String userId, Pageable pageable);

    /**
     * 统计房间消息数量
     */
    long countByRoomName(String roomName);

    /**
     * 删除指定时间之前的消息（用于清理历史数据）
     */
    long deleteByTimestampBefore(LocalDateTime timestamp);
}
