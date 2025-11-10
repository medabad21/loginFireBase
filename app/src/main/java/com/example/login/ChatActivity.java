package com.example.login;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EditText messageInput;
    private Button sendButton;
    private TextView typingIndicator, onlineStatusIndicator;
    private ChatAdapter chatAdapter;
    private ArrayList<Message> messagesList;
    private DatabaseReference chatsRef, typingStatusRef, presenceRef;
    private FirebaseUser currentUser;
    private String receiverEmail, chatId, currentUserEmail;
    private static final String CHAT_ID_DELIMITER = "---";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        recyclerView = findViewById(R.id.recyclerView);
        messageInput = findViewById(R.id.messageInput);
        sendButton = findViewById(R.id.sendButton);
        typingIndicator = findViewById(R.id.typingIndicator);
        onlineStatusIndicator = findViewById(R.id.onlineStatusIndicator);

        messagesList = new ArrayList<>();
        chatAdapter = new ChatAdapter(this, messagesList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(chatAdapter);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        currentUserEmail = currentUser.getEmail();
        receiverEmail = getIntent().getStringExtra("receiver_email");

        if (TextUtils.isEmpty(receiverEmail)) {
            Toast.makeText(this, "No user selected!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        chatId = createChatId(currentUserEmail, receiverEmail);
        chatsRef = FirebaseDatabase.getInstance().getReference("chats").child(chatId);
        typingStatusRef = FirebaseDatabase.getInstance().getReference("typing_status").child(chatId);
        presenceRef = FirebaseDatabase.getInstance().getReference("presence");

        loadMessages();
        setupTypingIndicator();
        setupOnlineStatusIndicator();
        markMessagesAsRead();

        sendButton.setOnClickListener(v -> sendMessage());
    }

    private String createChatId(String email1, String email2) {
        String user1 = email1.replace(".", "_");
        String user2 = email2.replace(".", "_");
        if (user1.compareTo(user2) < 0) {
            return user1 + CHAT_ID_DELIMITER + user2;
        } else {
            return user2 + CHAT_ID_DELIMITER + user1;
        }
    }

    private void loadMessages() {
        chatsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                messagesList.clear();
                for (DataSnapshot msgSnap : snapshot.getChildren()) {
                    Message msg = msgSnap.getValue(Message.class);
                    if (msg != null) {
                        messagesList.add(msg);
                    }
                }
                chatAdapter.notifyDataSetChanged();
                recyclerView.scrollToPosition(messagesList.size() - 1);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void sendMessage() {
        String msgText = messageInput.getText().toString().trim();
        if (TextUtils.isEmpty(msgText)) return;

        Message message = new Message(currentUserEmail, msgText, System.currentTimeMillis(), "TEXT", null);
        chatsRef.push().setValue(message);
        messageInput.setText("");
        typingStatusRef.child(currentUserEmail.replace(".", "_")).setValue(false);
    }

    private void setupTypingIndicator() {
        messageInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                typingStatusRef.child(currentUserEmail.replace(".", "_")).setValue(s.length() > 0);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        typingStatusRef.child(receiverEmail.replace(".", "_")).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean isTyping = snapshot.getValue(Boolean.class);
                if (isTyping != null && isTyping) {
                    typingIndicator.setVisibility(View.VISIBLE);
                } else {
                    typingIndicator.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
    
    private void setupOnlineStatusIndicator() {
        presenceRef.child(receiverEmail.replace(".", "_")).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean isOnline = snapshot.getValue(Boolean.class);
                if (isOnline != null && isOnline) {
                    onlineStatusIndicator.setVisibility(View.VISIBLE);
                } else {
                    onlineStatusIndicator.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void markMessagesAsRead() {
        chatsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot msgSnap : snapshot.getChildren()) {
                    Message msg = msgSnap.getValue(Message.class);
                    if (msg != null && !msg.isRead() && msg.getSender().equals(receiverEmail)) {
                        msgSnap.getRef().child("read").setValue(true);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
