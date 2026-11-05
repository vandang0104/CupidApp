package com.example.cupid.data.model;
import com.google.gson.annotations.SerializedName;
public class LoginRequest {
    @SerializedName("email") // Tên field trong ngoặc phải khớp 100% với Swagger
    private String email;

    @SerializedName("password")
    private String password;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() { return email; }
    public String getPassword() { return password; }
}
