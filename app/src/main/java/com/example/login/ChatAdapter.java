package com.example.login;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.MessageViewHolder> {

    private Context context;
    private ArrayList<Message> messagesList;

    public ChatAdapter(Context context, ArrayList<Message> messagesList) {
        this.context = context;
        this.messagesList = messagesList;
    }

    @Override
    public int getItemViewType(int position) {
        String currentUserEmail = FirebaseAuth.getInstance().getCurrentUser().getEmail();
        if (messagesList.get(position).getSender().equals(currentUserEmail))
            return 1; // sent
        else
            return 2; // received
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view;
        if (viewType == 1)
            view = LayoutInflater.from(context).inflate(R.layout.item_message_sent, parent, false);
        else
            view = LayoutInflater.from(context).inflate(R.layout.item_message_received, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        holder.bind(messagesList.get(position));
    }

    @Override
    public int getItemCount() {
        return messagesList.size();
    }

    public static class MessageViewHolder extends RecyclerView.ViewHolder {

        private TextView messageText;
        private ImageView imageMessage;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.messageText);
            imageMessage = itemView.findViewById(R.id.imageMessage);
        }

        public void bind(Message message) {
            boolean isImage = "IMAGE".equals(message.getType());
            imageMessage.setVisibility(isImage ? View.VISIBLE : View.GONE);
            messageText.setVisibility(isImage ? View.GONE : View.VISIBLE);

            if (isImage) {
                Glide.with(itemView.getContext()).load(message.getFileUrl()).into(imageMessage);
            } else {
                messageText.setText(message.getText());
                if(!"TEXT".equals(message.getType())){
                     messageText.setOnClickListener(v -> {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(message.getFileUrl()));
                        itemView.getContext().startActivity(intent);
                    });
                }
            }
        }
    }
}
