package com.smartwallet.ui.common;

import android.graphics.Color;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps canonical category names to stable chart colors, so the pie slices,
 * list dots, and bars use a consistent palette. Falls back to a parsed hex
 * or a default grey.
 */
public final class CategoryColors {

    private CategoryColors() {}

    private static final Map<String, Integer> MAP = new HashMap<>();
    static {
        MAP.put("Food & Dining",      Color.parseColor("#E85D24"));
        MAP.put("Groceries",          Color.parseColor("#7FA650"));
        MAP.put("Travel & Transport", Color.parseColor("#3678C4"));
        MAP.put("Shopping",           Color.parseColor("#C44E74"));
        MAP.put("Bills & Utilities",  Color.parseColor("#E2992A"));
        MAP.put("Entertainment",      Color.parseColor("#6E66C9"));
        MAP.put("Health & Fitness",   Color.parseColor("#D7493B"));
        MAP.put("Education",          Color.parseColor("#159E7C"));
        MAP.put("Personal Care",      Color.parseColor("#E0826B"));
        MAP.put("Home",               Color.parseColor("#888780"));
        MAP.put("Gifts & Donations",  Color.parseColor("#ED93B1"));
        MAP.put("Taxes & Fees",       Color.parseColor("#5F5E5A"));
        MAP.put("Other",              Color.parseColor("#9C988C"));
        MAP.put("Salary",             Color.parseColor("#1D9E75"));
        MAP.put("Freelance",          Color.parseColor("#0F6E56"));
        MAP.put("Investments",        Color.parseColor("#534AB7"));
        MAP.put("Refunds",            Color.parseColor("#1D9E75"));
        MAP.put("Other Income",       Color.parseColor("#888780"));
    }

    private static final int DEFAULT = Color.parseColor("#9C988C");

    public static int forName(String name) {
        if (name == null) return DEFAULT;
        Integer c = MAP.get(name);
        return c != null ? c : DEFAULT;
    }

    public static int forHex(String hex) {
        if (hex == null) return DEFAULT;
        try { return Color.parseColor(hex); }
        catch (IllegalArgumentException e) { return DEFAULT; }
    }
}
