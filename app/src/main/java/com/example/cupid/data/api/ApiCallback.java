package com.example.cupid.data.api;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Callback Retrofit cho Fragment: tách kết quả thành công / lỗi đã đọc sẵn thành {@link ApiError},
 * và bỏ qua kết quả khi màn hình đã đóng, tránh crash do truy cập view hoặc context đã mất.
 * Tài khoản bị khóa thì {@link AccountLock} xử lý chung, màn hình không nhận lỗi đó.
 */
public abstract class ApiCallback<T> implements Callback<T> {

    private final Fragment owner;

    protected ApiCallback(@NonNull Fragment owner) {
        this.owner = owner;
    }

    /** {@code body} là null với các API trả về 204. */
    protected abstract void onSuccess(@Nullable T body);

    protected abstract void onError(@NonNull ApiError error);

    @Override
    public final void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
        if (!isScreenAlive() || AccountLock.ignoresResultOf(call.request().url().encodedPath())) {
            return;
        }
        if (response.isSuccessful()) {
            onSuccess(response.body());
        } else {
            onError(ApiError.from(response));
        }
    }

    @Override
    public final void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
        if (!call.isCanceled() && isScreenAlive()
                && !AccountLock.ignoresResultOf(call.request().url().encodedPath())) {
            onError(ApiError.network());
        }
    }

    private boolean isScreenAlive() {
        return owner.isAdded() && owner.getView() != null;
    }
}
