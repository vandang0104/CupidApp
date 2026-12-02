package com.example.cupid.data.api;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.cupid.BuildConfig;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.ui.common.Session;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Singleton Retrofit Client khởi tạo kết nối API cho CupidApp. */
public class ApiClient {
    public static final String BASE_URL = "https://cupid-nhom5.eastasia.cloudapp.azure.com/";

    private static ApiService apiService = null;

    public static synchronized ApiService getApiService(Context context) {
        if (apiService == null) {
            Context appContext = context.getApplicationContext();
            OkHttpClient baseClient = baseClient();
            ApiService refreshService = createService(baseClient);
            TokenManager tokens = TokenManager.getInstance(appContext);
            AccountLock.Handler onLocked = lockHandler(appContext);
            OkHttpClient authClient = baseClient.newBuilder()
                    .addInterceptor(new AuthInterceptor(appContext))
                    .addInterceptor(new AccountLockedInterceptor(tokens, onLocked))
                    .authenticator(new TokenAuthenticator(tokens, refreshService,
                            () -> Session.expire(appContext), onLocked))
                    .addInterceptor(loggingInterceptor())
                    .build();
            apiService = createService(authClient);
        }
        return apiService;
    }

    /** Dùng chung cho REST và socket: tài khoản bị khóa thì kết thúc phiên và về màn đăng nhập. */
    @NonNull
    public static AccountLock.Handler lockHandler(@NonNull Context context) {
        Context appContext = context.getApplicationContext();
        return reason -> Session.lock(appContext, reason);
    }

    private static OkHttpClient baseClient() {
        // Máy chủ cần thêm thời gian khi tải ảnh lên Cloudinary.
        return new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    /** Chỉ ghi log ở bản debug, vì nội dung request có mật khẩu và token. */
    private static HttpLoggingInterceptor loggingInterceptor() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BODY : HttpLoggingInterceptor.Level.NONE);
        logging.redactHeader("Authorization");
        return logging;
    }

    private static ApiService createService(OkHttpClient client) {
        Gson gson = new GsonBuilder().registerTypeAdapterFactory(new KeepNullsFactory()).create();
        return new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(ApiService.class);
    }
}
