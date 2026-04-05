package com.beriii.studyvault.utils;

public class MarkdownHelper {
    public static String parseMarkdownToHtml(String rawText) {
        if (rawText == null) return "";
        String result = rawText;
        
        // Bold: **text**
        result = result.replaceAll("\\*\\*(.*?)\\*\\*", "<b>$1</b>");
        // Italic: *text* or _text_
        result = result.replaceAll("(?<!\\*)\\*(?!\\*)(.*?)(?<!\\*)\\*(?!\\*)", "<i>$1</i>");
        result = result.replaceAll("\\b_(.*?)_\\b", "<i>$1</i>");
        // Strikethrough: ~~text~~
        result = result.replaceAll("~~(.*?)~~", "<strike>$1</strike>");
        
        // Bullet points: lines starting with "- " or "* "
        result = result.replaceAll("(?m)^[\\*\\-] (.*)$", "• $1");

        // Convert standard newlines to HTML breaks since android Html.fromHtml loves <br>
        result = result.replace("\n", "<br>");
        
        return result;
    }
}
