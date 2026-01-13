package org.cgdi.cgdimeeting.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.cgdi.cgdimeeting.config.UserRoleDeserializer;
import org.cgdi.cgdimeeting.entity.User.UserRole;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {

    private Long id;
    private String username;
    private String email;
    private String displayName;

    @JsonDeserialize(using = UserRoleDeserializer.class)
    private UserRole role;

    private String avatar;
    private LocalDateTime createdAt;
    private LocalDateTime lastLoginAt;
}
