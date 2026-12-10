package com.paylink.notifications;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Nationalized;

@Entity
@Table(name = "Notification")
public class NotificationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "NotificationID")
    private Integer id;

    @Column(name = "PaymentID", nullable = false)
    private Integer paymentId;

    @Nationalized
    @Column(name = "Message", nullable = false, length = 500)
    private String message;

    @Column(name = "Channel", nullable = false, length = 20)
    private String channel;

    @Column(name = "Status", nullable = false, length = 20)
    private String status;

    protected NotificationEntity() {
    }

    public NotificationEntity(Integer paymentId, String message, String channel, String status) {
        this.paymentId = paymentId;
        this.message = message;
        this.channel = channel;
        this.status = status;
    }

    public Integer getId() { return id; }
    public Integer getPaymentId() { return paymentId; }
    public String getMessage() { return message; }
    public String getChannel() { return channel; }
    public String getStatus() { return status; }
}