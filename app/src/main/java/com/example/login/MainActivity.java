package com.example.login;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText username, password;
    private Button loginButton;
    private TextView registerLink, forgotPasswordLink;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();

        // ✅ Check if the user is already logged in
        if (auth.getCurrentUser() != null) {
            startActivity(new Intent(MainActivity.this, DashboardActivity.class));
            finish(); // Close the login screen so the user can't go back to it
            return;   // Skip the rest of the login setup
        }

        setContentView(R.layout.activity_main);

        username = findViewById(R.id.username);
        password = findViewById(R.id.password);
        loginButton = findViewById(R.id.login_button);
        registerLink = findViewById(R.id.register_link);
        forgotPasswordLink = findViewById(R.id.forgot_password_link);

        // ⚡ طلب صلاحية الإشعارات (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        loginButton.setOnClickListener(v -> {
            String enteredUsername = username.getText().toString().trim();
            String enteredPassword = password.getText().toString().trim();

            if (TextUtils.isEmpty(enteredUsername) || TextUtils.isEmpty(enteredPassword)) {
                Toast.makeText(MainActivity.this, "Please fill in both fields.", Toast.LENGTH_SHORT).show();
                return;
            }

            auth.signInWithEmailAndPassword(enteredUsername, enteredPassword)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            // ✅ المستخدم سجل الدخول بنجاح
                            FirebaseUser currentUser = auth.getCurrentUser();
                            if (currentUser != null) {
                                // The UID is more reliable than the email for a database key
                                saveFCMToken(currentUser.getUid()); 
                            }

                            startActivity(new Intent(MainActivity.this, DashboardActivity.class));
                            finish();
                        } else {
                            Toast.makeText(MainActivity.this, "Authentication failed.", Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        registerLink.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, RegisterActivity.class)));

        forgotPasswordLink.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void showForgotPasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Forgot Password");

        final EditText emailInput = new EditText(this);
        emailInput.setHint("Enter your registered email");
        builder.setView(emailInput);

        builder.setPositiveButton("Reset Password", (dialog, which) -> {
            String email = emailInput.getText().toString().trim();

            if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(MainActivity.this, "Please enter a valid email address.", Toast.LENGTH_LONG).show();
                return;
            }

            auth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            String successMessage = "If an account exists for " + email +
                                    ", a password reset email has been sent. Please check your inbox and spam folder.";
                            Toast.makeText(MainActivity.this, successMessage, Toast.LENGTH_LONG).show();
                        } else {
                            String errorMessage = "Failed to send reset email. Error: " +
                                    task.getException().getMessage();
                            Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                        }
                    });
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    // 🔔 وظيفة حفظ FCM Token فـ Realtime Database
    private void saveFCMToken(String userId) {
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w("FCM", "فشل فالحصول على التوكن", task.getException());
                        return;
                    }

                    String token = task.getResult();
                    Log.d("FCM", "توكن الجهاز: " + token);

                    // Use the UID as the key for better security and consistency
                    DatabaseReference ref = FirebaseDatabase.getInstance()
                            .getReference("users").child(userId);
                    ref.child("fcmToken").setValue(token)
                            .addOnSuccessListener(aVoid -> Log.d("FCM", "Token تم تخزينه بنجاح"))
                            .addOnFailureListener(e -> Log.w("FCM", "فشل فالتخزين", e));
                });
    }
}
