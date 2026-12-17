package glitched.adlips.adapter.in.web.user;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@Order(Ordered.HIGHEST_PRECEDENCE + 99)
public class ChatWebSocketConfiguration implements WebSocketMessageBrokerConfigurer {
    private final ChatStompAuthenticationInterceptor authentication;
    private final String[] allowedOrigins;
    private final String relayHost;
    private final String relayLogin;
    private final String relayPasscode;

    public ChatWebSocketConfiguration(ChatStompAuthenticationInterceptor authentication,
            @Value("${app.cors.allowed-origins:http://localhost:3000,http://localhost:5173,http://127.0.0.1:5173}") String allowedOrigins,
            @Value("${app.chat.relay.host:}") String relayHost,
            @Value("${app.chat.relay.login:}") String relayLogin,
            @Value("${app.chat.relay.passcode:}") String relayPasscode) {
        this.authentication = authentication;
        this.relayHost = relayHost;
        this.relayLogin = relayLogin;
        this.relayPasscode = relayPasscode;
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(",")).map(String::trim)
                .filter(origin -> !origin.isEmpty()).toArray(String[]::new);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/chat").setAllowedOrigins(allowedOrigins);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        if (relayHost.isBlank()) {
            registry.enableSimpleBroker("/queue");
        } else {
            registry.enableStompBrokerRelay("/queue", "/topic")
                    .setRelayHost(relayHost)
                    .setVirtualHost("/")
                    .setClientLogin(relayLogin)
                    .setClientPasscode(relayPasscode)
                    .setSystemLogin(relayLogin)
                    .setSystemPasscode(relayPasscode)
                    .setUserDestinationBroadcast("/topic/narackrock.unresolved-users")
                    .setUserRegistryBroadcast("/topic/narackrock.user-registry");
        }
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authentication);
    }
}
