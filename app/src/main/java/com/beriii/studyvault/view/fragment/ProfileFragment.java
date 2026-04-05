package com.beriii.studyvault.view.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.dao.AchievementDao;
import com.beriii.studyvault.model.dao.UserProgressDao;
import com.beriii.studyvault.model.db.Database;
import com.beriii.studyvault.model.entity.Achievement;
import com.beriii.studyvault.model.entity.UserProgress;
import com.beriii.studyvault.utils.AppExecutors;
import com.beriii.studyvault.utils.PrefManager;
import com.beriii.studyvault.utils.ThemeManager;
import com.beriii.studyvault.view.adapter.AchievementAdapter;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;

public class ProfileFragment extends Fragment {

    private TextView tvDisplayName, tvRank, tvLevel, tvXp, tvStreak, tvTotalNotes, tvTotalPomodoros;
    private LinearProgressIndicator achievementsLoadingBar;
    private LinearProgressIndicator xpProgressBar;
    private RecyclerView recyclerViewAchievements;
    private AchievementAdapter achievementAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ThemeManager.applyFont(getActivity(), PrefManager.getInstance().getFontStyle());

        tvDisplayName    = view.findViewById(R.id.tvDisplayName);
        tvRank           = view.findViewById(R.id.tvRank);
        tvLevel          = view.findViewById(R.id.tvLevel);
        tvXp             = view.findViewById(R.id.tvXp);
        tvStreak         = view.findViewById(R.id.tvStreak);
        tvTotalNotes     = view.findViewById(R.id.tvTotalNotes);
        tvTotalPomodoros = view.findViewById(R.id.tvTotalPomodoros);
        xpProgressBar    = view.findViewById(R.id.xpProgressBar);
        achievementsLoadingBar = view.findViewById(R.id.achievementsLoadingBar);
        recyclerViewAchievements = view.findViewById(R.id.recyclerViewAchievements);

        String name = PrefManager.getInstance().getDisplayName();
        tvDisplayName.setText(name != null && !name.isEmpty() ? name : "Student");

        achievementAdapter = new AchievementAdapter(requireContext());
        recyclerViewAchievements.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerViewAchievements.setAdapter(achievementAdapter);
        recyclerViewAchievements.setNestedScrollingEnabled(false);

        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        if (!isAdded()) return;

        if (achievementsLoadingBar != null) {
            achievementsLoadingBar.setVisibility(View.VISIBLE);
        }

        Database db = Database.getInstance(requireContext());
        UserProgressDao upDao = new UserProgressDao(db);
        AchievementDao achDao = new AchievementDao(db);

        AppExecutors.getInstance().diskIO().execute(() -> {

            UserProgress up = upDao.get();

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                bindHeader(up);
            });

            List<Achievement> achievements = achDao.getAll();

            int unlockedCount = 0;
            for (Achievement a : achievements) {
                if (a.isUnlocked()) unlockedCount++;
            }
            int totalCount = achievements.size();

            final int finalUnlocked = unlockedCount;
            final int finalTotal    = totalCount;

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                updateXpSubtitle(up, finalUnlocked, finalTotal);
                achievementAdapter.setAchievements(achievements);
                achievementsLoadingBar.setVisibility(View.GONE);

                if (achievementsLoadingBar != null) {
                    achievementsLoadingBar.setVisibility(View.GONE);
                }
            });
        });
    }

    private void bindHeader(UserProgress up) {
        int level = UserProgress.calculateLevel(up.getXp());
        String rank = UserProgress.getRank(level);

        tvRank.setText(rank);
        tvLevel.setText("Level " + level);

        int xpInLevel = UserProgress.xpInCurrentLevel(up.getXp());
        int xpForNext = UserProgress.xpForNextLevel(up.getXp());
        int progress  = xpForNext > 0 ? (int) ((xpInLevel * 100f) / xpForNext) : 100;
        xpProgressBar.setProgressCompat(progress, true);

        tvXp.setText(xpInLevel + " / " + xpForNext + " XP");

        tvStreak.setText(String.valueOf(up.getCurrentStreak()));
        tvTotalNotes.setText(String.valueOf(up.getTotalNotes()));
        tvTotalPomodoros.setText(String.valueOf(up.getTotalPomodoros()));
    }

    private void updateXpSubtitle(UserProgress up, int unlockedCount, int totalCount) {
        int level     = UserProgress.calculateLevel(up.getXp());
        int xpInLevel = UserProgress.xpInCurrentLevel(up.getXp());
        int xpForNext = UserProgress.xpForNextLevel(up.getXp());

        String xpLine = xpInLevel + " / " + xpForNext + " XP  ·  "
                + unlockedCount + "/" + totalCount + " achievements";

        int nextRankLevel = UserProgress.getNextRankLevel(level);
        if (nextRankLevel != -1) {
            int levelsLeft = nextRankLevel - level;
            String nextRank = UserProgress.getRank(nextRankLevel);
            xpLine += "\n" + levelsLeft + " level" + (levelsLeft == 1 ? "" : "s")
                    + " until " + nextRank;
        }
        tvXp.setText(xpLine);
    }
}