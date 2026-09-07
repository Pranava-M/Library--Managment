package com.library.ui.swing;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The design system: one palette, one type scale, one set of radii. Every screen
 * reads its colours from here, so switching to the dark theme is a single call.
 */
public final class Theme {

    public enum Mode { LIGHT, DARK }

    private static Mode mode = Mode.LIGHT;
    private static final List<Runnable> LISTENERS = new ArrayList<>();

    // --- brand colours, identical in both modes -----------------------------
    public static final Color PRIMARY = new Color(0x4F46E5);
    public static final Color PRIMARY_DARK = new Color(0x4338CA);
    public static final Color PRIMARY_SOFT = new Color(0xEEF0FE);
    public static final Color ACCENT = new Color(0x0EA5E9);
    public static final Color SUCCESS = new Color(0x16A34A);
    public static final Color WARNING = new Color(0xF59E0B);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color VIOLET = new Color(0x8B5CF6);
    public static final Color TEAL = new Color(0x14B8A6);

    /** Chart series colours, in the order they should be used. */
    public static final Color[] SERIES = {
            PRIMARY, ACCENT, TEAL, WARNING, VIOLET, SUCCESS, new Color(0xEC4899), new Color(0x64748B)
    };

    private Theme() { }

    public static Mode mode() { return mode; }

    public static boolean isDark() { return mode == Mode.DARK; }

    public static void setMode(Mode newMode) {
        mode = newMode;
        LISTENERS.forEach(Runnable::run);
    }

    public static void toggle() { setMode(isDark() ? Mode.LIGHT : Mode.DARK); }

    public static void onChange(Runnable listener) { LISTENERS.add(listener); }

    // --- surfaces ----------------------------------------------------------
    public static Color bg()          { return isDark() ? new Color(0x0B1120) : new Color(0xF5F7FB); }
    public static Color surface()     { return isDark() ? new Color(0x151D2E) : Color.WHITE; }
    public static Color surfaceAlt()  { return isDark() ? new Color(0x1B2437) : new Color(0xF8FAFC); }
    public static Color border()      { return isDark() ? new Color(0x2A3549) : new Color(0xE4E9F2); }
    public static Color sidebar()     { return isDark() ? new Color(0x0D1424) : new Color(0x111C36); }
    public static Color sidebarHover(){ return isDark() ? new Color(0x1A2438) : new Color(0x1D2C4D); }

    // --- text --------------------------------------------------------------
    public static Color text()        { return isDark() ? new Color(0xE8EDF7) : new Color(0x0F172A); }
    public static Color textMuted()   { return isDark() ? new Color(0x93A1BA) : new Color(0x64748B); }
    public static Color textFaint()   { return isDark() ? new Color(0x64748B) : new Color(0x94A3B8); }
    public static Color onPrimary()   { return Color.WHITE; }
    public static Color sidebarText() { return new Color(0xC7D2E6); }

    public static Color rowAlt()      { return isDark() ? new Color(0x172032) : new Color(0xFAFBFE); }
    public static Color selection()   { return isDark() ? new Color(0x243352) : new Color(0xE8EBFD); }

    /** Softened version of a colour, used for status pills and icon tiles. */
    public static Color soft(Color c) {
        return isDark() ? blend(c, new Color(0x151D2E), 0.78f) : blend(c, Color.WHITE, 0.86f);
    }

    public static Color blend(Color a, Color b, float weightOfB) {
        float w = Math.max(0, Math.min(1, weightOfB));
        return new Color(
                Math.round(a.getRed() * (1 - w) + b.getRed() * w),
                Math.round(a.getGreen() * (1 - w) + b.getGreen() * w),
                Math.round(a.getBlue() * (1 - w) + b.getBlue() * w));
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    // --- typography --------------------------------------------------------
    private static final String FAMILY = pickFamily(
            "Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "Roboto", "Ubuntu", "DejaVu Sans", "Dialog");

    private static String pickFamily(String... candidates) {
        try {
            List<String> available = Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            for (String c : candidates) if (available.contains(c)) return c;
        } catch (Throwable headlessOrNoFonts) {
            return "Dialog";
        }
        return "Dialog";
    }

    public static Font font(int size, int style) { return new Font(FAMILY, style, size); }

    public static Font display()  { return font(26, Font.BOLD); }
    public static Font h1()       { return font(20, Font.BOLD); }
    public static Font h2()       { return font(16, Font.BOLD); }
    public static Font h3()       { return font(14, Font.BOLD); }
    public static Font body()     { return font(13, Font.PLAIN); }
    public static Font bodyBold() { return font(13, Font.BOLD); }
    public static Font small()    { return font(12, Font.PLAIN); }
    public static Font smallBold(){ return font(12, Font.BOLD); }
    public static Font tiny()     { return font(11, Font.PLAIN); }
    public static Font metric()   { return font(28, Font.BOLD); }
    public static Font mono()     { return new Font(Font.MONOSPACED, Font.PLAIN, 12); }

    // --- geometry ----------------------------------------------------------
    public static final int RADIUS = 14;
    public static final int RADIUS_SM = 9;
    public static final int GAP = 16;
    public static final int PAD = 20;
    public static final int SIDEBAR_WIDTH = 232;
    public static final int TOPBAR_HEIGHT = 66;
    public static final int ROW_HEIGHT = 42;

    /** Applies the few global Swing defaults that cannot be set per component. */
    public static void applyGlobalDefaults() {
        UIManager.put("ToolTip.background", surface());
        UIManager.put("ToolTip.foreground", text());
        UIManager.put("ToolTip.font", small());
        UIManager.put("OptionPane.background", bg());
        UIManager.put("OptionPane.messageForeground", text());
        UIManager.put("Panel.background", bg());
        UIManager.put("ScrollBar.width", 10);
    }
}
