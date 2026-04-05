package com.beriii.studyvault.utils;

import android.graphics.Typeface;
import android.text.Html;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;

public class SpannableHelper {

    public static String toHtml(Spanned text) {
        return Html.toHtml(text, Html.TO_HTML_PARAGRAPH_LINES_INDIVIDUAL);
    }

    public static Spanned fromHtml(String html) {
        if (html == null || html.isEmpty()) {
            return new SpannableStringBuilder("");
        }
        return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT);
    }

    public static String toPlainText(Spanned text) {
        return text.toString();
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
}
