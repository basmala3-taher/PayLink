package com.paylink.billerintegration.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.paylink.billerintegration.adapter.BillerAdapter;
import com.paylink.payment.application.port.out.BillerOutcome;
import com.paylink.payment.application.port.out.BillerPaymentCommand;
import com.paylink.payment.application.port.out.BillerPaymentResult;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BillerPaymentRouterTest {
    @Test
    void aNewAdapterCanBeAddedWithoutChangingTheRouterOrPaymentModule() {
        BillerAdapter newBiller = new BillerAdapter() {
            @Override public String billerCode() { return "NEWBILLER"; }
            @Override public BillerPaymentResult submit(BillerPaymentCommand command) {
                return new BillerPaymentResult(BillerOutcome.SUCCESS, "NB-1", "", "");
            }
            @Override public BillerPaymentResult inquire(String reference) {
                return new BillerPaymentResult(BillerOutcome.SUCCESS, reference, "", "");
            }
        };
        var router = new BillerPaymentRouter(List.of(newBiller));
        var command = new BillerPaymentCommand("PAY-1", "NEWBILLER", "UTILITY",
                new BigDecimal("10.00"));

        assertEquals(BillerOutcome.SUCCESS, router.submit(command).outcome());
        assertEquals(BillerOutcome.SUCCESS, router.inquire("NB-1").outcome());
    }
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void resolvesBillerFromPersistedPaymentAfterApplicationRestart() {
        BillerAdapter electroCo = new BillerAdapter() {
            @Override public String billerCode() { return "ELECTROCO"; }
            @Override public BillerPaymentResult submit(BillerPaymentCommand command) {
                return new BillerPaymentResult(BillerOutcome.SUCCESS, "EC-1", "", "");
            }
            @Override public BillerPaymentResult inquire(String reference) {
                return new BillerPaymentResult(BillerOutcome.SUCCESS, reference, "", "");
            }
        };
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(anyString(), any(ResultSetExtractor.class), any(), any()))
                .thenReturn("ELECTROCO");

        // A fresh router has no in-memory reference map; it must recover the adapter from SQL.
        var restartedRouter = new BillerPaymentRouter(List.of(electroCo), jdbc);
        assertEquals(BillerOutcome.SUCCESS, restartedRouter.inquire("persisted-biller-ref").outcome());
    }

}
