package org.cgdi.cgdimeeting.repository;

import org.cgdi.cgdimeeting.entity.MeetingInvitation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 会议邀请数据访问层
 */
@Repository
public interface MeetingInvitationRepository extends JpaRepository<MeetingInvitation, Long> {

    /**
     * 根据邀请ID查找邀请
     */
    Optional<MeetingInvitation> findByInvitationId(String invitationId);

    // 移除了基于inviteeId的查询方法，因为邀请码模式不需要特定的被邀请人

    /**
     * 根据使用邀请码的用户ID分页查询
     */
    Page<MeetingInvitation> findByUsedByUserId(String usedByUserId, Pageable pageable);

    /**
     * 根据使用邀请码的用户ID和状态分页查询
     */
    Page<MeetingInvitation> findByUsedByUserIdAndStatus(String usedByUserId, MeetingInvitation.InvitationStatus status, Pageable pageable);

    /**
     * 根据邀请人ID分页查询发送的邀请
     */
    Page<MeetingInvitation> findByInviterId(String inviterId, Pageable pageable);

    /**
     * 根据邀请人ID和状态分页查询发送的邀请
     */
    Page<MeetingInvitation> findByInviterIdAndStatus(String inviterId, MeetingInvitation.InvitationStatus status, Pageable pageable);

    /**
     * 根据房间名称分页查询邀请
     */
    Page<MeetingInvitation> findByRoomName(String roomName, Pageable pageable);

    /**
     * 查找已过期但状态仍为待处理的邀请
     */
    @Query("SELECT m FROM MeetingInvitation m WHERE m.expiresAt < :now AND m.status = :status")
    List<MeetingInvitation> findExpiredInvitations(@Param("now") LocalDateTime now, @Param("status") MeetingInvitation.InvitationStatus status);

    /**
     * 检查邀请ID是否存在
     */
    boolean existsByInvitationId(String invitationId);


    /**
     * 根据邀请码和状态查找邀请
     */
    Optional<MeetingInvitation> findByInvitationCodeAndStatus(String invitationCode, MeetingInvitation.InvitationStatus status);

    /**
     * 检查邀请码是否已存在
     */
    boolean existsByInvitationCode(String invitationCode);

    /**
     * 根据邀请码查找邀请
     */
    Optional<MeetingInvitation> findByInvitationCode(String invitationCode);



}