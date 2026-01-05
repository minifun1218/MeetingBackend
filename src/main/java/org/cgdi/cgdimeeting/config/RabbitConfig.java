package org.cgdi.cgdimeeting.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

@Configuration
public class RabbitConfig {

    // 交换机名称
    public static final String RECORDING_EXCHANGE = "recording.exchange";
    public static final String CHAT_EXCHANGE = "chat.events";
    public static final String MEETING_EXCHANGE = "meeting.events";

    // 队列名称
    public static final String RECORDING_EVENTS_QUEUE = "recording.events";
    public static final String RECORDING_EVENTS_JSON_QUEUE = "recording.events.json";
    public static final String RECORDING_EVENTS_DLQ = "recording.events.dlq";
    public static final String RECORDING_EVENTS_BATCH_QUEUE = "recording.events.batch";
    public static final String CHAT_MESSAGES_QUEUE = "chat.messages";
    public static final String CHAT_MESSAGES_DLQ = "chat.messages.dlq";
    public static final String MEETING_EVENTS_QUEUE = "meeting.events";
    public static final String MEETING_EVENTS_DLQ = "meeting.events.dlq";

    // 路由键
    public static final String RECORDING_EVENTS_ROUTING_KEY = "recording.events";
    public static final String RECORDING_EVENTS_ROUTING_PATTERN = "recording.#";
    public static final String RECORDING_EVENTS_JSON_ROUTING_KEY = "recording.events.json";
    public static final String RECORDING_EVENTS_BATCH_ROUTING_KEY = "recording.events.batch";
    public static final String CHAT_MESSAGE_ROUTING_KEY = "chat.message.*";
    public static final String CHAT_MESSAGE_TEXT_ROUTING_KEY = "chat.message.chat_message";
    public static final String CHAT_MESSAGE_JOIN_ROUTING_KEY = "chat.message.user_joined";
    public static final String CHAT_MESSAGE_LEAVE_ROUTING_KEY = "chat.message.user_left";
    public static final String MEETING_RECORDING_STARTED_ROUTING_KEY = "meeting.recording.started";
    public static final String MEETING_RECORDING_STOPPED_ROUTING_KEY = "meeting.recording.stopped";
    public static final String MEETING_USER_LEFT_ROUTING_KEY = "meeting.user.left";
    public static final String MEETING_GENERIC_ROUTING_KEY = "meeting.generic";

    /**
     * 录制事件交换机
     */
    @Bean
    public TopicExchange recordingExchange() {
        return new TopicExchange(RECORDING_EXCHANGE, true, false);
    }

    /**
     * 聊天事件交换机
     */
    @Bean
    public TopicExchange chatExchange() {
        return new TopicExchange(CHAT_EXCHANGE, true, false);
    }

    /**
     * 会议事件交换机
     */
    @Bean
    public TopicExchange meetingExchange() {
        return new TopicExchange(MEETING_EXCHANGE, true, false);
    }

    /**
     * 录制事件队列
     */
    @Bean
    public Queue recordingEventsQueue() {
        return QueueBuilder.durable(RECORDING_EVENTS_QUEUE)
                .withArgument("x-dead-letter-exchange", RECORDING_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "recording.events.dlq")
                .build();
    }

    /**
     * 录制事件JSON格式队列
     */
    @Bean
    public Queue recordingEventsJsonQueue() {
        return QueueBuilder.durable(RECORDING_EVENTS_JSON_QUEUE)
                .withArgument("x-dead-letter-exchange", RECORDING_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "recording.events.dlq")
                .build();
    }

    /**
     * 录制事件死信队列
     */
    @Bean
    public Queue recordingEventsDlq() {
        return QueueBuilder.durable(RECORDING_EVENTS_DLQ).build();
    }

    /**
     * 录制事件批量处理队列
     */
    @Bean
    public Queue recordingEventsBatchQueue() {
        return QueueBuilder.durable(RECORDING_EVENTS_BATCH_QUEUE)
                .withArgument("x-dead-letter-exchange", RECORDING_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "recording.events.dlq")
                .build();
    }

