package com.paylink.payment.api;

import com.paylink.payment.application.PaymentService;
import com.paylink.payment.application.dto.PaymentResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PaymentResult initiate(
            @RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
            @Valid @RequestBody InitiatePaymentRequest request) {
        try {
            return paymentService.initiatePayment(request.toCommand(idempotencyKey));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
        }
    }

    @GetMapping("/{reference}")
    public PaymentResult getStatus(@PathVariable String reference) {
        try {
            return paymentService.findPayment(reference);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }

    @GetMapping("/{reference}/history")
    public java.util.List<com.paylink.payment.application.port.out.PaymentStatusHistoryPort.PaymentStatusHistoryEntry> getHistory(
            @PathVariable String reference) {
        try {
            return paymentService.findPaymentHistory(reference);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }

    /**
     * Internal biller callback endpoint. Protect it with signature verification
     * at the API gateway/adapter before exposing it publicly.
     */
    @PostMapping("/{reference}/callback")
    public PaymentResult callback(@PathVariable String reference,
                                  @Valid @RequestBody BillerCallbackRequest callback) {
        try {
            return paymentService.handleBillerCallback(reference, callback.toResult());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage(), ex);
        }
    }
}
