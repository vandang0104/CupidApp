package com.example.cupid.data.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.cupid.data.model.DiscoverResponse;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.model.OtpSentResponse;
import com.example.cupid.data.model.PreferencesModel;
import com.example.cupid.data.model.PreferencesRequest;
import com.example.cupid.data.model.UpdateProfileRequest;
import com.example.cupid.data.model.UserProfileResponse;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Đối chiếu model với định dạng JSON trong tài liệu API. */
public class ApiContractTest {

    private final Gson gson = new GsonBuilder().registerTypeAdapterFactory(new KeepNullsFactory()).create();

    @Test
    public void authResponse() {
        LoginResponse auth = gson.fromJson("{\"user\":{\"id\":\"u1\",\"email\":\"a@b.vn\",\"username\":\"cupid_1\","
                + "\"displayName\":\"Linh\"},\"accessToken\":\"a\",\"accessTokenExpiresIn\":900,"
                + "\"refreshToken\":\"r\",\"onboardingCompleted\":false}", LoginResponse.class);
        assertEquals("a", auth.getAccessToken());
        assertEquals("r", auth.getRefreshToken());
        assertFalse(auth.isOnboardingCompleted());
        assertEquals("Linh", auth.getUser().getDisplayName());
    }

    @Test
    public void otpSent() {
        OtpSentResponse sent = gson.fromJson("{\"expiresIn\":300,\"resendAfter\":45}", OtpSentResponse.class);
        assertEquals(45, sent.getResendAfter());
    }

    @Test
    public void meWithEmptyProfile() {
        UserProfileResponse me = gson.fromJson("{\"id\":\"u1\",\"email\":\"a@b.vn\",\"username\":\"cupid_1\","
                + "\"displayName\":\"Linh\",\"birthDate\":null,\"age\":null,\"gender\":null,\"bio\":null,"
                + "\"heightCm\":null,\"city\":null,\"location\":null,\"photos\":[],\"interests\":[],"
                + "\"onboardingCompleted\":false}", UserProfileResponse.class);
        assertNull(me.getAge());
        assertNull(me.getCity());
        assertFalse(me.getOnboardingCompleted());
    }

    @Test
    public void discoverCard() {
        DiscoverResponse page = gson.fromJson("{\"preferences\":{\"minAge\":23,\"maxAge\":30,\"maxDistanceKm\":15},"
                + "\"items\":[{\"id\":\"u2\",\"displayName\":\"Thảo Linh\",\"age\":25,\"gender\":\"FEMALE\","
                + "\"bio\":null,\"heightCm\":null,\"city\":{\"id\":1,\"name\":\"Hà Nội\"},\"distanceKm\":null,"
                + "\"compatibility\":82,\"photos\":[{\"id\":\"p2\",\"url\":\"u2\",\"position\":1,\"isMain\":false},"
                + "{\"id\":\"p1\",\"url\":\"u1\",\"position\":0,\"isMain\":true}],"
                + "\"interests\":[{\"id\":3,\"name\":\"Cà phê\",\"icon\":null,\"isCommon\":true}]}],\"hasMore\":true}",
                DiscoverResponse.class);
        assertEquals(15, page.getPreferences().getMaxDistanceKm());
        assertTrue(page.isHasMore());
        DiscoverResponse.UserProfile card = page.getItems().get(0);
        assertNull("distanceKm null không được thành 0", card.getDistanceKm());
        assertEquals("u1", card.getMainPhotoUrl());
        assertEquals("Hà Nội", card.getCity().getName());
        assertTrue(card.getInterests().get(0).isCommon());
    }

    @Test
    public void preferencesResponse_keepsNoHeightFilterAsNull() {
        PreferencesModel preferences = gson.fromJson("{\"minAge\":23,\"maxAge\":30,\"minHeightCm\":null,"
                + "\"maxHeightCm\":null,\"maxDistanceKm\":15,\"interestedIn\":[\"MALE\"],\"interests\":[]}",
                PreferencesModel.class);
        assertNull(preferences.getMinHeightCm());
        assertEquals(Collections.singletonList("MALE"), preferences.getInterestedIn());
    }

    @Test
    public void preferencesRequest_sendsEveryFieldEvenNullHeight() {
        JsonObject json = gson.toJsonTree(new PreferencesRequest(23, 30, null, null, 15,
                Collections.singletonList("FEMALE"), Arrays.asList(1, 2))).getAsJsonObject();
        String body = gson.toJson(new PreferencesRequest(23, 30, null, null, 15,
                Collections.singletonList("FEMALE"), Arrays.asList(1, 2)));
        assertTrue(body, body.contains("\"minHeightCm\":null"));
        assertTrue(body, body.contains("\"maxHeightCm\":null"));
        assertTrue(body, body.contains("\"interestedIn\":[\"FEMALE\"]"));
        assertTrue(body, body.contains("\"interestIds\":[1,2]"));
        assertEquals(23, json.get("minAge").getAsInt());
    }

    @Test
    public void profilePatch_sendsOnlyChangedFields() {
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setCityId(7);
        assertEquals("{\"cityId\":7}", gson.toJson(request));
    }

    @Test
    public void errorBody_otpInvalid() {
        ApiError error = ApiError.parse(400, "{\"error\":{\"code\":\"OTP_INVALID\",\"message\":\"Mã không đúng\","
                + "\"details\":{\"attemptsLeft\":2}}}");
        assertTrue(error.is("OTP_INVALID"));
        assertEquals("Mã không đúng", error.getMessage());
        assertEquals(Integer.valueOf(2), error.detailInt("attemptsLeft"));
        assertNull(error.detailInt("retryAfter"));
    }

    @Test
    public void errorBody_validationPointsAtField() {
        ApiError error = ApiError.parse(400, "{\"error\":{\"code\":\"VALIDATION_ERROR\",\"message\":\"Dữ liệu gửi lên "
                + "không hợp lệ\",\"details\":[{\"field\":\"password\",\"message\":\"Mật khẩu cần có chữ hoa\"}]}}");
        assertEquals("Mật khẩu cần có chữ hoa", error.getMessage());
        assertEquals("Mật khẩu cần có chữ hoa", error.fieldMessage("password"));
        assertNull(error.fieldMessage("fullName"));
    }

    @Test
    public void errorBody_unexpectedFormatStillGivesAMessage() {
        ApiError error = ApiError.parse(502, "<html>Bad gateway</html>");
        assertEquals(ApiError.UNKNOWN, error.getCode());
        assertFalse(error.getMessage().isEmpty());
        assertEquals(ApiError.UNKNOWN, ApiError.parse(500, null).getCode());
    }
}
