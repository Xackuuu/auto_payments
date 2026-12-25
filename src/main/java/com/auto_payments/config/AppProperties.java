package com.auto_payments.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
@Data
public class AppProperties {

    private Storage storage = new Storage();
    private Logging logging = new Logging();

    @Data
    public static class Storage {
        private int initialCapacity;
        private float loadFactor;
    }

    @Data
    public static class Logging {
        private boolean enabled;
        private String level;
    }
}
