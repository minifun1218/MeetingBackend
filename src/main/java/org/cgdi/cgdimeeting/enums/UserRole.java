package org.cgdi.cgdimeeting.enums;

/**
 * 用户角色枚举
 * 定义不同的用户角色及其对应的权限
 */
public enum UserRole {
    /**
     * 主持人 - 拥有所有权限
     */
    HOST("host"),
    
    /**
     * 参与者 - 基本参与权限
     */
    PARTICIPANT("participant"),
    
    /**
     * 观察者 - 只能观看，不能发言
     */
    OBSERVER("observer");

    private final String value;

    UserRole(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /**
     * 从字符串值获取角色枚举
     */
    public static UserRole fromValue(String value) {
        for (UserRole role : UserRole.values()) {
            if (role.value.equalsIgnoreCase(value)) {
                return role;
            }
        }
        return PARTICIPANT; // 默认为参与者
    }
}