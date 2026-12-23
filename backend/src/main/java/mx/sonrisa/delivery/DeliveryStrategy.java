package mx.sonrisa.delivery;

public interface DeliveryStrategy {
    DeliveryChannel channel();
    boolean isConfigured();
    void deliver(OutboundMessage message);
}
