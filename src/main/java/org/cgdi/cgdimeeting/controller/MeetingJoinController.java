package org.cgdi.cgdimeeting.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cgdi.cgdimeeting.service.MeetingInvitationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;

import javax.validation.Valid;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 会议加入页面控制器
 * 处理邀请链接的前端页面路由
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class MeetingJoinController {

    @Value("${cgdi.meeting.fronted.port}")
    private String FrontedPort;

    private final MeetingInvitationService invitationService;

    /**
     * 处理邀请链接访问
     * 验证邀请码并重定向到前端应用
     */
    @GetMapping("/meeting/join")
    public RedirectView joinMeeting(
            @RequestParam("code") String invitationCode,
            @RequestParam("room") String roomName) {
        
        log.info("收到邀请链接访问: 邀请码={}, 房间={}", invitationCode, roomName);
        
        try {
            // 验证邀请码是否有效
            invitationService.validateInvitationCode(invitationCode);
            
            // 重定向到前端应用的会议加入页面
            // 前端应用运行在同一域名下的不同路径或端口
            String frontendUrl = String.format("http://localhost:" + this.FrontedPort + "/join?code=%s&room=%s",
                    invitationCode, URLEncoder.encode(roomName, StandardCharsets.UTF_8));
            
            log.info("邀请码验证成功，重定向到前端: {}", frontendUrl);
            return new RedirectView(frontendUrl);
            
        } catch (Exception e) {
            log.error("邀请链接处理失败: {}", e.getMessage(), e);
            
            // 重定向到错误页面或前端应用的错误处理页面
            String errorUrl = String.format("http://localhost:" + this.FrontedPort + "/join-error?message=%s",
                    URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8));
            
            return new RedirectView(errorUrl);
        }
    }
}