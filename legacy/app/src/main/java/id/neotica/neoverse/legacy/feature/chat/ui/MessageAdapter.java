package id.neotica.neoverse.legacy.feature.chat.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import id.neotica.neoverse.legacy.R;
import id.neotica.neoverse.legacy.model.ChatMessage;
import id.neotica.neoverse.legacy.utils.FormatUtils;

public class MessageAdapter extends BaseAdapter {

    private static final int TYPE_RECEIVED = 0;
    private static final int TYPE_SENT = 1;

    private final LayoutInflater inflater;
    private final String currentUserId;
    private final List<ChatMessage> items = new ArrayList<ChatMessage>();

    public MessageAdapter(Context context, String currentUserId) {
        inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        this.currentUserId = currentUserId == null ? "" : currentUserId;
    }

    public void setItems(List<ChatMessage> messages) {
        items.clear();
        if (messages != null) {
            items.addAll(messages);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public ChatMessage getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return isMine(getItem(position)) ? TYPE_SENT : TYPE_RECEIVED;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ChatMessage message = getItem(position);
        boolean mine = isMine(message);
        ViewHolder holder;

        if (convertView == null) {
            int layout = mine ? R.layout.item_message_sent : R.layout.item_message_received;
            convertView = inflater.inflate(layout, parent, false);
            holder = new ViewHolder();
            holder.body = (TextView) convertView.findViewById(R.id.tv_message_body);
            holder.time = (TextView) convertView.findViewById(R.id.tv_message_time);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        holder.body.setText(message.body);
        holder.time.setText(FormatUtils.formatMessageTime(message.createdAt));
        return convertView;
    }

    private boolean isMine(ChatMessage message) {
        return currentUserId.length() > 0
                && message.senderId != null
                && message.senderId.equals(currentUserId);
    }

    private static class ViewHolder {
        TextView body;
        TextView time;
    }
}
