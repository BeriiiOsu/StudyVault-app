package com.beriii.studyvault.view.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.beriii.studyvault.R;
import com.beriii.studyvault.model.entity.Achievement;
import com.beriii.studyvault.utils.DateUtils;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class AchievementAdapter extends RecyclerView.Adapter<AchievementAdapter.AchViewHolder> {

    private final Context context;
    private List<Achievement> achievements = new ArrayList<>();

    public AchievementAdapter(Context context) {
        this.context = context;
    }

    public void setAchievements(List<Achievement> list) {
        this.achievements = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_achievement, parent, false);
        return new AchViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull AchViewHolder h, int position) {
        Achievement ach = achievements.get(position);
        boolean unlocked = ach.isUnlocked();

        h.tvName.setText(ach.getName());
        h.tvDesc.setText(ach.getDescription());
        h.tvXp.setText("+" + ach.getXpReward() + " XP");

        // Icon
        int iconRes = resolveIcon(ach.getIconName());
        h.ivIcon.setImageResource(iconRes);

        if (unlocked) {
            h.card.setAlpha(1f);
            h.ivIcon.setColorFilter(null);
            h.tvName.setAlpha(1f);
            h.tvDesc.setAlpha(1f);
            h.ivLock.setVisibility(View.GONE);
            h.badge.setAlpha(1f);

            int badgeColor = badgeColor(ach.getIconName());
            h.badge.getBackground().setTint(ContextCompat.getColor(context, badgeColor));

            if (ach.getUnlockedAt() > 0) {
                h.tvDate.setVisibility(View.VISIBLE);
                h.tvDate.setText("Unlocked " + DateUtils.formatDate(ach.getUnlockedAt()));
            } else {
                h.tvDate.setVisibility(View.GONE);
            }
        } else {
            // Greyed out locked state
            h.card.setAlpha(0.55f);
            h.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.grey));
            h.tvName.setAlpha(0.6f);
            h.tvDesc.setAlpha(0.6f);
            h.ivLock.setVisibility(View.VISIBLE);
            h.badge.getBackground().setTint(ContextCompat.getColor(context, R.color.grey));
            h.tvDate.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return achievements.size();
    }


    private int resolveIcon(String iconName) {
        if (iconName == null) return R.drawable.ic_trophy;
        switch (iconName) {
            case "ic_streak_fire": return R.drawable.ic_streak_fire;
            case "ic_flashcard":   return R.drawable.ic_flashcard;
            case "ic_note":        return R.drawable.ic_note;
            case "ic_timer":       return R.drawable.ic_timer;
            case "ic_pin":         return R.drawable.ic_pin;
            case "ic_hide":        return R.drawable.ic_hide;
            case "ic_lock":        return R.drawable.ic_lock;
            case "ic_camera":      return R.drawable.ic_camera;
            default:               return R.drawable.ic_trophy;
        }
    }

    private int badgeColor(String iconName) {
        if (iconName == null) return R.color.black;
        switch (iconName) {
            case "ic_streak_fire": return R.color.black;
            case "ic_flashcard":   return R.color.black;
            case "ic_note":        return R.color.black;
            case "ic_timer":       return R.color.black;
            default:               return R.color.black;
        }
    }

    static class AchViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView card;
        FrameLayout badge;
        ImageView ivIcon, ivLock;
        TextView tvName, tvDesc, tvXp, tvDate;

        AchViewHolder(@NonNull View v) {
            super(v);
            card   = v.findViewById(R.id.cardAchievement);
            badge  = v.findViewById(R.id.iconBadge);
            ivIcon = v.findViewById(R.id.ivAchIcon);
            ivLock = v.findViewById(R.id.ivLock);
            tvName = v.findViewById(R.id.tvAchName);
            tvDesc = v.findViewById(R.id.tvAchDesc);
            tvXp   = v.findViewById(R.id.tvAchXp);
            tvDate = v.findViewById(R.id.tvAchDate);
        }
    }
}