package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JoinMeetingResponse {
    
    private String livekitJwt;
    private String serverUrl;
    private String roomName;
    private String userId;
    private String role;
    private long expiresAt; // JWT 过期时间戳
}