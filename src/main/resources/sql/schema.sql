-- CGDI会议系统数据库表结构
-- 数据库: cgdi_meeting

-- 创建数据库
CREATE DATABASE IF NOT EXISTS cgdi_meeting DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE cgdi_meeting;

-- 1. 会议房间表 (meeting_room)
CREATE TABLE IF NOT EXISTS meeting_room (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    room_name VARCHAR(255) NOT NULL UNIQUE COMMENT '房间名称',
    created_by VARCHAR(255) NOT NULL COMMENT '创建者用户ID',
    created_at DATETIME NOT NULL COMMENT '创建时间',
    ended_at DATETIME NULL COMMENT '结束时间',
    status ENUM('ACTIVE', 'ENDED', 'SCHEDULED') NOT NULL DEFAULT 'ACTIVE' COMMENT '房间状态',
    description TEXT COMMENT '房间描述',
    max_participants INT COMMENT '最大参与者数量',
    recording_enabled BOOLEAN DEFAULT FALSE COMMENT '是否启用录制',
    INDEX idx_room_name (room_name),
    INDEX idx_created_by (created_by),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会议房间表';

-- 2. 录制文件表 (recording_files)
CREATE TABLE IF NOT EXISTS recording_files (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    egress_id VARCHAR(255) NOT NULL UNIQUE COMMENT 'LiveKit Egress ID',
    room_name VARCHAR(255) NOT NULL COMMENT '房间名称',
    user_id VARCHAR(255) COMMENT '录制发起用户ID',
    user_name VARCHAR(255) COMMENT '录制发起用户名',
    status ENUM('STARTING', 'ACTIVE', 'ENDING', 'COMPLETE', 'FAILED') NOT NULL DEFAULT 'STARTING' COMMENT '录制状态',
    file_name VARCHAR(500) COMMENT '录制文件名',
    file_path VARCHAR(1000) COMMENT '文件存储路径',
    file_size BIGINT COMMENT '文件大小(字节)',
    duration_seconds INT COMMENT '录制时长(秒)',
    format VARCHAR(50) DEFAULT 'mp4' COMMENT '文件格式',
    resolution VARCHAR(20) COMMENT '视频分辨率',
    created_at DATETIME NOT NULL COMMENT '创建时间',
    started_at DATETIME COMMENT '开始录制时间',
    completed_at DATETIME COMMENT '完成时间',
    download_url VARCHAR(1000) COMMENT '下载链接',
    download_expires_at DATETIME COMMENT '下载链接过期时间',
    error_message TEXT COMMENT '错误信息',
    metadata JSON COMMENT '元数据信息',
    INDEX idx_egress_id (egress_id),
    INDEX idx_room_name (room_name),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='录制文件表';

-- 3. 用户会话表 (可选，用于跟踪用户在线状态)
CREATE TABLE IF NOT EXISTS user_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id VARCHAR(255) NOT NULL COMMENT '用户ID',
    user_name VARCHAR(255) NOT NULL COMMENT '用户名',
    room_name VARCHAR(255) NOT NULL COMMENT '房间名称',
    role ENUM('HOST', 'PARTICIPANT', 'OBSERVER') NOT NULL DEFAULT 'PARTICIPANT' COMMENT '用户角色',
    joined_at DATETIME NOT NULL COMMENT '加入时间',
    left_at DATETIME COMMENT '离开时间',
    session_token VARCHAR(500) COMMENT '会话Token',
    is_active BOOLEAN DEFAULT TRUE COMMENT '是否在线',
    INDEX idx_user_id (user_id),
    INDEX idx_room_name (room_name),
    INDEX idx_joined_at (joined_at),
    INDEX idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户会话表';

-- 4. 系统配置表 (可选)
CREATE TABLE IF NOT EXISTS system_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    config_key VARCHAR(255) NOT NULL UNIQUE COMMENT '配置键',
    config_value TEXT COMMENT '配置值',
    description VARCHAR(500) COMMENT '配置描述',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

-- 插入默认系统配置
INSERT INTO system_config (config_key, config_value, description) VALUES
('max_room_capacity', '100', '房间最大容量'),
('default_meeting_duration', '60', '默认会议时长(分钟)'),
('recording_enabled', 'true', '是否启用录制功能'),
('file_upload_max_size', '10485760', '文件上传最大大小(字节)'),
('allowed_file_types', 'jpg,jpeg,png,gif,pdf,doc,docx,xls,xlsx,ppt,pptx', '允许上传的文件类型')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value);

-- 创建视图：活跃会议统计
CREATE OR REPLACE VIEW active_meetings_stats AS
SELECT 
    COUNT(*) as total_active_rooms,
    COUNT(CASE WHEN recording_enabled = TRUE THEN 1 END) as recording_enabled_rooms,
    AVG(max_participants) as avg_max_participants
FROM meeting_room 
WHERE status = 'ACTIVE';

-- 创建视图：用户会议历史
CREATE OR REPLACE VIEW user_meeting_history AS
SELECT 
    us.user_id,
    us.user_name,
    mr.room_name,
    mr.description,
    us.role,
    us.joined_at,
    us.left_at,
    TIMESTAMPDIFF(MINUTE, us.joined_at, COALESCE(us.left_at, NOW())) as duration_minutes
FROM user_sessions us
JOIN meeting_room mr ON us.room_name = mr.room_name
ORDER BY us.joined_at DESC;

-- 创建存储过程：清理过期数据
DELIMITER //
CREATE PROCEDURE CleanExpiredData()
BEGIN
    -- 清理30天前结束的会议记录
    DELETE FROM meeting_room 
    WHERE status = 'ENDED' 
    AND ended_at < DATE_SUB(NOW(), INTERVAL 30 DAY);
    
    -- 清理90天前的用户会话记录
    DELETE FROM user_sessions 
    WHERE left_at IS NOT NULL 
    AND left_at < DATE_SUB(NOW(), INTERVAL 90 DAY);
    
    -- 清理失败的录制记录(7天前)
    DELETE FROM recording_files 
    WHERE status = 'FAILED' 
    AND created_at < DATE_SUB(NOW(), INTERVAL 7 DAY);
END //
DELIMITER ;

-- 创建事件调度器(可选，需要开启事件调度器)
-- SET GLOBAL event_scheduler = ON;
-- CREATE EVENT IF NOT EXISTS cleanup_expired_data
-- ON SCHEDULE EVERY 1 DAY
-- STARTS CURRENT_TIMESTAMP
-- DO CALL CleanExpiredData();