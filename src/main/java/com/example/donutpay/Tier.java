package com.example.donutpay;

/**
 * The payment tiers. Change the numbers here to tweak thresholds and looks.
 * (amount, duration in ms, banner width, banner height, title scale, color, sparkles per second)
 */
public enum Tier {
    NONE(0, 0, 0, 0, 0f, 0xFFFFFF, 0),
    SMALL(1_000_000, 4000, 190, 34, 1.2f, 0x55FF55, 0),           // $1M - $9.99M
    MEDIUM(10_000_000, 5000, 230, 44, 1.5f, 0x55FFFF, 25),        // $10M - $99.99M
    LARGE(100_000_000, 6500, 280, 56, 2.0f, 0xFFAA00, 70),        // $100M - $999.99M
    LEGENDARY(1_000_000_000, 9000, 0, 0, 0f, 0xFFD700, 0);        // $1B+

    public final double minAmount;
    public final int durationMs;
    public final int bannerW;
    public final int bannerH;
    public final float titleScale;
    public final int color;
    public final int sparkleRate;

    Tier(double minAmount, int durationMs, int bannerW, int bannerH,
         float titleScale, int color, int sparkleRate) {
        this.minAmount = minAmount;
        this.durationMs = durationMs;
        this.bannerW = bannerW;
        this.bannerH = bannerH;
        this.titleScale = titleScale;
        this.color = color;
        this.sparkleRate = sparkleRate;
    }

    /** Picks the right tier for an amount. Anything under $1M returns NONE (no visual). */
    public static Tier fromAmount(double amount) {
        Tier[] all = values();
        for (int i = all.length - 1; i > 0; i--) {
            if (amount >= all[i].minAmount) return all[i];
        }
        return NONE;
    }
}
