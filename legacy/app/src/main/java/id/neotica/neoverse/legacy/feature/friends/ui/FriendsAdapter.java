package id.neotica.neoverse.legacy.feature.friends.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import id.neotica.neoverse.legacy.R;
import id.neotica.neoverse.legacy.feature.friends.domain.FriendsData;
import id.neotica.neoverse.legacy.model.Friend;
import id.neotica.neoverse.legacy.model.FriendRequest;

public class FriendsAdapter extends BaseAdapter {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_REQUEST = 1;
    private static final int TYPE_FRIEND = 2;

    public interface Listener {
        void onAccept(FriendRequest request);

        void onDeclineOrCancel(FriendRequest request);

        void onChat(Friend friend);

        void onUnfriend(Friend friend);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final Listener listener;
    private final List<Row> rows = new ArrayList<Row>();

    public FriendsAdapter(Context context, Listener listener) {
        this.context = context;
        this.inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        this.listener = listener;
    }

    public void setData(FriendsData data) {
        rows.clear();
        if (data != null) {
            if (!data.requests.isEmpty()) {
                rows.add(Row.header(context.getString(R.string.friends_requests_header)));
                for (int i = 0; i < data.requests.size(); i++) {
                    rows.add(Row.request(data.requests.get(i)));
                }
            }
            if (!data.friends.isEmpty()) {
                rows.add(Row.header(context.getString(R.string.friends_list_header)));
                for (int i = 0; i < data.friends.size(); i++) {
                    rows.add(Row.friend(data.friends.get(i)));
                }
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public Row getItem(int position) {
        return rows.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getViewTypeCount() {
        return 3;
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).type;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Row row = getItem(position);
        ViewHolder holder;

        if (convertView == null) {
            int layout;
            if (row.type == TYPE_HEADER) {
                layout = R.layout.item_friends_header;
            } else if (row.type == TYPE_REQUEST) {
                layout = R.layout.item_friend_request;
            } else {
                layout = R.layout.item_friend;
            }
            convertView = inflater.inflate(layout, parent, false);
            holder = new ViewHolder();
            holder.header = (TextView) convertView.findViewById(R.id.tv_friends_header);
            holder.name = (TextView) convertView.findViewById(R.id.tv_friend_name);
            holder.direction = (TextView) convertView.findViewById(R.id.tv_friend_direction);
            holder.accept = (Button) convertView.findViewById(R.id.btn_friend_accept);
            holder.decline = (Button) convertView.findViewById(R.id.btn_friend_decline);
            holder.cancel = (Button) convertView.findViewById(R.id.btn_friend_cancel);
            holder.chat = (Button) convertView.findViewById(R.id.btn_friend_chat);
            holder.unfriend = (Button) convertView.findViewById(R.id.btn_friend_unfriend);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        if (row.type == TYPE_HEADER) {
            holder.header.setText(row.header);
        } else if (row.type == TYPE_REQUEST) {
            final FriendRequest request = row.request;
            holder.name.setText(request.displayName());
            holder.direction.setText(request.incoming
                    ? R.string.friends_incoming
                    : R.string.friends_outgoing);
            holder.accept.setVisibility(request.incoming ? View.VISIBLE : View.GONE);
            holder.decline.setVisibility(request.incoming ? View.VISIBLE : View.GONE);
            holder.cancel.setVisibility(request.incoming ? View.GONE : View.VISIBLE);
            holder.accept.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onAccept(request);
                }
            });
            holder.decline.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDeclineOrCancel(request);
                }
            });
            holder.cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onDeclineOrCancel(request);
                }
            });
        } else {
            final Friend friend = row.friend;
            holder.name.setText(friend.displayName());
            holder.chat.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onChat(friend);
                }
            });
            holder.unfriend.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    listener.onUnfriend(friend);
                }
            });
        }
        return convertView;
    }

    public static class Row {
        final int type;
        final String header;
        final FriendRequest request;
        final Friend friend;

        private Row(int type, String header, FriendRequest request, Friend friend) {
            this.type = type;
            this.header = header;
            this.request = request;
            this.friend = friend;
        }

        static Row header(String header) {
            return new Row(TYPE_HEADER, header, null, null);
        }

        static Row request(FriendRequest request) {
            return new Row(TYPE_REQUEST, null, request, null);
        }

        static Row friend(Friend friend) {
            return new Row(TYPE_FRIEND, null, null, friend);
        }
    }

    private static class ViewHolder {
        TextView header;
        TextView name;
        TextView direction;
        Button accept;
        Button decline;
        Button cancel;
        Button chat;
        Button unfriend;
    }
}
