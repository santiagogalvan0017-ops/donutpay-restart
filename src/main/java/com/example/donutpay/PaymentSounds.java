package com.example.donutpay;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Plays a different "money sound" combo for each tier.
 * Uses built-in Minecraft sounds at different pitches so you don't need any audio files.
 * (Want your own .ogg sounds? See the README.)
 */
public class PaymentSounds {

    private static class Delayed {
        int ticksLeft;
        final Runnable action;
        Delayed(int ticks, Runnable action) {
            this.ticksLeft = ticks;
            this.action = action;
        }
    }

    private static final List<Delayed> PENDING = new ArrayList<>();

    /** Called every game tick (20x per second) to run sounds that were scheduled for later. */
    public static void tick() {
        Iterator<Delayed> it = PENDING.iterator();
        List<Runnable> toRun = new ArrayList<>();
        while (it.hasNext()) {
            Delayed d = it.next();
            d.ticksLeft--;
            if (d.ticksLeft <= 0) {
                toRun.add(d.action);
                it.remove();
            }
        }
        toRun.forEach(Runnable::run);
    }

    public static void play(Tier tier) {
        switch (tier) {
            case SMALL -> {
                // quick "cha-ching"
                sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.2f, 0.8f, 0);
                sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.8f, 0.6f, 3);
            }
            case MEDIUM -> {
                // coin ding + crystal chime + little level-up
                sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.4f, 1.0f, 0);
                sound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, 1.0f, 2);
                sound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.6f, 0.5f, 4);
            }
            case LARGE -> {
                // rising coin run + achievement fanfare + sparkles
                sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f, 0);
                sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.3f, 1.0f, 2);
                sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.6f, 1.0f, 4);
                sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.9f, 4);
                sound(SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.4f, 0.8f, 7);
                sound(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0f, 1.0f, 10);
                sound(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.3f, 1.0f, 14);
            }
            case LEGENDARY -> {
                // big dramatic sequence: totem -> fireworks -> thunder -> money shower
                sound(SoundEvents.ITEM_TOTEM_USE, 1.0f, 1.0f, 0);
                sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f, 0);
                sound(SoundEvents.BLOCK_BEACON_ACTIVATE, 1.2f, 1.0f, 6);
                sound(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 1.0f, 10);
                sound(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.0f, 18);
                sound(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 0.9f, 1.0f, 22);
                sound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.2f, 0.6f, 22);
                sound(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0f, 1.0f, 28);
                sound(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.0f, 36);
                // coin shower: 14 quick rising dings
                for (int i = 0; i < 14; i++) {
                    float pitch = 0.9f + i * 0.08f;
                    sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, pitch, 0.9f, 40 + i * 2);
                }
                sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.3f, 1.0f, 70);
            }
            default -> { }
        }
    }

    /** Plays a sound now (delayTicks = 0) or after some ticks (20 ticks = 1 second). */
    private static void sound(SoundEvent event, float pitch, float volume, int delayTicks) {
        Runnable action = () -> MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(event, pitch, volume));
        if (delayTicks <= 0) {
            action.run();
        } else {
            PENDING.add(new Delayed(delayTicks, action));
        }
    }
}
