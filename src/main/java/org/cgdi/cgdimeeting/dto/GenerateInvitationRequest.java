package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;

/**
 * 生成会议邀请请求 DTO
 * 用于生成邀请码/链接的接口
 */
@Data
public class GenerateInvitationRequest {
    
    /**
     * 房间名称
     */
    @NotBlank(message = "房间名称不能为空")
    private String roomName;
    
    /**
     * 邀请消息
     */
    @Size(max = 500, message = "邀请消息不能超过500个字符")
    private String message;
    
    /**
     * 邀请过期时间（小时）
     */
    @Min(value = 1, message = "过期时间至少为1小时")
    @Max(value = 168, message = "过期时间最多为168小时（7天）")
    private Integer expiresInHours = 24; // 默认24小时过期
    
    /**
     * 最大使用次数
     */
    private Integer useAccount = 10;
    
    /**
     * 邀请码长度（可选，系统会自动生成）
     */
    @Min(value = 6, message = "邀请码长度至少为6位")
    @Max(value = 12, message = "邀请码长度最多为12位")
    private Integer codeLength = 8; // 默认8位邀请码
}