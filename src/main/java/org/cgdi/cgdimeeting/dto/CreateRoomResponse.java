package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.cgdi.cgdimeeting.entity.MeetingRoom;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRoomResponse {

    private int status; // 0=失败, 1=成功
    private String message;
    private MeetingRoom meetingRoom;

}