package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Min;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRoomRequest {
    
    @NotBlank(message = "房间名称不能为空")
    private String roomName;
    
    private String description;
    
    @Min(value = 1, message = "最大参与者数量必须大于0")
    private Integer maxParticipants;
    
    private Boolean recordingEnabled = false;
}