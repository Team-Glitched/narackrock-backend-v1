package glitched.adlips.adapter.in.web.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.broker.BrokerAvailabilityEvent;
import org.springframework.stereotype.Component;

@Component("stompRelay")
public class StompRelayHealth implements HealthIndicator {
    private final boolean relayEnabled;
    private volatile boolean available;

    public StompRelayHealth(@Value("${app.chat.relay.host:}") String relayHost) {
        relayEnabled = !relayHost.isBlank();
    }

    @EventListener
    public void availabilityChanged(BrokerAvailabilityEvent event) {
        available = event.isBrokerAvailable();
    }

    @Override
    public Health health() {
        return !relayEnabled || available ? Health.up().build() : Health.down().build();
    }
}
