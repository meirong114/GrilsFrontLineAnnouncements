package com.gf.announcements.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.gf.announcements.R;
import com.gf.announcements.data.NoticeParser;
import com.gf.announcements.data.NoticeRepository;
import com.gf.announcements.data.ReadStateStore;
import com.gf.announcements.model.Notice;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<Notice> allNotices = new ArrayList<>();

    private NoticeRepository repository;
    private ReadStateStore readStateStore;
    private NoticeAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private TextView statusText;
    private ProgressBar loadingBar;
    private TextInputEditText searchInput;
    private MaterialButton buttonAll;
    private MaterialButton buttonUnread;
    private View emptyContainer;
    private TextView emptyTitle;
    private TextView emptyDesc;
    private boolean refreshing;
    private boolean onlyUnread;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new NoticeRepository(this);
        readStateStore = new ReadStateStore(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        statusText = findViewById(R.id.statusText);
        loadingBar = findViewById(R.id.loadingBar);
        searchInput = findViewById(R.id.searchInput);
        buttonAll = findViewById(R.id.buttonAll);
        buttonUnread = findViewById(R.id.buttonUnread);
        emptyContainer = findViewById(R.id.emptyContainer);
        emptyTitle = findViewById(R.id.emptyTitle);
        emptyDesc = findViewById(R.id.emptyDesc);
        RecyclerView recyclerView = findViewById(R.id.recyclerView);

        toolbar.inflateMenu(R.menu.menu_main);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_refresh) {
                refresh(false);
                return true;
            }
            if (item.getItemId() == R.id.action_mark_all_read) {
                confirmMarkAllRead();
                return true;
            }
            return false;
        });

        swipeRefresh.setColorSchemeColors(getColor(R.color.m1_accent));
        swipeRefresh.setOnRefreshListener(() -> refresh(false));
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NoticeAdapter(this::openNotice, readStateStore);
        recyclerView.setAdapter(adapter);

        buttonAll.setOnClickListener(v -> {
            onlyUnread = false;
            updateFilterButtons();
            applyFilter();
        });
        buttonUnread.setOnClickListener(v -> {
            onlyUnread = true;
            updateFilterButtons();
            applyFilter();
        });
        updateFilterButtons();

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                applyFilter();
                return true;
            }
            return false;
        });
        findViewById(R.id.emptyRetryButton).setOnClickListener(v -> refresh(false));

        loadCacheThenRefresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            applyFilter();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    private void updateFilterButtons() {
        int primary = getColor(R.color.m1_primary);
        int selectedBg = getColor(R.color.m1_primary_light);
        buttonUnread.setBackgroundTintList(ColorStateList.valueOf(
                onlyUnread ? selectedBg : getColor(R.color.m1_surface)));
        buttonUnread.setTextColor(onlyUnread ? primary : getColor(R.color.m1_text_secondary));
        buttonUnread.setStrokeColor(ColorStateList.valueOf(
                onlyUnread ? primary : getColor(R.color.m1_divider)));

        buttonAll.setBackgroundTintList(ColorStateList.valueOf(
                onlyUnread ? getColor(R.color.m1_surface) : selectedBg));
        buttonAll.setTextColor(onlyUnread ? getColor(R.color.m1_text_secondary) : primary);
        buttonAll.setStrokeColor(ColorStateList.valueOf(
                onlyUnread ? getColor(R.color.m1_divider) : primary));
    }

    private void loadCacheThenRefresh() {
        statusText.setText("正在连接官方公告接口…");
        executor.execute(() -> {
            NoticeRepository.CachedResult cached = null;
            try {
                cached = repository.loadCache();
            } catch (Exception ignored) {
            }
            final NoticeRepository.CachedResult result = cached;
            mainHandler.post(() -> {
                if (isFinishing()) {
                    return;
                }
                if (result != null) {
                    allNotices.clear();
                    allNotices.addAll(result.notices);
                    applyFilter();
                    statusText.setText("已显示本地缓存，正在检查更新…");
                }
                refresh(false);
            });
        });
    }

    private void refresh(boolean silent) {
        if (refreshing || isFinishing()) {
            return;
        }
        refreshing = true;
        loadingBar.setVisibility(View.VISIBLE);
        swipeRefresh.setRefreshing(true);
        executor.execute(() -> {
            NoticeRepository.CachedResult result = null;
            Exception failure = null;
            try {
                result = repository.fetch();
            } catch (Exception error) {
                failure = error;
            }
            final NoticeRepository.CachedResult fetched = result;
            final Exception error = failure;
            mainHandler.post(() -> {
                if (isFinishing()) {
                    return;
                }
                refreshing = false;
                loadingBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                if (fetched != null) {
                    allNotices.clear();
                    allNotices.addAll(fetched.notices);
                    applyFilter();
                } else {
                    if (!silent) {
                        showMessage("刷新失败：" + (error == null ? "未知错误" : error.getMessage()));
                    }
                    applyFilter();
                }
            });
        });
    }

    private void confirmMarkAllRead() {
        int unread = readStateStore.unreadCount(allNotices);
        if (unread == 0) {
            showMessage("当前没有未读公告");
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.mark_all_title)
                .setMessage(getString(R.string.mark_all_message, unread))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    readStateStore.markAllRead(allNotices);
                    applyFilter();
                    showMessage("已将 " + unread + " 条公告标为已读");
                })
                .show();
    }

    private void openNotice(Notice notice) {
        readStateStore.markRead(notice.id);
        adapter.notifyDataSetChanged();
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra(DetailActivity.EXTRA_ID, notice.id);
        intent.putExtra(DetailActivity.EXTRA_TYPE, notice.type);
        intent.putExtra(DetailActivity.EXTRA_TITLE, notice.title);
        intent.putExtra(DetailActivity.EXTRA_DATE, notice.date);
        intent.putExtra(DetailActivity.EXTRA_CONTENT, notice.content);
        startActivity(intent);
    }

    private void applyFilter() {
        String keyword = searchInput.getText() == null ? ""
                : searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Notice> filtered = new ArrayList<>();
        for (Notice notice : allNotices) {
            if (onlyUnread && readStateStore.isRead(notice.id)) {
                continue;
            }
            String haystack = (notice.title + " " + notice.type + " "
                    + NoticeParser.plainText(notice.content)).toLowerCase(Locale.ROOT);
            if (keyword.isEmpty() || haystack.contains(keyword)) {
                filtered.add(notice);
            }
        }
        adapter.submit(filtered);
        boolean empty = filtered.isEmpty();
        emptyContainer.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            boolean noData = allNotices.isEmpty();
            emptyTitle.setText(noData ? R.string.empty_title : R.string.empty_search_title);
            emptyDesc.setText(noData ? R.string.empty_desc : R.string.empty_search_desc);
        }
        updateStatus();
    }

    private void updateStatus() {
        int unread = readStateStore.unreadCount(allNotices);
        String time = new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date());
        statusText.setText("共 " + allNotices.size() + " 条 · " + unread + " 条未读 · 更新于 " + time);
    }

    private void showMessage(String message) {
        Snackbar.make(swipeRefresh, message, Snackbar.LENGTH_LONG).show();
    }

    private void hideKeyboard() {
        InputMethodManager manager = getSystemService(InputMethodManager.class);
        if (manager != null && searchInput != null) {
            manager.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }
    }
}
