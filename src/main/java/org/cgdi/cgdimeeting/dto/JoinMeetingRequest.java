package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.validation.constraints.NotBlank;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JoinMeetingRequest {
    
    @NotBlank(message = "房间名称不能为空")
    private String roomName;
    
    @NotBlank(message = "用户ID不能为空")
    private String userId;
    
    @NotBlank(message = "用户角色不能为空")
    private String role; // host, participant, observer
    
    private String userName;
}