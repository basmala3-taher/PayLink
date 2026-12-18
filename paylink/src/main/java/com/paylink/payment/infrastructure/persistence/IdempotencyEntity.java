
package com.paylink.payment.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "IdempotencyRecord",
        schema = "dbo",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "UX_Idempotency_Scope",
                        columnNames = {
                                "CustomerID",
                                "Operation",
                                "IdempotencyKey"
                        }
                )
        }
)
public class IdempotencyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RecordID")
    private Integer recordId;

    @Column(name = "IdempotencyKey", nullable = false, length = 150)
    private String idempotencyKey;

    @Column(name = "PaymentID", nullable = false)
    private Integer paymentId;

    @Column(name = "Response", columnDefinition = "nvarchar(max)")
    private String response;

    @Column(name = "CreatedAt", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "CustomerID", nullable = false)
    private Integer customerId;

    @Column(name = "Operation", nullable = false, length = 50)
    private String operation;

    @Column(name = "RequestFingerprint", nullable = false, length = 64)
    private String requestFingerprint;

    public IdempotencyEntity() {
    }

    public Integer getRecordId() {
        return recordId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public Integer getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Integer paymentId) {
        this.paymentId = paymentId;
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getRequestFingerprint() {
        return requestFingerprint;
    }

    public void setRequestFingerprint(String requestFingerprint) {
        this.requestFingerprint = requestFingerprint;
    }
}
