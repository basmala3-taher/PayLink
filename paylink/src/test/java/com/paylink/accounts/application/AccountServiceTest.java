package com.paylink.accounts.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class AccountServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final AccountService service = new AccountService(jdbc);

    @Test
    void rejectsInvalidPhoneBeforeDatabaseAccess() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register("Sara", "not-a-phone"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void rejectsAnAlreadyRegisteredPhone() {
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("+201000000000")))
                .thenReturn(1);

        assertThrows(IllegalArgumentException.class,
                () -> service.register("Sara", "+201000000000"));
        verify(jdbc).queryForObject(anyString(), eq(Integer.class), eq("+201000000000"));
    }
}
