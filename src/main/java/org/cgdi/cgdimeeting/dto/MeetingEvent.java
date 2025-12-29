package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingEvent {
    
    private String eventType; // ROOM_CREATED, USER_JOINED, USER_LEFT, RECORDING_STARTED, RECORDING_STOPPED
    private String roomName;
    private String userId;
    private String role;
    private LocalDateTime timestamp;
    private Map<String, Object> metadata;
    
    public MeetingEvent(String eventType, String roomName, String userId) {
        this.eventType = eventType;
        this.roomName = roomName;
        this.userId = userId;
        this.timestamp = LocalDateTime.now();
    }
}