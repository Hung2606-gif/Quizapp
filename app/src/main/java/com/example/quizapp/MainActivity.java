package com.example.quizapp;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import androidx.annotation.NonNull;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialButton btnGoToLogin = findViewById(R.id.btn_go_to_login);
        if (btnGoToLogin != null) {
            btnGoToLogin.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, Login.class);
                startActivity(intent);
            });
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }
        FirebaseDatabase.getInstance().getReference(RoleProtectedActivity.USERS_NODE).child(user.getUid())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User profile = snapshot.getValue(User.class);
                        String role = profile == null ? null : profile.getRole();
                        Class<?> destination = RoleProtectedActivity.ROLE_TEACHER.equals(role)
                                ? TeacherHomeActivity.class
                                : RoleProtectedActivity.ROLE_STUDENT.equals(role) ? StudentHomeActivity.class : null;
                        if (destination == null) {
                            FirebaseAuth.getInstance().signOut();
                            return;
                        }
                        Intent intent = new Intent(MainActivity.this, destination);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        FirebaseAuth.getInstance().signOut();
                    }
                });
    }
}
