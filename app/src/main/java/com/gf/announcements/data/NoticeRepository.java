package com.gf.announcements.data;

import android.content.Context;

import com.gf.announcements.model.Notice;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class NoticeRepository {
    public static class CachedResult {
        public final List<Notice> notices;
        public final long updatedAt;

        CachedResult(List<Notice> notices, long updatedAt) {
            this.notices = notices;
            this.updatedAt = updatedAt;
        }
    }

    private final File cacheFile;

    public NoticeRepository(Context context) {
        cacheFile = new File(context.getFilesDir(), "game_notice_6.json");
    }

    public CachedResult fetch() throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(NoticeParser.API_URL).openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setUseCaches(false);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "GFAnnouncements-Android/1.0");
            int code = connection.getResponseCode();
            InputStream stream = code >= 200 && code < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String body = readFully(stream);
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code);
            }
            List<Notice> notices = NoticeParser.parse(body);
            writeCache(body);
            return new CachedResult(notices, System.currentTimeMillis());
        } finally {
            connection.disconnect();
        }
    }

    public CachedResult loadCache() throws Exception {
        if (!cacheFile.exists()) {
            return null;
        }
        String body = readFully(new FileInputStream(cacheFile));
        List<Notice> notices = NoticeParser.parse(body);
        return new CachedResult(notices, cacheFile.lastModified());
    }

    public void clearCache() {
        File temp = new File(cacheFile.getPath() + ".tmp");
        if (temp.exists()) {
            temp.delete();
        }
        if (cacheFile.exists()) {
            cacheFile.delete();
        }
    }

    private String readFully(InputStream stream) throws IOException {
        if (stream == null) {
            throw new IOException("服务器无响应内容");
        }
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            char[] buffer = new char[4096];
            int count;
            while ((count = reader.read(buffer)) != -1) {
                builder.append(buffer, 0, count);
            }
        }
        return builder.toString();
    }

    private void writeCache(String body) throws IOException {
        File parent = cacheFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("无法创建缓存目录");
        }
        File temp = new File(cacheFile.getPath() + ".tmp");
        try (OutputStream output = new FileOutputStream(temp)) {
            output.write(body.getBytes(StandardCharsets.UTF_8));
        }
        if (cacheFile.exists() && !cacheFile.delete()) {
            throw new IOException("无法更新缓存文件");
        }
        if (!temp.renameTo(cacheFile)) {
            throw new IOException("无法保存缓存文件");
        }
    }
}
