package org.cgdi.cgdimeeting.service;

import org.cgdi.cgdimeeting.dto.CreateRoomRequest;
import org.cgdi.cgdimeeting.dto.JoinMeetingRequest;
import org.cgdi.cgdimeeting.dto.JoinMeetingResponse;
import org.cgdi.cgdimeeting.dto.MeetingEvent;
import org.cgdi.cgdimeeting.entity.MeetingRoom;
import org.cgdi.cgdimeeting.config.LiveKitConfig;
import org.cgdi.cgdimeeting.exceptions.DuplicateRoomNameException;
import org.cgdi.cgdimeeting.exceptions.LiveKitException;
import org.cgdi.cgdimeeting.exceptions.LiveKitRoomCreationException;
import org.cgdi.cgdimeeting.repository.MeetingRoomRepository;
import io.livekit.server.RoomServiceClient;
// 移除 CreateRoomOptions import，因为新版本 SDK 不需要
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class MeetingRoomService {

    private final MeetingRoomRepository meetingRoomRepository;
    private final LiveKitTokenService tokenService;
    private final EventPublishService eventPublishService;
    private final LiveKitConfig livekitConfig;

    /**
     * 创建会议房间
     */
    @Transactional
    public MeetingRoom createRoom(CreateRoomRequest request, String createdBy) {
        log.info("创建会议房间: {}, 创建者: {}", request.getRoomName(), createdBy);

        // 检查是否存在同一用户下的重名房间
        boolean exists = meetingRoomRepository.existsByRoomNameAndCreatedBy(
                request.getRoomName(), createdBy
        );
        if (exists) {
            throw new DuplicateRoomNameException("用户[" + createdBy + "]已存在房间名称: " + request.getRoomName());
        }
        // 创建房间实体（先保存到数据库，再调用 LiveKit）
        MeetingRoom room = new MeetingRoom();
        room.setRoomName(request.getRoomName());
        room.setDescription(request.getDescription());
        room.setCreatedBy(createdBy);
        room.setMaxParticipants(request.getMaxParticipants());
        room.setRecordingEnabled(request.getRecordingEnabled());
        room.setStatus(MeetingRoom.RoomStatus.CREATING);
        log.info(room.toString());
        MeetingRoom savedRoom = meetingRoomRepository.save(room);

        try {
            // 调用 LiveKit 创建房间
            createLiveKitRoom(request.getRoomName(), request.getMaxParticipants());

            // 更新状态为 ACTIVE
            savedRoom.setStatus(MeetingRoom.RoomStatus.ACTIVE);
            meetingRoomRepository.save(savedRoom);

            // 发布事件
            MeetingEvent event = new MeetingEvent("ROOM_CREATED", request.getRoomName(), createdBy);
            eventPublishService.publishEvent(event);

            log.info("成功创建会议房间: {}, 创建者: {}", request.getRoomName(), createdBy);
            return savedRoom;
        } catch (LiveKitException e) {
            log.error("在 LiveKit Server 创建房间失败: {}, 房间: {}", e.getMessage(), request.getRoomName(), e);
            throw new LiveKitRoomCreationException("LiveKit 房间创建失败", e);
        }

    }

    /**
     * 用户加入会议
     */
    public JoinMeetingResponse joinMeeting(JoinMeetingRequest request) {
        log.info("用户 {} 尝试加入会议房间: {}, 角色: {}", request.getUserId(), request.getRoomName(), request.getRole());

        // 检查房间是否存在
        Optional<MeetingRoom> roomOpt = meetingRoomRepository.findByRoomName(request.getRoomName());
        if (!roomOpt.isPresent()) {
            throw new RuntimeException("会议房间不存在: " + request.getRoomName());
        }

        MeetingRoom room = roomOpt.get();

        // 检查房间状态
        if (room.getStatus() != MeetingRoom.RoomStatus.ACTIVE) {
            throw new RuntimeException("会议房间未激活: " + request.getRoomName());
        }

        // 生成 LiveKit AccessToken
        String livekitJwt = tokenService.generateAccessToken(
                request.getRoomName(),
                request.getUserId(),
                request.getRole(),
                request.getUserName()
        );

        // 计算过期时间
        long expiresAt = System.currentTimeMillis() + (livekitConfig.getTokenTtl() * 1000L);

        // 发布用户加入事件
        MeetingEvent event = new MeetingEvent("USER_JOINED", request.getRoomName(), request.getUserId());
        event.setRole(request.getRole());
        eventPublishService.publishEvent(event);

        log.info("用户 {} 成功获取会议访问令牌", request.getUserId());

        return new JoinMeetingResponse(
                livekitJwt,
                livekitConfig.getServerUrl(),
                request.getRoomName(),
                request.getUserId(),
                request.getRole(),
                expiresAt
        );
    }

    /**
     * 结束会议房间
     */
    @Transactional
    public void endRoom(String roomName, String userId) {
        log.info("结束会议房间: {}, 操作者: {}", roomName, userId);

        Optional<MeetingRoom> roomOpt = meetingRoomRepository.findByRoomName(roomName);
        if (!roomOpt.isPresent()) {
            throw new RuntimeException("会议房间不存在: " + roomName);
        }

        MeetingRoom room = roomOpt.get();

        // 检查权限（只有创建者可以结束房间）
        if (!room.getCreatedBy().equals(userId)) {
            throw new RuntimeException("只有房间创建者可以结束会议");
        }

        // 更新房间状态
        room.setStatus(MeetingRoom.RoomStatus.ENDED);
        room.setEndedAt(LocalDateTime.now());
        meetingRoomRepository.save(room);

        // 发布房间结束事件
        MeetingEvent event = new MeetingEvent("ROOM_ENDED", roomName, userId);
        eventPublishService.publishEvent(event);

        log.info("成功结束会议房间: {}", roomName);
    }

    /**
     * 删除会议房间
     */
    @Transactional
    public void deleteRoom(String roomIdentifier, String userId) {
        log.info("删除会议房间: {}, 操作者: {}", roomIdentifier, userId);

        MeetingRoom room = findRoomByIdentifier(roomIdentifier)
                .orElseThrow(() -> new RuntimeException("会议房间不存在: " + roomIdentifier));

        if (!room.getCreatedBy().equals(userId)) {
            throw new RuntimeException("只有房间创建者可以删除会议");
        }

        meetingRoomRepository.delete(room);

        MeetingEvent event = new MeetingEvent("ROOM_DELETED", room.getRoomName(), userId);
        eventPublishService.publishEvent(event);

        log.info("成功删除会议房间: {}", room.getRoomName());
    }

    private Optional<MeetingRoom> findRoomByIdentifier(String roomIdentifier) {
        if (!StringUtils.hasText(roomIdentifier)) {
            return Optional.empty();
        }

        Optional<MeetingRoom> roomOpt = Optional.empty();
        try {
            Long id = Long.parseLong(roomIdentifier);
            roomOpt = meetingRoomRepository.findById(id);
        } catch (NumberFormatException ignored) {
        }

        if (!roomOpt.isPresent()) {
            roomOpt = meetingRoomRepository.findByRoomName(roomIdentifier);
        }

        return roomOpt;
    }

    /**
     * 获取用户的会议房间列表
     */
    public List<MeetingRoom> getUserRooms(String userId) {
        return meetingRoomRepository.findByCreatedBy(userId);
    }

    /**
     * 获取活跃的会议房间列表
     */
    public List<MeetingRoom> getActiveRooms() {
        return meetingRoomRepository.findByStatus(MeetingRoom.RoomStatus.ACTIVE);
    }

    /**
     * 在 LiveKit Server 上创建房间
     */
    private void createLiveKitRoom(String roomName, Integer maxParticipants) {
        try {
            RoomServiceClient client = RoomServiceClient.createClient(
                    livekitConfig.getServerUrl(),
                    livekitConfig.getApiKey(),
                    livekitConfig.getApiSecret()
            );

            // 使用简化的 createRoom API，只传入房间名称
            client.createRoom(roomName).execute();
            log.info("在 LiveKit Server 成功创建房间: {}", roomName);
        } catch (Exception e) {
            log.error("在 LiveKit Server 创建房间失败: {}", e.getMessage(), e);
            throw new RuntimeException("创建 LiveKit 房间失败", e);
        }
    }
}
