package dev.kanjimori;

public final class Review {
    private static final int[] DAYS = {0, 1, 3, 7, 14, 30, 60};
    public final int level;
    public final long due;
    public Review(int level, long due) {
        this.level = level;
        this.due = due;
    }
    public Review grade(long today, boolean recalled) {
        int next = recalled ? Math.min(level + 1, DAYS.length - 1) : 0;
        return new Review(next, today + DAYS[next]);
    }
    public boolean ready(long today) { return due <= today; }
}
