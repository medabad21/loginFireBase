package com.example.login;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public class HomeActivity extends AppCompatActivity {

    private Button logoutBtn;
    FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        logoutBtn = findViewById(R.id.logoutBtn);
        auth = FirebaseAuth.getInstance();

        // تحقق من حالة المستخدم المتصل
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, MainActivity.class));  // إعادة توجيه المستخدم إلى صفحة تسجيل الدخول
            finish();  // إغلاق HomeActivity
        }

        logoutBtn.setOnClickListener(v -> logoutUser());
    }

    private void logoutUser() {
        auth.signOut();
        startActivity(new Intent(this, MainActivity.class));  // العودة إلى MainActivity بعد تسجيل الخروج
        finish();  // إغلاق HomeActivity
    }
}
