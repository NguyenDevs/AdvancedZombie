package org.nguyendevs.advancedZombie.gui;

import java.util.ArrayList;
import java.util.List;

public final class LoreWrap {

    private LoreWrap() {
    }

    public static List<String> wrap(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isBlank()) {
            lines.add("");
            return lines;
        }
        String[] words = text.trim().split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            if (current.length() > 0 && current.length() + 1 + word.length() > maxWidth) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (word.length() > maxWidth) {
                if (current.length() > 0) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                int start = 0;
                while (start < word.length()) {
                    int end = Math.min(word.length(), start + maxWidth);
                    lines.add(word.substring(start, end));
                    start = end;
                }
            } else {
                if (current.length() > 0) {
                    current.append(' ');
                }
                current.append(word);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }
}
