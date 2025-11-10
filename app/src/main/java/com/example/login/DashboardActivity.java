package com.example.login;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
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

public class DashboardActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener, RecentChatsAdapter.OnDeleteClickListener {

    private DrawerLayout drawerLayout;
    private RecyclerView recentChatsRecyclerView;
    private RecentChatsAdapter recentChatsAdapter;
    private ArrayList<RecentChat> recentChatsList;
    private DatabaseReference chatsRef, usersRef, presenceRef;
    private FirebaseAuth auth;
    private HashMap<String, String> userNamesMap;
    private HashMap<String, Boolean> onlineStatusMap;
    private static final String CHAT_ID_DELIMITER = "---";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        FloatingActionButton fabNewChat = findViewById(R.id.fab_new_chat);
        fabNewChat.setOnClickListener(v -> showEnterChatDialog());

        auth = FirebaseAuth.getInstance();
        chatsRef = FirebaseDatabase.getInstance().getReference("chats");
        usersRef = FirebaseDatabase.getInstance().getReference("users");
        presenceRef = FirebaseDatabase.getInstance().getReference("presence");
        userNamesMap = new HashMap<>();
        onlineStatusMap = new HashMap<>();

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        TextView navHeaderEmail = navigationView.getHeaderView(0).findViewById(R.id.nav_header_email);
        navHeaderEmail.setText(currentUser.getEmail());

        recentChatsRecyclerView = findViewById(R.id.recentChatsRecyclerView);
        recentChatsList = new ArrayList<>();
        recentChatsAdapter = new RecentChatsAdapter(recentChatsList, this, this);
        recentChatsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        recentChatsRecyclerView.setAdapter(recentChatsAdapter);

        setupPresenceSystem();
        loadUsernamesAndThenRecentChats();
    }

    private void setupPresenceSystem() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) return;
        String currentUserKey = currentUser.getEmail().replace(".", "_");
        DatabaseReference myPresenceRef = presenceRef.child(currentUserKey);

        DatabaseReference connectedRef = FirebaseDatabase.getInstance().getReference(".info/connected");
        connectedRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean connected = snapshot.getValue(Boolean.class);
                if (connected) {
                    myPresenceRef.setValue(true);
                    myPresenceRef.onDisconnect().setValue(false);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });

        presenceRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                onlineStatusMap.clear();
                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    String userEmailKey = userSnapshot.getKey();
                    Boolean isOnline = userSnapshot.getValue(Boolean.class);
                    if (userEmailKey != null && isOnline != null) {
                        onlineStatusMap.put(userEmailKey.replace("_", "."), isOnline);
                    }
                }
                updateOnlineStatusInList();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void updateOnlineStatusInList() {
        for (RecentChat chat : recentChatsList) {
            chat.setOnline(onlineStatusMap.getOrDefault(chat.getEmail(), false));
        }
        recentChatsAdapter.notifyDataSetChanged();
    }

    private void showEnterChatDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Start New Chat");

        final EditText emailInput = new EditText(this);
        emailInput.setHint("Enter user's email");
        builder.setView(emailInput);

        builder.setPositiveButton("Chat", (dialog, which) -> {
            String receiverEmail = emailInput.getText().toString().trim();
            FirebaseUser currentUser = auth.getCurrentUser();

            if (TextUtils.isEmpty(receiverEmail)) {
                Toast.makeText(DashboardActivity.this, "Please enter an email", Toast.LENGTH_SHORT).show();
                return;
            }

            // ✅ Prevent user from chatting with themselves
            if (currentUser != null && receiverEmail.equals(currentUser.getEmail())) {
                Toast.makeText(DashboardActivity.this, "You can't chat with yourself.", Toast.LENGTH_SHORT).show();
                return;
            }

            usersRef.orderByChild("email").equalTo(receiverEmail).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        Intent intent = new Intent(DashboardActivity.this, ChatActivity.class);
                        intent.putExtra("receiver_email", receiverEmail);
                        startActivity(intent);
                    } else {
                        Toast.makeText(DashboardActivity.this, "User not found.", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(DashboardActivity.this, "Database error. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void loadUsernamesAndThenRecentChats() {
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userNamesMap.clear();
                for (DataSnapshot userSnap : snapshot.getChildren()) {
                    String email = userSnap.child("email").getValue(String.class);
                    String username = userSnap.child("name").getValue(String.class);
                    if (email != null && username != null) {
                        userNamesMap.put(email, username);
                    }
                }
                loadRecentChats();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadRecentChats() {
        String currentUserEmail = auth.getCurrentUser().getEmail();
        String currentUserKey = currentUserEmail.replace(".", "_");

        chatsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                HashMap<String, RecentChat> chatMap = new HashMap<>();

                for (DataSnapshot chatSnap : snapshot.getChildren()) {
                    String chatId = chatSnap.getKey();
                    if (chatId != null && chatId.contains(currentUserKey)) {
                        DataSnapshot lastMessageSnap = null;
                        for (DataSnapshot mSnap : chatSnap.getChildren()) {
                            lastMessageSnap = mSnap;
                        }

                        if (lastMessageSnap != null) {
                            Message lastMsg = lastMessageSnap.getValue(Message.class);
                            if (lastMsg != null) {
                                String otherUserEmail = getOtherUserEmail(chatId, currentUserEmail);
                                if(otherUserEmail != null && !otherUserEmail.isEmpty()){
                                    String name = userNamesMap.getOrDefault(otherUserEmail, otherUserEmail);
                                    chatMap.put(otherUserEmail, new RecentChat(name, lastMsg.getText(), otherUserEmail, lastMsg.getTimestamp(), lastMsg.isRead(), lastMsg.getSender()));
                                }
                            }
                        }
                    }
                }
                recentChatsList.clear();
                recentChatsList.addAll(chatMap.values());
                Collections.sort(recentChatsList, (o1, o2) -> Long.compare(o2.getTimestamp(), o1.getTimestamp()));
                updateOnlineStatusInList();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private String getOtherUserEmail(String chatId, String currentUserEmail) {
        String currentUserKey = currentUserEmail.replace(".", "_");
        String[] users = chatId.split(CHAT_ID_DELIMITER);
        if (users.length != 2) {
            return null; // Invalid chatId format
        }
        String userKey1 = users[0];
        String userKey2 = users[1];

        String otherUserKey = currentUserKey.equals(userKey1) ? userKey2 : userKey1;
        return otherUserKey.replace("_", ".");
    }

    @Override
    public void onDeleteClick(int position) {
        RecentChat chat = recentChatsList.get(position);
        String currentUserEmail = auth.getCurrentUser().getEmail();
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
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_chats) {
            // already here
        } else if (id == R.id.nav_logout) {
            FirebaseUser currentUser = auth.getCurrentUser();
            if (currentUser != null) {
                presenceRef.child(currentUser.getEmail().replace(".", "_")).setValue(false);
            }
            auth.signOut();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}
