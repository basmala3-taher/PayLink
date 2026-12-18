package com.paylink.billerintegration.application;

import com.paylink.billerintegration.adapter.BillerAdapter;
import com.paylink.payment.application.port.out.*;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Routes Payment's stable port to provider adapters. Provider-specific HTTP adapters are registered here. */
@Component
public class BillerPaymentRouter implements BillerPaymentPort {
    private final Map<String, BillerAdapter> adapters;
    private final Map<String, String> referenceToBiller = new ConcurrentHashMap<>();
    private final JdbcTemplate jdbc;

    @Autowired
    public BillerPaymentRouter(List<BillerAdapter> adapterList, JdbcTemplate jdbc) {
        this.adapters = adapterList.stream().collect(Collectors.toMap(
                a -> a.billerCode().toUpperCase(java.util.Locale.ROOT), Function.identity()));
        this.jdbc = jdbc;
    }

    /** Test-friendly constructor; production uses the database-backed constructor above. */
    public BillerPaymentRouter(List<BillerAdapter> adapterList) {
        this.adapters = adapterList.stream().collect(Collectors.toMap(
                a -> a.billerCode().toUpperCase(java.util.Locale.ROOT), Function.identity()));
        this.jdbc = null;
    }
    @Override public BillerPaymentResult submit(BillerPaymentCommand command) {
        BillerAdapter adapter = adapters.get(command.billerCode().toUpperCase());
        if (adapter == null) throw new IllegalArgumentException("Unsupported biller: " + command.billerCode());
        BillerPaymentResult result = adapter.submit(command);
        referenceToBiller.put(command.paymentReference(), command.billerCode().toUpperCase());
        if (result.billerReference() != null) referenceToBiller.put(result.billerReference(), command.billerCode().toUpperCase());
        return result;
    }
    public com.paylink.billerintegration.adapter.BillInquiryResult inquireBill(String billerCode,String customerInput,String serviceCode) {
        BillerAdapter adapter=adapters.get(billerCode.toUpperCase());
        if(adapter==null) throw new IllegalArgumentException("Unsupported biller: "+billerCode);
        return adapter.inquireBill(customerInput,serviceCode);
    }
    @Override public BillerPaymentResult inquire(String billerReference) {
        String biller = referenceToBiller.get(billerReference);
        if (biller == null && jdbc != null) {
            biller = jdbc.query(
                    "SELECT TOP 1 b.Name FROM Payment p "
                            + "JOIN [Service] s ON s.ServiceID=p.ServiceID "
                            + "JOIN Biller b ON b.BillerID=s.BillerID "
                            + "WHERE p.Reference=? OR p.BillerReference=?",
                    rs -> rs.next() ? rs.getString(1).toUpperCase(java.util.Locale.ROOT) : null,
                    billerReference, billerReference);
        }
        if (biller == null) throw new IllegalArgumentException("Unknown biller reference: " + billerReference);
        BillerAdapter adapter = adapters.get(biller);
        if (adapter == null) throw new IllegalArgumentException("No adapter configured for biller: " + biller);
        return adapter.inquire(billerReference);
    }
}