    /**
     * 聊天消息队列
     */
    @Bean
    public Queue chatMessagesQueue() {
        return QueueBuilder.durable(CHAT_MESSAGES_QUEUE)
                .withArgument("x-dead-letter-exchange", CHAT_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "chat.messages.dlq")
                .build();
    }

    /**
     * 聊天消息死信队列
     */
    @Bean
    public Queue chatMessagesDlq() {
        return QueueBuilder.durable(CHAT_MESSAGES_DLQ).build();
    }

    /**
     * 会议事件队列
     */
    @Bean
    public Queue meetingEventsQueue() {
        return QueueBuilder.durable(MEETING_EVENTS_QUEUE)
                .withArgument("x-dead-letter-exchange", MEETING_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "meeting.events.dlq")
                .build();
    }

    /**
     * 会议事件死信队列
     */
    @Bean
    public Queue meetingEventsDlq() {
        return QueueBuilder.durable(MEETING_EVENTS_DLQ).build();
    }

    /**
     * 绑定录制事件队列到交换机
     */
    @Bean
    public Binding recordingEventsBinding() {
        return BindingBuilder.bind(recordingEventsQueue())
                .to(recordingExchange())
                .with(RECORDING_EVENTS_ROUTING_PATTERN);
    }

    /**
     * 绑定录制事件JSON队列到交换机
     */
    @Bean
    public Binding recordingEventsJsonBinding() {
        return BindingBuilder.bind(recordingEventsJsonQueue())
                .to(recordingExchange())
                .with(RECORDING_EVENTS_JSON_ROUTING_KEY);
    }

    /**
     * 绑定死信队列到交换机
     */
    @Bean
    public Binding recordingEventsDlqBinding() {
        return BindingBuilder.bind(recordingEventsDlq())
                .to(recordingExchange())
                .with("recording.events.dlq");
    }

    /**
     * 绑定录制事件批量处理队列到交换机
     */
    @Bean
    public Binding recordingEventsBatchBinding() {
        return BindingBuilder.bind(recordingEventsBatchQueue())
                .to(recordingExchange())
                .with(RECORDING_EVENTS_BATCH_ROUTING_KEY);
    }

    /**
     * 绑定聊天消息队列到聊天交换机
     */
    @Bean
    public Binding chatMessagesBinding() {
        return BindingBuilder.bind(chatMessagesQueue())
                .to(chatExchange())
                .with(CHAT_MESSAGE_ROUTING_KEY);
    }

    /**
     * 绑定聊天消息死信队列到聊天交换机
     */
    @Bean
    public Binding chatMessagesDlqBinding() {
        return BindingBuilder.bind(chatMessagesDlq())
                .to(chatExchange())
                .with("chat.messages.dlq");
    }

    /**
     * 绑定会议事件队列到会议交换机
     */
    @Bean
    public Binding meetingEventsBinding() {
        return BindingBuilder.bind(meetingEventsQueue())
                .to(meetingExchange())
                .with("meeting.*");
    }

    /**
     * 绑定会议事件死信队列到会议交换机
     */
    @Bean
    public Binding meetingEventsDlqBinding() {
        return BindingBuilder.bind(meetingEventsDlq())
                .to(meetingExchange())
                .with("meeting.events.dlq");
    }

    /**
     * JSON消息转换器
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * RabbitTemplate配置
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        template.setRetryTemplate(retryTemplate());
        return template;
    }

    /**
     * 重试模板配置
     */
    @Bean
    public RetryTemplate retryTemplate() {
        RetryTemplate retryTemplate = new RetryTemplate();

        // 重试策略：最多重试3次
        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy();
        retryPolicy.setMaxAttempts(3);
        retryTemplate.setRetryPolicy(retryPolicy);

        // 退避策略：指数退避
        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(1000);
        backOffPolicy.setMultiplier(2.0);
        backOffPolicy.setMaxInterval(10000);
        retryTemplate.setBackOffPolicy(backOffPolicy);

        return retryTemplate;
    }

    /**
     * 监听器容器工厂配置
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        factory.setConcurrentConsumers(1);
        factory.setMaxConcurrentConsumers(5);
        factory.setPrefetchCount(10);
        return factory;
    }
}
