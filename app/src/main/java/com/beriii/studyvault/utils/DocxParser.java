package com.beriii.studyvault.utils;

import android.content.Context;
import android.net.Uri;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class DocxParser {
    public static String extractText(Context context, Uri uri) throws Exception {
        StringBuilder textBuilder = new StringBuilder();
        try (InputStream is = context.getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(is)) {
            
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.getName().equals("word/document.xml")) {
                    XmlPullParserFactory factory = XmlPullParserFactory.newInstance();
                    factory.setNamespaceAware(true);
                    XmlPullParser xpp = factory.newPullParser();
                    xpp.setInput(zis, null);

                    int eventType = xpp.getEventType();
                    boolean inText = false;
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        if (eventType == XmlPullParser.START_TAG) {
                            if (xpp.getName().equals("t")) {
                                inText = true;
                            }
                        } else if (eventType == XmlPullParser.TEXT) {
                            if (inText) {
                                textBuilder.append(xpp.getText());
                            }
                        } else if (eventType == XmlPullParser.END_TAG) {
                            if (xpp.getName().equals("t")) {
                                inText = false;
                            } else if (xpp.getName().equals("p")) {
                                textBuilder.append("\n"); // New paragraph
                            }
                        }
                        eventType = xpp.next();
                    }
                    break;
                }
            }
        }
        return textBuilder.toString();
    }
}
