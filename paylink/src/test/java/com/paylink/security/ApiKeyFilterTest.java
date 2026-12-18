package com.paylink.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiKeyFilterTest {

    private final ApiKeyFilter filter = new ApiKeyFilter("staff-key", "callback-secret");

    private MockHttpServletResponse call(ApiKeyFilter f, String method, String path, String header, String value)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        if (header != null) {
            request.addHeader(header, value);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        f.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void adminEndpointWithoutKeyIsRejected() throws Exception {
        assertEquals(401, call(filter, "PUT", "/api/admin/settings/fee.utility-fixed", null, null).getStatus());
    }

    @Test
    void adminEndpointWithWrongKeyIsRejected() throws Exception {
        assertEquals(401, call(filter, "GET", "/api/admin/settings", "X-Api-Key", "nope").getStatus());
    }

    @Test
    void adminEndpointWithCorrectKeyPasses() throws Exception {
        assertEquals(200, call(filter, "GET", "/api/admin/settings", "X-Api-Key", "staff-key").getStatus());
    }

    @Test
    void supportActionsAreProtected() throws Exception {
        assertEquals(401, call(filter, "PATCH", "/api/accounts/5/block", null, null).getStatus());
        assertEquals(401, call(filter, "POST", "/api/accounts/5/verify", null, null).getStatus());
        assertEquals(401, call(filter, "GET", "/api/v1/payments/PAY-1/history", null, null).getStatus());
        assertEquals(401, call(filter, "POST", "/api/reconciliation/settlements", null, null).getStatus());
        assertEquals(401, call(filter, "POST", "/api/billers", null, null).getStatus());
    }

    @Test
    void customerEndpointsStayOpen() throws Exception {
        assertEquals(200, call(filter, "GET", "/api/billers", null, null).getStatus());
        assertEquals(200, call(filter, "POST", "/api/v1/payments", null, null).getStatus());
        assertEquals(200, call(filter, "GET", "/api/v1/payments/PAY-1", null, null).getStatus());
        assertEquals(200, call(filter, "GET", "/api/wallets/5/balance", null, null).getStatus());
    }

    @Test
    void callbackNeedsTheCallbackSecretNotTheStaffKey() throws Exception {
        String path = "/api/v1/payments/PAY-1/callback";
        assertEquals(401, call(filter, "POST", path, null, null).getStatus());
        assertEquals(401, call(filter, "POST", path, "X-Api-Key", "staff-key").getStatus());
        assertEquals(200, call(filter, "POST", path, "X-Callback-Secret", "callback-secret").getStatus());
    }

    @Test
    void blankSecretsSwitchTheRulesOff() throws Exception {
        ApiKeyFilter open = new ApiKeyFilter("", "");
        assertEquals(200, call(open, "PUT", "/api/admin/settings/x", null, null).getStatus());
        assertEquals(200, call(open, "POST", "/api/v1/payments/PAY-1/callback", null, null).getStatus());
    }
}
