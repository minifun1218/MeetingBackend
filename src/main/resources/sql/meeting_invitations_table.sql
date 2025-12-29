-- 会议邀请表
CREATE TABLE IF NOT EXISTS meeting_invitations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    invitation_id VARCHAR(50) NOT NULL UNIQUE COMMENT '邀请ID（业务主键）',
    room_name VARCHAR(100) NOT NULL COMMENT '房间名称',
    inviter_id VARCHAR(50) NOT NULL COMMENT '邀请人ID',
    invitee_id VARCHAR(50) NULL COMMENT '被邀请人ID（可空，支持邀请码模式）',
    invitation_code VARCHAR(20) NOT NULL UNIQUE COMMENT '邀请码',
    message VARCHAR(500) COMMENT '邀请消息',
    status ENUM('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED', 'EXPIRED') NOT NULL DEFAULT 'PENDING' COMMENT '邀请状态',
    allow_forward BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否允许转发',
    expires_at DATETIME NOT NULL COMMENT '过期时间',
    created_at DATETIME NOT NULL COMMENT '创建时间',
    updated_at DATETIME NOT NULL COMMENT '更新时间',
    reject_reason VARCHAR(200) COMMENT '拒绝原因',
    used_by_user_id VARCHAR(50) NULL COMMENT '使用邀请码的用户ID',
    used_at DATETIME NULL COMMENT '使用邀请码的时间',
    usage_count INT NOT NULL DEFAULT 0 COMMENT '邀请码使用次数',
    INDEX idx_invitation_id (invitation_id),
    INDEX idx_invitation_code (invitation_code),
    INDEX idx_invitee_id (invitee_id),
    INDEX idx_inviter_id (inviter_id),
    INDEX idx_room_name (room_name),
    INDEX idx_status (status),
    INDEX idx_expires_at (expires_at),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会议邀请表';

-- 添加复合索引以优化查询性能
CREATE INDEX idx_invitee_status ON meeting_invitations(invitee_id, status);
CREATE INDEX idx_inviter_status ON meeting_invitations(inviter_id, status);
CREATE INDEX idx_room_status ON meeting_invitations(room_name, status);
CREATE INDEX idx_pending_expired ON meeting_invitations(status, expires_at);
CREATE INDEX idx_code_status ON meeting_invitations(invitation_code, status);
CREATE INDEX idx_room_code ON meeting_invitations(room_name, invitation_code);