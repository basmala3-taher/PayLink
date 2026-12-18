package com.paylink.reconciliation.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paylink.notifications.PaymentEvent;
import com.paylink.notifications.RabbitEventConfiguration;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name="paylink.events.broker-enabled", havingValue="true")
public class PaymentEventInboxListener {
    private final JdbcTemplate jdbc; private final ObjectMapper mapper;
    public PaymentEventInboxListener(JdbcTemplate jdbc,ObjectMapper mapper){this.jdbc=jdbc;this.mapper=mapper;}
    @RabbitListener(queues=RabbitEventConfiguration.RECONCILIATION_QUEUE)
    public void onMessage(String json) throws Exception {
        PaymentEvent event=mapper.readValue(json,PaymentEvent.class);
        jdbc.update("IF NOT EXISTS (SELECT 1 FROM ReconciliationPaymentEvent WHERE PaymentID=? AND Status=?) INSERT INTO ReconciliationPaymentEvent(PaymentID,CustomerID,Status,Reason,ReceivedAt) VALUES(?,?,?,?,SYSUTCDATETIME())",event.paymentId(),event.status(),event.paymentId(),event.customerId(),event.status(),event.reason());
    }
}
