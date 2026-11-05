package com.example.cupid.data.api;

import com.example.cupid.data.model.LoginRequest;
import com.example.cupid.data.model.LoginResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;
/** Definition of API endpoints for CupidApp. */
public interface ApiService {
    // API Endpoints will be defined here (Auth, Feed, Chat, Profile, Safety)

    //Đăng nhập
    @POST("api/v1/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

}