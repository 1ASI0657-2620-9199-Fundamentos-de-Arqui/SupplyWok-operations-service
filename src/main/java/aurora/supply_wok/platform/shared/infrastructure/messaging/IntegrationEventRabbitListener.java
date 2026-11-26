package aurora.supply_wok.platform.shared.infrastructure.messaging;

import aurora.supply_wok.platform.inventory.interfaces.events.SupplyMinimumStockReachedIntegrationEvent;
import aurora.supply_wok.platform.purchasing.interfaces.events.PurchaseOrderCreatedIntegrationEvent;
import aurora.supply_wok.platform.purchasing.interfaces.events.PurchaseOrderStatusChangedIntegrationEvent;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.transaction.annotation.Transactional;

/**
 * RabbitMQ consumer for integration events received by operations-service.
 * Re-publishes events as local application events so that in-process listeners handle them.
 */
@Component
@RabbitListener(queues = MessagingConfiguration.QUEUE_NAME)
@ConditionalOnProperty(name = "supplywok.messaging.enabled", havingValue = "true", matchIfMissing = true)
public class IntegrationEventRabbitListener {

    private final JdbcTemplate database;
    private final ApplicationEventPublisher applicationEventPublisher;

    public IntegrationEventRabbitListener(ApplicationEventPublisher applicationEventPublisher, JdbcTemplate database) {
        this.database = database;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @RabbitHandler
    @Transactional
    public void handle(SupplyMinimumStockReachedIntegrationEvent event, @Header(value = AmqpHeaders.MESSAGE_ID, required = false) String eventId) {
        dispatch(event, eventId);
    }

    @RabbitHandler
    @Transactional
    public void handle(PurchaseOrderCreatedIntegrationEvent event, @Header(value = AmqpHeaders.MESSAGE_ID, required = false) String eventId) {
        dispatch(event, eventId);
    }

    @RabbitHandler
    @Transactional
    public void handle(PurchaseOrderStatusChangedIntegrationEvent event, @Header(value = AmqpHeaders.MESSAGE_ID, required = false) String eventId) {
        dispatch(event, eventId);
    }

    @RabbitHandler(isDefault = true)
    public void handleDefault(Object event) {
        throw new org.springframework.amqp.AmqpRejectAndDontRequeueException("Unsupported event type");
    }
    private void dispatch(Object event, String eventId) {
        // Messages produced before Sprint 2 have no stable delivery identifier.
        if (eventId != null && database.update(
                "INSERT INTO processed_events(event_id) VALUES (?) ON CONFLICT DO NOTHING", eventId) == 0) return;
        applicationEventPublisher.publishEvent(event);
    }
}
