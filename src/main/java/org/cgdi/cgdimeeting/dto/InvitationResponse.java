package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 会议邀请响应 DTO
 */
@Data
public class InvitationResponse {
    
    /**
     * 邀请ID
     */
    private String invitationId;
    
    /**
     * 房间名称
     */
    private String roomName;
    
    /**
     * 邀请人ID
     */
    private String inviterId;
    
    /**
     * 邀请码使用次数
     */
    private Integer usageCount;
    
    /**
     * 邀请码
     */
    private String invitationCode;
    
    /**
     * 邀请码使用时间
     */
    private LocalDateTime usedAt;
    
    /**
     * 邀请消息
     */
    private String message;
    
    /**
     * 邀请状态
     */
    private String status;
    
    /**
     * 是否允许转发
     */
    private Boolean allowForward;
    
    /**
     * 过期时间
     */
    private LocalDateTime expiresAt;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
    
    /**
     * 拒绝原因（如果被拒绝）
     */
    private String rejectReason;
    
    /**
     * 邀请链接
     */
    private String invitationLink;
}