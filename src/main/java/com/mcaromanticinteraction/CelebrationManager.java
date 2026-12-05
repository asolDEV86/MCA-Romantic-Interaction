package com.mcaromanticinteraction;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Runs timed server-side celebration effects (marriage fireworks and baby hearts).
 */
public class CelebrationManager {
    private static final int MARRIAGE_FIREWORKS_DURATION_TICKS = 40; // 2 seconds
    private static final int MARRIAGE_FIREWORKS_INTERVAL_TICKS = 8;
    private static final int BABY_HEARTS_DURATION_TICKS = 100; // 5 seconds
    private static final int BABY_HEARTS_INTERVAL_TICKS = 5;

    private static final List<ActiveCelebration> ACTIVE_CELEBRATIONS = new ArrayList<>();

    private enum EffectType {
        MARRIAGE_FIREWORKS,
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
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE_CELEBRATIONS.isEmpty()) {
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
        triggerForEntity(findTarget(server, celebration.playerA), celebration.type);
        triggerForEntity(findTarget(server, celebration.playerB), celebration.type);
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
        CompoundTag explosionTag = new CompoundTag();
        explosionTag.putByte("Type", (byte) 4); // BURST
        explosionTag.putIntArray("Colors", new int[]{0xFF4D6D, 0xFFD166, 0xFFFFFF});
        explosionTag.putIntArray("FadeColors", new int[]{0xFF99AC});
        explosionTag.putBoolean("Trail", true);
        explosionTag.putBoolean("Flicker", true);
        ListTag explosions = new ListTag();
        explosions.add(explosionTag);
        CompoundTag fireworksTag = rocketStack.getOrCreateTagElement("Fireworks");
        fireworksTag.putByte("Flight", (byte) 1);
        fireworksTag.put("Explosions", explosions);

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
