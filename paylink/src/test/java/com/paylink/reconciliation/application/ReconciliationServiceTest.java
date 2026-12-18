
package com.paylink.reconciliation.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.paylink.payment.application.PaymentService;
import com.paylink.payment.application.port.out.BillerOutcome;
import com.paylink.payment.application.port.out.BillerPaymentResult;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;

class ReconciliationServiceTest {

    private static final LocalDate DATE =
            LocalDate.of(2026, 12, 13);

    private static final String REPORT_INSERT =
            "INSERT INTO ReconciliationReport(BillerID,ReportDate,Status,GeneratedAt) VALUES(?,?, 'Pending', SYSUTCDATETIME()); SELECT CAST(SCOPE_IDENTITY() AS BIGINT)";

    private static final String DISCREPANCY_INSERT =
            "INSERT INTO ReconciliationDiscrepancy(ReportID,BillerReference,ExpectedPaymentID,ReportedAmount,ReportedStatus,Reason) VALUES(?,?,?,?,?,?)";

    private JdbcTemplate jdbc = mock(JdbcTemplate.class);

    private PaymentService paymentService = mock(PaymentService.class);

    private void biller() {

        when(jdbc.queryForObject(
                eq("SELECT BillerID FROM Biller WHERE UPPER(Name)=UPPER(?)"),
                eq(Long.class),
                eq("AQUACO")
        )).thenReturn(2L);

        when(jdbc.queryForObject(
                eq(REPORT_INSERT),
                eq(Long.class),
                eq(2L),
                eq(DATE)
        )).thenReturn(10L);
    }

    @SuppressWarnings("unchecked")
    private void payment(
            String reference,
            long id,
            String amount,
            String status
    ) {

        when(jdbc.query(
                eq("SELECT PaymentID FROM Payment WHERE Reference=?"),
                any(ResultSetExtractor.class),
                eq(reference)
        )).thenAnswer(invocation -> {

            ResultSetExtractor<Long> extractor =
                    invocation.getArgument(1);

            ResultSet resultSet = mock(ResultSet.class);

            when(resultSet.next()).thenReturn(true);

            when(resultSet.getLong(1)).thenReturn(id);

            return extractor.extractData(resultSet);
        });

        when(jdbc.queryForMap(
                eq("SELECT Amount, Status FROM Payment WHERE PaymentID=?"),
                eq(id)
        )).thenReturn(
                Map.of(
                        "Amount", new BigDecimal(amount),
                        "Status", status
                )
        );
    }

    private ReconciliationService.Result run(
            ReconciliationService service,
            String csv
    ) {

        return service.importSettlement(
                "AQUACO",
                DATE,
                new ByteArrayInputStream(
                        csv.getBytes(StandardCharsets.UTF_8)
                )
        );
    }

    private void assertInvalidCsv(String csv) {

        JdbcTemplate freshJdbc = mock(JdbcTemplate.class);

        ReconciliationService service =
                new ReconciliationService(freshJdbc);

        assertThrows(
                IllegalArgumentException.class,
                () -> run(service, csv)
        );

        // No biller lookup or report insertion should happen.
        verifyNoInteractions(freshJdbc);
    }

    // --------------------------------------------------
    // Existing reconciliation tests
    // --------------------------------------------------

    @Test
    void settlementSuccessForLocallyFailedPaymentIsFlaggedAsDiscrepancy() {

        biller();

        payment("PAY-FAILED", 77L, "125.00", "Failed");

        var result = run(
                new ReconciliationService(jdbc, paymentService),
                "reference,amount,status\nPAY-FAILED,125.00,SUCCESS\n"
        );

        assertEquals(0, result.matched());

        assertEquals(1, result.discrepancies());

        verify(jdbc).update(
                eq(DISCREPANCY_INSERT),
                eq(10L),
                eq("PAY-FAILED"),
                eq(77L),
                eq(new BigDecimal("125.00")),
                eq("SUCCESS"),
                eq("Status mismatch: PayLink has Failed, biller reports SUCCESS")
        );
    }

