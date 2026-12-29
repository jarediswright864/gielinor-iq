package com.gielinoriq;

import java.util.*;

final class Planner {
    private Planner() {}
    static final class Goal {
        final String name;
        final long target, saved, perHour;
        Goal(String name, long target, long saved, long perHour) {
            if (name == null || name.trim().isEmpty() || name.length() > 80 || target <= 0 || saved < 0 || perHour < 0)
                throw new IllegalArgumentException("Enter a name, positive target, and nonnegative amounts.");
            this.name = name.trim(); this.target = target; this.saved = saved; this.perHour = perHour;
        }
        long remaining() { return Math.max(0, target - saved); }
        int percent() { return (int) Math.min(100, 100.0 * saved / target); }
        double hours() { return remaining() == 0 ? 0 : perHour == 0 ? Double.NaN : (double) remaining() / perHour; }
    }
    static final class Milestone {
        final String skill, benefit;
        final int target, level;
        Milestone(String skill, int target, int level, String benefit) {
            this.skill = skill; this.target = target; this.level = level; this.benefit = benefit;
        }
        int percent() { return Math.min(100, level * 100 / target); }
    }
    private static final String[][] MILESTONES = {
        {"AGILITY","30","Agility Pyramid skill threshold"},
        {"AGILITY","70","Taverley Dungeon pipe shortcut"},
        {"PRAYER","43","All three protection prayers"},
        {"MAGIC","55","High Level Alchemy"},
        {"SLAYER","58","Cave horrors (quest also required)"},
        {"SLAYER","65","Dust devils"},
        {"SLAYER","75","Gargoyles"},
        {"SLAYER","85","Abyssal demons"},
        {"SLAYER","87","Cave krakens"},
        {"SLAYER","91","Cerberus (task required)"},
        {"FARMING","32","Ranarr herb patches"},
        {"FARMING","62","Snapdragon herb patches"},
        {"HERBLORE","38","Make prayer potions"},
        {"HERBLORE","63","Make super restores"},
        {"CRAFTING","80","Craft dragonstone amulets (unstrung)"},
        {"RUNECRAFT","77","Blood rune skill threshold"},
        {"CONSTRUCTION","50","Build a portal chamber"},
        {"CONSTRUCTION","83","Popular boosted house-upgrade milestone"},
        {"FISHING","62","Monkfish skill threshold (quest also required)"},
        {"THIEVING","55","Ardougne knight pickpocketing"},
        {"HUNTER","63","Red chinchompas"}
    };
    static List<Milestone> recommendations(Map<String,Integer> levels) {
        List<Milestone> result = new ArrayList<>();
        for (String[] row : MILESTONES) {
            Integer level = levels.get(row[0]); int target = Integer.parseInt(row[1]);
            if (level != null && level > 0 && level < target)
                result.add(new Milestone(row[0], target, level, row[2]));
        }
        result.sort(Comparator.comparingInt((Milestone m) -> m.target - m.level)
            .thenComparing(m -> m.skill).thenComparingInt(m -> m.target));
        return result;
    }
    static String gp(long amount) { return String.format(Locale.US, "%,d", amount); }
    static long parseGp(String raw) {
        if(raw==null || raw.length()>48) throw new IllegalArgumentException("Invalid GP amount");
        String value = raw.trim().toLowerCase(Locale.ROOT);
        // Bound parsing work and reject exponent notation, signs, malformed grouping and embedded whitespace.
        if(!value.matches("(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:\\.[0-9]+)?[kmb]?"))
            throw new IllegalArgumentException("Invalid GP amount");
        value=value.replace(",", "");
        long multiplier = 1;
        if (value.endsWith("k") || value.endsWith("m") || value.endsWith("b")) {
            char suffix = value.charAt(value.length()-1);
            multiplier = suffix == 'k' ? 1000 : suffix == 'm' ? 1000000 : 1000000000;
            value = value.substring(0, value.length()-1);
        }
        return new java.math.BigDecimal(value).multiply(java.math.BigDecimal.valueOf(multiplier)).longValueExact();
    }
    static long safeAdd(long a, long b) { return a > Long.MAX_VALUE - b ? Long.MAX_VALUE : a + b; }
    static long safeMultiply(long a, long b) { return a == 0 || b == 0 ? 0 : a > Long.MAX_VALUE/b ? Long.MAX_VALUE : a*b; }
}
