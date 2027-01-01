package com.gf.announcements.model;

public class Notice {
    public final long id;
    public final String type;
    public final String title;
    public final String date;
    public final String content;
    public final String site;

    public Notice(long id, String type, String title, String date, String content, String site) {
        this.id = id;
        this.type = type == null ? "" : type;
        this.title = title == null ? "" : title;
        this.date = date == null ? "" : date;
        this.content = content == null ? "" : content;
        this.site = site == null ? "" : site;
    }
}
