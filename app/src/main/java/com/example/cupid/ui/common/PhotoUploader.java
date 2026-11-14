package com.example.cupid.ui.common;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

/** Chuẩn bị ảnh từ thư viện để tải lên (POST /me/photos, ảnh chat): đúng định dạng và không quá 5 MB. */
public final class PhotoUploader {

    public interface Listener {
        void onReady(@NonNull MultipartBody.Part part);

        void onFailed();
    }

    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_DIMENSION = 1600;
    private static final int JPEG_QUALITY = 85;
    private static final List<String> ACCEPTED_TYPES =
            Arrays.asList("image/jpeg", "image/png", "image/webp", "image/heic", "image/heif");
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private PhotoUploader() {
    }

    public static void prepare(@NonNull Context context, @NonNull Uri uri, @NonNull String field,
                               @NonNull Listener listener) {
        ContentResolver resolver = context.getApplicationContext().getContentResolver();
        Handler main = new Handler(Looper.getMainLooper());
        EXECUTOR.execute(() -> {
            MultipartBody.Part part = null;
            try {
                part = buildPart(resolver, uri, field);
            } catch (IOException | RuntimeException | OutOfMemoryError ignored) {
                // Báo lỗi chung bên dưới: ảnh hỏng hoặc không đọc được.
            }
            MultipartBody.Part result = part;
            main.post(() -> {
                if (result != null) {
                    listener.onReady(result);
                } else {
                    listener.onFailed();
                }
            });
        });
    }

    @Nullable
    private static MultipartBody.Part buildPart(ContentResolver resolver, Uri uri, String field) throws IOException {
        byte[] bytes = readAll(resolver, uri);
        String type = resolver.getType(uri);
        if (bytes.length > MAX_BYTES || type == null || !ACCEPTED_TYPES.contains(type)) {
            bytes = compressToJpeg(bytes);
            type = "image/jpeg";
        }
        if (bytes == null) {
            return null;
        }
        RequestBody body = RequestBody.create(bytes, MediaType.parse(type));
        return MultipartBody.Part.createFormData(field, field + "." + type.substring("image/".length()), body);
    }

    private static byte[] readAll(ContentResolver resolver, Uri uri) throws IOException {
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) {
                throw new IOException("Không mở được ảnh");
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }

    @Nullable
    private static byte[] compressToJpeg(byte[] source) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(source, 0, source.length, bounds);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        int largest = Math.max(bounds.outWidth, bounds.outHeight);
        while (largest / options.inSampleSize / 2 >= MAX_DIMENSION) {
            options.inSampleSize *= 2;
        }
        Bitmap bitmap = BitmapFactory.decodeByteArray(source, 0, source.length, options);
        if (bitmap == null) {
            return null;
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output);
        bitmap.recycle();
        return output.size() <= MAX_BYTES ? output.toByteArray() : null;
    }
}
