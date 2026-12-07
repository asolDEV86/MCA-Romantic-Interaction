package com.mcaromanticinteraction;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Runs timed server-side celebration effects (marriage fireworks and baby hearts).
 */
public class CelebrationManager {
    private static final int MARRIAGE_FIREWORKS_DURATION_TICKS = 40; // 2 seconds
    private static final int MARRIAGE_FIREWORKS_INTERVAL_TICKS = 8;
    private static final int MARRIAGE_MUSIC_DURATION_TICKS = 152; // 7.6 seconds
    private static final int BABY_HEARTS_DURATION_TICKS = 100; // 5 seconds
    private static final int BABY_HEARTS_INTERVAL_TICKS = 5;

    private static final List<ActiveCelebration> ACTIVE_CELEBRATIONS = new ArrayList<>();

    private enum EffectType {
        MARRIAGE_FIREWORKS,
        MARRIAGE_MUSIC,
        BABY_HEARTS
    }

    private static final class ActiveCelebration {
        final UUID playerA;
        final UUID playerB;
        final EffectType type;
        final int intervalTicks;
        int remainingTicks;
        int tickCounter;

        ActiveCelebration(UUID playerA, UUID playerB, EffectType type, int durationTicks, int intervalTicks) {
            this.playerA = playerA;
            this.playerB = playerB;
            this.type = type;
            this.remainingTicks = durationTicks;
            this.intervalTicks = intervalTicks;
            this.tickCounter = 0;
        }
    }

    public static void startMarriageFireworks(ServerPlayer playerA, ServerPlayer playerB) {
        ACTIVE_CELEBRATIONS.add(new ActiveCelebration(
                playerA.getUUID(),
                playerB.getUUID(),
                EffectType.MARRIAGE_FIREWORKS,
                MARRIAGE_FIREWORKS_DURATION_TICKS,
                MARRIAGE_FIREWORKS_INTERVAL_TICKS
        ));
    }

    public static void startMarriageMusic(ServerPlayer playerA, ServerPlayer playerB) {
        ACTIVE_CELEBRATIONS.add(new ActiveCelebration(
                playerA.getUUID(),
                playerB.getUUID(),
                EffectType.MARRIAGE_MUSIC,
                MARRIAGE_MUSIC_DURATION_TICKS,
                1
        ));
    }

    public static void startBabyHearts(ServerPlayer playerA, ServerPlayer playerB) {
        ACTIVE_CELEBRATIONS.add(new ActiveCelebration(
                playerA.getUUID(),
                playerB.getUUID(),
                EffectType.BABY_HEARTS,
                BABY_HEARTS_DURATION_TICKS,
                BABY_HEARTS_INTERVAL_TICKS
        ));
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE_CELEBRATIONS.isEmpty()) {
            return;
        }

