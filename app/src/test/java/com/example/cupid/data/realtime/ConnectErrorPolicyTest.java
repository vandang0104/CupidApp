package com.example.cupid.data.realtime;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Cách xử lý connect_error của socket theo mã server gửi trong err.message. */
public class ConnectErrorPolicyTest {

    @Test
    public void accountLocked_stopsWithoutRefreshing() {
        assertEquals(ConnectErrorPolicy.LOCKED, ConnectErrorPolicy.of("ACCOUNT_LOCKED", false));
        assertEquals(ConnectErrorPolicy.LOCKED, ConnectErrorPolicy.of("ACCOUNT_LOCKED", true));
    }

    @Test
    public void expiredToken_refreshesOnlyOnce() {
        assertEquals(ConnectErrorPolicy.REFRESH_THEN_RECONNECT, ConnectErrorPolicy.of("TOKEN_EXPIRED", false));
        assertEquals(ConnectErrorPolicy.STOP, ConnectErrorPolicy.of("TOKEN_EXPIRED", true));
    }

    @Test
    public void otherErrors() {
        assertEquals(ConnectErrorPolicy.STOP, ConnectErrorPolicy.of("INVALID_TOKEN", false));
        assertEquals(ConnectErrorPolicy.STOP, ConnectErrorPolicy.of("UNAUTHORIZED", false));
        assertEquals(ConnectErrorPolicy.RETRY, ConnectErrorPolicy.of("xhr poll error", false));
        assertEquals(ConnectErrorPolicy.RETRY, ConnectErrorPolicy.of(null, false));
    }
}
