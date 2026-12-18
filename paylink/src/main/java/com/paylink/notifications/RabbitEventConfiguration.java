package com.paylink.notifications;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name="paylink.events.broker-enabled", havingValue="true")
public class RabbitEventConfiguration {
    public static final String EXCHANGE = "paylink.payment.events";
    public static final String NOTIFICATIONS_QUEUE = "paylink.notifications";
    public static final String RECONCILIATION_QUEUE = "paylink.reconciliation";
    public static final String DEAD_EXCHANGE = "paylink.events.dead";
    public static final String DEAD_QUEUE = "paylink.events.dead-letter";

    @Bean TopicExchange paymentEventsExchange() { return new TopicExchange(EXCHANGE, true, false); }
    @Bean DirectExchange deadLetterExchange() { return new DirectExchange(DEAD_EXCHANGE, true, false); }
    @Bean Queue notificationsQueue() { return QueueBuilder.durable(NOTIFICATIONS_QUEUE).deadLetterExchange(DEAD_EXCHANGE).deadLetterRoutingKey("dead").build(); }
    @Bean Queue reconciliationQueue() { return QueueBuilder.durable(RECONCILIATION_QUEUE).deadLetterExchange(DEAD_EXCHANGE).deadLetterRoutingKey("dead").build(); }
    @Bean Queue deadLetterQueue() { return QueueBuilder.durable(DEAD_QUEUE).build(); }
    @Bean Binding notificationsBinding(Queue notificationsQueue, TopicExchange paymentEventsExchange) {
        return BindingBuilder.bind(notificationsQueue).to(paymentEventsExchange).with("payment.terminal");
    }
    @Bean Binding reconciliationBinding(Queue reconciliationQueue, TopicExchange paymentEventsExchange) {
        return BindingBuilder.bind(reconciliationQueue).to(paymentEventsExchange).with("payment.terminal");
    }
    @Bean Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with("dead");
    }
}
