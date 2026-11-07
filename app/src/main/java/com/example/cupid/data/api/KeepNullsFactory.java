package com.example.cupid.data.api;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Gson mặc định bỏ các trường null. Class gắn {@link KeepNulls} thì vẫn gửi {@code "field": null},
 * dùng cho API yêu cầu đủ mọi trường và coi null là một giá trị có nghĩa (PUT /me/preferences).
 */
public final class KeepNullsFactory implements TypeAdapterFactory {

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @interface KeepNulls {
    }

    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
        if (!type.getRawType().isAnnotationPresent(KeepNulls.class)) {
            return null;
        }
        TypeAdapter<T> delegate = gson.getDelegateAdapter(this, type);
        return new TypeAdapter<T>() {
            @Override
            public void write(JsonWriter out, T value) throws IOException {
                boolean previous = out.getSerializeNulls();
                out.setSerializeNulls(true);
                try {
                    delegate.write(out, value);
                } finally {
                    out.setSerializeNulls(previous);
                }
            }

            @Override
            public T read(JsonReader in) throws IOException {
                return delegate.read(in);
            }
        };
    }
}
