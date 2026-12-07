package com.mcaromanticinteraction;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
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
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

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
    private static final List<PendingHeartBurst> PENDING_HEART_BURSTS = new ArrayList<>();

    private static final DustParticleOptions HEART_PINK_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.25f, 0.5f), 1.8f);
    private static final DustParticleOptions HEART_GOLD_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.82f, 0.4f), 1.6f);

    private static final class PendingHeartBurst {
        final ResourceKey<Level> dimension;
        final UUID rocketUuid;
        final double fallbackX;
        final double fallbackY;
        final double fallbackZ;
        final double yawRadians;
        int ticksRemaining;

        PendingHeartBurst(
                ResourceKey<Level> dimension,
                UUID rocketUuid,
                double fallbackX,
                double fallbackY,
                double fallbackZ,
                double yawRadians,
                int ticksRemaining
        ) {
            this.dimension = dimension;
            this.rocketUuid = rocketUuid;
            this.fallbackX = fallbackX;
            this.fallbackY = fallbackY;
            this.fallbackZ = fallbackZ;
            this.yawRadians = yawRadians;
            this.ticksRemaining = ticksRemaining;
        }
    }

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
        MinecraftServer server = event.getServer();
        if (!PENDING_HEART_BURSTS.isEmpty()) {
            Iterator<PendingHeartBurst> burstIt = PENDING_HEART_BURSTS.iterator();
            while (burstIt.hasNext()) {
                PendingHeartBurst burst = burstIt.next();
                burst.ticksRemaining--;
                if (burst.ticksRemaining <= 0) {
                    burstIt.remove();
                    triggerHeartBurst(server, burst);
                }
            }
        }
        if (ACTIVE_CELEBRATIONS.isEmpty()) {
            return;
        }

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
        PENDING_HEART_BURSTS.clear();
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
        ItemStack rocketStack = new ItemStack(Items.FIREWORK_ROCKET);
        rocketStack.set(net.minecraft.core.component.DataComponents.FIREWORKS, new Fireworks(1, List.of()));

        double offsetX = (level.random.nextDouble() - 0.5) * 2.0;
        double offsetZ = (level.random.nextDouble() - 0.5) * 2.0;
        double startX = target.getX() + offsetX;
        double startY = target.getY() + 2.0;
        double startZ = target.getZ() + offsetZ;
        FireworkRocketEntity rocket = new FireworkRocketEntity(level, startX, startY, startZ, rocketStack);
        level.addFreshEntity(rocket);
        PENDING_HEART_BURSTS.add(new PendingHeartBurst(
                level.dimension(),
                rocket.getUUID(),
                startX,
                startY + 6.5,
                startZ,
                Math.toRadians(target.getYRot()),
                14
        ));
    }

    private static void triggerHeartBurst(MinecraftServer server, PendingHeartBurst burst) {
        ServerLevel level = server.getLevel(burst.dimension);
        if (level == null) {
            return;
        }
        double cx = burst.fallbackX;
        double cy = burst.fallbackY;
        double cz = burst.fallbackZ;
        Entity rocket = level.getEntity(burst.rocketUuid);
        if (rocket != null) {
            cx = rocket.getX();
            cy = rocket.getY();
            cz = rocket.getZ();
            rocket.discard();
        }

        level.playSound(null, cx, cy, cz, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.AMBIENT, 3.0f, 1.0f);
        level.playSound(null, cx, cy, cz, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.AMBIENT, 2.5f, 1.1f);

        double cosYaw = Math.cos(burst.yawRadians);
        double sinYaw = Math.sin(burst.yawRadians);
        double scale = 0.085;
        int points = 36;
        for (int i = 0; i < points; i++) {
            double t = (2.0 * Math.PI * i) / points;
            double sinT = Math.sin(t);
            double hx = 16.0 * sinT * sinT * sinT * scale;
            double hy = (13.0 * Math.cos(t) - 5.0 * Math.cos(2.0 * t) - 2.0 * Math.cos(3.0 * t) - Math.cos(4.0 * t)) * scale;

            double px = cx + hx * cosYaw;
            double py = cy + hy;
            double pz = cz + hx * sinYaw;

            for (ServerPlayer viewer : level.players()) {
                if (viewer.distanceToSqr(cx, cy, cz) > 4096.0) {
                    continue;
                }
                level.sendParticles(viewer, HEART_PINK_DUST, true, px, py, pz, 1, 0.02, 0.02, 0.02, 0.0);
                if (i % 2 == 0) {
                    level.sendParticles(viewer, ParticleTypes.FIREWORK, true, px, py, pz, 1, 0.01, 0.01, 0.01, 0.04);
                } else if (i % 6 == 0) {
                    level.sendParticles(viewer, HEART_GOLD_DUST, true, px, py, pz, 1, 0.02, 0.02, 0.02, 0.0);
                }
            }
        }
    }
}
