package com.example.cupid.call;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.api.KeepNullsFactory;
import com.example.cupid.data.model.CallInfo;
import com.example.cupid.data.model.CallResponse;
import com.example.cupid.data.model.ZegoRoom;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import org.junit.Test;

/** Đối chiếu model và cách hiển thị với hợp đồng cuộc gọi (android-video-call.md). */
public class CallContractTest {

    private final Gson gson = new GsonBuilder().registerTypeAdapterFactory(new KeepNullsFactory()).create();

    private static final String CALL = "{\"id\":\"c1\",\"type\":\"VIDEO\",\"status\":\"RINGING\","
            + "\"callerId\":\"a\",\"calleeId\":\"b\",\"createdAt\":\"2026-12-11T13:00:00.000Z\","
            + "\"acceptedAt\":null,\"endedAt\":null,\"endedReason\":null,";

    @Test
    public void createResponseWithZego() {
        CallResponse response = gson.fromJson("{\"call\":" + CALL
                + "\"peer\":{\"id\":\"b\",\"displayName\":\"Linh\",\"photos\":[]}},"
                + "\"zego\":{\"appId\":766368625,\"token\":\"04abc\",\"roomId\":\"call_c1\","
                + "\"userId\":\"a\",\"userName\":\"An\",\"expiresIn\":3600}}", CallResponse.class);
        CallInfo call = response.getCall();
        assertEquals("c1", call.getId());
        assertTrue(call.isRinging());
        assertTrue(call.isVideo());
        assertEquals("Linh", call.getPeerName());
        // Peer là người nhận nên mình là người gọi.
        assertFalse(call.isIncomingFor(null));
        ZegoRoom zego = response.getZego();
        assertEquals(766368625L, zego.getAppId());
        assertEquals("04abc", zego.getToken());
        assertEquals("call_c1", zego.getRoomId());
        assertEquals("a", zego.getUserId());
    }

    @Test
    public void incomingSeenFromCallee() {
        CallInfo call = gson.fromJson(CALL + "\"peer\":{\"id\":\"a\",\"displayName\":\"An\"}}", CallInfo.class);
        assertTrue(call.isIncomingFor(null));
    }

    @Test
    public void nullPeerFallsBackToMyId() {
        CallInfo call = gson.fromJson(CALL + "\"peer\":null}", CallInfo.class);
        assertNull(call.getPeerName());
        assertTrue(call.isIncomingFor("b"));
        assertFalse(call.isIncomingFor("a"));
        assertFalse(call.isIncomingFor(null));
    }

    @Test
    public void audioType() {
        CallInfo call = gson.fromJson(CALL.replace("VIDEO", "AUDIO") + "\"peer\":null}", CallInfo.class);
        assertFalse(call.isVideo());
    }

    @Test
    public void noCurrentCall() {
        CallResponse response = gson.fromJson("{\"call\":null}", CallResponse.class);
        assertNull(response.getCall());
        assertNull(response.getZego());
    }

    @Test
    public void errorMessages() {
        assertEquals(Integer.valueOf(R.string.call_error_not_allowed), CallMessages.forError("CHAT_NOT_ALLOWED"));
        assertEquals(Integer.valueOf(R.string.call_error_busy), CallMessages.forError("USER_BUSY"));
        assertEquals(Integer.valueOf(R.string.call_error_not_configured),
                CallMessages.forError("CALL_NOT_CONFIGURED"));
        assertEquals(Integer.valueOf(R.string.call_finished), CallMessages.forError("CALL_STATE_INVALID"));
        assertNull(CallMessages.forError("VALIDATION_ERROR"));
    }

    @Test
    public void callGone() {
        assertTrue(CallMessages.isCallGone(ApiError.parse(409,
                "{\"error\":{\"code\":\"CALL_STATE_INVALID\",\"message\":\"x\",\"details\":{\"status\":\"CANCELLED\"}}}")));
        assertTrue(CallMessages.isCallGone(ApiError.parse(404,
                "{\"error\":{\"code\":\"CALL_NOT_FOUND\",\"message\":\"x\"}}")));
        assertFalse(CallMessages.isCallGone(ApiError.network()));
    }

    @Test
    public void endedReasons() {
        assertEquals(R.string.call_peer_hung_up, CallMessages.forEndedReason("HANGUP"));
        assertEquals(R.string.call_peer_disconnected, CallMessages.forEndedReason("DISCONNECTED"));
        assertEquals(R.string.call_finished, CallMessages.forEndedReason("BLOCKED"));
        assertEquals(R.string.call_finished, CallMessages.forEndedReason(null));
    }
}
