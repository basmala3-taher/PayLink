package com.paylink.notifications;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "NotificationAttempt")
public class NotificationAttemptEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AttemptID")
    private Integer id;

    @Column(name = "NotificationID", nullable = false)
    private Integer notificationId;

    @Column(name = "AttemptNumber", nullable = false)
    private int attemptNumber;

    @Column(name = "Status", nullable = false, length = 20)
    private String status;

    @Column(name = "AttemptedAt", nullable = false)
    private LocalDateTime attemptedAt;

    protected NotificationAttemptEntity() {
    }

    public NotificationAttemptEntity(Integer notificationId, int attemptNumber,
            String status, LocalDateTime attemptedAt) {
        this.notificationId = notificationId;
        this.attemptNumber = attemptNumber;
        this.status = status;
        this.attemptedAt = attemptedAt;
    }

    public Integer getId() { return id; }
    public Integer getNotificationId() { return notificationId; }
    public int getAttemptNumber() { return attemptNumber; }
    public String getStatus() { return status; }
    public LocalDateTime getAttemptedAt() { return attemptedAt; }
}