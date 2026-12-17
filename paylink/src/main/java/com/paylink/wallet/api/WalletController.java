package com.paylink.wallet.api;
import com.paylink.wallet.application.WalletService;
import jakarta.validation.Valid; import jakarta.validation.constraints.DecimalMin; import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*; import java.math.BigDecimal; import java.util.List; import java.util.Map;
@RestController @RequestMapping("/api/wallets")
public class WalletController {
 private final WalletService service; public WalletController(WalletService service){this.service=service;}
 public record TopUpRequest(@DecimalMin("0.01") BigDecimal amount,@NotBlank String reference){}
 @GetMapping("/{customerId}/balance") public WalletService.Balance balance(@PathVariable Long customerId){return service.getBalance(customerId);}
 @GetMapping("/{customerId}/ledger") public List<Map<String,Object>> ledger(@PathVariable Long customerId){return service.history(customerId);}
 @PostMapping("/{customerId}/top-ups") @ResponseStatus(HttpStatus.CREATED) public Map<String,String> topUp(@PathVariable Long customerId,@Valid @RequestBody TopUpRequest r){service.topUp(customerId,r.amount(),r.reference());return Map.of("status","ACCEPTED");}
}
