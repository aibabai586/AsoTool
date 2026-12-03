package com.example.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import com.example.R;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ImageLoader {
    private static final LruCache<String, Bitmap> MEMORY_CACHE;
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    static {
        final int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024);
        final int cacheSize = Math.max(4096, maxKb / 8);
        MEMORY_CACHE = new LruCache<String, Bitmap>(cacheSize) {
            @Override
            protected int sizeOf(String key, Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };
    }

    private ImageLoader() {}

    public static void load(ImageView imageView, String url) {
        imageView.setTag(url);
        if (url == null || url.trim().isEmpty()) {
            imageView.setImageResource(R.drawable.bg_app_icon_placeholder);
            return;
        }
        Bitmap cached = MEMORY_CACHE.get(url);
        if (cached != null && !cached.isRecycled()) {
            imageView.setImageBitmap(cached);
            return;
        }
        imageView.setImageResource(R.drawable.bg_app_icon_placeholder);
        EXECUTOR.execute(() -> {
            Bitmap downloaded = fetchBitmap(url);
            if (downloaded != null) {
                MEMORY_CACHE.put(url, downloaded);
                MAIN_HANDLER.post(() -> {
                    Object tag = imageView.getTag();
                    if (url.equals(tag)) {
                        imageView.setImageBitmap(downloaded);
                    }
                });
            }
        });
    }

    private static Bitmap fetchBitmap(String imageUrl) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(imageUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(6000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) ASOSpy/1.0");
            if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                try (InputStream is = conn.getInputStream()) {
                    return BitmapFactory.decodeStream(is);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }
}
