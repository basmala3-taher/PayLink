
package com.paylink.reconciliation.application;

import com.paylink.payment.application.PaymentService;
import com.paylink.payment.application.port.out.BillerOutcome;
import com.paylink.payment.application.port.out.BillerPaymentResult;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Nightly reconciliation of PayLink's payments against a biller's settlement file.
 *
 * Every settlement row is compared with its PayLink payment.
 * Differences are recorded in ReconciliationDiscrepancy.
 *
 * Unknown payments can be resolved using the biller's settlement status.
 * Missing payments are handled after the grace period.
 */
@Service
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private static final Set<String> BILLER_SUCCESS =
            Set.of("COMPLETED", "SUCCESS", "PAID");

    private static final Set<String> BILLER_FAILURE =
            Set.of("FAILED", "REFUSED", "REJECTED");

    private static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");

    static final long GRACE_MINUTES = 30;

    private final JdbcTemplate jdbc;
    private final PaymentService paymentService;

    public record Result(
            long reportId,
            int matched,
            int discrepancies,
            int resolvedUnknown
    ) {
    }

    private record SettlementRow(
            String reference,
            BigDecimal amount,
            String status
    ) {
    }

    @Autowired
    public ReconciliationService(
            JdbcTemplate jdbc,
            PaymentService paymentService
    ) {
        this.jdbc = jdbc;
        this.paymentService = paymentService;
    }

    /** Test-friendly constructor: Unknown payments are reported but not resolved. */
    public ReconciliationService(JdbcTemplate jdbc) {
        this(jdbc, null);
    }

    /*
     * Parse and validate the complete CSV before creating a report.
     * This prevents malformed files from leaving Pending reports.
     */
    public Result importSettlement(
            String billerCode,
            LocalDate reportDate,
            InputStream input
    ) {

        if (billerCode == null || billerCode.isBlank()) {
            throw new IllegalArgumentException("Biller code is required");
        }

        if (reportDate == null) {
            throw new IllegalArgumentException("Report date is required");
        }

        if (input == null) {
            throw new IllegalArgumentException("CSV file is required");
        }

        // Validate the complete file before touching the database.
        List<SettlementRow> rows = parseSettlement(input);

        Long billerId = jdbc.queryForObject(
                "SELECT BillerID FROM Biller WHERE UPPER(Name)=UPPER(?)",
                Long.class,
                billerCode
        );

        Long reportId = jdbc.queryForObject(
                "INSERT INTO ReconciliationReport(BillerID,ReportDate,Status,GeneratedAt) "
                        + "VALUES(?,?, 'Pending', SYSUTCDATETIME()); "
                        + "SELECT CAST(SCOPE_IDENTITY() AS BIGINT)",
                Long.class,
                billerId,
                reportDate
        );

        int matched = 0;
        int discrepancies = 0;
        int resolved = 0;

        // Compare each validated settlement row with PayLink.
        for (SettlementRow row : rows) {

            String ref = row.reference();
            BigDecimal amount = row.amount();
            String status = row.status();

            Long paymentId = jdbc.query(
                    "SELECT PaymentID FROM Payment WHERE Reference=?",
                    rs -> rs.next() ? rs.getLong(1) : null,
                    ref
            );

            Outcome outcome = compare(
                    paymentId,
                    ref,
                    amount,
                    status
            );

            jdbc.update(
                    "INSERT INTO SettlementRecord"
                            + "(ReportID,PaymentID,BillerReference,Amount,SettlementStatus) "
                            + "VALUES(?,?,?,?,?)",
                    reportId,
                    paymentId,
                    ref,
                    amount,
                    settlementRecordStatus(outcome)
            );

            if (outcome.resolved()) {
                resolved++;
            }

            if (outcome.discrepancyReason() == null) {
                matched++;
            } else {
                discrepancies++;

                flag(
                        reportId,
                        ref,
                        paymentId,
                        amount,
                        status,
                        outcome.discrepancyReason()
                );
            }
        }

        // Reverse direction: payments PayLink knows about that the biller did not list.
        LocalDateTime dayStart = reportDate
                .atStartOfDay(CAIRO)
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();

        LocalDateTime dayEnd = dayStart.plusDays(1);

        LocalDateTime graceCutoff = LocalDateTime.now(ZoneOffset.UTC)
                .minusMinutes(GRACE_MINUTES);

        List<Map<String, Object>> missing = jdbc.queryForList(
                "SELECT p.PaymentID, p.Reference, p.Amount, p.Status FROM Payment p "
                        + "JOIN [Service] s ON s.ServiceID=p.ServiceID "
                        + "WHERE s.BillerID=? AND p.Status IN ('Completed','Unknown') "
                        + "AND p.CreatedAt>=? AND p.CreatedAt<? AND p.CreatedAt<? "
                        + "AND p.Reference NOT IN "
                        + "(SELECT BillerReference FROM SettlementRecord WHERE ReportID=?)",
                billerId,
                dayStart,
                dayEnd,
                graceCutoff,
                reportId
        );

        for (Map<String, Object> row : missing) {

            long paymentId = ((Number) row.get("PaymentID")).longValue();

            String ref = String.valueOf(row.get("Reference"));

            BigDecimal amount = (BigDecimal) row.get("Amount");

            String localStatus = String.valueOf(row.get("Status"));

            String reason;

            if ("Unknown".equalsIgnoreCase(localStatus)) {

                String failure = resolveUnknown(
                        ref,
                        BillerOutcome.FAILED,
                        "NOT_IN_SETTLEMENT",
                        "Reconciliation found no payment at the biller"
                );

                if (failure == null) {
                    resolved++;

                    reason = "Unknown payment is missing from the settlement file; "
                            + "resolved to Failed";
                } else {
                    reason = "Unknown payment is missing from the settlement file; "
                            + failure;
                }

            } else {

                reason = "Completed in PayLink but missing from the biller settlement file";
            }

            discrepancies++;

            flag(
                    reportId,
                    ref,
                    paymentId,
                    amount,
                    "MISSING",
                    reason
            );
        }

        jdbc.update(
                "UPDATE ReconciliationReport SET Status=? WHERE ReportID=?",
                discrepancies == 0 ? "Matched" : "Mismatch",
                reportId
        );

        return new Result(
                reportId,
                matched,
                discrepancies,
                resolved
        );
    }

    /**
     * Reads and validates the settlement CSV.
     * Expected header: reference,amount,status
     */
    private List<SettlementRow> parseSettlement(InputStream input) {

        List<SettlementRow> rows = new ArrayList<>();

        CSVFormat format = CSVFormat.RFC4180.builder()
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .get();

        try (
                Reader reader = new InputStreamReader(
                        input,
                        StandardCharsets.UTF_8
                );

                CSVParser parser = format.parse(reader)
        ) {

            var iterator = parser.iterator();

            if (!iterator.hasNext()) {
                throw new IllegalArgumentException("CSV file is empty");
            }

            CSVRecord header = iterator.next();

            if (header.size() > 0) {

                String firstHeader = header.get(0);

                // Handle UTF-8 BOM if the file was saved with one.
                if (!firstHeader.isEmpty()
                        && firstHeader.charAt(0) == '\uFEFF') {

                    firstHeader = firstHeader.substring(1);
                }

                if (header.size() != 3
                        || !"reference".equalsIgnoreCase(firstHeader.trim())
                        || !"amount".equalsIgnoreCase(header.get(1).trim())
                        || !"status".equalsIgnoreCase(header.get(2).trim())) {

                    throw new IllegalArgumentException(
                            "CSV header must be reference,amount,status"
                    );
                }
            }

            while (iterator.hasNext()) {

                CSVRecord record = iterator.next();

                if (record.size() != 3) {
                    throw new IllegalArgumentException(
                            "Every CSV row must contain exactly 3 columns"
                    );
                }

                String reference = record.get(0).trim();

                String amountText = record.get(1).trim();

                String status = record.get(2)
                        .trim()
                        .toUpperCase(Locale.ROOT);

                if (reference.isBlank()
                        || amountText.isBlank()
                        || status.isBlank()) {

                    throw new IllegalArgumentException(
                            "Reference, amount, and status are required"
                    );
                }

                BigDecimal amount;

                try {
                    amount = new BigDecimal(amountText);
                } catch (NumberFormatException e) {

                    throw new IllegalArgumentException(
                            "Invalid amount: " + amountText
                    );
                }

                rows.add(
                        new SettlementRow(
                                reference,
                                amount,
                                status
                        )
                );
            }

            return List.copyOf(rows);

        } catch (UncheckedIOException e) {

            throw new IllegalArgumentException(
                    "Could not read settlement CSV",
                    e
            );

        } catch (IOException e) {

            throw new IllegalArgumentException(
                    "Could not read settlement CSV: " + e.getMessage(),
                    e
            );
        }
    }

    record Outcome(String discrepancyReason, boolean resolved) {
    }

    static String settlementRecordStatus(Outcome outcome) {

        if (outcome.discrepancyReason() == null) {
            return "Matched";
        }

        return outcome.discrepancyReason().startsWith("Amount mismatch")
                ? "AmountMismatch"
                : "Unmatched";
    }

    private Outcome compare(
            Long paymentId,
            String ref,
            BigDecimal amount,
            String settlementStatus
    ) {

        if (paymentId == null) {
            return new Outcome("Unknown payment reference", false);
        }

        Map<String, Object> payment = jdbc.queryForMap(
                "SELECT Amount, Status FROM Payment WHERE PaymentID=?",
                paymentId
        );

        BigDecimal localAmount = (BigDecimal) payment.get("Amount");

        String localStatus = String.valueOf(payment.get("Status"));

        if (localAmount == null || localAmount.compareTo(amount) != 0) {

            return new Outcome(
                    "Amount mismatch: PayLink has "
                            + localAmount
                            + ", biller reports "
                            + amount,
                    false
            );
        }

        String canonical = canonicalStatus(settlementStatus);

        if ("Unknown".equalsIgnoreCase(localStatus)) {

            BillerOutcome outcome =
                    "COMPLETED".equals(canonical)
                            ? BillerOutcome.SUCCESS
                            : "FAILED".equals(canonical)
                            ? BillerOutcome.FAILED
                            : null;

            if (outcome == null) {

                return new Outcome(
                        "Settlement status "
                                + settlementStatus
                                + " cannot resolve an Unknown payment",
                        false
                );
            }

            String failure = resolveUnknown(
                    ref,
                    outcome,
                    "SETTLEMENT_" + canonical,
                    "Resolved from the settlement file"
            );

            return new Outcome(
                    failure,
                    failure == null
            );
        }

        if (!statusesAgree(localStatus, canonical)) {

            return new Outcome(
                    "Status mismatch: PayLink has "
                            + localStatus
                            + ", biller reports "
                            + settlementStatus,
                    false
            );
        }

        return new Outcome(null, false);
    }

    /** Returns null when the Unknown payment was resolved. */
    private String resolveUnknown(
            String reference,
            BillerOutcome outcome,
            String code,
            String message
    ) {

        if (paymentService == null) {
            return "no payment service available to resolve it";
        }

        try {

            paymentService.handleBillerCallback(
                    reference,
                    new BillerPaymentResult(
                            outcome,
                            null,
                            code,
                            message
                    )
            );

            return null;

        } catch (RuntimeException e) {

            log.error(
                    "Reconciliation could not resolve Unknown payment {}",
                    reference,
                    e
            );

            return "could not be resolved automatically: " + e.getMessage();
        }
    }

    private void flag(
            Long reportId,
            String ref,
            Long paymentId,
            BigDecimal amount,
            String status,
            String reason
    ) {

        jdbc.update(
                "INSERT INTO ReconciliationDiscrepancy"
                        + "(ReportID,BillerReference,ExpectedPaymentID,"
                        + "ReportedAmount,ReportedStatus,Reason) "
                        + "VALUES(?,?,?,?,?,?)",
                reportId,
                ref,
                paymentId,
                amount,
                status,
                reason
        );
    }

    /** Maps the biller's vocabulary onto PayLink's statuses. */
    static String canonicalStatus(String settlementStatus) {

        String s = settlementStatus == null
                ? ""
                : settlementStatus.trim().toUpperCase(Locale.ROOT);

        if (BILLER_SUCCESS.contains(s)) {
            return "COMPLETED";
        }

        if (BILLER_FAILURE.contains(s)) {
            return "FAILED";
        }

        return s;
    }

    /** A Refunded or Failed payment agrees with a biller that says it did not take payment. */
    static boolean statusesAgree(
            String payLinkStatus,
            String canonicalBillerStatus
    ) {

        String local = payLinkStatus == null
                ? ""
                : payLinkStatus.toUpperCase(Locale.ROOT);

        if ("COMPLETED".equals(canonicalBillerStatus)) {
            return "COMPLETED".equals(local);
        }

        if ("FAILED".equals(canonicalBillerStatus)) {

            return "FAILED".equals(local)
                    || "REFUNDED".equals(local)
                    || "REJECTED".equals(local);
        }

        return local.equals(canonicalBillerStatus);
    }

    static boolean settlementMatches(
            boolean paymentFound,
            boolean amountMatches,
            boolean statusMatches
    ) {

        return paymentFound && amountMatches && statusMatches;
    }

    public List<Map<String, Object>> discrepancies(long reportId) {

        return jdbc.queryForList(
                "SELECT * FROM ReconciliationDiscrepancy "
                        + "WHERE ReportID=? ORDER BY DiscrepancyID",
                reportId
        );
    }
}
