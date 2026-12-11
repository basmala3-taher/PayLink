
package com.paylink.payment.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "PaymentStatusHistory", schema = "dbo")
public class PaymentStatusHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "HistoryID")
    private Long historyId;

    @Column(name = "PaymentID", nullable = false)
    private Integer paymentId;

    @Column(name = "PreviousStatus", length = 20)
    private String previousStatus;

    @Column(name = "NewStatus", nullable = false, length = 20)
    private String newStatus;

    @Column(name = "ChangedAt", nullable = false)
    private LocalDateTime changedAt;

    @Column(name = "Reason", length = 300)
    private String reason;

    public PaymentStatusHistoryEntity() {
    }

    public Long getHistoryId() {
        return historyId;
    }

    public Integer getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Integer paymentId) {
        this.paymentId = paymentId;
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public void setPreviousStatus(String previousStatus) {
        this.previousStatus = previousStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