    @Test
    void completedPaymentThatTheBillerReportsAsPaidMatches() {

        biller();

        payment("PAY-OK", 78L, "125.00", "Completed");

        var result = run(
                new ReconciliationService(jdbc, paymentService),
                "reference,amount,status\nPAY-OK,125.00,SUCCESS\n"
        );

        assertEquals(1, result.matched());

        assertEquals(0, result.discrepancies());
    }

    @Test
    void amountMismatchIsFlagged() {

        biller();

        payment("PAY-AMT", 79L, "125.00", "Completed");

        var result = run(
                new ReconciliationService(jdbc, paymentService),
                "reference,amount,status\nPAY-AMT,120.00,SUCCESS\n"
        );

        assertEquals(1, result.discrepancies());
    }

    @Test
    void unknownPaymentListedAsPaidIsCompleted() {

        biller();

        payment("PAY-UNK", 80L, "50.00", "Unknown");

        var result = run(
                new ReconciliationService(jdbc, paymentService),
                "reference,amount,status\nPAY-UNK,50.00,SUCCESS\n"
        );

        ArgumentCaptor<BillerPaymentResult> captor =
                ArgumentCaptor.forClass(BillerPaymentResult.class);

        verify(paymentService).handleBillerCallback(
                eq("PAY-UNK"),
                captor.capture()
        );

        assertEquals(
                BillerOutcome.SUCCESS,
                captor.getValue().outcome()
        );

        assertEquals(1, result.matched());

        assertEquals(1, result.resolvedUnknown());

        assertEquals(0, result.discrepancies());
    }

    @Test
    void unknownPaymentListedAsRefusedIsFailedAndReleased() {

        biller();

        payment("PAY-REF", 81L, "50.00", "Unknown");

        var result = run(
                new ReconciliationService(jdbc, paymentService),
                "reference,amount,status\nPAY-REF,50.00,FAILED\n"
        );

        ArgumentCaptor<BillerPaymentResult> captor =
                ArgumentCaptor.forClass(BillerPaymentResult.class);

        verify(paymentService).handleBillerCallback(
                eq("PAY-REF"),
                captor.capture()
        );

        assertEquals(
                BillerOutcome.FAILED,
                captor.getValue().outcome()
        );

        assertEquals(1, result.resolvedUnknown());
    }

    @Test
    void unknownPaymentIsLeftAloneWhenTheAmountDiffers() {

        biller();

        payment("PAY-UNK2", 82L, "50.00", "Unknown");

        var result = run(
                new ReconciliationService(jdbc, paymentService),
                "reference,amount,status\nPAY-UNK2,45.00,SUCCESS\n"
        );

        verify(paymentService, never())
                .handleBillerCallback(any(), any());

        assertEquals(1, result.discrepancies());

        assertEquals(0, result.resolvedUnknown());
    }

    @Test
    void unknownPaymentMissingFromTheFileIsFailedAndCompletedOneIsOnlyFlagged() {

        biller();

        when(jdbc.queryForList(
                any(String.class),
                anyLong(),
                any(),
                any(),
                any(),
                anyLong()
        )).thenReturn(List.of(

                Map.of(
                        "PaymentID", 90L,
                        "Reference", "PAY-LOST",
                        "Amount", new BigDecimal("30.00"),
                        "Status", "Unknown"
                ),

                Map.of(
                        "PaymentID", 91L,
                        "Reference", "PAY-DONE",
                        "Amount", new BigDecimal("40.00"),
                        "Status", "Completed"
                )
        ));

        var result = run(
                new ReconciliationService(jdbc, paymentService),
                "reference,amount,status\n"
        );

        ArgumentCaptor<BillerPaymentResult> captor =
                ArgumentCaptor.forClass(BillerPaymentResult.class);

        verify(paymentService).handleBillerCallback(
                eq("PAY-LOST"),
                captor.capture()
        );

        assertEquals(
                BillerOutcome.FAILED,
                captor.getValue().outcome()
        );

        verify(paymentService, never())
                .handleBillerCallback(eq("PAY-DONE"), any());

        assertEquals(2, result.discrepancies());

        assertEquals(1, result.resolvedUnknown());

        verify(jdbc).update(
                eq(DISCREPANCY_INSERT),
                eq(10L),
                eq("PAY-DONE"),
                eq(91L),
                eq(new BigDecimal("40.00")),
                eq("MISSING"),
                eq("Completed in PayLink but missing from the biller settlement file")
        );
    }

