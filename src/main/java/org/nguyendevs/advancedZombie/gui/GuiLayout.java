package org.nguyendevs.advancedZombie.gui;

import java.util.ArrayList;
import java.util.List;

public final class GuiLayout {

    public static final int CONTENT_SLOTS = 45;

    private GuiLayout() {
    }

    public static List<Integer> slots(int itemCount) {
        if (itemCount <= 0) {
            return List.of();
        }
        int count = Math.min(itemCount, CONTENT_SLOTS);
        int bestCols = 1;
        int bestRows = count;
        double bestScore = Double.MAX_VALUE;
        int maxCols = Math.min(9, count);
        for (int cols = 1; cols <= maxCols; cols++) {
            int rows = (count + cols - 1) / cols;
            if (rows > 5) {
                continue;
            }
            int empty = cols * rows - count;
            double ratioDiff = Math.abs((cols / (double) rows) - (9.0 / 5.0));
            double score = empty * 2.0 + ratioDiff;
            if (score < bestScore) {
                bestScore = score;
                bestCols = cols;
                bestRows = rows;
            }
        }

        List<Integer> rowPositions = rowPositions(bestRows);
        List<Integer> result = new ArrayList<>(count);
        int index = 0;
        for (int row = 0; row < bestRows; row++) {
            int rowCount = Math.min(bestCols, count - index);
            List<Integer> colPositions = colPositions(rowCount);
            for (int col : colPositions) {
                result.add(rowPositions.get(row) * 9 + col);
                index++;
            }
        }
        return result;
    }

    private static List<Integer> rowPositions(int rows) {
        List<Integer> result = new ArrayList<>(rows);
        if (rows == 1) {
            result.add(2);
            return result;
        }
        for (int i = 0; i < rows; i++) {
            result.add((int) Math.round(i * 4.0 / (rows - 1)));
        }
        return result;
    }

    private static List<Integer> colPositions(int count) {
        List<Integer> result = new ArrayList<>(count);
        if (count <= 0) {
            return result;
        }
        if (count == 1) {
            result.add(4);
            return result;
        }
        if (count == 2) {
            result.add(2);
            result.add(6);
            return result;
        }
        if (count <= 4) {
            for (int i = 0; i < count; i++) {
                result.add(1 + (int) Math.round(i * 6.0 / (count - 1)));
            }
            return result;
        }
        for (int i = 0; i < count; i++) {
            result.add((int) Math.round(i * 8.0 / (count - 1)));
        }
        return result;
    }
}
