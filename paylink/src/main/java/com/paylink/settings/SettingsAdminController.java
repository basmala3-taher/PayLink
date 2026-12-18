package com.paylink.settings;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/settings")
public class SettingsAdminController {
    private static final java.util.Set<String> ALLOWED = java.util.Set.of(
        "fee.utility-fixed","fee.mobile-rate","fee.mobile-minimum","fee.internet-up-to-200","fee.internet-above-200",
        "fee.promotion-biller","fee.promotion-start","fee.promotion-end",
        "limit.minimum-amount","limit.maximum-amount","limit.basic-daily","limit.verified-daily");
    private final RuntimeSettingService settings;
    public SettingsAdminController(RuntimeSettingService settings) { this.settings=settings; }
    public record UpdateRequest(@NotBlank String value, @NotBlank String performedBy) {}
    @GetMapping public Map<String,String> get(@RequestParam String key) {
        validateKey(key);
        return Map.of("key",key,"value",settings.get(key,""));
    }
    @PutMapping("/{key}") public Map<String,String> update(@PathVariable String key,@Valid @RequestBody UpdateRequest request) {
        validateKey(key);
        validateValue(key,request.value());
        return settings.update(key,request.value(),request.performedBy());
    }
    private void validateKey(String key) {
        if(!ALLOWED.contains(key)) throw new IllegalArgumentException("Unsupported setting");
    }
    private void validateValue(String key,String value) {
        if(key.endsWith("start") || key.endsWith("end")) {
            try { LocalDate.parse(value); } catch (RuntimeException ex) { throw new IllegalArgumentException("Promotion dates must use YYYY-MM-DD"); }
            return;
        }
        if(key.endsWith("biller")) return;
        try {
            java.math.BigDecimal number=new java.math.BigDecimal(value);
            if(number.signum()<0 || (key.startsWith("limit.") && number.signum()==0))
                throw new IllegalArgumentException("Fee values must be non-negative and payment limits must be positive");
        } catch(NumberFormatException ex) { throw new IllegalArgumentException("A numeric setting value is required"); }
    }
}
