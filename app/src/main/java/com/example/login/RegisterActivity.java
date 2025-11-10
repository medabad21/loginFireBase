package com.example.login;

import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText username, email, password;
    private Button registerButton;
    private FirebaseAuth auth;
    private DatabaseReference usersRef;
    private DatabaseReference emailToUidRef;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        username = findViewById(R.id.username);
        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        registerButton = findViewById(R.id.register_button);
        auth = FirebaseAuth.getInstance();

        // Reference to users node
        usersRef = FirebaseDatabase.getInstance().getReference("users");

        // Reference to email-to-UID mapping node
        emailToUidRef = FirebaseDatabase.getInstance().getReference("emailToUid");

        registerButton.setOnClickListener(v -> {
            String userUsername = username.getText().toString().trim();
            String userEmail = email.getText().toString().trim();
            String userPassword = password.getText().toString().trim();

            if (userUsername.isEmpty() || userEmail.isEmpty() || userPassword.isEmpty()) {
                Toast.makeText(RegisterActivity.this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            auth.createUserWithEmailAndPassword(userEmail, userPassword)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            // Get UID
                            String userId = auth.getCurrentUser().getUid();

                            // Save user info
                            HashMap<String, String> userMap = new HashMap<>();
                            userMap.put("username", userUsername);
                            userMap.put("email", userEmail);
                            usersRef.child(userId).setValue(userMap);

                            // Save Email → UID mapping
                            emailToUidRef.child(encodeEmail(userEmail)).setValue(userId);

                            Toast.makeText(RegisterActivity.this, "Registration successful", Toast.LENGTH_SHORT).show();
                            finish(); // Go back to login screen
                        } else {
                            Toast.makeText(RegisterActivity.this, "Registration failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    // Helper method to encode email (replace '.' with ',') because Firebase keys cannot contain '.'
    private String encodeEmail(String email) {
        return email.replace(".", ",");
    }
}
