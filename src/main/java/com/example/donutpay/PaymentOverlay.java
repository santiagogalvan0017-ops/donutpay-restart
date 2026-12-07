package com.example.donutpay;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.Random;

/**
 * Draws the payment visuals on your screen (the HUD).
 * Payments are queued so if several come at once they play one after another.
 */
public class PaymentOverlay {

    private static final Random RNG = new Random();
    private static final Queue<Effect> QUEUE = new ArrayDeque<>();
    private static Effect current = null;

    /** A little square that flies around (confetti or sparkle). */
    private static class Particle {
        float x, y, vx, vy;
        int size;
        int rgb;
        float life, maxLife;
    }

    /** One payment animation. */
    private static class Effect {
        final PaymentParser.Payment payment;
        final Tier tier;
        long startMs = -1;
        long lastMs;
        boolean burstDone = false;
        float spawnAcc = 0;
        final List<Particle> particles = new ArrayList<>();

        Effect(PaymentParser.Payment payment, Tier tier) {
            this.payment = payment;
            this.tier = tier;
        }
    }

    public static void init() {
        // HudRenderCallback is deprecated (but still works) in 1.21.11 - it is only removed in 26.1+
        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    public static void show(PaymentParser.Payment payment, Tier tier) {
        if (tier == Tier.NONE) return;
        QUEUE.add(new Effect(payment, tier));
    }

    // ------------------------------------------------------------------
    // Main render loop (runs every frame)
    // ------------------------------------------------------------------
    private static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden) return; // F1 hides it too

        if (current == null) {
            current = QUEUE.poll();
            if (current == null) return;
        }

        long now = System.currentTimeMillis();
        if (current.startMs < 0) {
            current.startMs = now;
            current.lastMs = now;
        }

        float elapsed = now - current.startMs;
        float duration = current.tier.durationMs;
        if (elapsed >= duration) {
            current = null;
            return;
        }

        float dt = Math.min(0.1f, (now - current.lastMs) / 1000f);
        current.lastMs = now;

        // fade in over 0.3s, fade out over the last 0.7s
        float alpha = Math.min(1f, Math.min(elapsed / 300f, (duration - elapsed) / 700f));
        alpha = MathHelper.clamp(alpha, 0f, 1f);

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        TextRenderer tr = mc.textRenderer;

