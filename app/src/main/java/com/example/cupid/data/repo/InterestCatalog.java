package com.example.cupid.data.repo;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.InterestModel;
import com.example.cupid.ui.common.Interests;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Danh sách sở thích cố định từ GET /interests. Màn hình làm việc theo tên, còn id gửi lên API luôn
 * tra ở đây, nên không bao giờ gửi id tự đoán.
 */
public final class InterestCatalog {

    /** Tối đa API cho phép; danh sách hiện có 75 mục. */
    private static final int FETCH_LIMIT = 100;

    public interface Listener {
        void onReady();

        void onFailed(@NonNull ApiError error);
    }

    private static volatile List<InterestModel> all;

    private InterestCatalog() {
    }

    public static boolean isLoaded() {
        return all != null;
    }

    /** Gọi {@code listener} trên main thread; kết quả có thể về sau khi màn hình đã đóng. */
    public static void ensureLoaded(@NonNull Context context, @NonNull Listener listener) {
        if (all != null) {
            listener.onReady();
            return;
        }
        ApiClient.getApiService(context).getInterests(null, FETCH_LIMIT)
                .enqueue(new Callback<List<InterestModel>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<InterestModel>> call,
                                           @NonNull Response<List<InterestModel>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            all = Collections.unmodifiableList(new ArrayList<>(response.body()));
                            listener.onReady();
                        } else {
                            listener.onFailed(ApiError.from(response));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<InterestModel>> call, @NonNull Throwable t) {
                        listener.onFailed(ApiError.network());
                    }
                });
    }

    /** Tên theo thứ tự của server, hoặc danh sách rỗng khi chưa tải được. */
    @NonNull
    public static List<String> names() {
        List<String> names = new ArrayList<>();
        if (all != null) {
            for (InterestModel item : all) {
                names.add(item.getName());
            }
        }
        return names;
    }

    /** Đổi tên sang id, hoặc null nếu chưa tải được danh sách hay có tên không tồn tại. */
    @Nullable
    public static List<Integer> idsOf(@NonNull List<String> names) {
        if (all == null) {
            return null;
        }
        List<Integer> ids = new ArrayList<>();
        for (String name : names) {
            Integer id = idOf(name);
            if (id == null) {
                return null;
            }
            ids.add(id);
        }
        return ids;
    }

    @Nullable
    private static Integer idOf(String name) {
        for (InterestModel item : all) {
            if (Interests.sameTag(item.getName(), name)) {
                return item.getId();
            }
        }
        return null;
    }
}
