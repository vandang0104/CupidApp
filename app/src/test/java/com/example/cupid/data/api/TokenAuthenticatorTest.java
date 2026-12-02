package com.example.cupid.data.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.Nullable;

import com.example.cupid.data.local.TokenStore;
import com.example.cupid.data.model.LoginRequest;
import com.example.cupid.data.model.PreferencesModel;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Luồng hết hạn access token, chạy trên máy chủ giả. */
public class TokenAuthenticatorTest {

    private static final String EXPIRED =
            "{\"error\":{\"code\":\"TOKEN_EXPIRED\",\"message\":\"Token đã hết hạn\"}}";
    private static final String PAIR =
            "{\"accessToken\":\"new-access\",\"accessTokenExpiresIn\":900,\"refreshToken\":\"new-refresh\"}";
    private static final String PREFERENCES = "{\"minAge\":23,\"maxAge\":30,\"minHeightCm\":null,"
            + "\"maxHeightCm\":null,\"maxDistanceKm\":15,\"interestedIn\":[\"FEMALE\"],\"interests\":[]}";

    private MockWebServer server;
    private FakeTokens tokens;
    private AtomicInteger expiredCount;
    private List<String> lockedReasons;
    private ApiService api;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        tokens = new FakeTokens("old-access", "old-refresh");
        expiredCount = new AtomicInteger();
        lockedReasons = new ArrayList<>();
        AccountLock.reset();
        ApiService refreshService = service(new OkHttpClient());
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header("Authorization", "Bearer " + tokens.getAuthToken()).build()))
                .authenticator(new TokenAuthenticator(tokens, refreshService, expiredCount::incrementAndGet,
                        lockedReasons::add))
                .build();
        api = service(client);
    }

    private ApiService service(OkHttpClient client) {
        return new Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
        AccountLock.reset();
    }

    @Test
    public void refreshRejectedAsAccountLocked_endsSessionAsLockedWithoutRetrying() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setResponseCode(403).setBody("{\"error\":{\"code\":\"ACCOUNT_LOCKED\","
                + "\"message\":\"Tài khoản đã bị khóa\",\"details\":{\"reason\":\"Spam\"}}}"));

        Response<PreferencesModel> response = api.getPreferences().execute();

        assertEquals(401, response.code());
        assertEquals(2, server.getRequestCount()); // gọi /auth/refresh đúng một lần, không gửi lại request
        assertEquals(Collections.singletonList("Spam"), lockedReasons);
        assertEquals(0, expiredCount.get());
        assertNull(tokens.getAuthToken());
        assertNull(tokens.getRefreshToken());
    }

    @Test
    public void expiredToken_refreshesSavesNewPairAndRetries() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setBody(PAIR));
        server.enqueue(new MockResponse().setBody(PREFERENCES));

        Response<PreferencesModel> response = api.getPreferences().execute();

        assertTrue(response.isSuccessful());
        assertEquals("new-access", tokens.getAuthToken());
        assertEquals("new-refresh", tokens.getRefreshToken());
        assertEquals(0, expiredCount.get());

        server.takeRequest();
        RecordedRequest refresh = server.takeRequest();
        assertEquals("/api/v1/auth/refresh", refresh.getPath());
        assertEquals("{\"refreshToken\":\"old-refresh\"}", refresh.getBody().readUtf8());
        assertEquals("Bearer new-access", server.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void refreshTokenRevoked_endsSession() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"error\":{\"code\":\"INVALID_REFRESH_TOKEN\",\"message\":\"x\"}}"));

        Response<PreferencesModel> response = api.getPreferences().execute();

        assertEquals(401, response.code());
        assertEquals(1, expiredCount.get());
    }

    @Test
    public void serverErrorDuringRefresh_keepsSession() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setResponseCode(500));

        Response<PreferencesModel> response = api.getPreferences().execute();

        assertFalse(response.isSuccessful());
        assertEquals(0, expiredCount.get());
        assertEquals("old-refresh", tokens.getRefreshToken());
    }

    @Test
    public void stillUnauthorizedAfterRetry_doesNotLoop() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));
        server.enqueue(new MockResponse().setBody(PAIR));
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));

        Response<PreferencesModel> response = api.getPreferences().execute();

        assertEquals(401, response.code());
        assertEquals(3, server.getRequestCount());
    }

    @Test
    public void requestWithoutToken_isNotRefreshed() throws Exception {
        OkHttpClient client = new OkHttpClient.Builder()
                .authenticator(new TokenAuthenticator(tokens, service(new OkHttpClient()), expiredCount::incrementAndGet,
                        lockedReasons::add))
                .build();
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"error\":{\"code\":\"INVALID_CREDENTIALS\",\"message\":\"Sai\"}}"));

        Response<?> response = service(client).login(new LoginRequest("a@b.vn", "sai-mat-khau")).execute();

        assertEquals(401, response.code());
        assertEquals(1, server.getRequestCount());
        assertEquals(0, expiredCount.get());
        assertEquals("old-access", tokens.getAuthToken());
    }

    @Test
    public void authPathsArePublicExceptChangePassword() {
        assertFalse(AuthInterceptor.needsAuth("/api/v1/auth/login"));
        assertFalse(AuthInterceptor.needsAuth("/api/v1/auth/refresh"));
        assertFalse(AuthInterceptor.needsAuth("/api/v1/auth/password/reset"));
        assertTrue(AuthInterceptor.needsAuth("/api/v1/auth/password/change"));
        assertTrue(AuthInterceptor.needsAuth("/api/v1/me"));
    }

    private static final class FakeTokens implements TokenStore {
        private String access;
        private String refresh;

        FakeTokens(String access, String refresh) {
            this.access = access;
            this.refresh = refresh;
        }

        @Nullable
        @Override
        public String getAuthToken() {
            return access;
        }

        @Nullable
        @Override
        public String getRefreshToken() {
            return refresh;
        }

        @Override
        public void saveTokens(String accessToken, @Nullable String refreshToken) {
            access = accessToken;
            if (refreshToken != null) {
                refresh = refreshToken;
            }
        }

        @Override
        public void clear() {
            access = null;
            refresh = null;
        }
    }

    @Test
    public void noRefreshToken_endsSessionWithoutCallingServer() throws Exception {
        tokens = new FakeTokens("old-access", null);
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header("Authorization", "Bearer " + tokens.getAuthToken()).build()))
                .authenticator(new TokenAuthenticator(tokens, service(new OkHttpClient()), expiredCount::incrementAndGet,
                        lockedReasons::add))
                .build();
        server.enqueue(new MockResponse().setResponseCode(401).setBody(EXPIRED));

        service(client).getPreferences().execute();

        assertEquals(1, server.getRequestCount());
        assertEquals(1, expiredCount.get());
        assertNull(tokens.getRefreshToken());
    }
}
