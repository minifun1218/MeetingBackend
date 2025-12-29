package org.cgdi.cgdimeeting.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "livekit")
@Data
public class LiveKitConfig {
    private String serverUrl;
    private String apiKey;
    private String apiSecret;
    private int tokenTtl = 360000;
}
