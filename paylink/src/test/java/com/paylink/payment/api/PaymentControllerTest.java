package com.paylink.payment.api;

import com.paylink.payment.application.PaymentService;
import com.paylink.payment.application.dto.InitiatePaymentCommand;
import com.paylink.payment.application.dto.PaymentResult;
import com.paylink.payment.application.port.out.BillerOutcome;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.fraud.VerificationLevel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** API-layer tests: HTTP status mapping and Idempotency-Key forwarding. */
class PaymentControllerTest {

    private final PaymentService service = mock(PaymentService.class);
    private final PaymentController controller = new PaymentController(service);

    private InitiatePaymentRequest request() {
        return new InitiatePaymentRequest(10L, null, 20L, "APP", "ELECTROCO",
                "ELECTRICITY", new BigDecimal("100.00"), VerificationLevel.BASIC);
    }

    private PaymentResult result(PaymentStatus status) {
        return new PaymentResult(1L, "PAY-1", status, new BigDecimal("100.00"),
                new BigDecimal("2.50"), new BigDecimal("102.50"), "ok");
    }

    @Test
    void initiateForwardsTheIdempotencyKeyToTheService() {
        when(service.initiatePayment(any(InitiatePaymentCommand.class))).thenReturn(result(PaymentStatus.Completed));

        PaymentResult response = controller.initiate("key-1", request());

        assertEquals(PaymentStatus.Completed, response.status());
        ArgumentCaptor<InitiatePaymentCommand> captor = ArgumentCaptor.forClass(InitiatePaymentCommand.class);
        verify(service).initiatePayment(captor.capture());
        assertEquals("key-1", captor.getValue().idempotencyKey());
    }

    @Test
    void limitViolationIsReportedAsBadRequest() {
        when(service.initiatePayment(any(InitiatePaymentCommand.class)))
                .thenThrow(new IllegalArgumentException("Payment rejected: Daily payment limit exceeded"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.initiate("key-2", request()));

        assertEquals(400, error.getStatusCode().value());
    }

    @Test
    void reusedKeyWithDifferentDataIsReportedAsConflict() {
        when(service.initiatePayment(any(InitiatePaymentCommand.class)))
                .thenThrow(new IllegalStateException("Idempotency key was reused with different payment data"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.initiate("key-3", request()));

        assertEquals(409, error.getStatusCode().value());
    }

    @Test
    void unknownPaymentReferenceIsReportedAsNotFound() {
        when(service.findPayment(anyString())).thenThrow(new IllegalArgumentException("Payment not found"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.getStatus("PAY-MISSING"));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void callbackIsForwardedAndInvalidStateIsReportedAsConflict() {
        BillerCallbackRequest callback = new BillerCallbackRequest(BillerOutcome.SUCCESS, "B-1", null, null);
        when(service.handleBillerCallback(anyString(), any())).thenReturn(result(PaymentStatus.Completed));

        assertEquals(PaymentStatus.Completed, controller.callback("PAY-1", callback).status());

        when(service.handleBillerCallback(anyString(), any()))
                .thenThrow(new IllegalStateException("Callback is not valid for payment state Initiated"));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.callback("PAY-2", callback));
        assertEquals(409, error.getStatusCode().value());
    }
}
