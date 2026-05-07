package com.beriii.studyvault.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.Editable;
import android.text.Html;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.DynamicDrawableSpan;
import android.text.style.ImageSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;

import java.io.File;

import androidx.core.content.ContextCompat;

import com.beriii.studyvault.R;

public class SpannableHelper {

    public static final char OBJ_REPLACEMENT = '\uFFFC';
    private static final char MARKER_CHECKED = '\uE001';
    private static final char MARKER_UNCHECKED = '\uE002';

    public static final String ATTACHMENT_SRC_PREFIX = "sv-attachment://";

    private SpannableHelper() { }

    public static String toHtml(Spanned text) {
        if (text == null) return "";
        SpannableStringBuilder work = new SpannableStringBuilder(text);
        CheckboxSpan[] spans = work.getSpans(0, work.length(), CheckboxSpan.class);
        for (int i = spans.length - 1; i >= 0; i--) {
            CheckboxSpan span = spans[i];
            int start = work.getSpanStart(span);
            int end = work.getSpanEnd(span);
            if (start < 0 || end < 0 || end > work.length() || start >= end) continue;
            char marker = span.isChecked() ? MARKER_CHECKED : MARKER_UNCHECKED;
            work.removeSpan(span);
            work.replace(start, end, String.valueOf(marker));
        }
        String html = Html.toHtml(work, Html.TO_HTML_PARAGRAPH_LINES_INDIVIDUAL);
        html = html
                .replace("&#xe001;", "<checkbox checked=\"true\"/>")
                .replace("&#xE001;", "<checkbox checked=\"true\"/>")
                .replace("&#xe002;", "<checkbox checked=\"false\"/>")
                .replace("&#xE002;", "<checkbox checked=\"false\"/>");
        return html;
    }
    public static Spanned fromHtml(String html) {
        return fromHtml(html, null, null);
    }

    public static Spanned fromHtml(String html, Context context) {
        return fromHtml(html, context, null);
    }

