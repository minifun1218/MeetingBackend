package org.cgdi.cgdimeeting.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;

/**
 * 系统消息请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemMessageRequest {

    @NotBlank(message = "房间名称不能为空")
    private String roomName;

    @NotBlank(message = "消息内容不能为空")
    private String content;

    /**
     * 系统消息来源，用于标记触发方，例如 scheduler/recording-service
     */
    private String source;

    /**
     * 可选的幂等 ID，便于去重
     */
    private String clientMessageId;
}
