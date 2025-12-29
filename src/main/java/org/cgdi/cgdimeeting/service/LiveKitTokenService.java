package org.cgdi.cgdimeeting.service;
import io.livekit.server.*;

import org.cgdi.cgdimeeting.config.LiveKitConfig;
import io.livekit.server.AccessToken;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class LiveKitTokenService {
    
    private final LiveKitConfig livekitConfig;
    
    /**
     * 根据用户角色生成具有不同权限的 LiveKit AccessToken
     */
    public String generateAccessToken(String roomName, String userId, String role, String userName) {
        log.info("为用户 {} 生成 LiveKit Token，房间: {}, 角色: {}", userId, roomName, role);
        
        AccessToken token = new AccessToken(livekitConfig.getApiKey(), livekitConfig.getApiSecret());
        
        // 设置基本信息
        token.setName(userName != null ? userName : userId);
        token.setIdentity(userId);
        token.setTtl(livekitConfig.getTokenTtl());
        
        // 添加房间权限
        token.addGrants(new RoomJoin(true), new RoomName(roomName));
        
        // 根据角色设置不同的权限
        switch (role.toLowerCase()) {
            case "host":

                // 主持人拥有所有权限
                token.addGrants(
                    // 可以发布音视频
                    new RoomJoin(true),
                    new CanPublish(true),
                    new CanSubscribe(true),
                    new CanPublishData(true),
                    new RoomAdmin(true),
                    new RoomCreate(true)
                );
                break;
                
            case "participant":
                // 参与者可以发布和订阅
                token.addGrants(
                    new RoomJoin(true),
                    new CanPublish(true),
                    new CanSubscribe(true),
                    new CanPublishData(true)
                );
                break;
                
            case "observer":
                // 观察者只能订阅，不能发布
                token.addGrants(

                    new RoomJoin(true),
                    new CanPublish(false),
                    new CanSubscribe(true),
                    new CanPublishData(false)
                );
                break;
                
            default:
                // 默认为参与者权限
                token.addGrants(
                    new RoomJoin(true),
                    new CanPublish(true),
                    new CanSubscribe(true),
                    new CanPublishData(true)
                );
                break;
        }
        
        try {
            String jwt = token.toJwt();
            log.info("成功为用户 {} 生成 LiveKit Token", userId);
            return jwt;
        } catch (Exception e) {
            log.error("生成 LiveKit Token 失败: {}", e.getMessage(), e);
            throw new RuntimeException("生成访问令牌失败", e);
        }
    }
}