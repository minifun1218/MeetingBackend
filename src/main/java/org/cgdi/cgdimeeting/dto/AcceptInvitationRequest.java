package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;

/**
 * 接受会议邀请请求 DTO
 */
@Data
public class AcceptInvitationRequest {
    
    /**
     * 邀请ID
     */
    @NotBlank(message = "邀请ID不能为空")
    private String invitationId;
}