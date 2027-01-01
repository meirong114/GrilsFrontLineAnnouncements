package com.gf.announcements.ui;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.gf.announcements.R;
import com.gf.announcements.data.NoticeParser;
import com.gf.announcements.data.ReadStateStore;
import com.gf.announcements.model.Notice;

import java.util.ArrayList;
import java.util.List;

public class NoticeAdapter extends RecyclerView.Adapter<NoticeAdapter.NoticeViewHolder> {
    public interface OnNoticeClickListener {
        void onClick(Notice notice);
    }

    private final List<Notice> items = new ArrayList<>();
    private final OnNoticeClickListener listener;
    private final ReadStateStore readStateStore;

    public NoticeAdapter(OnNoticeClickListener listener, ReadStateStore readStateStore) {
        this.listener = listener;
        this.readStateStore = readStateStore;
    }

    public void submit(List<Notice> notices) {
        items.clear();
        items.addAll(notices);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoticeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notice, parent, false);
        return new NoticeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoticeViewHolder holder, int position) {
        Notice notice = items.get(position);
        boolean unread = !readStateStore.isRead(notice.id);

        holder.typeTag.setText(TextUtils.isEmpty(notice.type) ? "公告" : notice.type);
        holder.unreadTag.setVisibility(unread ? View.VISIBLE : View.GONE);
        holder.dateText.setText(notice.date.length() >= 10
                ? notice.date.substring(0, 10) : notice.date);
        holder.titleText.setText(notice.title);
        holder.titleText.setTextColor(holder.itemView.getContext()
                .getColor(unread ? R.color.m1_text_primary : R.color.m1_text_secondary));

        String summary = NoticeParser.plainText(notice.content);
        holder.summaryText.setText(TextUtils.isEmpty(summary) ? "点击查看完整图文内容" : summary);

        View.OnClickListener click = v -> listener.onClick(notice);
        holder.itemView.setOnClickListener(click);
        holder.readMoreButton.setOnClickListener(click);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class NoticeViewHolder extends RecyclerView.ViewHolder {
        final TextView typeTag;
        final TextView unreadTag;
        final TextView dateText;
        final TextView titleText;
        final TextView summaryText;
        final MaterialButton readMoreButton;

        NoticeViewHolder(@NonNull View itemView) {
            super(itemView);
            typeTag = itemView.findViewById(R.id.typeTag);
            unreadTag = itemView.findViewById(R.id.unreadTag);
            dateText = itemView.findViewById(R.id.dateText);
            titleText = itemView.findViewById(R.id.titleText);
            summaryText = itemView.findViewById(R.id.summaryText);
            readMoreButton = itemView.findViewById(R.id.readMoreButton);
        }
    }
}
