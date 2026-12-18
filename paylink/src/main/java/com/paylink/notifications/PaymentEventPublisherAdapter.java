package com.paylink.notifications;
import com.paylink.payment.application.port.out.PaymentEventPublisher;
import com.paylink.payment.domain.Payment;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
@Component
public class PaymentEventPublisherAdapter implements PaymentEventPublisher {
 private final ApplicationEventPublisher events; private final JdbcTemplate jdbc; private final RabbitTemplate rabbit; private final ObjectMapper mapper; private final boolean brokerEnabled;
 public PaymentEventPublisherAdapter(ApplicationEventPublisher events, JdbcTemplate jdbc, RabbitTemplate rabbit, ObjectMapper mapper, @Value("${paylink.events.broker-enabled:false}") boolean brokerEnabled){this.events=events;this.jdbc=jdbc;this.rabbit=rabbit;this.mapper=mapper;this.brokerEnabled=brokerEnabled;}
 @Override public void publishPaymentCreated(Payment payment) { /* creation alone is not a customer-facing terminal event */ }
 @Override public void publishPaymentStatusChanged(Payment payment,String previousStatus){
  publishPaymentStatusChanged(payment, previousStatus, "");
 }
 @Override public void publishPaymentStatusChanged(Payment payment,String previousStatus,String reason){
  String status=payment.getStatus().name().toUpperCase(java.util.Locale.ROOT);
  if(!status.equals("COMPLETED")&&!status.equals("FAILED")&&!status.equals("REJECTED")) return;
  String[] contacts=jdbc.query("SELECT Phone, Email FROM Customer WHERE CustomerID=?",rs->rs.next()?new String[]{rs.getString(1),rs.getString(2)}:new String[]{"",null},payment.getCustomerId());
  String messageReason=!status.equals("COMPLETED")?(reason==null||reason.isBlank()?"Payment could not be completed":reason):"";
  PaymentEvent brokerEvent=new PaymentEvent(payment.getPaymentId()==null?0:payment.getPaymentId(),payment.getCustomerId(),contacts[0],contacts[1],status,messageReason);
  if(brokerEnabled){try{rabbit.convertAndSend(RabbitEventConfiguration.EXCHANGE,"payment.terminal",mapper.writeValueAsString(brokerEvent));}catch(Exception ex){org.slf4j.LoggerFactory.getLogger(getClass()).error("Payment event could not be published to RabbitMQ for {}",payment.getReference(),ex);}}
  else events.publishEvent(new PaymentStatusEvent(brokerEvent.paymentId(),brokerEvent.customerId(),brokerEvent.customerPhone(),brokerEvent.customerEmail(),brokerEvent.status(),brokerEvent.reason()));
 }
}
