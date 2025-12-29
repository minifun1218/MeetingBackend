package org.cgdi.cgdimeeting.service;

import org.cgdi.cgdimeeting.dto.MeetingEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventPublishService {

    private final RabbitTemplate rabbitTemplate;

    private static final String EXCHANGE_NAME = "meeting.events";
    private static final String ROUTING_KEY_RECORDING_STARTED = "meeting.recording.started";
    private static final String ROUTING_KEY_RECORDING_STOPPED = "meeting.recording.stopped";
    private static final String ROUTING_KEY_USER_LEFT = "meeting.user.left";
    private static final String ROUTING_KEY_GENERIC = "meeting.generic";

    /**
     * 发布会议事件到消息中间件
     */
    public void publishEvent(MeetingEvent event) {
        try {
            log.info("发布会议事件: {}", event.getEventType());

            String routingKey = determineRoutingKey(event.getEventType());

            // 发送消息到RabbitMQ
            rabbitTemplate.convertAndSend(EXCHANGE_NAME, routingKey, event, message -> {
                MessageProperties properties = message.getMessageProperties();
                properties.setHeader("eventType", event.getEventType());
                properties.setHeader("roomName", event.getRoomName());
                properties.setHeader("userId", event.getUserId());
                properties.setHeader("timestamp", System.currentTimeMillis());
                return message;
            });

            log.info("成功发布会议事件: {} for room: {}", event.getEventType(), event.getRoomName());
        } catch (Exception e) {
            log.error("发布会议事件失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 发布录制开始事件
     */
    public void publishRecordingStarted(String roomName, String userId) {
        MeetingEvent event = new MeetingEvent("RECORDING_STARTED", roomName, userId);
        publishEvent(event);
    }

    /**
     * 发布录制停止事件
     */
    public void publishRecordingStopped(String roomName, String userId) {
        MeetingEvent event = new MeetingEvent("RECORDING_STOPPED", roomName, userId);
        publishEvent(event);
    }

    /**
     * 发布用户离开事件
     */
    public void publishUserLeft(String roomName, String userId) {
        MeetingEvent event = new MeetingEvent("USER_LEFT", roomName, userId);
        publishEvent(event);
    }

    /**
     * 根据事件类型确定路由键
     */
    private String determineRoutingKey(String eventType) {
        switch (eventType) {
            case "RECORDING_STARTED":
                return ROUTING_KEY_RECORDING_STARTED;
            case "RECORDING_STOPPED":
                return ROUTING_KEY_RECORDING_STOPPED;
            case "USER_LEFT":
                return ROUTING_KEY_USER_LEFT;
            default:
                return ROUTING_KEY_GENERIC;
        }
    }
}