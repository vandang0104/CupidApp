package com.example.cupid.data.api;

import com.example.cupid.data.model.ChangePasswordRequest;
import com.example.cupid.data.model.LoginRequest;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.model.LogoutRequest;
import com.example.cupid.data.model.OtpSentResponse;
import com.example.cupid.data.model.PreferencesModel;
import com.example.cupid.data.model.PreferencesRequest;
import com.example.cupid.data.model.RefreshTokenRequest;
import com.example.cupid.data.model.RegisterRequest;
import com.example.cupid.data.model.ResetPasswordRequest;
import com.example.cupid.data.model.SendOtpRequest;
import com.example.cupid.data.model.UpdateInterestsRequest;
import com.example.cupid.data.model.UpdateLocationRequest;
import com.example.cupid.data.model.UpdateProfileRequest;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.model.VerifyOtpRequest;
import com.example.cupid.data.model.VerifyOtpResponse;
import com.example.cupid.data.model.VerifyPasswordOtpResponse;
import com.example.cupid.data.model.CityModel;
import com.example.cupid.data.model.InterestModel;
import com.example.cupid.data.model.DiscoverResponse;
import okhttp3.MultipartBody;
import retrofit2.http.Multipart;
import retrofit2.http.Part;
import retrofit2.http.DELETE;
import retrofit2.http.Path;
import retrofit2.http.PUT;
import retrofit2.http.Path;
// ...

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

    // Đổi refresh token lấy cặp token mới (refresh token cũ bị thu hồi)
    @POST("api/v1/auth/refresh")
    Call<LoginResponse> refresh(@Body RefreshTokenRequest request);

    //Đăng xuất
    @POST("api/v1/auth/logout")
    Call<Void> logout(@Body LogoutRequest request);

    //Đổi mật khẩu
    @POST("api/v1/auth/password/change")
    Call<LoginResponse> changePassword(@Body ChangePasswordRequest request);

    // Quên mật khẩu - Bước 1: Gửi OTP tới email
    @POST("api/v1/auth/password/otp")
    Call<OtpSentResponse> sendPasswordOtp(@Body SendOtpRequest request);

    // Quên mật khẩu - Bước 2: Xác minh OTP (Trả về resetToken)
    @POST("api/v1/auth/password/verify")
    Call<VerifyPasswordOtpResponse> verifyPasswordOtp(@Body VerifyOtpRequest request);

    // Quên mật khẩu - Bước 3: Đặt mật khẩu mới
    @POST("api/v1/auth/password/reset")
    Call<Void> resetPassword(@Body ResetPasswordRequest request);

    // 1. Gửi OTP đến email
    @POST("api/v1/auth/register/otp")
    Call<OtpSentResponse> sendOtp(@Body SendOtpRequest request);

    // 2. Xác thực mã OTP (Trả về registrationToken)
    @POST("api/v1/auth/register/verify")
    Call<VerifyOtpResponse> verifyOtp(@Body VerifyOtpRequest request);

    // 3. Đăng ký tài khoản chính thức
    @POST("api/v1/auth/register")
    Call<LoginResponse> register(@Body RegisterRequest request); //Trả về LoginResponse luôn để đăng nhập tự động

    // Lấy danh sách Tỉnh/Thành phố (hỗ trợ tìm kiếm với tham số q)
    @GET("api/v1/cities") // Kiểm tra lại tiền tố api/v1 trên Swagger
    Call<List<CityModel>> getCities(@Query("q") String query);

    // Lấy danh sách Sở thích (hỗ trợ tìm kiếm q và giới hạn limit)
    @GET("api/v1/interests") // Kiểm tra lại tiền tố api/v1 trên Swagger
    Call<List<InterestModel>> getInterests(@Query("q") String query, @Query("limit") Integer limit);

    // Lấy danh sách Khám phá (Discover)
    @GET("api/v1/discover")
    Call<DiscoverResponse> getDiscover(@Query("limit") int limit, @Query("offset") int offset);

    // Lấy bộ lọc hiện tại
    @GET("api/v1/me/preferences")
    Call<PreferencesModel> getPreferences();

    // Lưu bộ lọc nâng cao
    @PUT("api/v1/me/preferences")
    Call<PreferencesModel> updatePreferences(@Body PreferencesRequest request);

    // 1. Lấy thông tin hồ sơ của tôi (Màn 10, 10.1)
    @GET("api/v1/me")
    Call<UserProfileResponse> getMyProfile();

    // 2. Cập nhật thông tin cá nhân (Màn 10.1)
    @PATCH("api/v1/me")
    Call<UserProfileResponse> updateProfile(@Body UpdateProfileRequest request);

    // 3. Đặt danh sách sở thích (Màn 4.4 & 10.1)
    @PUT("api/v1/me/interests")
    Call<UserProfileResponse> updateInterests(@Body UpdateInterestsRequest request);

    // 4. Cập nhật vị trí GPS
    @PUT("api/v1/me/location")
    Call<Void> updateLocation(@Body UpdateLocationRequest request);

    // 5. Thêm ảnh mới (Màn 10.1)
    @Multipart
    @POST("api/v1/me/photos")
    Call<UserProfileResponse> uploadPhoto(@Part MultipartBody.Part photo);

    // 6. Xóa ảnh (Màn 10.1)
    @DELETE("api/v1/me/photos/{photoId}")
    Call<UserProfileResponse> deletePhoto(@Path("photoId") String photoId);

    // 7. Đặt ảnh chính (Màn 10.1)
    @PUT("api/v1/me/photos/{photoId}/main")
    Call<UserProfileResponse> setMainPhoto(@Path("photoId") String photoId);
}