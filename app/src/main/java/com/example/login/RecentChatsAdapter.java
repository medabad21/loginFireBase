package com.example.login;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

public class RecentChatsAdapter extends RecyclerView.Adapter<RecentChatsAdapter.RecentChatViewHolder> {

    private ArrayList<RecentChat> recentChats;
    private Context context;
    private OnDeleteClickListener onDeleteClickListener;
    private String currentUserEmail;

    public interface OnDeleteClickListener {
        void onDeleteClick(int position);
    }

    public RecentChatsAdapter(ArrayList<RecentChat> recentChats, Context context, OnDeleteClickListener onDeleteClickListener) {
        this.recentChats = recentChats;
        this.context = context;
        this.onDeleteClickListener = onDeleteClickListener;
        this.currentUserEmail = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getEmail();
    }

    @NonNull
    @Override
    public RecentChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_recent_chat, parent, false);
        return new RecentChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecentChatViewHolder holder, int position) {
        RecentChat chat = recentChats.get(position);
        holder.chatName.setText(chat.getName());
        holder.lastMessage.setText(chat.getLastMessage());

        // Highlight unread messages
        if (!chat.isLastMessageRead() && !chat.getLastMessageSender().equals(currentUserEmail)) {
            holder.lastMessage.setTextColor(ContextCompat.getColor(context, R.color.recent_message_color));
            holder.lastMessage.setTypeface(null, Typeface.BOLD);
        } else {
            holder.lastMessage.setTextColor(Color.GRAY);
            holder.lastMessage.setTypeface(null, Typeface.NORMAL);
        }
        
        // Show online indicator
        holder.onlineIndicator.setVisibility(chat.isOnline() ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, ChatActivity.class);
            intent.putExtra("receiver_email", chat.getEmail());
            context.startActivity(intent);
        });

        holder.deleteButton.setOnClickListener(v -> {
            if (onDeleteClickListener != null) {
                onDeleteClickListener.onDeleteClick(position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return recentChats.size();
    }

    public static class RecentChatViewHolder extends RecyclerView.ViewHolder {
        TextView chatName, lastMessage;
        ImageView avatar;
        ImageButton deleteButton;
        View onlineIndicator;

        public RecentChatViewHolder(@NonNull View itemView) {
            super(itemView);
            chatName = itemView.findViewById(R.id.recentChatName);
            lastMessage = itemView.findViewById(R.id.recentChatLastMessage);
            avatar = itemView.findViewById(R.id.avatarImageView);
            deleteButton = itemView.findViewById(R.id.deleteChatButton);
            onlineIndicator = itemView.findViewById(R.id.onlineIndicator);
        }
    }
}