    public static Spanned fromHtml(String html, Context context, Html.ImageGetter imageGetter) {
        if (html == null || html.isEmpty()) {
            return new SpannableStringBuilder("");
        }
        String prepared = html
                .replaceAll("(?i)<checkbox\\s+checked=\"true\"\\s*/>", String.valueOf(MARKER_CHECKED))
                .replaceAll("(?i)<checkbox\\s+checked=\"false\"\\s*/>", String.valueOf(MARKER_UNCHECKED));
        Spanned parsed = Html.fromHtml(prepared, Html.FROM_HTML_MODE_COMPACT, imageGetter, null);
        if (context == null) {
            return parsed;
        }
        SpannableStringBuilder builder = new SpannableStringBuilder(parsed);
        for (int i = builder.length() - 1; i >= 0; i--) {
            char c = builder.charAt(i);
            if (c == MARKER_CHECKED || c == MARKER_UNCHECKED) {
                boolean checked = (c == MARKER_CHECKED);
                builder.replace(i, i + 1, String.valueOf(OBJ_REPLACEMENT));
                CheckboxSpan span = new CheckboxSpan(context, checked);
                builder.setSpan(span, i, i + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return builder;
    }

    public static String toPlainText(Spanned text) {
        if (text == null) return "";
        return text.toString().replace(String.valueOf(OBJ_REPLACEMENT), "[ ]");
    }


    public static void toggleBold(Spannable text, int start, int end) {
        toggleStyle(text, start, end, Typeface.BOLD);
    }

    public static void toggleItalic(Spannable text, int start, int end) {
        toggleStyle(text, start, end, Typeface.ITALIC);
    }

    public static void toggleUnderline(Spannable text, int start, int end) {
        UnderlineSpan[] spans = text.getSpans(start, end, UnderlineSpan.class);
        if (spans.length > 0) {
            for (UnderlineSpan span : spans) {
                text.removeSpan(span);
            }
        } else {
            text.setSpan(new UnderlineSpan(), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static void toggleStrikethrough(Spannable text, int start, int end) {
        StrikethroughSpan[] spans = text.getSpans(start, end, StrikethroughSpan.class);
        if (spans.length > 0) {
            for (StrikethroughSpan span : spans) {
                text.removeSpan(span);
            }
        } else {
            text.setSpan(new StrikethroughSpan(), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private static void toggleStyle(Spannable text, int start, int end, int style) {
        StyleSpan[] spans = text.getSpans(start, end, StyleSpan.class);
        boolean found = false;
        for (StyleSpan span : spans) {
            if (span.getStyle() == style) {
                text.removeSpan(span);
                found = true;
            }
        }
        if (!found) {
            text.setSpan(new StyleSpan(style), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static int insertAttachmentImage(Editable text, int position,
                                            long attachmentId, Drawable thumbnail) {
        if (text == null || thumbnail == null) return position;
        int pos = Math.max(0, Math.min(position, text.length()));
        boolean needsLeadingNewline = pos > 0 && text.charAt(pos - 1) != '\n';
        String insertion = (needsLeadingNewline ? "\n" : "") + OBJ_REPLACEMENT + "\n";
        text.insert(pos, insertion);
        int imgStart = pos + (needsLeadingNewline ? 1 : 0);
        int imgEnd = imgStart + 1;
        int density = (int) Math.min(thumbnail.getIntrinsicWidth(), 600);
        int targetW = Math.max(1, density);
        int targetH = thumbnail.getIntrinsicHeight() > 0
                ? (int) Math.ceil(thumbnail.getIntrinsicHeight()
                        * (targetW / (float) thumbnail.getIntrinsicWidth()))
                : targetW;
        thumbnail.setBounds(0, 0, targetW, targetH);
        ImageSpan span = new ImageSpan(
                thumbnail, ATTACHMENT_SRC_PREFIX + attachmentId, ImageSpan.ALIGN_BOTTOM);
        text.setSpan(span, imgStart, imgEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return pos + insertion.length();
    }

    public static long parseAttachmentId(ImageSpan span) {
        if (span == null) return -1L;
        String src = span.getSource();
        if (src == null || !src.startsWith(ATTACHMENT_SRC_PREFIX)) return -1L;
        try {
            return Long.parseLong(src.substring(ATTACHMENT_SRC_PREFIX.length()));
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    public static int insertCheckbox(Editable text, int position, Context context) {
        if (text == null || context == null) return position;
        int pos = Math.max(0, Math.min(position, text.length()));
        boolean needsLeadingNewline = pos > 0 && text.charAt(pos - 1) != '\n';
        String insertion = (needsLeadingNewline ? "\n" : "") + OBJ_REPLACEMENT + " ";
        text.insert(pos, insertion);
        int cbStart = pos + (needsLeadingNewline ? 1 : 0);
        int cbEnd = cbStart + 1;
        CheckboxSpan span = new CheckboxSpan(context, false);
        text.setSpan(span, cbStart, cbEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return pos + insertion.length();
    }

    public static boolean toggleCheckboxAt(Spannable text, int offset, Context context) {
        if (text == null) return false;
        int probeStart = Math.max(0, offset);
        int probeEnd = Math.min(text.length(), offset + 1);
        if (probeStart >= probeEnd) return false;
        CheckboxSpan[] spans = text.getSpans(probeStart, probeEnd, CheckboxSpan.class);
        if (spans.length == 0) return false;
        CheckboxSpan existing = spans[0];
        int start = text.getSpanStart(existing);
        int end = text.getSpanEnd(existing);
        boolean newChecked = !existing.isChecked();
        text.removeSpan(existing);
        CheckboxSpan replacement = (context != null)
                ? new CheckboxSpan(context, newChecked)
                : new CheckboxSpan(existing, newChecked);
        text.setSpan(replacement, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return true;
    }

    public static class CheckboxSpan extends DynamicDrawableSpan {
        private final boolean checked;
        private final Drawable drawable;

        public CheckboxSpan(Context context, boolean checked) {
            super(ALIGN_BOTTOM);
            this.checked = checked;
            int res = checked ? R.drawable.ic_checkbox_checked : R.drawable.ic_checkbox_unchecked;
            Drawable d = ContextCompat.getDrawable(context, res);
            if (d != null) {
                int size = (int) (context.getResources().getDisplayMetrics().density * 22);
                d.setBounds(0, 0, size, size);
            }
            this.drawable = d;
        }

        CheckboxSpan(CheckboxSpan previous, boolean newChecked) {
            super(ALIGN_BOTTOM);
            this.checked = newChecked;
            this.drawable = previous.drawable;
        }

        public boolean isChecked() { return checked; }

        @Override
        public Drawable getDrawable() {
            return drawable;
        }
    }
}
