package com.example.quizapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

/**
 * Base class for every screen that requires an authenticated role. UI routing is
 * only a convenience; Realtime Database rules remain the authoritative guard.
 */
public abstract class RoleProtectedActivity extends AppCompatActivity {
    public static final String USERS_NODE = "users";
    public static final String ROLE_STUDENT = "student";
    public static final String ROLE_TEACHER = "teacher";

    protected abstract String requiredRole();

    @Override
    protected void onStart() {
        super.onStart();
        verifyAccess();
    }

    private void verifyAccess() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            openLogin();
            return;
        }

        FirebaseDatabase.getInstance().getReference(USERS_NODE)
                .child(currentUser.getUid())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User profile = snapshot.getValue(User.class);
                        String role = profile == null ? null : profile.getRole();
                        if (requiredRole().equals(role)) {
                            return;
                        }

                        if (ROLE_TEACHER.equals(role) || ROLE_STUDENT.equals(role)) {
                            Intent intent = new Intent(RoleProtectedActivity.this,
                                    ROLE_TEACHER.equals(role) ? TeacherHomeActivity.class : StudentHomeActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        } else {
                            auth.signOut();
                            Toast.makeText(RoleProtectedActivity.this,
                                    "Your account profile is invalid. Please sign in again.", Toast.LENGTH_LONG).show();
                            openLogin();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        auth.signOut();
                        Toast.makeText(RoleProtectedActivity.this,
                                "Unable to verify account access.", Toast.LENGTH_LONG).show();
                        openLogin();
                    }
                });
    }

    protected void openLogin() {
        Intent intent = new Intent(this, Login.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
