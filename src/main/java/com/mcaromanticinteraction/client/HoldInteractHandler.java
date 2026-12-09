package com.mcaromanticinteraction.client;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.network.ModMessages;
import com.mcaromanticinteraction.network.RequestPlayerMenuPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Tracks a 1.5-second crouch + right-click hold on another player/mannequin and draws a closing pixelated circle.
 */
@Mod.EventBusSubscriber(modid = InteractionTest.MODID, value = Dist.CLIENT)
public final class HoldInteractHandler {
    public static final String LAYER_ID = "hold_interact_ring";

    private static final int REQUIRED_TICKS = 10; // 0.5 seconds at 20 TPS
    private static final int MAX_RADIUS = 18;
    private static final int MIN_RADIUS = 1;

    private static UUID heldTargetUuid = null;
    private static int heldTicks = 0;
    private static boolean triggeredForCurrentHold = false;

    private HoldInteractHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.level == null || mc.player == null || ProposalAnimationManager.isLocalPlayerProposing()) {
            reset();
            return;
        }
        if (mc.player.isShiftKeyDown()
                || !mc.options.keyUse.isDown()
                || !mc.player.getMainHandItem().isEmpty()
                || !mc.player.getOffhandItem().isEmpty()) {
            reset();
            return;
        }

        Entity target = mc.crosshairPickEntity;
        if (!isValidTarget(target, mc.player)) {
            reset();
            return;
        }

        UUID targetUuid = target.getUUID();
        if (!targetUuid.equals(heldTargetUuid)) {
            heldTargetUuid = targetUuid;
            heldTicks = 1;
            triggeredForCurrentHold = false;
            return;
        }

        if (heldTicks < REQUIRED_TICKS) {
            heldTicks++;
        }
        if (heldTicks >= REQUIRED_TICKS && !triggeredForCurrentHold) {
            triggeredForCurrentHold = true;
            ModMessages.sendToServer(new RequestPlayerMenuPayload(heldTargetUuid));
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    public static void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTickArg, int screenWidth, int screenHeight) {
        if (heldTargetUuid == null || heldTicks <= 0 || triggeredForCurrentHold) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.hideGui || mc.level == null) {
            return;
        }

        float partialTick = mc.isPaused() ? 0.0f : partialTickArg;
        float progress = Mth.clamp((heldTicks + partialTick) / (float) REQUIRED_TICKS, 0.0f, 1.0f);
        int radius = Math.round(Mth.lerp(progress, MAX_RADIUS, MIN_RADIUS));

        // Match the exact center pixel of vanilla's 15x15 crosshair sprite: (size - 15) / 2 + 7.
        int centerX = ((guiGraphics.guiWidth() - 15) / 2) + 7;
        int centerY = ((guiGraphics.guiHeight() - 15) / 2) + 7;

        int r = Math.round(Mth.lerp(progress, 255.0f, 85.0f));
        int g = Math.round(Mth.lerp(progress, 119.0f, 255.0f));
        int b = Math.round(Mth.lerp(progress, 181.0f, 85.0f));
        int color = (0xE0 << 24) | (r << 16) | (g << 8) | b;

        drawPixelCircle(guiGraphics, centerX, centerY, radius, color);
    }

    private static void drawPixelCircle(GuiGraphics guiGraphics, int cx, int cy, int radius, int color) {
        int x = radius;
        int y = 0;
        int err = 1 - x;

        while (x >= y) {
            plotSymmetry(guiGraphics, cx, cy, x, y, color);
            y++;
            if (err < 0) {
                err += 2 * y + 1;
            } else {
                x--;
                err += 2 * (y - x) + 1;
            }
        }
    }

    private static void plotSymmetry(GuiGraphics guiGraphics, int cx, int cy, int x, int y, int color) {
        putPixel(guiGraphics, cx + x, cy + y, color);
        putPixel(guiGraphics, cx - x, cy + y, color);
        putPixel(guiGraphics, cx + x, cy - y, color);
        putPixel(guiGraphics, cx - x, cy - y, color);
        if (x != y) {
            putPixel(guiGraphics, cx + y, cy + x, color);
            putPixel(guiGraphics, cx - y, cy + x, color);
            putPixel(guiGraphics, cx + y, cy - x, color);
            putPixel(guiGraphics, cx - y, cy - x, color);
        }
    }

    private static void putPixel(GuiGraphics guiGraphics, int x, int y, int color) {
        guiGraphics.fill(x, y, x + 1, y + 1, color);
    }

    private static boolean isValidTarget(Entity target, Player self) {
        if (target == null || target == self) {
            return false;
        }
        return target instanceof Player || InteractionTest.isDebugPlayer(target);
    }

    public static void reset() {
        heldTargetUuid = null;
        heldTicks = 0;
        triggeredForCurrentHold = false;
    }
}
