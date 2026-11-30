package id.neotica.neoverse.legacy.feature.home.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import id.neotica.neoverse.legacy.R;
import id.neotica.neoverse.legacy.model.Conversation;
import id.neotica.neoverse.legacy.utils.FormatUtils;

public class ConversationAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private final List<Conversation> items = new ArrayList<Conversation>();

    public ConversationAdapter(Context context) {
        inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    }

    public void setItems(List<Conversation> conversations) {
        items.clear();
        if (conversations != null) {
            items.addAll(conversations);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Conversation getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_conversation, parent, false);
            holder = new ViewHolder();
            holder.name = (TextView) convertView.findViewById(R.id.tv_conversation_name);
            holder.time = (TextView) convertView.findViewById(R.id.tv_conversation_time);
            holder.preview = (TextView) convertView.findViewById(R.id.tv_conversation_preview);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Conversation conversation = getItem(position);
        holder.name.setText(conversation.displayName());
        holder.time.setText(FormatUtils.formatConversationTime(conversation.updatedAt));
        if (conversation.lastMessage == null || conversation.lastMessage.length() == 0) {
            holder.preview.setText(R.string.home_no_messages);
        } else {
            holder.preview.setText(conversation.lastMessage);
        }
        return convertView;
    }

    private static class ViewHolder {
        TextView name;
        TextView time;
        TextView preview;
    }
}
