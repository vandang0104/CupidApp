package com.example.cupid.data.api;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;

import okhttp3.ResponseBody;
import retrofit2.Response;

/**
 * Lỗi trả về từ API, theo định dạng chung của backend:
 * {@code {"error": {"code": "...", "message": "...", "details": ...}}}.
 */
public final class ApiError {

    public static final String NETWORK = "NETWORK";
    public static final String UNKNOWN = "UNKNOWN";
    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String PROFILE_INCOMPLETE = "PROFILE_INCOMPLETE";
    /** Admin đã khóa tài khoản (403). Xử lý chung ở {@link AccountLock}. */
    public static final String ACCOUNT_LOCKED = "ACCOUNT_LOCKED";

    private static final String NETWORK_MESSAGE =
            "Không kết nối được máy chủ. Vui lòng kiểm tra mạng và thử lại.";
    private static final String UNKNOWN_MESSAGE = "Có lỗi xảy ra, vui lòng thử lại.";

    private final int status;
    private final String code;
    private final String message;
    @Nullable
    private final JsonElement details;

    private ApiError(int status, String code, String message, @Nullable JsonElement details) {
        this.status = status;
        this.code = code;
        this.message = message;
        this.details = details;
    }

    @NonNull
    public static ApiError network() {
        return new ApiError(0, NETWORK, NETWORK_MESSAGE, null);
    }

    @NonNull
    public static ApiError from(@NonNull Response<?> response) {
        String body = null;
        try (ResponseBody errorBody = response.errorBody()) {
            if (errorBody != null) {
                body = errorBody.string();
            }
        } catch (IOException ignored) {
            // Giữ body = null: vẫn báo được lỗi chung bên dưới.
        }
        return parse(response.code(), body);
    }

    @NonNull
    public static ApiError parse(int status, @Nullable String body) {
        try {
            JsonObject error = new Gson().fromJson(body, JsonObject.class).getAsJsonObject("error");
            String code = error.has("code") ? error.get("code").getAsString() : UNKNOWN;
            String message = error.has("message") ? error.get("message").getAsString() : UNKNOWN_MESSAGE;
            return new ApiError(status, code, message, error.get("details"));
        } catch (RuntimeException notTheExpectedFormat) {
            return new ApiError(status, UNKNOWN, UNKNOWN_MESSAGE, null);
        }
    }

    public int getStatus() {
        return status;
    }

    @NonNull
    public String getCode() {
        return code;
    }

    public boolean is(@NonNull String expected) {
        return expected.equals(code);
    }

    /** Câu hiện cho người dùng: với lỗi dữ liệu là lý do cụ thể của trường sai đầu tiên. */
    @NonNull
    public String getMessage() {
        JsonArray fields = fieldErrors();
        if (fields != null && fields.size() > 0) {
            String first = textOf(fields.get(0), "message");
            if (first != null) {
                return first;
            }
        }
        return message;
    }

    /** Lý do sai của một trường (VALIDATION_ERROR), hoặc null nếu trường đó không sai. */
    @Nullable
    public String fieldMessage(@NonNull String field) {
        JsonArray fields = fieldErrors();
        if (fields != null) {
            for (JsonElement item : fields) {
                if (field.equals(textOf(item, "field"))) {
                    return textOf(item, "message");
                }
            }
        }
        return null;
    }

    /** Một số trong details, ví dụ {@code retryAfter} hay {@code attemptsLeft}. */
    @Nullable
    public Integer detailInt(@NonNull String key) {
        if (details != null && details.isJsonObject()) {
            JsonElement value = details.getAsJsonObject().get(key);
            if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                return value.getAsInt();
            }
        }
        return null;
    }

    /** Một chuỗi trong details, ví dụ {@code reason} của ACCOUNT_LOCKED. Rỗng coi như không có. */
    @Nullable
    public String detailString(@NonNull String key) {
        if (details != null && details.isJsonObject()) {
            JsonElement value = details.getAsJsonObject().get(key);
            if (value != null && value.isJsonPrimitive()) {
                String text = value.getAsString().trim();
                return text.isEmpty() ? null : text;
            }
        }
        return null;
    }

    @Nullable
    private JsonArray fieldErrors() {
        return details != null && details.isJsonArray() ? details.getAsJsonArray() : null;
    }

    @Nullable
    private static String textOf(JsonElement item, String key) {
        if (item.isJsonObject()) {
            JsonElement value = item.getAsJsonObject().get(key);
            if (value != null && value.isJsonPrimitive()) {
                return value.getAsString();
            }
        }
        return null;
    }
}
