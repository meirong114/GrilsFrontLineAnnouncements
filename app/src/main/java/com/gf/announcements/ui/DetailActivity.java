package com.gf.announcements.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.gf.announcements.R;
import com.gf.announcements.data.NoticeParser;

public class DetailActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "notice_id";
    public static final String EXTRA_TYPE = "notice_type";
    public static final String EXTRA_TITLE = "notice_title";
    public static final String EXTRA_DATE = "notice_date";
    public static final String EXTRA_CONTENT = "notice_content";

    private WebView webView;
    private String content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String type = getIntent().getStringExtra(EXTRA_TYPE);
        String date = getIntent().getStringExtra(EXTRA_DATE);
        content = getIntent().getStringExtra(EXTRA_CONTENT);
        if (title == null || title.isEmpty()) title = "公告详情";
        if (type == null || type.isEmpty()) type = "公告";
        if (date == null) date = "";
        if (content == null) content = "";

        MaterialToolbar toolbar = findViewById(R.id.detailToolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_detail);
        final String shareTitle = title;
        final String shareText = title + "\n" + NoticeParser.OFFICIAL_PAGE;
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_share) {
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_SUBJECT, shareTitle);
                share.putExtra(Intent.EXTRA_TEXT, shareText);
                startActivity(Intent.createChooser(share, getString(R.string.share)));
                return true;
            }
            if (item.getItemId() == R.id.action_reload) {
                loadContent();
                return true;
            }
            if (item.getItemId() == R.id.action_open_official) {
                openUrl(NoticeParser.OFFICIAL_PAGE);
                return true;
            }
            return false;
        });

        TextView detailMeta = findViewById(R.id.detailMeta);
        detailMeta.setText((type + "  " + date).trim());
        ((TextView) findViewById(R.id.detailTitle)).setText(title);
        ((MaterialButton) findViewById(R.id.detailOpenButton))
                .setOnClickListener(v -> openUrl(NoticeParser.OFFICIAL_PAGE));

        webView = findViewById(R.id.webView);
        webView.setBackgroundColor(0xFFFFFFFF);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setSupportZoom(true);
        webView.getSettings().setBuiltInZoomControls(true);
        webView.getSettings().setDisplayZoomControls(false);
        webView.getSettings().setSupportMultipleWindows(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleLink(url, view);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleLink(request.getUrl().toString(), view);
            }

            private boolean handleLink(String url, WebView view) {
                if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                    // 普通网页链接留在 WebView 内加载，不跳外部浏览器
                    view.loadUrl(url);
                }
                // 非 http(s) 协议（intent:、market:、应用 scheme 等）直接拦截，不拉起外部 App
                return true;
            }
        });
        loadContent();
    }

    private void loadContent() {
        webView.loadDataWithBaseURL(NoticeParser.OFFICIAL_PAGE,
                NoticeParser.buildDocumentHtml(content), "text/html", "UTF-8", null);
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException error) {
            Snackbar.make(webView, "没有可以打开该链接的应用", Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }
        super.onDestroy();
    }
}
