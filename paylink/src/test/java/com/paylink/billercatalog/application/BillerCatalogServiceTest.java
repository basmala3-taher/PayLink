package com.paylink.billercatalog.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class BillerCatalogServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final BillerCatalogService service = new BillerCatalogService(jdbc);

    @Test
    void createsBillerAndWritesAnAdminAuditRecord() {
        when(jdbc.queryForObject(anyString(), eq(Long.class), eq("NewCo"), eq("UTILITY"), eq("REST/JSON")))
                .thenReturn(9L);

        assertEquals(9L, service.createBiller("NewCo", "UTILITY", "REST/JSON"));
        verify(jdbc).update(contains("INSERT INTO AuditLog"), eq("BILLER_CREATED"),
                eq("ADMIN_API"), eq("Biller 9 created"));
    }

    @Test
    void rejectsInvalidServiceAmountRangeBeforeDatabaseAccess() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createService(1L, "Water", new BigDecimal("10.00"),
                        new BigDecimal("5.00")));
        verifyNoInteractions(jdbc);
    }
}
