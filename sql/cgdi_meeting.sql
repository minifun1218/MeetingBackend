/*
 Navicat Premium Data Transfer

 Source Server         : 1
 Source Server Type    : MySQL
 Source Server Version : 80035
 Source Host           : localhost:3306
 Source Schema         : cgdi_meeting

 Target Server Type    : MySQL
 Target Server Version : 80035
 File Encoding         : 65001

 Date: 11/10/2025 15:56:15
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for meeting_invitations
-- ----------------------------
DROP TABLE IF EXISTS `meeting_invitations`;
CREATE TABLE `meeting_invitations`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `invitation_id` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '邀请ID（业务主键）',
  `room_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '房间名称',
  `inviter_id` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '邀请人ID',
  `invitee_id` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '被邀请人ID（可空，支持邀请码模式）',
  `invitation_code` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '邀请码',
  `message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '邀请消息',
  `status` enum('PENDING','ACCEPTED','REJECTED','CANCELLED','EXPIRED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT '邀请状态',
  `allow_forward` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否允许转发',
  `expires_at` datetime NOT NULL COMMENT '过期时间',
  `created_at` datetime NOT NULL COMMENT '创建时间',
  `updated_at` datetime NOT NULL COMMENT '更新时间',
  `reject_reason` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '拒绝原因',
  `used_by_user_id` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '使用邀请码的用户ID',
  `used_at` datetime NULL DEFAULT NULL COMMENT '使用邀请码的时间',
  `usage_count` int NOT NULL DEFAULT 0 COMMENT '邀请码使用次数',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `invitation_id`(`invitation_id` ASC) USING BTREE,
  UNIQUE INDEX `invitation_code`(`invitation_code` ASC) USING BTREE,
  INDEX `idx_invitation_id`(`invitation_id` ASC) USING BTREE,
  INDEX `idx_invitation_code`(`invitation_code` ASC) USING BTREE,
  INDEX `idx_invitee_id`(`invitee_id` ASC) USING BTREE,
  INDEX `idx_inviter_id`(`inviter_id` ASC) USING BTREE,
  INDEX `idx_room_name`(`room_name` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_expires_at`(`expires_at` ASC) USING BTREE,
  INDEX `idx_created_at`(`created_at` ASC) USING BTREE,
  INDEX `idx_invitee_status`(`invitee_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_inviter_status`(`inviter_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_room_status`(`room_name` ASC, `status` ASC) USING BTREE,
  INDEX `idx_pending_expired`(`status` ASC, `expires_at` ASC) USING BTREE,
  INDEX `idx_code_status`(`invitation_code` ASC, `status` ASC) USING BTREE,
  INDEX `idx_room_code`(`room_name` ASC, `invitation_code` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 12 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '会议邀请表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of meeting_invitations
-- ----------------------------
INSERT INTO `meeting_invitations` VALUES (12, 'inv_b65a2407443d45a6b32c34e56cda58ba', '12344', 'user-1755763610170', NULL, '778VLTRJ', NULL, 'PENDING', 0, '2025-09-25 16:21:49', '2025-09-24 16:21:49', '2025-09-24 16:21:49', NULL, NULL, NULL, 10);

-- ----------------------------
-- Table structure for meeting_room
-- ----------------------------
DROP TABLE IF EXISTS `meeting_room`;
CREATE TABLE `meeting_room`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `room_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '房间名称',
  `created_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建者用户ID',
  `created_at` datetime NOT NULL COMMENT '创建时间',
  `ended_at` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `status` enum('ACTIVE','ENDED','SCHEDULED','CREATING') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '房间状态',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '房间描述',
  `max_participants` int NULL DEFAULT NULL COMMENT '最大参与者数量',
  `recording_enabled` tinyint(1) NULL DEFAULT 0 COMMENT '是否启用录制',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `room_name`(`room_name` ASC) USING BTREE,
  INDEX `idx_room_name`(`room_name` ASC) USING BTREE,
  INDEX `idx_created_by`(`created_by` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_created_at`(`created_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 22 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '会议房间表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of meeting_room
-- ----------------------------
INSERT INTO `meeting_room` VALUES (20, '1234', 'user-1755763610170', '2025-09-01 14:31:51', '2025-09-01 15:01:41', 'ENDED', '123123', 50, 0);
INSERT INTO `meeting_room` VALUES (21, '123', 'user-1755763610170', '2025-09-01 15:02:29', '2025-09-24 16:21:18', 'ENDED', '123', 50, 0);
INSERT INTO `meeting_room` VALUES (22, '12344', 'user-1755763610170', '2025-09-24 16:21:43', NULL, 'ACTIVE', '123123', 50, 0);

-- ----------------------------
-- Table structure for recording_files
-- ----------------------------
DROP TABLE IF EXISTS `recording_files`;
CREATE TABLE `recording_files`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `egress_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'LiveKit Egress ID',
  `room_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '房间名称',
  `user_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '录制发起用户ID',
  `user_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '录制发起用户名',
  `status` enum('STARTING','RECORDING','COMPLETED','FAILED','PROCESSING','READY','DELETED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'STARTING' COMMENT '录制状态',
  `file_name` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '录制文件名',
  `file_path` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文件存储路径',
  `file_size` bigint NULL DEFAULT NULL COMMENT '文件大小(字节)',
  `duration_seconds` bigint NULL DEFAULT NULL,
  `format` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'mp4' COMMENT '文件格式',
  `resolution` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '视频分辨率',
  `created_at` datetime NOT NULL COMMENT '创建时间',
  `started_at` datetime NULL DEFAULT NULL COMMENT '开始录制时间',
  `completed_at` datetime NULL DEFAULT NULL COMMENT '完成时间',
  `download_url` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '下载链接',
  `download_expires_at` datetime NULL DEFAULT NULL COMMENT '下载链接过期时间',
  `error_message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '错误信息',
  `metadata` json NULL COMMENT '元数据信息',
  `bucket_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `callback_data` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `ended_at` datetime(6) NULL DEFAULT NULL,
  `file_format` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `object_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `storage_type` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `thumbnail_path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `updated_at` datetime(6) NULL DEFAULT NULL,
  `url_expires_at` datetime(6) NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `egress_id`(`egress_id` ASC) USING BTREE,
  INDEX `idx_egress_id`(`egress_id` ASC) USING BTREE,
  INDEX `idx_room_name`(`room_name` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_created_at`(`created_at` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '录制文件表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of recording_files
-- ----------------------------

-- ----------------------------
-- Table structure for recording_info
-- ----------------------------
DROP TABLE IF EXISTS `recording_info`;
CREATE TABLE `recording_info`  (
  `recording_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '录制ID，主键',
  `room_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '会议房间名称',
  `recording_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '录制名称',
  `created_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建者用户ID',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '录制状态：recording-录制中，paused-已暂停，stopped-已停止，processing-处理中，completed-已完成，failed-失败',
  `format` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'mp4' COMMENT '录制格式',
  `quality` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '720p' COMMENT '录制质量',
  `file_size` bigint NULL DEFAULT 0 COMMENT '文件大小（字节）',
  `duration` int NULL DEFAULT 0 COMMENT '录制时长（秒）',
  `minio_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'MinIO存储路径',
  `minio_bucket` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'recordings' COMMENT 'MinIO存储桶名称',
  `file_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文件名',
  `participants` int NULL DEFAULT 0 COMMENT '参与人数',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remarks` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注信息',
  `pause_time` datetime NULL DEFAULT NULL COMMENT '暂停时间',
  `resume_time` datetime NULL DEFAULT NULL COMMENT '恢复时间',
  `current_duration` bigint NULL DEFAULT 0 COMMENT '当前录制时长（秒）',
  `total_pause_duration` bigint NULL DEFAULT 0 COMMENT '总暂停时长（秒）',
  `is_deleted` int NOT NULL,
  PRIMARY KEY (`recording_id`) USING BTREE,
  INDEX `idx_room_name`(`room_name` ASC) USING BTREE,
  INDEX `idx_created_by`(`created_by` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_created_at`(`created_at` ASC) USING BTREE,
  INDEX `idx_is_deleted`(`is_deleted` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '录制信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of recording_info
-- ----------------------------

-- ----------------------------
-- Table structure for recording_status
-- ----------------------------
DROP TABLE IF EXISTS `recording_status`;
CREATE TABLE `recording_status`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '状态ID，主键，自增',
  `recording_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '录制ID，关联recording_info表',
  `room_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '会议房间名称',
  `created_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建者用户ID',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '录制状态：recording-录制中，paused-已暂停，stopped-已停止，processing-处理中，completed-已完成，failed-失败',
  `format` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'mp4' COMMENT '录制格式',
  `quality` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '720p' COMMENT '录制质量',
  `file_size` bigint NULL DEFAULT 0 COMMENT '当前文件大小（字节）',
  `current_duration` int NULL DEFAULT 0 COMMENT '当前录制时长（秒）',
  `pause_duration` int NULL DEFAULT 0 COMMENT '暂停总时长（秒）',
  `participants` int NULL DEFAULT 0 COMMENT '参与人数',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始时间',
  `last_pause_time` datetime NULL DEFAULT NULL COMMENT '最后暂停时间',
  `last_resume_time` datetime NULL DEFAULT NULL COMMENT '最后恢复时间',
  `estimated_end_time` datetime NULL DEFAULT NULL COMMENT '预计结束时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `error_message` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '错误信息（如果状态为failed）',
  `progress` int NULL DEFAULT 0 COMMENT '进度百分比（0-100）',
  `is_deleted` int NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_recording_id`(`recording_id` ASC) USING BTREE,
  INDEX `idx_room_name`(`room_name` ASC) USING BTREE,
  INDEX `idx_created_by`(`created_by` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_created_at`(`created_at` ASC) USING BTREE,
  INDEX `idx_is_deleted`(`is_deleted` ASC) USING BTREE,
  CONSTRAINT `fk_recording_status_recording_id` FOREIGN KEY (`recording_id`) REFERENCES `recording_info` (`recording_id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '录制状态表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of recording_status
-- ----------------------------

-- ----------------------------
-- Table structure for system_config
-- ----------------------------
DROP TABLE IF EXISTS `system_config`;
CREATE TABLE `system_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置键',
  `config_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '配置值',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '配置描述',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `config_key`(`config_key` ASC) USING BTREE,
  INDEX `idx_config_key`(`config_key` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of system_config
-- ----------------------------
INSERT INTO `system_config` VALUES (1, 'max_room_capacity', '100', '房间最大容量', '2025-08-17 13:12:54', '2025-08-17 13:12:54');
INSERT INTO `system_config` VALUES (2, 'default_meeting_duration', '60', '默认会议时长(分钟)', '2025-08-17 13:12:54', '2025-08-17 13:12:54');
INSERT INTO `system_config` VALUES (3, 'recording_enabled', 'true', '是否启用录制功能', '2025-08-17 13:12:54', '2025-08-17 13:12:54');
INSERT INTO `system_config` VALUES (4, 'file_upload_max_size', '10485760', '文件上传最大大小(字节)', '2025-08-17 13:12:54', '2025-08-17 13:12:54');
INSERT INTO `system_config` VALUES (5, 'allowed_file_types', 'jpg,jpeg,png,gif,pdf,doc,docx,xls,xlsx,ppt,pptx', '允许上传的文件类型', '2025-08-17 13:12:54', '2025-08-17 13:12:54');

-- ----------------------------
-- Table structure for user_sessions
-- ----------------------------
DROP TABLE IF EXISTS `user_sessions`;
CREATE TABLE `user_sessions`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户ID',
  `user_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名',
  `room_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '房间名称',
  `role` enum('HOST','PARTICIPANT','OBSERVER') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PARTICIPANT' COMMENT '用户角色',
  `joined_at` datetime NOT NULL COMMENT '加入时间',
  `left_at` datetime NULL DEFAULT NULL COMMENT '离开时间',
  `session_token` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '会话Token',
  `is_active` tinyint(1) NULL DEFAULT 1 COMMENT '是否在线',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_room_name`(`room_name` ASC) USING BTREE,
  INDEX `idx_joined_at`(`joined_at` ASC) USING BTREE,
  INDEX `idx_is_active`(`is_active` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户会话表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user_sessions
-- ----------------------------

-- ----------------------------
-- View structure for active_meetings_stats
-- ----------------------------
DROP VIEW IF EXISTS `active_meetings_stats`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `active_meetings_stats` AS select count(0) AS `total_active_rooms`,count((case when (`meeting_room`.`recording_enabled` = true) then 1 end)) AS `recording_enabled_rooms`,avg(`meeting_room`.`max_participants`) AS `avg_max_participants` from `meeting_room` where (`meeting_room`.`status` = 'ACTIVE');

-- ----------------------------
-- View structure for user_meeting_history
-- ----------------------------
DROP VIEW IF EXISTS `user_meeting_history`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `user_meeting_history` AS select `us`.`user_id` AS `user_id`,`us`.`user_name` AS `user_name`,`mr`.`room_name` AS `room_name`,`mr`.`description` AS `description`,`us`.`role` AS `role`,`us`.`joined_at` AS `joined_at`,`us`.`left_at` AS `left_at`,timestampdiff(MINUTE,`us`.`joined_at`,coalesce(`us`.`left_at`,now())) AS `duration_minutes` from (`user_sessions` `us` join `meeting_room` `mr` on((`us`.`room_name` = `mr`.`room_name`))) order by `us`.`joined_at` desc;

-- ----------------------------
-- Procedure structure for CleanExpiredData
-- ----------------------------
DROP PROCEDURE IF EXISTS `CleanExpiredData`;
delimiter ;;
CREATE PROCEDURE `CleanExpiredData`()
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
END
;;
delimiter ;

SET FOREIGN_KEY_CHECKS = 1;
