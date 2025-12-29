package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import javax.validation.constraints.Size;

/**
 * 拒绝会议邀请请求 DTO
 */
@Data
public class RejectInvitationRequest {
    
    /**
     * 拒绝原因
     */
    @Size(max = 200, message = "拒绝原因不能超过200个字符")
    private String reason;
}