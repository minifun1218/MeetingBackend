package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 通过邀请码加入会议请求 DTO
 */
@Data
public class JoinByCodeRequest {
    
    /**
     * 邀请码
     */
    @NotBlank(message = "邀请码不能为空")
    @Size(min = 6, max = 12, message = "邀请码长度必须在6-12位之间")
    private String invitationCode;
}