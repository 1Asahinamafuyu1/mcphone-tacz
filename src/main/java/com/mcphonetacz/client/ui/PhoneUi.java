package com.mcphonetacz.client.ui;

import com.november.mcphone.api.client.ui.PhoneCanvas;
import com.november.mcphone.api.client.ui.PhoneStyle;
import net.minecraft.network.chat.Component;

/**
 * Drawing primitives for the phone page.
 *
 * <p>A deliberate copy of the helpers the App already had: MCphone's own {@code GuiUtil}
 * lives outside the {@code api} package, and only {@code api} is meant for add-ons.
 */
public final class PhoneUi {

    private PhoneUi() {
    }

    public static String tr(String key) {
        return Component.translatable(key).getString();
    }

    public static String fit(PhoneCanvas c, String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        if (c.font().width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int room = Math.max(0, maxWidth - c.font().width(ellipsis));
        return c.font().plainSubstrByWidth(text, room) + ellipsis;
    }

    public static void text(PhoneCanvas c, String text, int x, int y, int maxWidth, int color) {
        c.graphics().drawString(c.font(), fit(c, text, maxWidth), x, y + 2, color, false);
    }

    /** Right-aligned text; returns the drawn width so the caller can size its left column. */
    public static int right(PhoneCanvas c, String text, int right, int y, int maxWidth, int color) {
        String shown = fit(c, text, maxWidth);
        int width = c.font().width(shown);
        c.graphics().drawString(c.font(), shown, right - width, y + 2, color, false);
        return width;
    }

    public static void center(PhoneCanvas c, String text, int x, int y, int width, int color) {
        String shown = fit(c, text, width - 2);
        c.graphics().drawString(c.font(), shown, x + (width - c.font().width(shown)) / 2, y + 2, color, false);
    }

    public static void button(PhoneCanvas c, int x, int y, int width, int height, String text, boolean active) {
        PhoneStyle style = c.style();
        boolean hover = c.hovered(x, y, width, height);
        int background = active ? style.accentColor()
                : (hover ? style.buttonHoverColor() : style.buttonColor());
        int color = active ? style.screenBackground() : style.bodyColor();
        c.graphics().fill(x, y, x + width, y + height, background);
        center(c, text, x, y, width, color);
    }

    public static void pair(PhoneCanvas c, int x, int y, int width, String label, String value) {
        PhoneStyle style = c.style();
        columns(c, x, y, width, label, value, style.subtleColor(), style.bodyColor());
    }

    /**
     * Two-column row: the value keeps its full text (up to the row minus a 10px reserve) and
     * the label takes whatever is left. The old order was the other way round, which is why
     * short values came out as {@code +3...} on a 120px screen.
     */
    public static void columns(PhoneCanvas c, int x, int y, int width, String label, String value,
                               int labelColor, int valueColor) {
        String shownValue = fit(c, value, Math.max(0, width - 10));
        int valueWidth = c.font().width(shownValue);
        String shownLabel = fit(c, label, Math.max(0, width - 3 - valueWidth));
        c.graphics().drawString(c.font(), shownLabel, x, y + 2, labelColor, false);
        c.graphics().drawString(c.font(), shownValue, x + width - valueWidth, y + 2, valueColor, false);
    }

    public static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
