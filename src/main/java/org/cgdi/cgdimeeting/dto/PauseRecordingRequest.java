package org.cgdi.cgdimeeting.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;

/**
 * 暂停录制请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PauseRecordingRequest {

    @NotBlank(message = "录制ID不能为空")
    private String recordingId;

    @NotBlank(message = "用户ID不能为空")
    private String userId;
}
