package com.example.cupid.data.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.Nullable;

import com.example.cupid.data.local.TokenStore;
import com.example.cupid.data.model.LoginRequest;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.model.PreferencesModel;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Tài khoản bị khóa: đọc mã ACCOUNT_LOCKED, xóa phiên đúng một lần, không refresh. */
public class AccountLockTest {

    private static final String LOCKED_WITH_REASON = "{\"error\":{\"code\":\"ACCOUNT_LOCKED\","
            + "\"message\":\"Tài khoản đã bị khóa\",\"details\":{\"reason\":\"Đăng nội dung quấy rối\"}}}";
    private static final String LOCKED_NO_REASON =
            "{\"error\":{\"code\":\"ACCOUNT_LOCKED\",\"message\":\"Tài khoản đã bị khóa\"}}";

    private MockWebServer server;
    private FakeTokens tokens;
    private List<String> lockedReasons;
    private ApiService api;

    @Before
    public void setUp() throws IOException {
        AccountLock.reset();
        server = new MockWebServer();
        server.start();
        tokens = new FakeTokens();
        lockedReasons = new ArrayList<>();
        // Giống ApiClient: gắn token cho API cần đăng nhập, bắt ACCOUNT_LOCKED, làm mới token khi 401.
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    String token = tokens.getAuthToken();
                    boolean auth = token != null && AuthInterceptor.needsAuth(chain.request().url().encodedPath());
                    return chain.proceed(auth ? chain.request().newBuilder()
                            .header("Authorization", "Bearer " + token).build() : chain.request());
                })
                .addInterceptor(new AccountLockedInterceptor(tokens, lockedReasons::add))
                .authenticator(new TokenAuthenticator(tokens, service(new OkHttpClient()),
                        () -> {
                            throw new AssertionError("Bị khóa không phải hết phiên");
                        }, lockedReasons::add))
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
    public void parse_readsCodeAndReason() {
        ApiError error = AccountLock.parse(403, LOCKED_WITH_REASON);
        assertNotNull(error);
        assertTrue(error.is(ApiError.ACCOUNT_LOCKED));
        assertEquals("Tài khoản đã bị khóa", error.getMessage());
        assertEquals("Đăng nội dung quấy rối", error.detailString("reason"));
    }

    @Test
    public void parse_reasonIsOptional() {
        ApiError noReason = AccountLock.parse(403, LOCKED_NO_REASON);
        assertNotNull(noReason);
        assertNull(noReason.detailString("reason"));

        ApiError blankReason = AccountLock.parse(403,
                "{\"error\":{\"code\":\"ACCOUNT_LOCKED\",\"message\":\"x\",\"details\":{\"reason\":\"  \"}}}");
        assertNotNull(blankReason);
        assertNull(blankReason.detailString("reason"));
    }

    @Test
    public void parse_ignoresOtherErrors() {
        assertNull(AccountLock.parse(401, LOCKED_WITH_REASON));
        assertNull(AccountLock.parse(403, "{\"error\":{\"code\":\"FORBIDDEN\",\"message\":\"x\"}}"));
        assertNull(AccountLock.parse(403, "<html>Forbidden</html>"));
        assertNull(AccountLock.parse(403, null));
    }

    @Test
    public void report_clearsSessionAndNotifiesOnlyOnce() {
        AccountLock.report(tokens, "A", lockedReasons::add);
        assertNull(tokens.getAuthToken());

        // Request song song báo lần hai: không xử lý lại.
        tokens.saveTokens("x", "y");
        AccountLock.report(tokens, "B", lockedReasons::add);

        assertEquals(Collections.singletonList("A"), lockedReasons);
        assertEquals("x", tokens.getAuthToken());
        assertTrue(AccountLock.isTripped());
    }

    @Test
    public void reset_allowsNextSessionToBeLockedAgain() {
        AccountLock.report(tokens, "A", lockedReasons::add);
        AccountLock.reset();
        AccountLock.report(tokens, null, lockedReasons::add);

        assertEquals(Arrays.asList("A", null), lockedReasons);
    }

    @Test
    public void afterLock_onlyResultsOfLoggedInApisAreIgnored() {
        assertFalse(AccountLock.ignoresResultOf("/api/v1/me"));

        AccountLock.report(tokens, null, lockedReasons::add);

        assertTrue(AccountLock.ignoresResultOf("/api/v1/me"));
        assertTrue(AccountLock.ignoresResultOf("/api/v1/feed"));
        assertFalse(AccountLock.ignoresResultOf("/api/v1/auth/login"));
    }

    @Test
    public void lockedApi_endsSessionWithoutRefreshing() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(403).setBody(LOCKED_WITH_REASON));

        Response<PreferencesModel> response = api.getPreferences().execute();

        assertEquals(403, response.code());
        assertEquals(1, server.getRequestCount()); // không gọi /auth/refresh
        assertEquals(Collections.singletonList("Đăng nội dung quấy rối"), lockedReasons);
        assertNull(tokens.getAuthToken());
        assertNull(tokens.getRefreshToken());
        // Interceptor chỉ đọc thử: body vẫn còn nguyên cho ApiError.
        assertTrue(ApiError.from(response).is(ApiError.ACCOUNT_LOCKED));
    }

    @Test
    public void requestsAfterLock_goOutWithoutTokenAndDoNotRefresh() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(403).setBody(LOCKED_NO_REASON));
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"error\":{\"code\":\"UNAUTHORIZED\",\"message\":\"x\"}}"));

        api.getPreferences().execute();
        Response<PreferencesModel> second = api.getPreferences().execute();

        assertEquals(401, second.code());
        assertEquals(2, server.getRequestCount());
        server.takeRequest();
        assertNull(server.takeRequest().getHeader("Authorization"));
        assertEquals(Collections.singletonList((String) null), lockedReasons);
    }

    @Test
    public void loginToLockedAccount_isLeftToLoginScreen() throws Exception {
        tokens.clear();
        server.enqueue(new MockResponse().setResponseCode(403).setBody(LOCKED_WITH_REASON));

        Response<LoginResponse> response = api.login(new LoginRequest("a@b.vn", "dung-mat-khau")).execute();

        ApiError error = ApiError.from(response);
        assertTrue(error.is(ApiError.ACCOUNT_LOCKED));
        assertEquals("Đăng nội dung quấy rối", error.detailString("reason"));
        assertTrue(lockedReasons.isEmpty());
        assertFalse(AccountLock.isTripped());
        assertEquals(1, server.getRequestCount());
    }

    @Test
    public void otherForbiddenErrors_doNotEndSession() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(403)
                .setBody("{\"error\":{\"code\":\"FORBIDDEN\",\"message\":\"x\"}}"));

        api.getPreferences().execute();

        assertTrue(lockedReasons.isEmpty());
        assertEquals("access", tokens.getAuthToken());
    }

    private static final class FakeTokens implements TokenStore {
        private String access = "access";
        private String refresh = "refresh";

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
            refresh = refreshToken;
        }

        @Override
        public void clear() {
            access = null;
            refresh = null;
        }
    }
}
