package com.gf.announcements.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.gf.announcements.model.Notice;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ReadStateStore {
    private final SharedPreferences preferences;
    private final Set<String> readIds;

    public ReadStateStore(Context context) {
        preferences = context.getSharedPreferences("read_state", Context.MODE_PRIVATE);
        readIds = new HashSet<>(preferences.getStringSet("read_ids", new HashSet<>()));
    }

    public boolean isRead(long id) {
        return readIds.contains(String.valueOf(id));
    }

    public void markRead(long id) {
        readIds.add(String.valueOf(id));
        save();
    }

    public void markAllRead(List<Notice> notices) {
        for (Notice notice : notices) {
            readIds.add(String.valueOf(notice.id));
        }
        save();
    }

    public int unreadCount(List<Notice> notices) {
        int count = 0;
        for (Notice notice : notices) {
            if (!isRead(notice.id)) {
                count++;
            }
        }
        return count;
    }

    private void save() {
        preferences.edit().putStringSet("read_ids", new HashSet<>(readIds)).apply();
    }
}
