package org.cgdi.cgdimeeting.service;

import io.livekit.server.EgressServiceClient;
import livekit.LivekitEgress;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import retrofit2.Response;

/**
 * LiveKit Egress 服务
 * 负责调用 LiveKit API 进行录制管理
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LiveKitEgressService {

    @Value("${livekit.server-url}")
    private String serverUrl;

    @Value("${livekit.api-key}")
    private String apiKey;

    @Value("${livekit.api-secret}")
    private String apiSecret;

    @Value("${minio.endpoint}")
    private String minioEndpoint;

    @Value("${minio.username}")
    private String minioUsername;

    @Value("${minio.password}")
    private String minioPassword;

    @Value("${minio.bucket-name}")
    private String minioBucket;

    @Value("${minio.path-prefix:meetings/recordings/}")
    private String minioPathPrefix;

    /**
     * 启动房间录制
     */
    public String startRoomRecording(String roomName, String recordingName, String format, String quality) {
        try {
            log.info("启动 LiveKit 房间录制: roomName={}, recordingName={}, format={}, quality={}",
                    roomName, recordingName, format, quality);

            // 检查房间是否存在以及是否有参与者
            validateRoomForRecording(roomName);

            // 等待媒体流稳定（给 LiveKit 一些时间来建立媒体连接）
            log.info("等待媒体流稳定...");
            Thread.sleep(2000); // 等待2秒让媒体流完全建立

            // 创建 Egress 客户端
            EgressServiceClient egressClient = createEgressClient();

            // 构建录制文件路径
            String fileName = recordingName + "." + (format != null ? format : "mp4");
            String filePath = minioPathPrefix + roomName + "/" + fileName;

            log.info("MinIO 配置详情: endpoint={}, bucket={}, accessKey={}, pathPrefix={}, filePath={}",
                    minioEndpoint, minioBucket, minioUsername, minioPathPrefix, filePath);

            // 构建 S3 上传配置（MinIO 兼容 S3 协议）
            LivekitEgress.S3Upload s3Upload = LivekitEgress.S3Upload.newBuilder()
                    .setAccessKey(minioUsername)
                    .setSecret(minioPassword)
                    .setEndpoint(minioEndpoint)
                    .setBucket(minioBucket)
                    .setRegion("us-east-1")
                    .setForcePathStyle(true)  // MinIO 需要路径样式
                    .build();

            log.info("S3Upload 配置: endpoint={}, bucket={}, region=us-east-1, forcePathStyle=true",
                    minioEndpoint, minioBucket);

            // 设置文件输出
            LivekitEgress.EncodedFileOutput fileOutput = LivekitEgress.EncodedFileOutput.newBuilder()
                    .setFileType(getFileType(format))
                    .setFilepath(filePath)
                    .setS3(s3Upload)
                    .build();

            log.info("发送 LiveKit Egress 请求: roomName={}, filePath={}, fileType={}, layout=grid",
                    roomName, filePath, getFileType(format));

            // 发送请求 - 使用正确的方法签名
            Response<LivekitEgress.EgressInfo> response = egressClient.startRoomCompositeEgress(
                    roomName,           // roomName
                    fileOutput,         // EncodedFileOutput
                    "grid"              // layout (网格布局)
            ).execute();

            if (!response.isSuccessful()) {
                String errorBody = response.errorBody() != null ? response.errorBody().string() : "no body";
                throw new RuntimeException("LiveKit Egress 启动失败: httpStatus=" + response.code() + ", body=" + errorBody);
            }

            LivekitEgress.EgressInfo egressInfo = response.body();
            if (egressInfo == null) {
                throw new RuntimeException("LiveKit Egress 返回为空");
            }

            String egressId = egressInfo.getEgressId();
            log.info("LiveKit 录制启动成功: egressId={}, roomName={}, status={}, error={}",
                    egressId, roomName, egressInfo.getStatus(), egressInfo.getError());

            if (egressInfo.getError() != null && !egressInfo.getError().isEmpty()) {
                log.warn("LiveKit 录制启动时有错误信息: egressId={}, error={}", egressId, egressInfo.getError());
            }

            return egressId;

        } catch (Exception e) {
            log.error("启动 LiveKit 录制失败: roomName={}, error={}", roomName, e.getMessage(), e);
            throw new RuntimeException("启动录制失败: " + e.getMessage(), e);
        }
    }

    /**
     * 停止录制
     */
    public LivekitEgress.EgressInfo stopRecording(String egressId) {
        try {
            log.info("停止 LiveKit 录制: egressId={}", egressId);

            EgressServiceClient egressClient = createEgressClient();

            // 先查询当前录制状态
            LivekitEgress.EgressInfo currentInfo = null;
            try {
                Response<java.util.List<LivekitEgress.EgressInfo>> listResponse = egressClient.listEgress(null, null).execute();
                if (listResponse.isSuccessful() && listResponse.body() != null) {
                    // 从列表中查找匹配的 egressId
                    for (LivekitEgress.EgressInfo info : listResponse.body()) {
                        if (info.getEgressId().equals(egressId)) {
                            currentInfo = info;
                            log.info("当前录制状态: egressId={}, status={}", egressId, currentInfo.getStatus());
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("查询录制状态失败，将尝试直接停止: egressId={}, error={}", egressId, e.getMessage());
            }

            // 检查录制状态，如果已经是终止状态，则不需要调用 stop API
            if (currentInfo != null) {
                LivekitEgress.EgressStatus status = currentInfo.getStatus();
                if (status == LivekitEgress.EgressStatus.EGRESS_ABORTED ||
                    status == LivekitEgress.EgressStatus.EGRESS_COMPLETE ||
                    status == LivekitEgress.EgressStatus.EGRESS_FAILED) {
                    log.info("录制已处于终止状态，无需调用 stop API: egressId={}, status={}", egressId, status);
                    return currentInfo;
                }
            }

            // 调用 stop API
            Response<LivekitEgress.EgressInfo> response = egressClient.stopEgress(egressId).execute();

            if (!response.isSuccessful()) {
                String errorBody = response.errorBody() != null ? response.errorBody().string() : "no body";

                // 如果是 412 错误（前置条件失败），说明录制已经终止，返回当前状态而不抛异常
                if (response.code() == 412) {
                    log.warn("录制已处于终止状态，无法停止: egressId={}, httpStatus=412, body={}", egressId, errorBody);
                    return currentInfo != null ? currentInfo : null;
                }

                throw new RuntimeException("LiveKit stopEgress 调用失败, httpStatus=" + response.code() + ", body=" + errorBody);
            }

            LivekitEgress.EgressInfo egressInfo = response.body();
            if (egressInfo == null) {
                throw new RuntimeException("LiveKit stopEgress 返回为空, httpStatus=" + response.code());
            }

            log.info("LiveKit 录制停止成功: egressId={}, status={}",
                    egressId, egressInfo.getStatus());

            return egressInfo;

        } catch (Exception e) {
            log.error("停止 LiveKit 录制失败: egressId={}, error={}", egressId, e.getMessage(), e);
            throw new RuntimeException("停止录制失败: " + e.getMessage(), e);
        }
    }

    /**
     * 验证房间是否可以开始录制
     * 注意：跳过严格验证，允许在房间存在时直接开始录制
     * LiveKit Egress 会自动等待参与者发布流
     */
    private void validateRoomForRecording(String roomName) {
        try {
            io.livekit.server.RoomServiceClient roomClient =
                io.livekit.server.RoomServiceClient.create(serverUrl, apiKey, apiSecret);

            // 获取房间列表，验证房间存在
            Response<java.util.List<livekit.LivekitModels.Room>> response =
                roomClient.listRooms(java.util.Collections.singletonList(roomName)).execute();

            if (!response.isSuccessful() || response.body() == null || response.body().isEmpty()) {
                throw new RuntimeException("房间不存在或无法访问: " + roomName);
            }

            livekit.LivekitModels.Room room = response.body().get(0);
            log.info("房间验证: roomName={}, roomSid={}", roomName, room.getSid());

            // 直接通过 listParticipants 获取实时参与者列表
            Response<java.util.List<livekit.LivekitModels.ParticipantInfo>> participantsResponse =
                roomClient.listParticipants(roomName).execute();

            int actualParticipants = 0;
            boolean hasPublisher = false;

            if (participantsResponse.isSuccessful() && participantsResponse.body() != null) {
                actualParticipants = participantsResponse.body().size();

                for (livekit.LivekitModels.ParticipantInfo participant : participantsResponse.body()) {
                    log.info("参与者: identity={}, state={}, tracks={}",
                        participant.getIdentity(), participant.getState(),
                        participant.getTracksList().size());

                    // 检查参与者是否发布了音频或视频轨道
                    if (!participant.getTracksList().isEmpty()) {
                        for (livekit.LivekitModels.TrackInfo track : participant.getTracksList()) {
                            if (track.getType() == livekit.LivekitModels.TrackType.AUDIO ||
                                track.getType() == livekit.LivekitModels.TrackType.VIDEO) {
                                hasPublisher = true;
                                log.info("发现活跃发布者: participant={}, trackType={}",
                                    participant.getIdentity(), track.getType());
                            }
                        }
                    }
                }
            }

            log.info("房间验证结果: roomName={}, 实际参与者={}, 有发布者={}",
                roomName, actualParticipants, hasPublisher);

            // 只要房间存在就允许录制，LiveKit Egress 会自动处理
            // 即使暂时没有参与者或发布者，录制也会等待
            log.info("房间验证通过: roomName={}", roomName);

        } catch (Exception e) {
            log.error("验证房间失败: roomName={}, error={}", roomName, e.getMessage(), e);
            throw new RuntimeException("验证房间失败: " + e.getMessage(), e);
        }
    }

    /**
     * 创建 Egress 客户端
     */
    private EgressServiceClient createEgressClient() {
        return EgressServiceClient.create(serverUrl, apiKey, apiSecret);
    }

    /**
     * 获取文件类型
     */
    private LivekitEgress.EncodedFileType getFileType(String format) {
        if (format == null) {
            return LivekitEgress.EncodedFileType.MP4;
        }

        switch (format.toLowerCase()) {
            case "mp4":
                return LivekitEgress.EncodedFileType.MP4;
            case "webm":
                return LivekitEgress.EncodedFileType.OGG;
            default:
                return LivekitEgress.EncodedFileType.MP4;
        }
    }
}
