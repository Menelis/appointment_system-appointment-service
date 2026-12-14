package co.appointment.config;

import co.appointment.shared.dto.ResourceServerProperties;
import co.appointment.shared.dto.WebClient;
import co.appointment.shared.model.CacheSettings;
import co.appointment.shared.model.OpenApiSettings;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
@Data
public class AppConfigProperties {

    private OpenApiSettings openApi = new OpenApiSettings();
    private String[] whiteList = {};
    private String[] adminRoutes = {};
    private KafkaSettings kafka = new KafkaSettings();
    private WebClient keycloakAdmin;
    private ResourceServerProperties resourceServer;
    private List<CacheSettings> caches;

    @Data
    public static class KafkaSettings {
        private TopicConfig topic;
    }

    @Data
    public static class TopicConfig {
        private Outgoing outgoing;
    }

    @Data
    public static class Outgoing {
        private String notification;
    }
}
