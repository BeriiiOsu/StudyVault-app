package com.beriii.studyvault.view.fragment;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.beriii.studyvault.R;
import com.beriii.studyvault.utils.NoteColorHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;

public class NoteColorBottomSheet extends BottomSheetDialogFragment {

    public interface OnColorPickedListener {
        void onColorPicked(String colorKey);
    }

    private static final String ARG_CURRENT_KEY = "current_key";

    private String selectedKey = null;
    private OnColorPickedListener listener;

    public static NoteColorBottomSheet newInstance(@Nullable String currentKey) {
        NoteColorBottomSheet sheet = new NoteColorBottomSheet();
        Bundle args = new Bundle();
        if (currentKey != null) args.putString(ARG_CURRENT_KEY, currentKey);
        sheet.setArguments(args);
        return sheet;
    }

    public void setListener(OnColorPickedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.bottom_sheet_note_color_picker, container, false);
        if (getArguments() != null) selectedKey = getArguments().getString(ARG_CURRENT_KEY);

        LinearLayout colorRow = root.findViewById(R.id.colorRow);
        LinearLayout bgRow = root.findViewById(R.id.backgroundRow);

        populateSolidColorRow(colorRow);
        populateBackgroundRow(bgRow);
        return root;
    }

    private void populateSolidColorRow(LinearLayout row) {
        row.removeAllViews();
        List<String> keys = new ArrayList<>(NoteColorHelper.getColorKeys());
        for (String key : keys) {
            int color = NoteColorHelper.resolveNoteColor(requireContext(), key);
            row.addView(buildSwatch(key, color, null));
        }
    }

    private void populateBackgroundRow(LinearLayout row) {
        row.removeAllViews();
        List<String> keys = new ArrayList<>(NoteColorHelper.getBackgroundKeys());
        for (String key : keys) {
            Drawable d = NoteColorHelper.resolveBackgroundDrawable(requireContext(), key);
            row.addView(buildSwatch(key, Color.TRANSPARENT, d));
        }
    }

    private View buildSwatch(String key, int solidColor, @Nullable Drawable backgroundDrawable) {
        float density = getResources().getDisplayMetrics().density;
        int tilePx = (int) (density * 56);
        int marginPx = (int) (density * 6);

        FrameLayout swatch = new FrameLayout(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(tilePx, tilePx);
        lp.setMargins(marginPx, marginPx, marginPx, marginPx);
        swatch.setLayoutParams(lp);
        swatch.setForeground(makeRippleMask());

        View fill = new View(requireContext());
        FrameLayout.LayoutParams fillLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        fill.setLayoutParams(fillLp);
        if (backgroundDrawable != null) {
            fill.setBackground(backgroundDrawable);
        } else {
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.RECTANGLE);
            shape.setCornerRadius(density * 12);
            shape.setColor(solidColor);
            shape.setStroke((int) density,
                    ContextCompat.getColor(requireContext(), R.color.grey));
            fill.setBackground(shape);
        }
        swatch.addView(fill);

        boolean isSelected = selectedKey != null && selectedKey.equalsIgnoreCase(key);
        if (isSelected) {
            View scrim = new View(requireContext());
            scrim.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            GradientDrawable scrimShape = new GradientDrawable();
            scrimShape.setShape(GradientDrawable.RECTANGLE);
            scrimShape.setCornerRadius(density * 12);
            scrimShape.setColor(0x55000000);
            scrim.setBackground(scrimShape);
            swatch.addView(scrim);

            ImageView check = new ImageView(requireContext());
            FrameLayout.LayoutParams checkLp = new FrameLayout.LayoutParams(
                    (int) (density * 24), (int) (density * 24));
            checkLp.gravity = Gravity.CENTER;
            check.setLayoutParams(checkLp);
            check.setImageResource(R.drawable.ic_check_swatch);
            check.setImageTintList(ColorStateList.valueOf(Color.WHITE));
            swatch.addView(check);
        }

        swatch.setClickable(true);
        swatch.setFocusable(true);
        swatch.setContentDescription(key);
        swatch.setOnClickListener(v -> {
            if (listener != null) listener.onColorPicked(key);
            dismissAllowingStateLoss();
        });
        return swatch;
    }
    @Nullable
    private Drawable makeRippleMask() {
        try {
            TypedValue tv = new TypedValue();
            requireContext().getTheme().resolveAttribute(
                    android.R.attr.selectableItemBackgroundBorderless, tv, true);
            return ContextCompat.getDrawable(requireContext(), tv.resourceId);
        } catch (Exception e) {
            return null;
        }
    }
}
