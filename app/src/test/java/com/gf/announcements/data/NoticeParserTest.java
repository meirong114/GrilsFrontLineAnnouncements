package com.gf.announcements.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.gf.announcements.model.Notice;

import org.junit.Test;

import java.util.List;

public class NoticeParserTest {
    @Test
    public void parsesOfficialResponseAndNullList() throws Exception {
        String json = "{\"code\":0,\"message\":\"\",\"data\":{\"list\":[{\"Id\":18615,"
                + "\"Type\":\"新闻\",\"Title\":\"测试\",\"Date\":\"2026-12-02 11:18:28\","
                + "\"Content\":\"<p>正文<br><img src=\\\"abc.jpeg\\\"></p>\",\"Marks\":1,\"Site\":\"\"}],"
                + "\"rotation\":[]}}";
        List<Notice> notices = NoticeParser.parse(json);
        assertEquals(1, notices.size());
        assertEquals(18615, notices.get(0).id);
        assertEquals("测试", notices.get(0).title);

        List<Notice> empty = NoticeParser.parse("{\"code\":0,\"data\":{\"list\":null}}");
        assertTrue(empty.isEmpty());
    }

    @Test(expected = org.json.JSONException.class)
    public void rejectsServerError() throws Exception {
        NoticeParser.parse("{\"code\":500,\"message\":\"busy\",\"data\":null}");
    }

    @Test
    public void rewritesOnlyRelativeImageSources() {
        String html = NoticeParser.buildDocumentHtml(
                "<img src=\"20380.jpeg\"><img src=\"https://cdn.example.com/a.jpg\">");
        assertTrue(html.contains("src=\"" + NoticeParser.IMAGE_BASE + "20380.jpeg\""));
        assertTrue(html.contains("src=\"https://cdn.example.com/a.jpg\""));
        assertFalse(html.contains("cms/https://"));
        assertEquals("正文 & 详情", NoticeParser.plainText("<p>正文<br>&amp;&nbsp;详情</p>"));
    }
}
