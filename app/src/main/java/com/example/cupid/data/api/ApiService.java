package com.example.cupid.data.api;

import com.example.cupid.data.model.LoginRequest;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.model.RegisterRequest;
import com.example.cupid.data.model.SendOtpRequest;
import com.example.cupid.data.model.VerifyOtpRequest;
import com.example.cupid.data.model.VerifyOtpResponse;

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
}