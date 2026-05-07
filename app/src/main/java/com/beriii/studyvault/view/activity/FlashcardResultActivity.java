package com.beriii.studyvault.view.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.beriii.studyvault.R;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.utils.PrefManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;

public class FlashcardResultActivity extends AppCompatActivity {

    public static final int RESULT_RESTART = 101;
    public static final int RESULT_REVIEW_LEARNING = 102;

    public static final String EXTRA_KNOWN_COUNT = "known_count";
    public static final String EXTRA_LEARNING_COUNT = "learning_count";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flashcard_result);
        ThemeManager.applyFont(this, PrefManager.getInstance().getFontStyle());

        int knownCount = getIntent().getIntExtra(EXTRA_KNOWN_COUNT, 0);
        int learningCount = getIntent().getIntExtra(EXTRA_LEARNING_COUNT, 0);
        int totalCount = knownCount + learningCount;

        CircularProgressIndicator progressCircle = findViewById(R.id.progressCircle);
        TextView tvResultPercentage = findViewById(R.id.tvResultPercentage);
        TextView tvResultKnown = findViewById(R.id.tvResultKnown);
        TextView tvResultLearning = findViewById(R.id.tvResultLearning);
        MaterialButton btnReviewLearning = findViewById(R.id.btnReviewLearning);
        MaterialButton btnRestartAll = findViewById(R.id.btnRestartAll);

        int percent = totalCount == 0 ? 0 : Math.round(((float) knownCount / totalCount) * 100);
        progressCircle.setProgressCompat(percent, true);
        tvResultPercentage.setText(percent + "%");

        tvResultKnown.setText("Known: " + knownCount);
        tvResultLearning.setText("Learning: " + learningCount);

        if (learningCount == 0) {
            btnReviewLearning.setVisibility(View.GONE);
        } else {
            btnReviewLearning.setVisibility(View.VISIBLE);
            btnReviewLearning.setOnClickListener(v -> {
                setResult(RESULT_REVIEW_LEARNING);
                finish();
            });
        }

        btnRestartAll.setOnClickListener(v -> {
            setResult(RESULT_RESTART);
            finish();
        });
    }

    @Override
    public void onBackPressed() {
        setResult(RESULT_CANCELED);
        super.onBackPressed();
    }
}
