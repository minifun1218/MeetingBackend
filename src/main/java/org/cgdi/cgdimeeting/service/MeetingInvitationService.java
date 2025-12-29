package org.cgdi.cgdimeeting.service;

import org.cgdi.cgdimeeting.dto.*;
import org.cgdi.cgdimeeting.entity.MeetingInvitation;
import org.cgdi.cgdimeeting.entity.MeetingRoom;
import org.cgdi.cgdimeeting.repository.MeetingInvitationRepository;
import org.cgdi.cgdimeeting.repository.MeetingRoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.security.SecureRandom;
import java.util.Optional;

/**
 * 会议邀请服务类
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MeetingInvitationService {

    private final MeetingInvitationRepository invitationRepository;
    private final MeetingRoomRepository meetingRoomRepository;
    private final EventPublishService eventPublishService;



    /**
     * 获取用户使用邀请码加入的会议列表
     */
    public InvitationListResponse getReceivedInvitations(String userId, Integer page, Integer size, String status) {
        log.info("获取用户使用邀请码加入的会议: 用户={}, 页码={}, 大小={}, 状态={}", userId, page, size, status);

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "usedAt"));
        Page<MeetingInvitation> invitationPage;

        if (status != null && !status.isEmpty()) {
            MeetingInvitation.InvitationStatus invitationStatus = MeetingInvitation.InvitationStatus.valueOf(status.toUpperCase());
            invitationPage = invitationRepository.findByUsedByUserIdAndStatus(userId, invitationStatus, pageable);
        } else {
            invitationPage = invitationRepository.findByUsedByUserId(userId, pageable);
        }

        return convertToListResponse(invitationPage);
    }

    /**
     * 获取发送的邀请列表
     */
    public InvitationListResponse getSentInvitations(String userId, Integer page, Integer size, String status) {
        log.info("获取用户发送的邀请: 用户={}, 页码={}, 大小={}, 状态={}", userId, page, size, status);

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<MeetingInvitation> invitationPage;

        if (status != null && !status.isEmpty()) {
            MeetingInvitation.InvitationStatus invitationStatus = MeetingInvitation.InvitationStatus.valueOf(status.toUpperCase());
            invitationPage = invitationRepository.findByInviterIdAndStatus(userId, invitationStatus, pageable);
        } else {
            invitationPage = invitationRepository.findByInviterId(userId, pageable);
        }

        return convertToListResponse(invitationPage);
    }

    /**
     * 接受会议邀请
     */
    @Transactional
    public InvitationResponse acceptInvitation(AcceptInvitationRequest request, String userId) {
        log.info("接受会议邀请: 邀请ID={}, 用户={}", request.getInvitationId(), userId);

        MeetingInvitation invitation = invitationRepository.findByInvitationId(request.getInvitationId())
                .orElseThrow(() -> new RuntimeException("邀请不存在"));

        // 邀请码模式下，任何用户都可以使用邀请码
        // 不再需要特定的被邀请人验证

        // 验证邀请状态
        if (invitation.getStatus() != MeetingInvitation.InvitationStatus.PENDING) {
            throw new RuntimeException("邀请状态不正确，无法接受");
        }

        // 验证是否过期
        if (invitation.getExpiresAt().isBefore(LocalDateTime.now())) {
            invitation.setStatus(MeetingInvitation.InvitationStatus.EXPIRED);
            invitationRepository.save(invitation);
            throw new RuntimeException("邀请已过期");
        }

        // 更新邀请状态
        invitation.setStatus(MeetingInvitation.InvitationStatus.ACCEPTED);
        invitation = invitationRepository.save(invitation);

        log.info("邀请接受成功: {}", invitation.getInvitationId());

        // 发布邀请接受事件
        publishInvitationEvent("INVITATION_ACCEPTED", invitation);

        return convertToResponse(invitation);
    }

    /**
     * 拒绝会议邀请
     */
    @Transactional
    public InvitationResponse rejectInvitation(String invitationId, RejectInvitationRequest request, String userId) {
        log.info("拒绝会议邀请: 邀请ID={}, 用户={}, 原因={}", invitationId, userId, request.getReason());

        MeetingInvitation invitation = invitationRepository.findByInvitationId(invitationId)
                .orElseThrow(() -> new RuntimeException("邀请不存在"));

        // 邀请码模式下，任何用户都可以使用邀请码
        // 不再需要特定的被邀请人验证

        // 验证邀请状态
        if (invitation.getStatus() != MeetingInvitation.InvitationStatus.PENDING) {
            throw new RuntimeException("邀请状态不正确，无法拒绝");
        }

        // 更新邀请状态
        invitation.setStatus(MeetingInvitation.InvitationStatus.REJECTED);
        invitation.setRejectReason(request.getReason());
        invitation = invitationRepository.save(invitation);

        log.info("邀请拒绝成功: {}", invitation.getInvitationId());

        // 发布邀请拒绝事件
        publishInvitationEvent("INVITATION_REJECTED", invitation);

        return convertToResponse(invitation);
    }

    /**
     * 撤销会议邀请
     */
    @Transactional
    public InvitationResponse cancelInvitation(CancelInvitationRequest request, String userId) {
        log.info("撤销会议邀请: 邀请ID={}, 用户={}", request.getInvitationId(), userId);

        MeetingInvitation invitation = invitationRepository.findByInvitationId(request.getInvitationId())
                .orElseThrow(() -> new RuntimeException("邀请不存在"));

        // 验证权限（只有邀请人可以撤销）
        if (!invitation.getInviterId().equals(userId)) {
            throw new RuntimeException("无权限撤销此邀请");
        }

        // 验证邀请状态
        if (invitation.getStatus() != MeetingInvitation.InvitationStatus.PENDING) {
            throw new RuntimeException("邀请状态不正确，无法撤销");
        }

        // 更新邀请状态
        invitation.setStatus(MeetingInvitation.InvitationStatus.CANCELLED);
        invitation = invitationRepository.save(invitation);

        log.info("邀请撤销成功: {}", invitation.getInvitationId());

        // 发布邀请撤销事件
        publishInvitationEvent("INVITATION_CANCELLED", invitation);

        return convertToResponse(invitation);
    }

    /**
     * 获取会议房间的邀请列表
     */
    public InvitationListResponse getRoomInvitations(String roomName, Integer page, Integer size, String userId) {
        log.info("获取房间邀请列表: 房间={}, 页码={}, 大小={}, 用户={}", roomName, page, size, userId);

        // 验证用户是否有权限查看房间邀请（房间创建者）
        MeetingRoom room = meetingRoomRepository.findByRoomName(roomName)
                .orElseThrow(() -> new RuntimeException("会议房间不存在: " + roomName));
        
        if (!room.getCreatedBy().equals(userId)) {
            throw new RuntimeException("无权限查看此房间的邀请列表");
        }

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<MeetingInvitation> invitationPage = invitationRepository.findByRoomName(roomName, pageable);

        return convertToListResponse(invitationPage);
    }

    /**
     * 处理过期邀请（定时任务调用）
     */
    @Transactional
    public void processExpiredInvitations() {
        log.info("开始处理过期邀请");

        List<MeetingInvitation> expiredInvitations = invitationRepository.findExpiredInvitations(
                LocalDateTime.now(), MeetingInvitation.InvitationStatus.PENDING);

        for (MeetingInvitation invitation : expiredInvitations) {
            invitation.setStatus(MeetingInvitation.InvitationStatus.EXPIRED);
            invitationRepository.save(invitation);
            log.info("邀请已过期: {}", invitation.getInvitationId());
        }

        log.info("过期邀请处理完成，共处理 {} 条", expiredInvitations.size());
    }

    /**
     * 转换实体为响应DTO
     */
    /**
     * 转换邀请实体为响应DTO
     * @param invitation 邀请实体
     * @return 邀请响应DTO
     */
    private InvitationResponse convertToResponse(MeetingInvitation invitation) {
        InvitationResponse response = new InvitationResponse();
        response.setInvitationId(invitation.getInvitationId());
        response.setRoomName(invitation.getRoomName());
        response.setInviterId(invitation.getInviterId());
        response.setUsageCount(invitation.getUsageCount());
        response.setInvitationCode(invitation.getInvitationCode());
        response.setUsedAt(invitation.getUsedAt());
        response.setMessage(invitation.getMessage());
        response.setStatus(invitation.getStatus().name());
        response.setAllowForward(invitation.getAllowForward());
        response.setExpiresAt(invitation.getExpiresAt());
        response.setCreatedAt(invitation.getCreatedAt());
        response.setUpdatedAt(invitation.getUpdatedAt());
        response.setRejectReason(invitation.getRejectReason());
        
        // 生成邀请链接
        if (invitation.getInvitationCode() != null) {
            String invitationLink = generateInvitationLink(invitation.getInvitationCode(), invitation.getRoomName());
            response.setInvitationLink(invitationLink);
        }
        
        return response;
    }

    /**
     * 转换分页结果为列表响应DTO
     */
    private InvitationListResponse convertToListResponse(Page<MeetingInvitation> page) {
        InvitationListResponse response = new InvitationListResponse();
        response.setInvitations(page.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList()));
        response.setPage(page.getNumber() + 1);
        response.setSize(page.getSize());
        response.setTotal(page.getTotalElements());
        response.setTotalPages(page.getTotalPages());
        response.setHasNext(page.hasNext());
        response.setHasPrevious(page.hasPrevious());
        return response;
    }

    /**
     * 生成会议邀请码
     */
    @Transactional
    public InvitationResponse generateInvitationCode(GenerateInvitationRequest request, String inviterId) {
        log.info("生成会议邀请码: 房间={}, 邀请人={}", request.getRoomName(), inviterId);

        // 验证房间是否存在且处于活跃状态
        MeetingRoom room = meetingRoomRepository.findByRoomName(request.getRoomName())
                .orElseThrow(() -> new RuntimeException("会议房间不存在: " + request.getRoomName()));
        
        if (room.getStatus() != MeetingRoom.RoomStatus.ACTIVE) {
            throw new RuntimeException("会议房间已结束，无法生成邀请码");
        }

        // 生成唯一的邀请码
        String invitationCode = generateUniqueInvitationCode(request.getCodeLength());
        
        // 创建邀请
        MeetingInvitation invitation = new MeetingInvitation();
        invitation.setInvitationId("inv_" + UUID.randomUUID().toString().replace("-", ""));
        invitation.setRoomName(request.getRoomName());
        invitation.setInviterId(inviterId);
        invitation.setInvitationCode(invitationCode);
        invitation.setMessage(request.getMessage());
        invitation.setUsageCount(request.getUseAccount() != null ? request.getUseAccount() : 1);
        invitation.setStatus(MeetingInvitation.InvitationStatus.PENDING);
        
        // 设置过期时间
        int expiresInHours = request.getExpiresInHours() != null ? request.getExpiresInHours() : 24;
        invitation.setExpiresAt(LocalDateTime.now().plusHours(expiresInHours));

        invitation = invitationRepository.save(invitation);
        log.info("邀请码创建成功: 邀请ID={}, 邀请码={}", invitation.getInvitationId(), invitationCode);

        // 发布邀请事件
        publishInvitationEvent("INVITATION_CODE_GENERATED", invitation);

        InvitationResponse response = convertToResponse(invitation);
        response.setInvitationCode(invitationCode); // 在响应中包含邀请码
        return response;
    }

    /**
     * 验证邀请码是否有效
     * @param invitationCode 邀请码
     * @return InvitationResponse 邀请信息响应
     */
    public InvitationResponse validateInvitationCode(String invitationCode) {
        log.info("验证邀请码: {}", invitationCode);
        
        // 查找邀请码
        MeetingInvitation invitation = invitationRepository.findByInvitationCodeAndStatus(
                invitationCode, MeetingInvitation.InvitationStatus.PENDING)
                .orElseThrow(() -> new RuntimeException("邀请码无效或已过期"));
        
        // 检查邀请是否过期
        if (invitation.getExpiresAt() != null && invitation.getExpiresAt().isBefore(LocalDateTime.now())) {
            // 更新邀请状态为过期
            invitation.setStatus(MeetingInvitation.InvitationStatus.EXPIRED);
            invitation.setUpdatedAt(LocalDateTime.now());
            invitationRepository.save(invitation);
            throw new RuntimeException("邀请码已过期");
        }

        // 检查剩余使用次数是否为0
        if (invitation.getUsageCount() <= 0) {
            throw new RuntimeException("邀请码使用次数已用完");
        }

        
        // 验证关联的会议房间状态
        MeetingRoom room = meetingRoomRepository.findByRoomName(invitation.getRoomName())
                .orElseThrow(() -> new RuntimeException("关联的会议房间不存在"));
        
        if (room.getStatus() != MeetingRoom.RoomStatus.ACTIVE) {
            throw new RuntimeException("关联的会议房间不可用");
        }
        
        log.info("邀请码验证成功: 邀请ID={}", invitation.getInvitationId());
        
        // 返回邀请信息响应
        InvitationResponse response = convertToResponse(invitation);
        response.setInvitationCode(invitationCode);
        return response;
    }
    
    /**
     * 通过邀请码加入会议
     */
    @Transactional
    public InvitationResponse joinByInvitationCode(String invitationCode, String userId) {
        log.info("通过邀请码加入会议: 邀请码={}, 用户={}", invitationCode, userId);

        // 查找邀请码
        MeetingInvitation invitation = invitationRepository.findByInvitationCodeAndStatus(
                invitationCode, MeetingInvitation.InvitationStatus.PENDING)
                .orElseThrow(() -> new RuntimeException("邀请码无效或已过期"));

        // 检查邀请是否过期
        if (invitation.getExpiresAt().isBefore(LocalDateTime.now())) {
            invitation.setStatus(MeetingInvitation.InvitationStatus.EXPIRED);
            invitationRepository.save(invitation);
            throw new RuntimeException("邀请码已过期");
        }

        // 验证房间状态
        MeetingRoom room = meetingRoomRepository.findByRoomName(invitation.getRoomName())
                .orElseThrow(() -> new RuntimeException("会议房间不存在"));
        
        if (room.getStatus() != MeetingRoom.RoomStatus.ACTIVE) {
            throw new RuntimeException("会议房间已结束");
        }

        // 检查剩余使用次数
        if (invitation.getUsageCount() <= 0) {
            throw new RuntimeException("邀请码使用次数已用完");
        }
        
        // 更新邀请状态和使用次数
        invitation.setUsedByUserId(userId);
        invitation.setUsedAt(LocalDateTime.now());
        invitation.setUsageCount(invitation.getUsageCount() - 1);
        
        // 如果使用次数为0，将状态设置为已接受
        if (invitation.getUsageCount() <= 0) {
            invitation.setStatus(MeetingInvitation.InvitationStatus.ACCEPTED);
        }
        invitation.setUpdatedAt(LocalDateTime.now());
        invitation = invitationRepository.save(invitation);

        log.info("邀请码使用成功: 邀请ID={}, 用户={}", invitation.getInvitationId(), userId);

        // 发布邀请事件
        publishInvitationEvent("INVITATION_CODE_USED", invitation);

        return convertToResponse(invitation);
    }



    /**
     * 生成唯一的邀请码
     */
    private String generateUniqueInvitationCode(Integer length) {
        if (length == null || length < 6 || length > 12) {
            length = 8; // 默认8位
        }
        
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        SecureRandom random = new SecureRandom();
        StringBuilder code = new StringBuilder();
        
        int maxAttempts = 10;
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            code.setLength(0);
            for (int i = 0; i < length; i++) {
                code.append(chars.charAt(random.nextInt(chars.length())));
            }
            
            // 检查邀请码是否已存在
            if (!invitationRepository.existsByInvitationCode(code.toString())) {
                return code.toString();
            }
        }
        
        throw new RuntimeException("生成唯一邀请码失败，请重试");
    }
    
    /**
     * 生成邀请链接
     * @param invitationCode 邀请码
     * @param roomName 房间名称
     * @return 完整的邀请链接
     */
    private String generateInvitationLink(String invitationCode, String roomName) {
        // 构建邀请链接，用户可以通过此链接直接加入会议
        // 格式: http://localhost:8080/meeting/join?code=邀请码&room=房间名称
        try {
            String baseUrl = "http://localhost:8080";
            String encodedRoomName = java.net.URLEncoder.encode(roomName, "UTF-8");
            return String.format("%s/meeting/join?code=%s&room=%s", baseUrl, invitationCode, encodedRoomName);
        } catch (Exception e) {
            log.warn("生成邀请链接失败: {}", e.getMessage());
            return String.format("http://localhost:8080/meeting/join?code=%s&room=%s", invitationCode, roomName);
        }
    }

    /**
     * 发布邀请事件
     */
    private void publishInvitationEvent(String eventType, MeetingInvitation invitation) {
        try {
            MeetingEvent event = new MeetingEvent();
            event.setEventType(eventType);
            event.setRoomName(invitation.getRoomName());
            event.setUserId(invitation.getUsedByUserId());
            event.setTimestamp(LocalDateTime.now());
            
            // 使用 metadata 字段存储邀请相关信息
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("invitationId", invitation.getInvitationId());
            metadata.put("inviterId", invitation.getInviterId());
            metadata.put("invitationCode", invitation.getInvitationCode());
            metadata.put("status", invitation.getStatus().name());
            event.setMetadata(metadata);
            
            eventPublishService.publishEvent(event);
        } catch (Exception e) {
            log.warn("发布邀请事件失败: {}", e.getMessage());
        }
    }
}