        if (current.tier == Tier.LEGENDARY) {
            drawLegendary(ctx, tr, current, elapsed, duration, alpha, dt, w, h);
        } else {
            drawBanner(ctx, tr, current, elapsed, alpha, dt, w);
        }
    }

    // ------------------------------------------------------------------
    // Tiers SMALL / MEDIUM / LARGE: a banner at the top of the screen
    // ------------------------------------------------------------------
    private static void drawBanner(DrawContext ctx, TextRenderer tr, Effect e,
                                   float elapsed, float alpha, float dt, int w) {
        Tier t = e.tier;
        int cx = w / 2;

        // slide down from above in the first 0.4s
        float slide = Math.min(1f, elapsed / 400f);
        float ease = 1f - (1f - slide) * (1f - slide);
        int top = (int) (20 - (1f - ease) * 50);
        int left = cx - t.bannerW / 2;
        int right = cx + t.bannerW / 2;
        int bottom = top + t.bannerH;

        // glow behind the banner (medium and large only)
        if (t != Tier.SMALL) {
            ctx.fill(left - 4, top - 4, right + 4, bottom + 4, argb(t.color, alpha * 0.25f));
        }

        // dark background + colored border
        ctx.fill(left, top, right, bottom, argb(0x101018, alpha * 0.88f));
        int border = (t == Tier.LARGE) ? 3 : 2;
        int bc = argb(t.color, alpha);
        ctx.fill(left, top, right, top + border, bc);
        ctx.fill(left, bottom - border, right, bottom, bc);
        ctx.fill(left, top, left + border, bottom, bc);
        ctx.fill(right - border, top, right, bottom, bc);

        // sparkles floating up from the banner
        if (t.sparkleRate > 0) {
            e.spawnAcc += t.sparkleRate * dt;
            while (e.spawnAcc >= 1f) {
                e.spawnAcc -= 1f;
                Particle p = new Particle();
                p.x = left + RNG.nextFloat() * t.bannerW;
                p.y = top + RNG.nextFloat() * t.bannerH;
                p.vx = (RNG.nextFloat() - 0.5f) * 20f;
                p.vy = -20f - RNG.nextFloat() * 30f;
                p.size = 1 + RNG.nextInt(2);
                p.rgb = (t == Tier.LARGE)
                        ? (RNG.nextBoolean() ? 0xFFD700 : 0xFFFFFF)
                        : (RNG.nextBoolean() ? 0x55FFFF : 0xFFFFFF);
                p.maxLife = 0.8f + RNG.nextFloat() * 0.6f;
                p.life = p.maxLife;
                e.particles.add(p);
            }
        }

        // big flash of gold at the start of the LARGE tier
        if (t == Tier.LARGE && elapsed < 300f) {
            ctx.fill(0, 0, w, ctx.getScaledWindowHeight(),
                    argb(0xFFD700, (1f - elapsed / 300f) * 0.18f));
        }

        // text
        Text title = Text.literal("+$" + PaymentParser.format(e.payment.amount()));
        Text sub = Text.literal("from " + e.payment.name());
        drawScaled(ctx, tr, title, cx, top + (t == Tier.SMALL ? 5 : 7), t.titleScale, argb(t.color, alpha));
        drawScaled(ctx, tr, sub, cx, bottom - 14, 1f, argb(0xFFFFFF, alpha));

        updateAndDrawParticles(ctx, e, dt, alpha, ctx.getScaledWindowHeight());
    }

    // ------------------------------------------------------------------
    // Tier LEGENDARY ($1B+): full-screen celebration
    // ------------------------------------------------------------------
    private static void drawLegendary(DrawContext ctx, TextRenderer tr, Effect e,
                                      float elapsed, float duration, float alpha,
                                      float dt, int w, int h) {
        int cx = w / 2;

        // darken the whole screen
        ctx.fill(0, 0, w, h, argb(0x000000, alpha * 0.55f));

        // white flash at the very start
        if (elapsed < 500f) {
            ctx.fill(0, 0, w, h, argb(0xFFFFFF, (1f - elapsed / 500f) * 0.8f));
        }

        // rainbow bars at top and bottom
        for (int x = 0; x < w; x += 6) {
            float hue = ((x / (float) w) + elapsed / 2000f) % 1f;
            int c = argb(MathHelper.hsvToRgb(hue, 0.8f, 1f), alpha);
            ctx.fill(x, 0, x + 6, 6, c);
            ctx.fill(x, h - 6, x + 6, h, c);
        }

        // confetti: a big burst, then a steady rain
        if (!e.burstDone) {
            e.burstDone = true;
            for (int i = 0; i < 160; i++) spawnConfetti(e, w, -RNG.nextFloat() * h * 0.5f);
        }
        if (elapsed < duration * 0.75f) {
            e.spawnAcc += 45f * dt;
            while (e.spawnAcc >= 1f) {
                e.spawnAcc -= 1f;
                spawnConfetti(e, w, -5f);
            }
        }

        // text grows in over 0.6s, then pulses gently
        float grow = Math.min(1f, elapsed / 600f);
        grow = 1f - (1f - grow) * (1f - grow) * (1f - grow);
        float pulse = 1f + 0.06f * (float) Math.sin(elapsed / 200f);
        float m = Math.max(0.05f, grow) * pulse;

        int mainY = (int) (h * 0.34f);

        drawScaled(ctx, tr, Text.literal("LEGENDARY PAYMENT"), cx, (int) (h * 0.22f),
                2f * Math.max(0.05f, grow), argb(0xFFD700, alpha));

        // rainbow amount text
        String amount = "+$" + PaymentParser.format(e.payment.amount());
        MutableText rainbow = Text.empty();
        for (int i = 0; i < amount.length(); i++) {
            float hue = (elapsed / 1500f + i * 0.08f) % 1f;
            int rgb = MathHelper.hsvToRgb(hue, 0.75f, 1f);
            rainbow.append(Text.literal(String.valueOf(amount.charAt(i)))
                    .styled(s -> s.withColor(TextColor.fromRgb(rgb))));
        }
        drawScaled(ctx, tr, rainbow, cx, mainY, 5f * m, argb(0xFFFFFF, alpha));

        drawScaled(ctx, tr, Text.literal("from " + e.payment.name()), cx, mainY + (int) (60 * m),
                2.5f * Math.max(0.05f, grow), argb(0xFFFFFF, alpha));

        updateAndDrawParticles(ctx, e, dt, alpha, h);
    }

    private static void spawnConfetti(Effect e, int w, float startY) {
        Particle p = new Particle();
        p.x = RNG.nextFloat() * w;
        p.y = startY;
        p.vx = (RNG.nextFloat() - 0.5f) * 50f;
        p.vy = 60f + RNG.nextFloat() * 90f;
        p.size = 2 + RNG.nextInt(4);
        p.rgb = MathHelper.hsvToRgb(RNG.nextFloat(), 0.9f, 1f);
        p.maxLife = 12f;
        p.life = 12f;
        e.particles.add(p);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    private static void updateAndDrawParticles(DrawContext ctx, Effect e, float dt,
                                               float alpha, int screenH) {
        Iterator<Particle> it = e.particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.life -= dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.life <= 0f || p.y > screenH + 10) {
                it.remove();
                continue;
            }
            float a = Math.min(1f, p.life / Math.min(p.maxLife, 0.6f)) * alpha;
            int x = (int) p.x;
            int y = (int) p.y;
            ctx.fill(x, y, x + p.size, y + p.size, argb(p.rgb, a));
        }
    }

    /** Draws text centered at (cx, y), scaled up or down. */
    private static void drawScaled(DrawContext ctx, TextRenderer tr, Text text,
                                   int cx, int y, float scale, int color) {
        // Since Minecraft 1.21.6 the GUI uses a 2D matrix stack (pushMatrix/popMatrix, 2-value translate/scale)
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate((float) cx, (float) y);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawCenteredTextWithShadow(tr, text, 0, 0, color);
        ctx.getMatrices().popMatrix();
    }

    /** Combines a color (0xRRGGBB) and transparency (0..1) into the format Minecraft draws with. */
    private static int argb(int rgb, float alpha) {
        int a = (int) (MathHelper.clamp(alpha, 0.02f, 1f) * 255f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }
}
