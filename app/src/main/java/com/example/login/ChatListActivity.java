package com.example.login;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;

public class ChatListActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener, RecentChatsAdapter.OnDeleteClickListener {

    private DrawerLayout drawerLayout;
    private RecyclerView recentChatsRecyclerView;
    private RecentChatsAdapter recentChatsAdapter;
    private ArrayList<RecentChat> recentChats;
    private DatabaseReference chatsRef, usersRef, presenceRef;
    private FirebaseAuth mAuth;
    private String currentUserEmail;
    private HashMap<String, String> userNamesMap;
    private HashMap<String, Boolean> onlineStatusMap;
    private static final String CHAT_ID_DELIMITER = "---";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        recentChatsRecyclerView = findViewById(R.id.recentChatsRecyclerView);
        recentChatsRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        recentChats = new ArrayList<>();
        recentChatsAdapter = new RecentChatsAdapter(recentChats, this, this);
        recentChatsRecyclerView.setAdapter(recentChatsAdapter);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        currentUserEmail = currentUser.getEmail();

        TextView navHeaderEmail = navigationView.getHeaderView(0).findViewById(R.id.nav_header_email);
        navHeaderEmail.setText(currentUserEmail);

        userNamesMap = new HashMap<>();
        onlineStatusMap = new HashMap<>();
        chatsRef = FirebaseDatabase.getInstance().getReference("chats");
        usersRef = FirebaseDatabase.getInstance().getReference("users");
        presenceRef = FirebaseDatabase.getInstance().getReference("presence");

        setupPresenceSystem();
        loadUsernamesAndThenRecentChats();
    }

    private void setupPresenceSystem() {
        String currentUserKey = currentUserEmail.replace(".", "_");
        DatabaseReference myPresenceRef = presenceRef.child(currentUserKey);
        myPresenceRef.setValue(true);
        myPresenceRef.onDisconnect().setValue(false);

        presenceRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                onlineStatusMap.clear();
                for (DataSnapshot userPresence : snapshot.getChildren()) {
                    String emailKey = userPresence.getKey();
                    Boolean isOnline = userPresence.getValue(Boolean.class);
                    if (emailKey != null && isOnline != null) {
                        onlineStatusMap.put(emailKey.replace("_", "."), isOnline);
                    }
                }
                updateChatListOnlineStatus();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updateChatListOnlineStatus() {
        for (RecentChat chat : recentChats) {
            chat.setOnline(onlineStatusMap.getOrDefault(chat.getEmail(), false));
        }
        recentChatsAdapter.notifyDataSetChanged();
    }

    private void loadUsernamesAndThenRecentChats() {
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userNamesMap.clear();
                for (DataSnapshot userSnap : snapshot.getChildren()) {
                    String email = userSnap.child("email").getValue(String.class);
                    String name = userSnap.child("name").getValue(String.class);
                    if (email != null && name != null) {
                        userNamesMap.put(email, name);
                    }
                }
                loadRecentChats();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ChatListActivity.this, "Failed to load user data.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadRecentChats() {
        String currentUserKey = currentUserEmail.replace(".", "_");
        chatsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                HashMap<String, RecentChat> chatMap = new HashMap<>();

                for (DataSnapshot chatSnap : snapshot.getChildren()) {
                    String chatId = chatSnap.getKey();
                    if (chatId != null && chatId.contains(currentUserKey)) {
                        DataSnapshot lastMessageSnap = null;
                        for (DataSnapshot messageSnap : chatSnap.getChildren()) {
                            lastMessageSnap = messageSnap;
                        }

                        if (lastMessageSnap != null) {
                            Message lastMessage = lastMessageSnap.getValue(Message.class);
                            if (lastMessage != null) {
                                String otherUserEmail = getOtherUserEmail(chatId);
                                if(otherUserEmail != null && !otherUserEmail.isEmpty()){
                                   String name = userNamesMap.getOrDefault(otherUserEmail, otherUserEmail);
                                   RecentChat chat = new RecentChat(name, lastMessage.getText(), otherUserEmail, lastMessage.getTimestamp(), lastMessage.isRead(), lastMessage.getSender());
                                   chatMap.put(otherUserEmail, chat);
                                }
                            }
                        }
                    }
                }
                updateChatList(new ArrayList<>(chatMap.values()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ChatListActivity.this, "Failed to load chats.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.nav_chats) {
            // Already on this screen
        } else if (item.getItemId() == R.id.nav_logout) {
            mAuth.signOut();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
    
    @Override
    public void onDeleteClick(int position) {
        RecentChat chat = recentChats.get(position);
        String otherUserEmail = chat.getEmail();

        String chatId = createChatId(currentUserEmail, otherUserEmail);
        chatsRef.child(chatId).removeValue().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "Chat deleted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to delete chat", Toast.LENGTH_SHORT).show();
            }
        });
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

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }

    private String getOtherUserEmail(String chatId) {
        String currentUserKey = currentUserEmail.replace(".", "_");
        String[] users = chatId.split(CHAT_ID_DELIMITER);
        if (users.length != 2) {
            return null; 
        }
        String userKey1 = users[0];
        String userKey2 = users[1];

        String otherUserKey = currentUserKey.equals(userKey1) ? userKey2 : userKey1;
        return otherUserKey.replace("_", ".");
    }

    private void updateChatList(ArrayList<RecentChat> chats) {
        recentChats.clear();
        recentChats.addAll(chats);
        Collections.sort(chats, (o1, o2) -> Long.compare(o2.getTimestamp(), o1.getTimestamp()));
        updateChatListOnlineStatus();
    }
}
