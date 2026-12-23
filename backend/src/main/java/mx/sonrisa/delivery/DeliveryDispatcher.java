package mx.sonrisa.delivery;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class DeliveryDispatcher {
    private final Map<DeliveryChannel, DeliveryStrategy> strategies;

    public DeliveryDispatcher(List<DeliveryStrategy> availableStrategies) {
        EnumMap<DeliveryChannel, DeliveryStrategy> indexed = new EnumMap<>(DeliveryChannel.class);
        for (DeliveryStrategy strategy : availableStrategies) {
            if (indexed.putIfAbsent(strategy.channel(), strategy) != null) {
                throw new IllegalStateException("Hay más de una estrategia de envío para " + strategy.channel());
            }
        }
        this.strategies = Map.copyOf(indexed);
    }

    public boolean isConfigured(DeliveryChannel channel) {
        return strategyFor(channel).isConfigured();
    }

    public void deliver(DeliveryChannel channel, OutboundMessage message) {
        DeliveryStrategy strategy = strategyFor(channel);
        if (!strategy.isConfigured()) {
            throw new IllegalStateException("El canal " + channel + " no está configurado");
        }
        strategy.deliver(message);
    }

    private DeliveryStrategy strategyFor(DeliveryChannel channel) {
        DeliveryStrategy strategy = strategies.get(channel);
        if (strategy == null) {
            throw new IllegalArgumentException("Canal de envío no soportado: " + channel);
        }
        return strategy;
    }
}
