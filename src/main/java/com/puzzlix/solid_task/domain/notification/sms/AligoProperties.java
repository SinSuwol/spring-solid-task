// com.puzzlix.solid_task.domain.notification.sms.AligoProperties
package com.puzzlix.solid_task.domain.notification.sms;

import lombok.Getter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@ConfigurationProperties(prefix = "aligo")
public class AligoProperties {
    private final String baseUrl;
    private final String key;
    private final String userId;
    private final String sender;
    private final String testmode;

    public AligoProperties(String baseUrl, String key, String userId, String sender, String testmode) {
        this.baseUrl = baseUrl;
        this.key = key;
        this.userId = userId;
        this.sender = sender;
        this.testmode = testmode;
    }
}
