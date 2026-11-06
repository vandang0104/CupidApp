package com.example.cupid.data.api;

import com.example.cupid.data.model.LoginRequest;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.model.PreferencesModel;
import com.example.cupid.data.model.RegisterRequest;
import com.example.cupid.data.model.SendOtpRequest;
import com.example.cupid.data.model.UpdateInterestsRequest;
import com.example.cupid.data.model.UpdateProfileRequest;
import com.example.cupid.data.model.VerifyOtpRequest;
import com.example.cupid.data.model.VerifyOtpResponse;
import com.example.cupid.data.model.CityModel;
import com.example.cupid.data.model.InterestModel;
import com.example.cupid.data.model.DiscoverResponse;

import java.util.List;

import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.PUT;
import retrofit2.http.Query;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;
/** Definition of API endpoints for CupidApp. */
public interface ApiService {
    // API Endpoints will be defined here (Auth, Feed, Chat, Profile, Safety)

    //Đăng nhập
    @POST("api/v1/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    // 1. Gửi OTP đến email
    @POST("api/v1/auth/register/otp")
    Call<Void> sendOtp(@Body SendOtpRequest request);

    // 2. Xác thực mã OTP (Trả về registrationToken)
    @POST("api/v1/auth/register/verify")
    Call<VerifyOtpResponse> verifyOtp(@Body VerifyOtpRequest request);

    // 3. Đăng ký tài khoản chính thức
    @POST("api/v1/auth/register")
    Call<LoginResponse> register(@Body RegisterRequest request); //Trả về LoginResponse luôn để đăng nhập tự động

    // Cập nhật hồ sơ (Onboarding & Chỉnh sửa hồ sơ)
    @PATCH("api/v1/me")
    Call<Void> updateProfile(@Body UpdateProfileRequest request);

    // Lấy danh sách Tỉnh/Thành phố (hỗ trợ tìm kiếm với tham số q)
    @GET("api/v1/cities") // Kiểm tra lại tiền tố api/v1 trên Swagger
    Call<List<CityModel>> getCities(@Query("q") String query);

    // Lấy danh sách Sở thích (hỗ trợ tìm kiếm q và giới hạn limit)
    @GET("api/v1/interests") // Kiểm tra lại tiền tố api/v1 trên Swagger
    Call<List<InterestModel>> getInterests(@Query("q") String query, @Query("limit") Integer limit);

    // Đặt sở thích của tôi (tối đa 5)
    @PUT("api/v1/me/interests")
    Call<Void> updateInterests(@Body UpdateInterestsRequest request);

    // Lấy danh sách Khám phá (Discover)
    @GET("api/v1/discover")
    Call<DiscoverResponse> getDiscover(@Query("limit") int limit, @Query("offset") int offset);

    // Lấy bộ lọc hiện tại
    @GET("api/v1/me/preferences")
    Call<PreferencesModel> getPreferences();

    // Lưu bộ lọc nâng cao
    @PUT("api/v1/me/preferences")
    Call<PreferencesModel> updatePreferences(@Body PreferencesModel request);
}