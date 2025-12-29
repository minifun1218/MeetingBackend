package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;

/**
 * 撤销会议邀请请求 DTO
 */
@Data
public class CancelInvitationRequest {
    
    /**
     * 邀请ID
     */
    @NotBlank(message = "邀请ID不能为空")
    private String invitationId;
}