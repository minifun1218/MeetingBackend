package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 发送消息请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SendMessageRequest {

    @NotBlank(message = "房间名称不能为空")
    private String roomName;

    @NotBlank(message = "用户ID不能为空")
    private String userId;

    @NotBlank(message = "用户名不能为空")
    private String userName;

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 1000, message = "消息内容不能超过1000个字符")
    private String content;

    @NotBlank(message = "客户端消息ID不能为空")
    private String clientMessageId; // 客户端生成的唯一ID，用于去重
}