package com.mcphonetacz.client.ui;

import com.november.mcphone.api.client.ui.PhoneCanvas;
import com.november.mcphone.api.client.ui.PhoneStyle;

/**
 * A thin scrollbar for the phone's lists.
 *
 * <p>Row lists on a 120px screen can be far longer than the viewport — a gun with a
 * dozen Apotheosis affixes plus enchantments is the normal case. Scrolling alone works,
 * but nothing on screen says how much is left, so every list gets a 3px track with a
 * proportional thumb, and the thumb can be dragged.
 *
 * <p>The page owns the scroll value; this class only owns the geometry.
 */
public final class ScrollBar {

    private static final int WIDTH = 3;

    private int x;
    private int top;
    private int height;
    private int rowsPerPage;
    private int maxScroll;
    private boolean dragging;

    /** Called every frame by whichever list is currently drawn. */
    public void layout(int x, int top, int height, int rowsPerPage, int maxScroll) {
        this.x = x;
        this.top = top;
        this.height = height;
        this.rowsPerPage = Math.max(1, rowsPerPage);
        this.maxScroll = Math.max(0, maxScroll);
    }

    public boolean visible() {
        return maxScroll > 0 && height > 0;
    }

    private int thumbHeight() {
        int total = rowsPerPage + maxScroll;
        if (total <= 0) {
            return height;
        }
        return Math.max(6, height * rowsPerPage / total);
    }

    private int thumbTop(int scroll) {
        int thumb = thumbHeight();
        int track = height - thumb;
        if (maxScroll <= 0 || track <= 0) {
            return top;
        }
        return top + track * scroll / maxScroll;
    }

    public void render(PhoneCanvas c, int scroll) {
        if (!visible()) {
            return;
        }
        PhoneStyle style = c.style();
        int right = x + WIDTH;
        c.graphics().fill(x, top, right, top + height, style.buttonColor());
        int thumb = thumbHeight();
        int thumbY = thumbTop(scroll);
        c.graphics().fill(x, thumbY, right, thumbY + thumb, style.subtleColor());
    }

    public boolean hit(double mx, double my) {
        if (!visible()) {
            return false;
        }
        return mx >= x - 2 && mx < x + WIDTH + 2 && my >= top && my < top + height;
    }

    /** Scroll value for a thumb centred on {@code my}. */
    public int scrollFor(double my) {
        int thumb = thumbHeight();
        int track = height - thumb;
        int max = maxScroll;
        if (track <= 0 || max <= 0) {
            return 0;
        }
        double ratio = (my - top - thumb / 2.0) / track;
        int value = (int) Math.round(ratio * max);
        return Math.max(0, Math.min(max, value));
    }

    public void beginDrag() {
        dragging = true;
    }

    public void endDrag() {
        dragging = false;
    }

    public boolean dragging() {
        return dragging;
    }
}
