package com.example.cupid.data.api;

import com.example.cupid.data.model.ChangePasswordRequest;
import com.example.cupid.data.model.LikeItem;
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
import com.example.cupid.data.model.BlockItem;
import com.example.cupid.data.model.CallResponse;
import com.example.cupid.data.model.CreateCallRequest;
import com.example.cupid.data.model.ChatImage;
import com.example.cupid.data.model.Comment;
import com.example.cupid.data.model.CommentRequest;
import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.DeviceRequest;
import com.example.cupid.data.model.FriendItem;
import com.example.cupid.data.model.FriendRequestItem;
import com.example.cupid.data.model.FriendshipItem;
import com.example.cupid.data.model.MatchItem;
import com.example.cupid.data.model.Message;
import com.example.cupid.data.model.NotificationItem;
import com.example.cupid.data.model.NotificationsReadRequest;
import com.example.cupid.data.model.OtherUserProfile;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.Post;
import com.example.cupid.data.model.ReactionRequest;
import com.example.cupid.data.model.ReactionSummary;
import com.example.cupid.data.model.ReadResult;
import com.example.cupid.data.model.SendMessageRequest;
import com.example.cupid.data.model.SwipeRequest;
import com.example.cupid.data.model.SwipeResponse;
import com.example.cupid.data.model.UnreadCount;
import com.example.cupid.data.model.UserIdRequest;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.http.Header;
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

    // ===== Giai đoạn 1: vuốt, match, chặn, hồ sơ người khác =====
    @POST("api/v1/swipes")
    Call<SwipeResponse> swipe(@Body SwipeRequest request);

    /** Người đã Thích mình mà mình chưa vuốt, mới nhất trước; có total. Thích lại / Bỏ qua = POST /swipes. */
    @GET("api/v1/likes/received")
    Call<Page<LikeItem>> getReceivedLikes(@Query("limit") int limit, @Query("offset") int offset);

    @GET("api/v1/matches")
    Call<Page<MatchItem>> getMatches(@Query("limit") int limit, @Query("offset") int offset);

    @DELETE("api/v1/matches/{matchId}")
    Call<Void> unmatch(@Path("matchId") String matchId);

    @GET("api/v1/users/{userId}")
    Call<OtherUserProfile> getUser(@Path("userId") String userId);

    @POST("api/v1/blocks")
    Call<Void> block(@Body UserIdRequest request);

    @GET("api/v1/blocks")
    Call<Page<BlockItem>> getBlocks();

    @DELETE("api/v1/blocks/{userId}")
    Call<Void> unblock(@Path("userId") String userId);

    // ===== Giai đoạn 2: chat (gửi qua REST, nhận qua socket) =====
    @GET("api/v1/conversations")
    Call<Page<ConversationItem>> getConversations(@Query("limit") int limit, @Query("offset") int offset);

    @POST("api/v1/conversations")
    Call<ConversationItem> openConversation(@Body UserIdRequest request);

    @GET("api/v1/conversations/{conversationId}/messages")
    Call<Page<Message>> getMessages(@Path("conversationId") String conversationId,
                                    @Query("limit") int limit, @Query("before") String before);

    @POST("api/v1/conversations/{conversationId}/messages")
    Call<Message> sendMessage(@Path("conversationId") String conversationId, @Body SendMessageRequest request);

    @POST("api/v1/conversations/{conversationId}/read")
    Call<ReadResult> markConversationRead(@Path("conversationId") String conversationId);

    @Multipart
    @POST("api/v1/chat/images")
    Call<ChatImage> uploadChatImage(@Part MultipartBody.Part image);

    // ===== Giai đoạn 2: push và thông báo =====
    @POST("api/v1/me/devices")
    Call<Void> registerDevice(@Body DeviceRequest request);

    /** Gọi trước đăng xuất: truyền header sẵn vì lúc request chạy thì token trong máy đã bị xóa. */
    @DELETE("api/v1/me/devices/{token}")
    Call<Void> unregisterDevice(@Header("Authorization") String bearer, @Path("token") String token);

    @GET("api/v1/notifications")
    Call<Page<NotificationItem>> getNotifications(@Query("limit") int limit, @Query("offset") int offset);

    @POST("api/v1/notifications/read")
    Call<UnreadCount> markNotificationsRead(@Body NotificationsReadRequest request);

    // ===== Giai đoạn 3: tìm bạn, kết bạn =====
    @GET("api/v1/users/search")
    Call<Page<OtherUserProfile>> searchUsers(@Query("q") String query, @Query("limit") int limit,
                                             @Query("offset") int offset);

    @POST("api/v1/friends/requests")
    Call<FriendshipItem> sendFriendRequest(@Body UserIdRequest request);

    @GET("api/v1/friends/requests")
    Call<Page<FriendRequestItem>> getFriendRequests(@Query("direction") String direction,
                                                    @Query("limit") int limit, @Query("offset") int offset);

    @POST("api/v1/friends/requests/{requestId}/accept")
    Call<FriendshipItem> acceptFriendRequest(@Path("requestId") String requestId);

    @DELETE("api/v1/friends/requests/{requestId}")
    Call<Void> deleteFriendRequest(@Path("requestId") String requestId);

    @GET("api/v1/friends")
    Call<Page<FriendItem>> getFriends(@Query("limit") int limit, @Query("offset") int offset);

    @DELETE("api/v1/friends/{userId}")
    Call<Void> removeFriend(@Path("userId") String userId);

    // ===== Giai đoạn 3: bài viết =====
    @GET("api/v1/feed")
    Call<Page<Post>> getFeed(@Query("limit") int limit, @Query("before") String before);

    @Multipart
    @POST("api/v1/posts")
    Call<Post> createPost(@Part("content") RequestBody content, @Part List<MultipartBody.Part> images);

    @GET("api/v1/posts/{postId}")
    Call<Post> getPost(@Path("postId") String postId);

    @DELETE("api/v1/posts/{postId}")
    Call<Void> deletePost(@Path("postId") String postId);

    @GET("api/v1/posts/{postId}/comments")
    Call<Page<Comment>> getComments(@Path("postId") String postId, @Query("limit") int limit,
                                    @Query("offset") int offset);

    @POST("api/v1/posts/{postId}/comments")
    Call<Comment> addComment(@Path("postId") String postId, @Body CommentRequest request);

    @DELETE("api/v1/comments/{commentId}")
    Call<Void> deleteComment(@Path("commentId") String commentId);

    @PUT("api/v1/posts/{postId}/reaction")
    Call<ReactionSummary> react(@Path("postId") String postId, @Body ReactionRequest request);

    @DELETE("api/v1/posts/{postId}/reaction")
    Call<ReactionSummary> removeReaction(@Path("postId") String postId);

    // Cuộc gọi (android-video-call.md): mời, nghe, từ chối, hủy, kết thúc đi qua REST; bên kia nhận qua socket.
    @POST("api/v1/calls")
    Call<CallResponse> createCall(@Body CreateCallRequest request);

    @POST("api/v1/calls/{callId}/accept")
    Call<CallResponse> acceptCall(@Path("callId") String callId);

    @POST("api/v1/calls/{callId}/reject")
    Call<CallResponse> rejectCall(@Path("callId") String callId);

    @POST("api/v1/calls/{callId}/cancel")
    Call<CallResponse> cancelCall(@Path("callId") String callId);

    @POST("api/v1/calls/{callId}/end")
    Call<CallResponse> endCall(@Path("callId") String callId);

    /** Cuộc gọi chưa kết thúc của mình; {@code call} null nếu không có. */
    @GET("api/v1/calls/current")
    Call<CallResponse> getCurrentCall();
}