        MinecraftServer server = event.getServer();
        Iterator<ActiveCelebration> iterator = ACTIVE_CELEBRATIONS.iterator();
        while (iterator.hasNext()) {
            ActiveCelebration celebration = iterator.next();
            if (celebration.tickCounter % celebration.intervalTicks == 0) {
                triggerForPlayers(server, celebration);
            }
            celebration.tickCounter++;
            celebration.remainingTicks--;
            if (celebration.remainingTicks <= 0) {
                iterator.remove();
            }
        }
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_CELEBRATIONS.clear();
    }

    private static void triggerForPlayers(MinecraftServer server, ActiveCelebration celebration) {
        Entity entityA = findTarget(server, celebration.playerA);
        Entity entityB = findTarget(server, celebration.playerB);
        if (celebration.type == EffectType.MARRIAGE_MUSIC) {
            playWeddingMusicTick(entityA, entityB, celebration.tickCounter);
            return;
        }
        triggerForEntity(entityA, celebration.type);
        triggerForEntity(entityB, celebration.type);
    }

    private static void playWeddingMusicTick(Entity entityA, Entity entityB, int tick) {
        // Minecraft-style Bridal Chorus (note-block pitches in F#3..F#5, 0..24) over 7.6 seconds (152 ticks).
        int leadNote = -1;
        int harmonyNote = -1;
        boolean chime = false;

        switch (tick) {
            // Phrase 1: C4 -> F4, F4, F4
            case 0 -> { leadNote = 6; harmonyNote = 1; }
            case 10 -> { leadNote = 11; harmonyNote = 6; }
            case 17 -> leadNote = 11;
            case 23 -> { leadNote = 11; harmonyNote = 6; chime = true; }
            // Phrase 2: C4 -> G4, E4, F4
            case 38 -> { leadNote = 6; harmonyNote = 1; }
            case 48 -> { leadNote = 13; harmonyNote = 10; }
            case 55 -> leadNote = 10;
            case 61 -> { leadNote = 11; harmonyNote = 6; chime = true; }
            // Phrase 3: C4 -> F4, A#4, A4, G4, F4, E4, F4, G4
            case 76 -> { leadNote = 6; harmonyNote = 1; }
            case 84 -> { leadNote = 11; harmonyNote = 6; }
            case 90 -> { leadNote = 16; harmonyNote = 11; chime = true; }
            case 98 -> leadNote = 15;
            case 104 -> { leadNote = 13; harmonyNote = 10; }
            case 110 -> leadNote = 11;
            case 116 -> leadNote = 10;
            case 122 -> { leadNote = 11; harmonyNote = 6; }
            case 128 -> { leadNote = 13; harmonyNote = 10; }
            // Finale: A4 -> C5 -> B4 -> C5 major chord
            case 134 -> { leadNote = 15; harmonyNote = 11; }
            case 140 -> { leadNote = 18; harmonyNote = 13; chime = true; }
            case 145 -> leadNote = 17;
            case 150 -> { leadNote = 18; harmonyNote = 10; chime = true; }
            default -> { return; }
        }

        playWeddingChordAt(entityA, leadNote, harmonyNote, chime);
        if (entityB != null && (entityA == null || entityB.level() != entityA.level() || entityA.distanceToSqr(entityB) > 576.0)) {
            playWeddingChordAt(entityB, leadNote, harmonyNote, chime);
        }
        if (tick == 150) {
            playNoteAt(entityA, SoundEvents.NOTE_BLOCK_CHIME.value(), 22, 0.85f);
            if (entityB != null && (entityA == null || entityB.level() != entityA.level() || entityA.distanceToSqr(entityB) > 576.0)) {
                playNoteAt(entityB, SoundEvents.NOTE_BLOCK_CHIME.value(), 22, 0.85f);
            }
        }
    }

    private static void playWeddingChordAt(Entity target, int leadNote, int harmonyNote, boolean chime) {
        if (target == null || !target.isAlive() || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        if (leadNote >= 0) {
            playNoteAt(target, SoundEvents.NOTE_BLOCK_BELL.value(), leadNote, 0.9f);
            playNoteAt(target, SoundEvents.NOTE_BLOCK_HARP.value(), leadNote, 0.7f);
            level.sendParticles(
                    ParticleTypes.NOTE,
                    target.getX(),
                    target.getY() + target.getBbHeight() + 0.4,
                    target.getZ(),
                    1,
                    0.3,
                    0.2,
                    0.3,
                    leadNote / 24.0
            );
        }
        if (harmonyNote >= 0) {
            playNoteAt(target, SoundEvents.NOTE_BLOCK_HARP.value(), harmonyNote, 0.65f);
        }
        if (chime && leadNote >= 0) {
            playNoteAt(target, SoundEvents.NOTE_BLOCK_CHIME.value(), leadNote, 0.75f);
        }
    }

    private static void playNoteAt(Entity target, SoundEvent sound, int note, float volume) {
        if (target == null || !target.isAlive() || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        float pitch = (float) Math.pow(2.0, (note - 12) / 12.0);
        level.playSound(
                null,
                target.getX(),
                target.getY(),
                target.getZ(),
                sound,
                SoundSource.RECORDS,
                volume,
                pitch
        );
    }

    private static Entity findTarget(MinecraftServer server, UUID uuid) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player != null) {
            return player;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (InteractionTest.isDebugPlayer(entity)) {
                return entity;
            }
        }
        return null;
    }

    private static void triggerForEntity(Entity target, EffectType type) {
        if (target == null || !target.isAlive() || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        switch (type) {
            case MARRIAGE_FIREWORKS -> spawnCelebrationFirework(level, target);
            case MARRIAGE_MUSIC -> {}
            case BABY_HEARTS -> level.sendParticles(
                    ParticleTypes.HEART,
                    target.getX(),
                    target.getY() + 1.25,
                    target.getZ(),
                    6,
                    0.45,
                    0.45,
                    0.45,
                    0.05
            );
        }
    }

    private static void spawnCelebrationFirework(ServerLevel level, Entity target) {
        FireworkExplosion explosion = new FireworkExplosion(
                FireworkExplosion.Shape.BURST,
                IntList.of(0xFF4D6D, 0xFFD166, 0xFFFFFF),
                IntList.of(0xFF99AC),
                true,
                true
        );
        ItemStack rocketStack = new ItemStack(Items.FIREWORK_ROCKET);
        rocketStack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));

        double offsetX = (level.random.nextDouble() - 0.5) * 2.0;
        double offsetZ = (level.random.nextDouble() - 0.5) * 2.0;
        FireworkRocketEntity rocket = new FireworkRocketEntity(
                level,
                target.getX() + offsetX,
                target.getY() + 2.0,
                target.getZ() + offsetZ,
                rocketStack
        );
        level.addFreshEntity(rocket);
    }
}
