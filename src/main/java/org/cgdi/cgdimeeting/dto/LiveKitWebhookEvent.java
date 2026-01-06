package org.cgdi.cgdimeeting.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

/**
 * LiveKit Webhook 事件 DTO
 * 用于接收 LiveKit Server 发送的回调事件
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LiveKitWebhookEvent {

    /**
     * 事件类型
     */
    @JsonProperty("event")
    private String event;

    /**
     * 房间信息
     */
    @JsonProperty("room")
    private RoomInfo room;

    /**
     * Egress 信息（录制相关）
     * LiveKit 发送的是驼峰命名 egressInfo
     */
    @JsonProperty("egressInfo")
    private EgressInfo egressInfo;

    /**
     * 事件时间戳
     */
    @JsonProperty("created_at")
    private Long createdAt;

    /**
     * 事件ID
     */
    @JsonProperty("id")
    private String id;

    /**
     * 房间信息
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RoomInfo {
        @JsonProperty("sid")
        private String sid;

        @JsonProperty("name")
        private String name;

        @JsonProperty("empty_timeout")
        private Integer emptyTimeout;

        @JsonProperty("creation_time")
        private Long creationTime;

        @JsonProperty("turn_password")
        private String turnPassword;

        @JsonProperty("enabled_codecs")
        private String[] enabledCodecs;

        @JsonProperty("metadata")
        private String metadata;

        @JsonProperty("num_participants")
        private Integer numParticipants;

        @JsonProperty("max_participants")
        private Integer maxParticipants;
    }

    /**
     * Egress 信息
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EgressInfo {
        @JsonProperty("egressId")
        private String egressId;

        @JsonProperty("roomId")
        private String roomId;

        @JsonProperty("roomName")
        private String roomName;

        @JsonProperty("status")
        private String status;

        @JsonProperty("startedAt")
        private Long startedAt;

        @JsonProperty("endedAt")
        private Long endedAt;

        @JsonProperty("updatedAt")
        private Long updatedAt;

        @JsonProperty("error")
        private String error;

        @JsonProperty("fileResults")
        private FileResult[] fileResults;

        @JsonProperty("streamResults")
        private StreamResult[] streamResults;

        @JsonProperty("segmentResults")
        private SegmentResult[] segmentResults;
    }

    /**
     * 文件结果
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FileResult {
        @JsonProperty("filename")
        private String filename;

        @JsonProperty("startedAt")
        private Long startedAt;

        @JsonProperty("endedAt")
        private Long endedAt;

        @JsonProperty("duration")
        private Long duration;

        @JsonProperty("size")
        private Long size;

        @JsonProperty("location")
        private String location;

        @JsonProperty("downloadUrl")
        private String downloadUrl;
    }

    /**
     * 流结果
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StreamResult {
        @JsonProperty("url")
        private String url;

        @JsonProperty("startedAt")
        private Long startedAt;

        @JsonProperty("endedAt")
        private Long endedAt;

        @JsonProperty("duration")
        private Long duration;

        @JsonProperty("error")
        private String error;
    }

    /**
     * 分段结果
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SegmentResult {
        @JsonProperty("playlistLocation")
        private String playlistLocation;

        @JsonProperty("startedAt")
        private Long startedAt;

        @JsonProperty("endedAt")
        private Long endedAt;

        @JsonProperty("duration")
        private Long duration;

        @JsonProperty("size")
        private Long size;
    }

    /**
     * 获取格式化的开始时间
     */
    public LocalDateTime getFormattedStartedAt() {
        if (egressInfo != null && egressInfo.startedAt != null) {
            return LocalDateTime.ofEpochSecond(egressInfo.startedAt / 1000000000L,
                    (int) (egressInfo.startedAt % 1000000000L), ZoneOffset.UTC);
        }
        return null;
    }

    /**
     * 获取格式化的结束时间
     */
    public LocalDateTime getFormattedEndedAt() {
        if (egressInfo != null && egressInfo.endedAt != null) {
            return LocalDateTime.ofEpochSecond(egressInfo.endedAt / 1000000000L,
                    (int) (egressInfo.endedAt % 1000000000L), ZoneOffset.UTC);
        }
        return null;
    }

    /**
     * 获取录制时长（秒）
     * 优先从 fileResults.duration 获取，如果为空则从 startedAt/endedAt 计算
     */
    public Long getDurationInSeconds() {
        if (egressInfo != null && egressInfo.fileResults != null && egressInfo.fileResults.length > 0) {
            FileResult fileResult = egressInfo.fileResults[0];
            // 优先使用 duration
            if (fileResult.duration != null && fileResult.duration > 0) {
                return fileResult.duration;
            }
            // 从 fileResult 的 startedAt/endedAt 计算
            if (fileResult.startedAt != null && fileResult.endedAt != null) {
                // LiveKit 时间戳是纳秒级别
                return (fileResult.endedAt - fileResult.startedAt) / 1000000000L;
            }
        }
        // 从 egressInfo 的 startedAt/endedAt 计算
        if (egressInfo != null && egressInfo.startedAt != null && egressInfo.endedAt != null) {
            return (egressInfo.endedAt - egressInfo.startedAt) / 1000000000L;
        }
        return null;
    }

    /**
     * 获取文件大小
     */
    public Long getFileSize() {
        if (egressInfo != null && egressInfo.fileResults != null && egressInfo.fileResults.length > 0) {
            return egressInfo.fileResults[0].size;
        }
        return null;
    }

    /**
     * 获取文件名
     */
    public String getFileName() {
        if (egressInfo != null && egressInfo.fileResults != null && egressInfo.fileResults.length > 0) {
            return egressInfo.fileResults[0].filename;
        }
        return null;
    }

    /**
     * 获取下载URL
     */
    public String getDownloadUrl() {
        if (egressInfo != null && egressInfo.fileResults != null && egressInfo.fileResults.length > 0) {
            return egressInfo.fileResults[0].downloadUrl;
        }
        return null;
    }

    /**
     * 获取文件位置
     * 优先从 fileResults.location 获取，如果为空则从 filename 构建
     */
    public String getFileLocation() {
        if (egressInfo != null && egressInfo.fileResults != null && egressInfo.fileResults.length > 0) {
            FileResult fileResult = egressInfo.fileResults[0];
            // 优先使用 location
            if (fileResult.location != null && !fileResult.location.isEmpty()) {
                return fileResult.location;
            }
            // 如果 location 为空，从 filename 构建（filename 通常是完整路径）
            if (fileResult.filename != null && !fileResult.filename.isEmpty()) {
                return fileResult.filename;
            }
        }
        return null;
    }

    /**
     * 检查是否为录制完成事件
     */
    public boolean isRecordingCompletedEvent() {
        return "egress_ended".equals(event) && egressInfo != null;
    }

    /**
     * 检查录制是否成功
     */
    public boolean isRecordingSuccessful() {
        return egressInfo != null &&
                ("EGRESS_COMPLETE".equals(egressInfo.status) || "complete".equals(egressInfo.status));
    }

    /**
     * 检查录制是否失败
     */
    public boolean isRecordingFailed() {
        return egressInfo != null &&
                ("EGRESS_FAILED".equals(egressInfo.status) || "failed".equals(egressInfo.status));
    }

    /**
     * 获取房间信息
     */
    public RoomInfo getRoomInfo() {
        return room;
    }

    /**
     * 检查是否为录制相关事件
     */
    public boolean isRecordingEvent() {
        return egressInfo != null &&
                ("egress_started".equals(event) || "egress_ended".equals(event) ||
                        "egress_updated".equals(event));
    }
}