package com.paylink.billercatalog.api;

import com.paylink.billerintegration.application.BillerPaymentRouter;
import com.paylink.billerintegration.adapter.BillInquiryResult;
import com.paylink.payment.application.port.out.FeeQuote;
import com.paylink.payment.application.port.out.FeeQuotePort;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@RestController @RequestMapping("/api/bill-inquiries")
public class BillInquiryController {
 private final BillerPaymentRouter router; private final FeeQuotePort fees; private final JdbcTemplate jdbc;
 public BillInquiryController(BillerPaymentRouter router,FeeQuotePort fees,JdbcTemplate jdbc){this.router=router;this.fees=fees;this.jdbc=jdbc;}
 public record Request(@NotNull @Positive Long customerId,@NotNull @Positive Long serviceId,@NotBlank String billerCode,@NotBlank String serviceCode,@NotBlank String customerInput){}
 @PostMapping public Map<String,Object> inquire(@Valid @RequestBody Request r){
  Map<String,Object> service=jdbc.queryForMap("SELECT s.ServiceID,s.BillerID,s.MinAmount,s.MaxAmount,b.Name AS BillerName FROM [Service] s JOIN Biller b ON b.BillerID=s.BillerID WHERE s.ServiceID=? AND s.Active=1 AND b.Active=1",r.serviceId());
  String catalogBiller=String.valueOf(service.get("BillerName"));
  if(!catalogBiller.equalsIgnoreCase(r.billerCode())) throw new IllegalArgumentException("Biller does not match selected service");
  BillInquiryResult bill=router.inquireBill(r.billerCode(),r.customerInput(),r.serviceCode());
  BigDecimal amount=bill.amount(); BigDecimal min=(BigDecimal)service.get("MinAmount"),max=(BigDecimal)service.get("MaxAmount");
  if(amount.compareTo(min)<0||amount.compareTo(max)>0) throw new IllegalArgumentException("Bill amount is outside the service amount range");
  FeeQuote quote=fees.quote(r.serviceCode(),amount,r.billerCode(),Instant.now());
  Long inquiryId=jdbc.queryForObject("INSERT INTO BillInquiry(CustomerID,ServiceID,CustomerInput,BillAmount,Fee,TotalAmount,Status,CreatedAt) VALUES(?,?,?,?,?,?, 'QUOTED', SYSUTCDATETIME()); SELECT CAST(SCOPE_IDENTITY() AS BIGINT)",Long.class,r.customerId(),r.serviceId(),r.customerInput(),amount,quote.fee(),quote.totalAmount());
  return Map.of("inquiryId",inquiryId,"billerCode",r.billerCode(),"billReference",bill.billerReference(),"description",bill.description(),"billAmount",amount,"fee",quote.fee(),"totalAmount",quote.totalAmount(),"currency",quote.currency());
 }
}
