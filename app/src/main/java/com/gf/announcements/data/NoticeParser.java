package com.gf.announcements.data;

import com.gf.announcements.model.Notice;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NoticeParser {
    public static final String API_URL =
            "https://gfcn-webserver.sunborngame.com/zones/website/game_notice_list/6";
    public static final String IMAGE_BASE =
            "https://gf-cn.oss-cn-beijing.aliyuncs.com/website/cms/";
    public static final String OFFICIAL_PAGE =
            "https://gf-cn.sunborngame.com/Notice/gameNotice.html?type=6";

    private static final Pattern RELATIVE_IMAGE = Pattern.compile(
            "(src\\s*=\\s*[\"'])(?!https?:|data:|file:|//)([^\"']+)([\"'])",
            Pattern.CASE_INSENSITIVE);

    private NoticeParser() {
    }

    public static List<Notice> parse(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (root.optInt("code", -1) != 0) {
            throw new JSONException("服务器返回错误：" + root.optString("message", "未知错误"));
        }
        JSONObject data = root.optJSONObject("data");
        if (data == null) {
            throw new JSONException("接口缺少 data 字段");
        }
        List<Notice> result = new ArrayList<>();
        JSONArray list = data.optJSONArray("list");
        if (list == null) {
            return result;
        }
        for (int i = 0; i < list.length(); i++) {
            JSONObject item = list.optJSONObject(i);
            if (item == null) {
                continue;
            }
            result.add(new Notice(
                    item.optLong("Id"),
                    item.optString("Type", "公告"),
                    item.optString("Title", "无标题"),
                    item.optString("Date", ""),
                    item.optString("Content", ""),
                    item.optString("Site", "")));
        }
        return result;
    }

    public static String plainText(String html) {
        if (html == null) {
            return "";
        }
        String text = html.replaceAll("(?i)<br\\s*/?>", " ")
                .replaceAll("(?i)</p\\s*>", " ")
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&");
        return text.replaceAll("\\s+", " ").trim();
    }

    public static String buildDocumentHtml(String content) {
        Matcher matcher = RELATIVE_IMAGE.matcher(content == null ? "" : content);
        StringBuffer fixed = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(fixed, Matcher.quoteReplacement(
                    matcher.group(1) + IMAGE_BASE + matcher.group(2) + matcher.group(3)));
        }
        matcher.appendTail(fixed);
        return "<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0,maximum-scale=5.0\">"
                + "<style>body{margin:18px;color:#20262c;background:#fff;font-family:sans-serif;"
                + "font-size:16px;line-height:1.75;word-break:break-word;overflow-wrap:anywhere;}"
                + "p{margin:0 0 14px;}img{max-width:100%!important;height:auto!important;"
                + "display:block;margin:12px auto;border-radius:0px;}a{color:#3F51B5;}</style></head><body>"
                + fixed + "</body></html>";
    }

    public static String shortDate(String date) {
        if (date != null && date.length() >= 10) {
            return date.substring(5, 10).replace('-', '/');
        }
        return date == null ? "" : date.toLowerCase(Locale.ROOT);
    }
}
