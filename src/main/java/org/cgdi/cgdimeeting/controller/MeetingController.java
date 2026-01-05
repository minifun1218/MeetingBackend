package org.cgdi.cgdimeeting.controller;

import org.cgdi.cgdimeeting.dto.*;

import java.util.HashMap;
import java.util.Map;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cgdi.cgdimeeting.entity.MeetingRoom;
import org.cgdi.cgdimeeting.exceptions.DuplicateRoomNameException;
import org.cgdi.cgdimeeting.service.MeetingRoomService;
import org.cgdi.cgdimeeting.service.MeetingInvitationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@Slf4j
@RequestMapping("/api/meetings")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MeetingController {

    private final MeetingRoomService meetingRoomService;
    private final MeetingInvitationService invitationService;

    /**
     * 用户加入会议 - 核心接口
     * 这是最关键的流程，客户端通过此接口获取 LiveKit AccessToken
     */
    @PostMapping("/join")
    public ResponseEntity<JoinMeetingResponse> joinMeeting(
            @Valid @RequestBody JoinMeetingRequest request,
            @RequestHeader(value = "X-User-ID", required = false) String headerUserId,
            @RequestHeader(value = "X-User-Role", required = false) String headerRole) {

        log.info("收到加入会议请求: {}", request);

        // 优先使用请求头中的用户信息（来自 auth-service 的验证结果）
        if (headerUserId != null) {
            request.setUserId(headerUserId);
        }
        if (headerRole != null) {
            request.setRole(headerRole);
        }

        try {
            JoinMeetingResponse response = meetingRoomService.joinMeeting(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("加入会议失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 创建会议房间
     */
    @PostMapping("/rooms")
    public ResponseEntity<CreateRoomResponse> createRoom(
            @Valid @RequestBody CreateRoomRequest request,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("创建会议房间请求: {}, 用户: {}", request, userId);

        try {
            MeetingRoom room = meetingRoomService.createRoom(request, userId);

            CreateRoomResponse response = new CreateRoomResponse(1, "创建成功",room);
            return ResponseEntity.ok(response);

        } catch (DuplicateRoomNameException e) {
            log.warn("房间名已存在: {}, 用户: {}", request.getRoomName(), userId, e);

            CreateRoomResponse response = new CreateRoomResponse(
                    0,  // ERROR
                    "房间名称已存在",
                    null
            );
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);

        } catch (Exception e) {
            log.error("创建会议房间发生未知错误, 房间: {}, 用户: {}", request.getRoomName(), userId, e);

            CreateRoomResponse response = new CreateRoomResponse(
                    0,  // ERROR
                    "系统内部错误，请稍后再试",
                    null
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 结束会议房间
     */
    @PostMapping("/rooms/{roomName}/end")
    public ResponseEntity<Map<String, String>> endRoom(
            @PathVariable String roomName,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("结束会议房间: {}, 用户: {}", roomName, userId);
        Map<String, String> response = new HashMap<>();

        try {
            response.put("message", "会议房间已结束");
            meetingRoomService.endRoom(roomName, userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", e.getMessage());
            log.error("结束会议房间失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * 删除会议房间
     */
    @DeleteMapping("/rooms/{roomIdentifier}")
    public ResponseEntity<Map<String, String>> deleteRoom(
            @PathVariable String roomIdentifier,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("删除会议房间: {}, 用户: {}", roomIdentifier, userId);
        Map<String, String> response = new HashMap<>();

        try {
            meetingRoomService.deleteRoom(roomIdentifier, userId);
            response.put("message", "会议房间已删除");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("error", e.getMessage());
            HttpStatus status = e.getMessage() != null && e.getMessage().contains("不存在")
                    ? HttpStatus.NOT_FOUND
                    : HttpStatus.BAD_REQUEST;
            log.error("删除会议房间失败: {}", e.getMessage(), e);
            return ResponseEntity.status(status).body(response);
        } catch (Exception e) {
            response.put("error", "系统内部错误，请稍后再试");
            log.error("删除会议房间发生未知错误: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 获取用户的会议房间列表
     */
    @GetMapping("/rooms/my")
    public ResponseEntity<List<MeetingRoom>> getUserRooms(
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("获取用户会议房间列表: {}", userId);

        try {
            List<MeetingRoom> rooms = meetingRoomService.getUserRooms(userId);
            return ResponseEntity.ok(rooms);
        } catch (Exception e) {
            log.error("获取用户会议房间列表失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 获取活跃的会议房间列表
     */
    @GetMapping("/rooms/active")
    public ResponseEntity<List<MeetingRoom>> getActiveRooms() {
        log.info("获取活跃会议房间列表");

        try {
            List<MeetingRoom> rooms = meetingRoomService.getActiveRooms();
            return ResponseEntity.ok(rooms);
        } catch (Exception e) {
            log.error("获取活跃会议房间列表失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {


        Map<String, String> map = new HashMap<>();
        map.put("status", "UP");
        map.put("service", "meeting-service");
        map.put("timestamp", String.valueOf(System.currentTimeMillis()));

        return ResponseEntity.ok(map);
    }

    // ==================== 会议邀请相关接口 ====================



    /**
     * 获取收到的邀请列表
     */
    @GetMapping("/invitation/received")
    public ResponseEntity<InvitationListResponse> getReceivedInvitations(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("获取收到的邀请列表: 用户={}, 页码={}, 大小={}, 状态={}", userId, page, size, status);

        try {
            InvitationListResponse response = invitationService.getReceivedInvitations(userId, page, size, status);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("获取收到的邀请列表失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 获取发送的邀请列表
     */
    @GetMapping("/invitation/sent")
    public ResponseEntity<InvitationListResponse> getSentInvitations(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("获取发送的邀请列表: 用户={}, 页码={}, 大小={}, 状态={}", userId, page, size, status);

        try {
            InvitationListResponse response = invitationService.getSentInvitations(userId, page, size, status);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("获取发送的邀请列表失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 接受会议邀请
     */
    @PostMapping("/invitation/accept")
    public ResponseEntity<InvitationResponse> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("接受会议邀请请求: 邀请ID={}, 用户={}", request.getInvitationId(), userId);

        try {
            InvitationResponse response = invitationService.acceptInvitation(request, userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("接受会议邀请失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 拒绝会议邀请
     */
    @PostMapping("/invitation/reject")
    public ResponseEntity<InvitationResponse> rejectInvitation(
            @RequestParam String invitationId,
            @Valid @RequestBody RejectInvitationRequest request,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("拒绝会议邀请请求: 邀请ID={}, 用户={}", invitationId, userId);

        try {
            InvitationResponse response = invitationService.rejectInvitation(invitationId, request, userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("拒绝会议邀请失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 通过邀请码加入会议
     */
    @PostMapping("/invitation/join-by-code")
    public ResponseEntity<InvitationResponse> joinByInvitationCode(
            @Valid @RequestBody JoinByCodeRequest request,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("通过邀请码加入会议请求: 邀请码={}, 用户={}", request.getInvitationCode(), userId);

        try {
            InvitationResponse response = invitationService.joinByInvitationCode(request.getInvitationCode(), userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("通过邀请码加入会议失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 通过邀请码加入会议 - 兼容性端点
     * 处理 POST /api/meetings/invitations/join 请求
     */
    @PostMapping("/invitations/join")
    public ResponseEntity<InvitationResponse> joinByInvitationCodeCompat(
            @Valid @RequestBody JoinByCodeRequest request,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("通过邀请码加入会议请求(兼容性端点): 邀请码={}, 用户={}", request.getInvitationCode(), userId);

        try {
            InvitationResponse response = invitationService.joinByInvitationCode(request.getInvitationCode(), userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("通过邀请码加入会议失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 撤销会议邀请
     */
    @PostMapping("/invitation/cancel")
    public ResponseEntity<InvitationResponse> cancelInvitation(
            @Valid @RequestBody CancelInvitationRequest request,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("撤销会议邀请请求: 邀请ID={}, 用户={}", request.getInvitationId(), userId);

        try {
            InvitationResponse response = invitationService.cancelInvitation(request, userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("撤销会议邀请失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 获取会议房间邀请列表
     */
    @GetMapping("/invitation/room/{roomName}")
    public ResponseEntity<InvitationListResponse> getRoomInvitations(
            @PathVariable String roomName,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("获取房间邀请列表: 房间={}, 用户={}, 页码={}, 大小={}", roomName, userId, page, size);

        try {
            InvitationListResponse response = invitationService.getRoomInvitations(roomName, page, size, userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("获取房间邀请列表失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 生成会议邀请码 - 通用接口
     * 处理 POST /api/meetings/invitations 请求
     */
    @PostMapping("/invitations")
    public ResponseEntity<InvitationResponse> generateInvitation(
            @Valid @RequestBody GenerateInvitationRequest request,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("生成会议邀请码请求: 房间={}, 用户={}, 过期时间={}小时", 
                request != null ? request.getRoomName() : "null", 
                userId, 
                request != null ? request.getExpiresInHours() : "null");

        try {
            // 验证请求参数
            if (request == null) {
                log.error("请求体为空");
                return ResponseEntity.badRequest().body(null);
            }
            
            if (request.getRoomName() == null || request.getRoomName().trim().isEmpty()) {
                log.error("房间名称为空: {}", request.getRoomName());
                return ResponseEntity.badRequest().body(null);
            }
            
            log.info("邀请请求参数: 房间={}, 消息={}, 过期时间={}小时,使用次数={}, 邀请码长度={}",
                    request.getRoomName(), request.getMessage(), 
                    request.getExpiresInHours(), request.getUseAccount(), request.getCodeLength());
            
            InvitationResponse response = invitationService.generateInvitationCode(request, userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("生成会议邀请码失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 获取邀请列表 - 通用接口
     * 处理 GET /api/meetings/invitations 请求
     */
    @GetMapping("/invitations")
    public ResponseEntity<InvitationListResponse> getInvitations(
            @RequestParam(defaultValue = "received") String type,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String status,
            @RequestHeader(value = "X-User-ID") String userId) {

        log.info("获取邀请列表: 类型={}, 用户={}, 页码={}, 大小={}, 状态={}", type, userId, page, size, status);

        try {
            InvitationListResponse response;
            if ("sent".equals(type)) {
                response = invitationService.getSentInvitations(userId, page, size, status);
            } else {
                response = invitationService.getReceivedInvitations(userId, page, size, status);
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("获取邀请列表失败: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * 验证邀请码
     * 处理 POST /api/meetings/invitations/validate 请求
     */
    @PostMapping("/invitations/validate")
    public ResponseEntity<Map<String, Object>> validateInvitationCode(
            @RequestBody Map<String, String> request) {

        String invitationCode = request.get("invitationCode");
        log.info("验证邀请码: {}", invitationCode);

        Map<String, Object> response = new HashMap<>();
        
        try {
            if (invitationCode == null || invitationCode.trim().isEmpty()) {
                response.put("valid", false);
                response.put("message", "邀请码不能为空");
                return ResponseEntity.badRequest().body(response);
            }

            InvitationResponse invitation = invitationService.validateInvitationCode(invitationCode);
            response.put("valid", true);
            response.put("invitation", invitation);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("验证邀请码失败: {}", e.getMessage());
            response.put("valid", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
