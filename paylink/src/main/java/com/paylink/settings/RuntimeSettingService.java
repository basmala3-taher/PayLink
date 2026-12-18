package com.paylink.settings;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Map;

@Service
public class RuntimeSettingService {
    private final JdbcTemplate jdbc;
    public RuntimeSettingService(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public String get(String key, String fallback) {
        try { return jdbc.queryForObject("SELECT SettingValue FROM SystemSetting WHERE SettingKey=?", String.class, key); }
        catch (Exception ignored) { return fallback; }
    }
    public BigDecimal decimal(String key, BigDecimal fallback) {
        try { return new BigDecimal(get(key, fallback.toPlainString())); }
        catch (RuntimeException ex) { return fallback; }
    }
    @Transactional
    public Map<String,String> update(String key, String value, String actor) {
        int changed=jdbc.update("UPDATE SystemSetting SET SettingValue=?,UpdatedAt=SYSUTCDATETIME(),UpdatedBy=? WHERE SettingKey=?", value, actor, key);
        if (changed==0) throw new IllegalArgumentException("Unknown setting key: " + key);
        jdbc.update("INSERT INTO AuditLog(PaymentID,CustomerID,Action,PerformedBy,Timestamp,Reason) VALUES(NULL,NULL,?,?,SYSUTCDATETIME(),?)", "SETTING_UPDATED:"+key, actor, "Value changed to: "+value);
        return Map.of("key",key,"value",value);
    }
}
