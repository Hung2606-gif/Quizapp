package com.example.quizapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class TeacherHistoryActivity extends RoleProtectedActivity implements QuizHistoryAdapter.OnQuizHistoryClickListener {

    @Override
    protected String requiredRole() {
        return ROLE_TEACHER;
    }

    private RecyclerView rvQuizHistory;
    private LinearLayout llEmptyHistory;
    private ProgressBar pbHistoryLoading;

    private QuizHistoryAdapter historyAdapter;
    private final List<Quiz> quizList = new ArrayList<>();

    private DatabaseReference mQuizzesRef;
    private DatabaseReference mResultsRef;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_history);

        Toolbar toolbar = findViewById(R.id.history_toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Quiz History & Marks");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        rvQuizHistory = findViewById(R.id.rv_quiz_history);
        llEmptyHistory = findViewById(R.id.ll_empty_history);
        pbHistoryLoading = findViewById(R.id.pb_history_loading);

        rvQuizHistory.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new QuizHistoryAdapter(quizList, this);
        rvQuizHistory.setAdapter(historyAdapter);

        mAuth = FirebaseAuth.getInstance();
        mQuizzesRef = FirebaseDatabase.getInstance().getReference("quizzes");
        mResultsRef = FirebaseDatabase.getInstance().getReference("results");

        loadQuizHistory();
    }

    private void loadQuizHistory() {
        pbHistoryLoading.setVisibility(View.VISIBLE);
        FirebaseUser currentUser = mAuth.getCurrentUser();
        String currentTeacherId = currentUser != null ? currentUser.getUid() : null;
        if (currentTeacherId == null) {
            pbHistoryLoading.setVisibility(View.GONE);
            openLogin();
            return;
        }

        mQuizzesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                pbHistoryLoading.setVisibility(View.GONE);
                quizList.clear();

                for (DataSnapshot item : snapshot.getChildren()) {
                    Quiz q = item.getValue(Quiz.class);
                    if (q != null) {
                        if (currentTeacherId.equals(q.getTeacherId())) {
                            quizList.add(q);
                        }
                    }
                }

                if (quizList.isEmpty()) {
                    historyAdapter.notifyDataSetChanged();
                    llEmptyHistory.setVisibility(View.VISIBLE);
                    rvQuizHistory.setVisibility(View.GONE);
                } else {
                    historyAdapter.notifyDataSetChanged();
                    llEmptyHistory.setVisibility(View.GONE);
                    rvQuizHistory.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                pbHistoryLoading.setVisibility(View.GONE);
                Toast.makeText(TeacherHistoryActivity.this, "Database Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                llEmptyHistory.setVisibility(View.VISIBLE);
                rvQuizHistory.setVisibility(View.GONE);
            }
        });
    }

    @Override
    public void onViewScores(Quiz quiz) {
        showStudentScoresDialog(quiz);
    }

    @Override
    public void onEditQuestions(Quiz quiz) {
        Intent intent = new Intent(TeacherHistoryActivity.this, ManageQuizActivity.class);
        intent.putExtra("QUIZ_ID", quiz.getQuizId());
        intent.putExtra("QUIZ_TITLE", quiz.getTitle());
        intent.putExtra("QUIZ_TOPIC", quiz.getTopic());
        startActivity(intent);
    }

    private void showStudentScoresDialog(Quiz quiz) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_student_scores, null);
        builder.setView(dialogView);

        TextView tvTitle = dialogView.findViewById(R.id.tv_dialog_quiz_title);
        TextView tvSub = dialogView.findViewById(R.id.tv_dialog_quiz_sub);
        ProgressBar pbLoading = dialogView.findViewById(R.id.pb_scores_loading);
        TextView tvNoScores = dialogView.findViewById(R.id.tv_no_scores);
        RecyclerView rvScores = dialogView.findViewById(R.id.rv_student_scores);
        MaterialButton btnClose = dialogView.findViewById(R.id.btn_close_scores);

        tvTitle.setText(quiz.getTitle() + " - Scores");
        tvSub.setText("Subject: " + (quiz.getTopic() != null ? quiz.getTopic() : "General"));

        rvScores.setLayoutManager(new LinearLayoutManager(this));
        List<QuizResult> results = new ArrayList<>();
        StudentScoreAdapter adapter = new StudentScoreAdapter(results);
        rvScores.setAdapter(adapter);

        AlertDialog dialog = builder.create();
        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();

        pbLoading.setVisibility(View.VISIBLE);
        rvScores.setVisibility(View.GONE);
        tvNoScores.setVisibility(View.GONE);

        // Query Firebase results for this quizId
        mResultsRef.orderByChild("quizId").equalTo(quiz.getQuizId())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        pbLoading.setVisibility(View.GONE);
                        results.clear();

                        if (snapshot.exists()) {
                            for (DataSnapshot item : snapshot.getChildren()) {
                                QuizResult r = item.getValue(QuizResult.class);
                                if (r != null) {
                                    results.add(r);
                                }
                            }
                        }

                        if (results.isEmpty()) {
                            tvNoScores.setVisibility(View.VISIBLE);
                            rvScores.setVisibility(View.GONE);
                        } else {
                            adapter.notifyDataSetChanged();
                            tvNoScores.setVisibility(View.GONE);
                            rvScores.setVisibility(View.VISIBLE);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        pbLoading.setVisibility(View.GONE);
                        tvNoScores.setText("Unable to load scores: " + error.getMessage());
                        tvNoScores.setVisibility(View.VISIBLE);
                        rvScores.setVisibility(View.GONE);
                    }
                });
    }
}
