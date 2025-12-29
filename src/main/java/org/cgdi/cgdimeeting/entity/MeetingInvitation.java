package org.cgdi.cgdimeeting.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会议邀请实体类
 */
@Data
@Entity
@Table(name = "meeting_invitations")
public class MeetingInvitation {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    /**
     * 邀请ID（业务主键）
     */
    @Column(unique = true, nullable = false, length = 50)
    private String invitationId;
    
    /**
     * 房间名称
     */
    @Column(nullable = false, length = 100)
    private String roomName;
    
    /**
     * 邀请人ID
     */
    @Column(nullable = false, length = 50)
    private String inviterId;
    
    /**
     * 剩余使用次数
     */
    @Column(name = "usage_count", nullable = false)
    private Integer usageCount = 1;
    
    /**
     * 邀请码
     */
    @Column(unique = true, nullable = false, length = 20)
    private String invitationCode;
    
    /**
     * 邀请消息
     */
    @Column(length = 500)
    private String message;
    
    /**
     * 邀请状态
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvitationStatus status;
    
    /**
     * 是否允许转发
     */
    @Column(nullable = false)
    private Boolean allowForward = false;
    
    /**
     * 过期时间
     */
    @Column(nullable = false)
    private LocalDateTime expiresAt;
    
    /**
     * 创建时间
     */
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    @Column(nullable = false)
    private LocalDateTime updatedAt;
    
    /**
     * 拒绝原因
     */
    @Column(length = 200)
    private String rejectReason;
    
    /**
     * 使用邀请码的用户ID
     */
    @Column(nullable = true, length = 50)
    private String usedByUserId;
    
    /**
     * 使用邀请码的时间
     */
    @Column(nullable = true)
    private LocalDateTime usedAt;
    
    /**
     * 邀请状态枚举
     */
    public enum InvitationStatus {
        PENDING,    // 待处理
        ACCEPTED,   // 已接受
        REJECTED,   // 已拒绝
        CANCELLED,  // 已撤销
        EXPIRED     // 已过期
    }
    
    /**
     * 创建时自动设置时间
     */
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) {
            status = InvitationStatus.PENDING;
        }
        if (allowForward == null) {
            allowForward = false;
        }
    }
    
    /**
     * 更新时自动设置时间
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}