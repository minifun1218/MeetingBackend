package org.cgdi.cgdimeeting.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.cgdi.cgdimeeting.enums.UserRole;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 用户会话实体类
 * 记录用户在会议房间中的会话信息
 */
@Entity
@Table(name = "user_sessions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSession {

    /**
     * 主键ID
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 用户ID
     */
    @Column(name = "user_id", nullable = false)
    private String userId;

    /**
     * 用户名
     */
    @Column(name = "user_name")
    private String userName;

    /**
     * 房间名称
     */
    @Column(name = "room_name", nullable = false)
    private String roomName;

    /**
     * 用户角色
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role = Role.PARTICIPANT;

    /**
     * 加入时间
     */
    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt;

    /**
     * 离开时间
     */
    @Column(name = "left_at")
    private LocalDateTime leftAt;

    /**
     * 会话Token
     */
    @Column(name = "session_token", length = 500)
    private String sessionToken;

    /**
     * 是否在线
     */
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    /**
     * 用户角色枚举
     */
    public enum Role {
        HOST, PARTICIPANT, OBSERVER
    }

    /**
     * 从UserRole枚举转换为Role枚举
     */
    public static Role fromUserRole(UserRole userRole) {
        switch (userRole) {
            case HOST:
                return Role.HOST;
            case OBSERVER:
                return Role.OBSERVER;
            case PARTICIPANT:
            default:
                return Role.PARTICIPANT;
        }
    }

    /**
     * 从字符串转换为Role枚举
     */
    public static Role fromString(String roleStr) {
        if (roleStr == null) {
            return Role.PARTICIPANT;
        }
        try {
            return Role.valueOf(roleStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Role.PARTICIPANT;
        }
    }

    /**
     * 设置用户离开
     */
    public void setUserLeft() {
        this.leftAt = LocalDateTime.now();
        this.isActive = false;
    }

    /**
     * 检查会话是否活跃
     */
    public boolean isSessionActive() {
        return this.isActive && this.leftAt == null;
    }
}