    @Test
    void settlementVocabularyIsMappedOntoPayLinkStatuses() {

        assertEquals(
                "COMPLETED",
                ReconciliationService.canonicalStatus("success")
        );

        assertEquals(
                "COMPLETED",
                ReconciliationService.canonicalStatus("PAID")
        );

        assertEquals(
                "FAILED",
                ReconciliationService.canonicalStatus("refused")
        );

        assertTrue(
                ReconciliationService.statusesAgree("Refunded", "FAILED")
        );

        assertFalse(
                ReconciliationService.statusesAgree("Failed", "COMPLETED")
        );
    }

    @Test
    void matchingSettlementReferenceAmountAndStatusAreAccepted() {

        assertTrue(
                ReconciliationService.settlementMatches(true, true, true)
        );
    }

    @Test
    void unknownSettlementReferenceIsAlwaysFlagged() {

        assertFalse(
                ReconciliationService.settlementMatches(false, false, false)
        );
    }

    // --------------------------------------------------
    // New CSV validation tests
    // --------------------------------------------------

    @Test
    void wrongHeaderIsRejectedBeforeReportCreation() {

        assertInvalidCsv(
                "payment,amount,status\nPAY-1,100,SUCCESS\n"
        );
    }

    @Test
    void missingColumnIsRejectedBeforeReportCreation() {

        assertInvalidCsv(
                "reference,amount,status\nPAY-1,100\n"
        );
    }

    @Test
    void extraColumnIsRejectedBeforeReportCreation() {

        assertInvalidCsv(
                "reference,amount,status\nPAY-1,100,SUCCESS,EXTRA\n"
        );
    }

    @Test
    void invalidDecimalIsRejectedBeforeReportCreation() {

        assertInvalidCsv(
                "reference,amount,status\nPAY-1,ABC,SUCCESS\n"
        );
    }

    @Test
    void blankReferenceIsRejectedBeforeReportCreation() {

        assertInvalidCsv(
                "reference,amount,status\n,100,SUCCESS\n"
        );
    }

    @Test
    void blankAmountIsRejectedBeforeReportCreation() {

        assertInvalidCsv(
                "reference,amount,status\nPAY-1,,SUCCESS\n"
        );
    }

    @Test
    void blankStatusIsRejectedBeforeReportCreation() {

        assertInvalidCsv(
                "reference,amount,status\nPAY-1,100,\n"
        );
    }

    @Test
    void emptyCsvIsRejectedBeforeReportCreation() {

        assertInvalidCsv("");
    }

    @Test
    void quotedReferenceContainingCommaIsParsedCorrectly() {

        biller();

        payment("PAY,COMMA", 100L, "125.00", "Completed");

        var result = run(
                new ReconciliationService(jdbc, paymentService),
                "reference,amount,status\n\"PAY,COMMA\",125.00,SUCCESS\n"
        );

        assertEquals(1, result.matched());

        assertEquals(0, result.discrepancies());

        verify(jdbc).query(
                eq("SELECT PaymentID FROM Payment WHERE Reference=?"),
                any(ResultSetExtractor.class),
                eq("PAY,COMMA")
        );
    }
}
