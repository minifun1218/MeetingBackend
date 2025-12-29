package org.cgdi.cgdimeeting.enums;

/**
 * 会议状态枚举
 */
public enum MeetingStatus {
    /**
     * 已创建，等待开始
     */
    CREATED("created"),
    
    /**
     * 进行中
     */
    ACTIVE("active"),
    
    /**
     * 已结束
     */
    ENDED("ended"),
    
    /**
     * 已取消
     */
    CANCELLED("cancelled");

    private final String value;

    MeetingStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static MeetingStatus fromValue(String value) {
        for (MeetingStatus status : MeetingStatus.values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        return CREATED; // 默认状态
    }
}