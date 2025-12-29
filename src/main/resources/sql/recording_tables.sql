-- 录制信息表
CREATE TABLE IF NOT EXISTS `recording_info` (
    `recording_id` VARCHAR(64) NOT NULL COMMENT '录制ID，主键',
    `room_name` VARCHAR(100) NOT NULL COMMENT '会议房间名称',
    `recording_name` VARCHAR(200) NOT NULL COMMENT '录制名称',
    `created_by` VARCHAR(64) NOT NULL COMMENT '创建者用户ID',
    `status` VARCHAR(20) NOT NULL COMMENT '录制状态：recording-录制中，paused-已暂停，stopped-已停止，processing-处理中，completed-已完成，failed-失败',
    `format` VARCHAR(10) DEFAULT 'mp4' COMMENT '录制格式',
    `quality` VARCHAR(10) DEFAULT '720p' COMMENT '录制质量',
    `file_size` BIGINT DEFAULT 0 COMMENT '文件大小（字节）',
    `duration` INT DEFAULT 0 COMMENT '录制时长（秒）',
    `minio_path` VARCHAR(500) COMMENT 'MinIO存储路径',
    `minio_bucket` VARCHAR(100) DEFAULT 'recordings' COMMENT 'MinIO存储桶名称',
    `file_name` VARCHAR(200) COMMENT '文件名',
    `participants` INT DEFAULT 0 COMMENT '参与人数',
    `start_time` DATETIME COMMENT '开始时间',
    `end_time` DATETIME COMMENT '结束时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remarks` VARCHAR(500) COMMENT '备注信息',
    `pause_time` DATETIME COMMENT '暂停时间',
    `resume_time` DATETIME COMMENT '恢复时间',
    `current_duration` BIGINT DEFAULT 0 COMMENT '当前录制时长（秒）',
    `total_pause_duration` BIGINT DEFAULT 0 COMMENT '总暂停时长（秒）',
    `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除：0-未删除，1-已删除',
    PRIMARY KEY (`recording_id`),
    INDEX `idx_room_name` (`room_name`),
    INDEX `idx_created_by` (`created_by`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_is_deleted` (`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='录制信息表';

-- 录制状态表
CREATE TABLE IF NOT EXISTS `recording_status` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '状态ID，主键，自增',
    `recording_id` VARCHAR(64) NOT NULL COMMENT '录制ID，关联recording_info表',
    `room_name` VARCHAR(100) NOT NULL COMMENT '会议房间名称',
    `created_by` VARCHAR(64) NOT NULL COMMENT '创建者用户ID',
    `status` VARCHAR(20) NOT NULL COMMENT '录制状态：recording-录制中，paused-已暂停，stopped-已停止，processing-处理中，completed-已完成，failed-失败',
    `format` VARCHAR(10) DEFAULT 'mp4' COMMENT '录制格式',
    `quality` VARCHAR(10) DEFAULT '720p' COMMENT '录制质量',
    `file_size` BIGINT DEFAULT 0 COMMENT '当前文件大小（字节）',
    `current_duration` INT DEFAULT 0 COMMENT '当前录制时长（秒）',
    `pause_duration` INT DEFAULT 0 COMMENT '暂停总时长（秒）',
    `participants` INT DEFAULT 0 COMMENT '参与人数',
    `start_time` DATETIME COMMENT '开始时间',
    `last_pause_time` DATETIME COMMENT '最后暂停时间',
    `last_resume_time` DATETIME COMMENT '最后恢复时间',
    `estimated_end_time` DATETIME COMMENT '预计结束时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `error_message` VARCHAR(1000) COMMENT '错误信息（如果状态为failed）',
    `progress` INT DEFAULT 0 COMMENT '进度百分比（0-100）',
    `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除：0-未删除，1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_recording_id` (`recording_id`),
    INDEX `idx_room_name` (`room_name`),
    INDEX `idx_created_by` (`created_by`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_is_deleted` (`is_deleted`),
    CONSTRAINT `fk_recording_status_recording_id` FOREIGN KEY (`recording_id`) REFERENCES `recording_info` (`recording_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='录制状态表';

-- 插入示例数据（可选）
-- INSERT INTO `recording_info` (`recording_id`, `room_name`, `recording_name`, `created_by`, `status`, `format`, `quality`, `minio_bucket`) 
-- VALUES 
-- ('rec_001', 'meeting_room_001', '重要会议录制', 'user_001', 'completed', 'mp4', '1080p', 'recordings'),
-- ('rec_002', 'meeting_room_002', '项目讨论录制', 'user_002', 'recording', 'mp4', '720p', 'recordings');

-- INSERT INTO `recording_status` (`recording_id`, `room_name`, `created_by`, `status`, `format`, `quality`, `participants`) 
-- VALUES 
-- ('rec_001', 'meeting_room_001', 'user_001', 'completed', 'mp4', '1080p', 5),
-- ('rec_002', 'meeting_room_002', 'user_002', 'recording', 'mp4', '720p', 3);