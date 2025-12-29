package org.cgdi.cgdimeeting.dto;

import lombok.Data;
import java.util.List;

/**
 * 邀请列表响应 DTO
 */
@Data
public class InvitationListResponse {
    
    /**
     * 邀请列表
     */
    private List<InvitationResponse> invitations;
    
    /**
     * 当前页码
     */
    private Integer page;
    
    /**
     * 每页大小
     */
    private Integer size;
    
    /**
     * 总记录数
     */
    private Long total;
    
    /**
     * 总页数
     */
    private Integer totalPages;
    
    /**
     * 是否有下一页
     */
    private Boolean hasNext;
    
    /**
     * 是否有上一页
     */
    private Boolean hasPrevious;
}