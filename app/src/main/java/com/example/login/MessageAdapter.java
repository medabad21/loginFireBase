package com.example.login;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageViewHolder> {

    private ArrayList<Message> messagesList;
    private String currentUserEmail;

    public MessageAdapter(ArrayList<Message> messagesList, String currentUserEmail) {
        this.messagesList = messagesList;
        this.currentUserEmail = currentUserEmail;
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        Message message = messagesList.get(position);
        holder.messageText.setText(message.getText());
        holder.messageSender.setText(message.getSender());

        // Different background for current user's messages
        if (currentUserEmail.equals(message.getSender())) {
            holder.itemView.setBackgroundResource(R.drawable.bg_message_current);
        } else {
            holder.itemView.setBackgroundResource(R.drawable.bg_message_other);
        }
    }

    @Override
    public int getItemCount() {
        return messagesList.size();
    }

    public static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText, messageSender;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.messageText);
            messageSender = itemView.findViewById(R.id.messageSender);
        }
    }
}
