package org.cgdi.cgdimeeting.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;

/**
 * 开始录制请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartRecordingRequest {

    @NotBlank(message = "房间名不能为空")
    private String roomName;

    @NotBlank(message = "用户ID不能为空")
    private String userId;

    private String recordingName;

    @Builder.Default
    private String format = "mp4";

    @Builder.Default
    private String quality = "720p";
}
