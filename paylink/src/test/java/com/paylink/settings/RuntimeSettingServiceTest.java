package com.paylink.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class RuntimeSettingServiceTest {

    @Test
    void readsPersistedRuntimeSetting() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(anyString(), eq(String.class), eq("fee.utility-fixed")))
                .thenReturn("3.00");

        assertEquals("3.00", new RuntimeSettingService(jdbc)
                .get("fee.utility-fixed", "2.50"));
    }
}
