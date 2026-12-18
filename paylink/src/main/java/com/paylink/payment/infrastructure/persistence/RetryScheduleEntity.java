
package com.paylink.payment.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "RetrySchedule",
        schema = "dbo",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "UQ_RetrySchedule_Payment_Attempt",
                        columnNames = {"PaymentID", "AttemptNumber"}
                )
        }
)
public class RetryScheduleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RetryID")
    private Long retryId;

    @Column(name = "PaymentID", nullable = false)
    private Integer paymentId;

    @Column(name = "AttemptNumber", nullable = false)
    private Integer attemptNumber;

    @Column(name = "NextRetryAt", nullable = false)
    private LocalDateTime nextRetryAt;

    @Column(name = "CreatedAt", nullable = false)
    private LocalDateTime createdAt;

    public RetryScheduleEntity() {
    }

    public Long getRetryId() {
        return retryId;
    }

    public Integer getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Integer paymentId) {
        this.paymentId = paymentId;
    }

    public Integer getAttemptNumber() {
        return attemptNumber;
    }

    public void setAttemptNumber(Integer attemptNumber) {
        this.attemptNumber = attemptNumber;
    }

    public LocalDateTime getNextRetryAt() {
        return nextRetryAt;
    }

    public void setNextRetryAt(LocalDateTime nextRetryAt) {
        this.nextRetryAt = nextRetryAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
