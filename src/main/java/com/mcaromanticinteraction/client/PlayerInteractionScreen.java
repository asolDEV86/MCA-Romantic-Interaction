package com.mcaromanticinteraction.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mcaromanticinteraction.BabyCooldownData;
import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaClientCompat;
import com.mcaromanticinteraction.network.EndPlayerInteractionPayload;
import com.mcaromanticinteraction.network.OpenPlayerMenuPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload.Action;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Native-styled options screen opened after holding crouch + right-click on another player.
 */
public class PlayerInteractionScreen extends Screen {
    private static final int BUTTON_WIDTH = Button.DEFAULT_WIDTH;
    private static final int BUTTON_HEIGHT = Button.DEFAULT_HEIGHT;
    private static final int NORMAL_STEP = 26;
    private static final int DISABLED_STEP = 36;
    private static final int TITLE_WIDTH = 166;
    private static final int TITLE_HEIGHT = 50;
    private static final int TITLE_Y = 18;
    private static final float REASON_SCALE = 0.75f;
    private static final int COLOR_REASON = 0xFFB8B8B8;
    private static final int RING_BOX_SIZE = 20;
    private static final int RING_BOX_GAP = 6;
    private static final int RING_BOX_PAIR_GAP = 4;

    private static final ResourceLocation TITLE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "textures/gui/title.png");
    private static final ResourceLocation BUTTON_SPRITE =
            ResourceLocation.withDefaultNamespace("widget/button");

    private record OptionEntry(Component label, Runnable onPress, boolean enabled, Component disabledReason) {}

    private record PlacedReason(Component text, int y) {}

    private static final Component DECLARE_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.declare");
    private static final Component ENGAGE_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.engage");
    private static final Component MARRY_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.marry");
    private static final Component PROCREATE_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.procreate");
    private static final Component ADOPT_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.adopt");
    private static final Component KISS_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.kiss");
    private static final Component GIFT_DIAMOND_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.gift_diamond");
    private static final Component DIVORCE_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.divorce").withStyle(ChatFormatting.RED);
    private static final Component BREAK_UP_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.break_up").withStyle(ChatFormatting.RED);
    private static final Component NOT_MARRIED_REASON =
            Component.translatable("screen.mcaromanticinteraction.reason.not_married");

    private final UUID targetUuid;
    private final String targetName;
    private final boolean showDeclare;
    private final boolean declareEnabled;
    private final String declareDisabledKey;
    private final boolean selfHasBouquet;
    private final boolean showEngage;
    private final boolean engageEnabled;
    private final String engageDisabledKey;
    private final boolean selfHasEngagementRing;
    private final boolean targetHasEngagementRing;
    private final boolean showMarry;
    private final boolean marryEnabled;
    private final String marryDisabledKey;
    private final boolean selfHasRing;
    private final boolean targetHasRing;
    private final boolean showCoupleActions;
    private final boolean secondActionEnabled;
    private final int babyCooldownSeconds;
    private final int kissCooldownSeconds;
    private final boolean sameGender;
    private final boolean showDivorce;
    private final boolean selfHasDivorcePapers;
    private final boolean targetHasDivorcePapers;
    private final boolean selfHasDiamond;
    private int relationshipPoints;
    private final int relationshipMaxPoints;
    private final boolean isDebugTarget;
    private int progressionBarY = -1;
    private final ItemStack diamondStack = new ItemStack(Items.DIAMOND);
    private int giftButtonRightX = -1;
    private int giftButtonY = -1;
    private final ItemStack bouquetStack;
    private final ItemStack engagementRingStack;
    private final ItemStack weddingRingStack;
    private final ItemStack divorcePapersStack;
    private final List<PlacedReason> placedReasons = new ArrayList<>();
    private int declareButtonRightX = -1;
    private int declareButtonY = -1;
    private int engageButtonRightX = -1;
    private int engageButtonY = -1;
    private int marryButtonRightX = -1;
    private int marryButtonY = -1;
    private int divorceButtonRightX = -1;
    private int divorceButtonY = -1;
    private boolean transitioningToAdoptScreen = false;
    private boolean interactionEnded = false;

    public PlayerInteractionScreen(
            UUID targetUuid,
            String targetName,
            boolean showDeclare,
            boolean declareEnabled,
            String declareDisabledKey,
            boolean selfHasBouquet,
            boolean showEngage,
            boolean engageEnabled,
            String engageDisabledKey,
            boolean selfHasEngagementRing,
            boolean targetHasEngagementRing,
            boolean showMarry,
            boolean marryEnabled,
            String marryDisabledKey,
            boolean selfHasRing,
            boolean targetHasRing,
            boolean showCoupleActions,
            boolean secondActionEnabled,
            int babyCooldownSeconds,
            int kissCooldownSeconds,
            boolean sameGender,
            boolean showDivorce,
            boolean selfHasDivorcePapers,
            boolean targetHasDivorcePapers,
            int relationshipPoints,
            int relationshipMaxPoints,
            boolean isDebugTarget,
            boolean selfHasDiamond
    ) {
        super(Component.literal("Romantic Interaction"));
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.showDeclare = showDeclare;
        this.declareEnabled = declareEnabled;
        this.declareDisabledKey = declareDisabledKey;
        this.selfHasBouquet = selfHasBouquet;
        this.showEngage = showEngage;
        this.engageEnabled = engageEnabled;
        this.engageDisabledKey = engageDisabledKey;
        this.selfHasEngagementRing = selfHasEngagementRing;
        this.targetHasEngagementRing = targetHasEngagementRing;
        this.showMarry = showMarry;
        this.marryEnabled = marryEnabled;
        this.marryDisabledKey = marryDisabledKey;
        this.selfHasRing = selfHasRing;
        this.targetHasRing = targetHasRing;
        this.showCoupleActions = showCoupleActions;
        this.secondActionEnabled = secondActionEnabled;
        this.babyCooldownSeconds = babyCooldownSeconds;
        this.kissCooldownSeconds = kissCooldownSeconds;
        this.sameGender = sameGender;
        this.showDivorce = showDivorce;
        this.selfHasDivorcePapers = selfHasDivorcePapers;
        this.targetHasDivorcePapers = targetHasDivorcePapers;
        this.relationshipPoints = relationshipPoints;
        this.relationshipMaxPoints = Math.max(1, relationshipMaxPoints);
        this.isDebugTarget = isDebugTarget;
        this.selfHasDiamond = selfHasDiamond;
        boolean mcaLoaded = ModList.get().isLoaded("mca");
        this.bouquetStack = mcaLoaded
                ? McaClientCompat.createBouquetStack()
                : ItemStack.EMPTY;
        this.engagementRingStack = mcaLoaded
                ? McaClientCompat.createEngagementRingStack()
                : ItemStack.EMPTY;
        this.weddingRingStack = mcaLoaded
                ? McaClientCompat.createWeddingRingStack()
                : ItemStack.EMPTY;
        this.divorcePapersStack = mcaLoaded
                ? McaClientCompat.createDivorcePapersStack()
                : ItemStack.EMPTY;
    }

    public static void open(OpenPlayerMenuPayload payload) {
        Minecraft.getInstance().setScreen(new PlayerInteractionScreen(
                payload.targetUuid(),
                payload.targetName(),
                payload.showDeclare(),
                payload.declareEnabled(),
                payload.declareDisabledKey(),
                payload.selfHasBouquet(),
                payload.showEngage(),
                payload.engageEnabled(),
                payload.engageDisabledKey(),
                payload.selfHasEngagementRing(),
                payload.targetHasEngagementRing(),
                payload.showMarry(),
                payload.marryEnabled(),
                payload.marryDisabledKey(),
                payload.selfHasRing(),
                payload.targetHasRing(),
                payload.showCoupleActions(),
                payload.secondActionEnabled(),
                payload.babyCooldownSeconds(),
                payload.kissCooldownSeconds(),
                payload.sameGender(),
                payload.showDivorce(),
                payload.selfHasDivorcePapers(),
                payload.targetHasDivorcePapers(),
                payload.relationshipPoints(),
                payload.relationshipMaxPoints(),
                payload.isDebugTarget(),
                payload.selfHasDiamond()
        ));
    }

    @Override
    protected void init() {
        super.init();
        this.placedReasons.clear();
        this.declareButtonRightX = -1;
        this.declareButtonY = -1;
        this.engageButtonRightX = -1;
        this.engageButtonY = -1;
        this.marryButtonRightX = -1;
        this.marryButtonY = -1;
        this.giftButtonRightX = -1;
        this.giftButtonY = -1;
        this.divorceButtonRightX = -1;
        this.divorceButtonY = -1;

        List<OptionEntry> options = new ArrayList<>();
        if (ModList.get().isLoaded("mca")) {
            if (this.showDeclare) {
                Component declareReason = !this.declareEnabled && !this.declareDisabledKey.isEmpty()
                        ? Component.translatable(this.declareDisabledKey)
                        : null;
                options.add(new OptionEntry(DECLARE_LABEL, () -> selectOption(Action.MCA_DECLARE), this.declareEnabled, declareReason));
            }
            if (this.showEngage) {
                Component engageReason = !this.engageEnabled && !this.engageDisabledKey.isEmpty()
                        ? Component.translatable(this.engageDisabledKey)
                        : null;
                options.add(new OptionEntry(ENGAGE_LABEL, () -> selectOption(Action.MCA_ENGAGE), this.engageEnabled, engageReason));
            }
            if (this.showMarry) {
                Component marryReason = !this.marryEnabled && !this.marryDisabledKey.isEmpty()
                        ? Component.translatable(this.marryDisabledKey)
                        : null;
                options.add(new OptionEntry(MARRY_LABEL, () -> selectOption(Action.MCA_MARRY), this.marryEnabled, marryReason));
            }
            if (this.showCoupleActions) {
                Component secondReason = null;
                if (!this.secondActionEnabled) {
                    secondReason = this.babyCooldownSeconds > 0
                            ? Component.translatable(
                                    "screen.mcaromanticinteraction.reason.baby_cooldown",
                                    BabyCooldownData.formatDuration(this.babyCooldownSeconds)
                            )
                            : NOT_MARRIED_REASON;
                }
                if (this.sameGender) {
                    options.add(new OptionEntry(
                            ADOPT_LABEL,
                            () -> {
                                this.transitioningToAdoptScreen = true;
                                Minecraft.getInstance().setScreen(new AdoptGenderScreen(this.targetUuid));
                            },
                            this.secondActionEnabled,
                            secondReason
                    ));
                } else {
                    options.add(new OptionEntry(
                            PROCREATE_LABEL,
                            () -> selectOption(Action.MCA_PROCREATE),
                            this.secondActionEnabled,
                            secondReason
                    ));
                }
                boolean kissEnabled = this.kissCooldownSeconds == 0;
                Component kissReason = kissEnabled
                        ? null
                        : Component.translatable(
                                "screen.mcaromanticinteraction.reason.kiss_cooldown",
                                BabyCooldownData.formatDuration(this.kissCooldownSeconds)
                        );
                options.add(new OptionEntry(
                        KISS_LABEL,
                        () -> selectOption(Action.MCA_KISS),
                        kissEnabled,
                        kissReason
                ));
                Component giftReason = this.selfHasDiamond
                        ? null
                        : Component.translatable("screen.mcaromanticinteraction.reason.need_diamond");
                options.add(new OptionEntry(
                        GIFT_DIAMOND_LABEL,
                        () -> selectOption(Action.MCA_GIFT_DIAMOND),
                        this.selfHasDiamond,
                        giftReason
                ));
            }
            if (this.showDivorce) {
                boolean bothHavePapers = this.selfHasDivorcePapers && this.targetHasDivorcePapers;
                Component divorceReason = bothHavePapers
                        ? null
                        : Component.translatable("screen.mcaromanticinteraction.reason.need_divorce_papers");
                options.add(new OptionEntry(
                        DIVORCE_LABEL,
                        () -> selectOption(Action.MCA_DIVORCE),
                        bothHavePapers,
                        divorceReason
                ));
            } else if (this.showCoupleActions) {
                options.add(new OptionEntry(
                        BREAK_UP_LABEL,
                        () -> {
                            this.transitioningToAdoptScreen = true;
                            Minecraft.getInstance().setScreen(new BreakUpConfirmScreen(this.targetUuid, this.targetName));
                        },
                        true,
                        null
                ));
            }
        }

        int totalHeight = 0;
        for (int i = 0; i < options.size(); i++) {
            OptionEntry entry = options.get(i);
            totalHeight += (i == options.size() - 1)
                    ? BUTTON_HEIGHT + (entry.disabledReason() != null ? 10 : 0)
                    : (entry.disabledReason() != null ? DISABLED_STEP : NORMAL_STEP);
        }

        int buttonX = (this.width - BUTTON_WIDTH) / 2;
        int minTop = TITLE_Y + TITLE_HEIGHT + (this.showCoupleActions ? 32 : 12);
        int currentY = Math.max(minTop, (this.height - totalHeight) / 2);
        this.progressionBarY = this.showCoupleActions ? (currentY - 16) : -1;

        for (OptionEntry entry : options) {
            Button button = Button.builder(
                    entry.label(),
                    b -> entry.onPress().run()
            ).bounds(buttonX, currentY, BUTTON_WIDTH, BUTTON_HEIGHT).build();
            button.active = entry.enabled();
            this.addRenderableWidget(button);
            if (entry.label() == DECLARE_LABEL) {
                this.declareButtonRightX = buttonX + BUTTON_WIDTH;
                this.declareButtonY = currentY;
            } else if (entry.label() == ENGAGE_LABEL) {
                this.engageButtonRightX = buttonX + BUTTON_WIDTH;
                this.engageButtonY = currentY;
            } else if (entry.label() == MARRY_LABEL) {
                this.marryButtonRightX = buttonX + BUTTON_WIDTH;
                this.marryButtonY = currentY;
            } else if (entry.label() == GIFT_DIAMOND_LABEL) {
                this.giftButtonRightX = buttonX + BUTTON_WIDTH;
                this.giftButtonY = currentY;
            } else if (entry.label() == DIVORCE_LABEL) {
                this.divorceButtonRightX = buttonX + BUTTON_WIDTH;
                this.divorceButtonY = currentY;
            }

            if (entry.disabledReason() != null) {
                this.placedReasons.add(new PlacedReason(entry.disabledReason(), currentY + BUTTON_HEIGHT + 3));
                currentY += DISABLED_STEP;
            } else {
                currentY += NORMAL_STEP;
            }
        }

        if (this.isDebugTarget && this.showCoupleActions && !this.showDivorce) {
            this.addRenderableWidget(Button.builder(
                    Component.literal("-"),
                    b -> adjustDebugPoints(-10, Action.MCA_DEBUG_SUB_POINTS)
            ).bounds(this.width - 52, 10, 20, 20).build());
            this.addRenderableWidget(Button.builder(
                    Component.literal("+"),
                    b -> adjustDebugPoints(10, Action.MCA_DEBUG_ADD_POINTS)
            ).bounds(this.width - 28, 10, 20, 20).build());
        }
    }

    private void adjustDebugPoints(int delta, Action action) {
        this.relationshipPoints = Math.max(0, Math.min(this.relationshipMaxPoints, this.relationshipPoints + delta));
        PacketDistributor.sendToServer(new PlayerInteractionPayload(this.targetUuid, action));
    }

    private void selectOption(Action action) {
        this.interactionEnded = true;
        PacketDistributor.sendToServer(new PlayerInteractionPayload(this.targetUuid, action));
        this.onClose();
    }

    @Override
    public void tick() {
        super.tick();
        if (!isTargetWithinRange(this.targetUuid)) {
            this.onClose();
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (!this.transitioningToAdoptScreen && !this.interactionEnded) {
            this.interactionEnded = true;
            if (Minecraft.getInstance().getConnection() != null) {
                PacketDistributor.sendToServer(new EndPlayerInteractionPayload(this.targetUuid));
            }
        }
    }

    public static boolean isTargetWithinRange(UUID targetUuid) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.player.isAlive()) {
            return false;
        }
        for (Player player : mc.level.players()) {
            if (player.getUUID().equals(targetUuid)) {
                return player.isAlive() && mc.player.distanceToSqr(player) <= InteractionTest.MAX_INTERACT_DISTANCE_SQR;
            }
        }
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getUUID().equals(targetUuid)) {
                return entity.isAlive() && mc.player.distanceToSqr(entity) <= InteractionTest.MAX_INTERACT_DISTANCE_SQR;
            }
        }
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTitleImage(guiGraphics);
        renderProgressionBar(guiGraphics);
        renderDisabledReasons(guiGraphics);
        renderBouquetIndicator(guiGraphics, mouseX, mouseY);
        renderEngageRingIndicator(guiGraphics, mouseX, mouseY);
        renderEngagementRingIndicators(guiGraphics, mouseX, mouseY);
        renderDiamondGiftIndicator(guiGraphics, mouseX, mouseY);
        renderDivorcePapersIndicator(guiGraphics, mouseX, mouseY);
    }

    private void renderDiamondGiftIndicator(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!this.showCoupleActions || this.giftButtonRightX < 0) {
            return;
        }
        int boxX = this.giftButtonRightX + RING_BOX_GAP;
        int boxY = this.giftButtonY;
        renderItemStatusBox(guiGraphics, boxX, boxY, this.diamondStack, this.selfHasDiamond);

        if (isInsideBox(boxX, boxY, mouseX, mouseY)) {
            String key = this.selfHasDiamond
                    ? "screen.mcaromanticinteraction.gift.diamond_ok"
                    : "screen.mcaromanticinteraction.gift.diamond_missing";
            guiGraphics.renderTooltip(this.font, Component.translatable(key), mouseX, mouseY);
        }
    }

    private void renderProgressionBar(GuiGraphics guiGraphics) {
        if (!this.showCoupleActions || this.progressionBarY < 0) {
            return;
        }
        int barWidth = 160;
        int barHeight = 8;
        int barX = (this.width - barWidth) / 2;
        int barY = this.progressionBarY;

        float ratio;
        int fillWidth;
        int percent;
        Component label;
        int labelColor;

        if (this.showDivorce) {
            ratio = 1.0f;
            fillWidth = barWidth;
            percent = 100;
            label = Component.translatable("screen.mcaromanticinteraction.progression.happily_married");
            labelColor = 0xFFFFE699;
        } else {
            ratio = Math.max(0.0f, Math.min(1.0f, this.relationshipPoints / (float) this.relationshipMaxPoints));
            fillWidth = Math.round(barWidth * ratio);
            percent = Math.round(ratio * 100.0f);

            String rankKey;
            if (percent >= 100) {
                rankKey = "screen.mcaromanticinteraction.progression.rank_5";
            } else if (percent >= 80) {
                rankKey = "screen.mcaromanticinteraction.progression.rank_4";
            } else if (percent >= 50) {
                rankKey = "screen.mcaromanticinteraction.progression.rank_3";
            } else if (percent >= 20) {
                rankKey = "screen.mcaromanticinteraction.progression.rank_2";
            } else {
                rankKey = "screen.mcaromanticinteraction.progression.rank_1";
            }

            label = Component.translatable(
                    "screen.mcaromanticinteraction.progression.label",
                    this.relationshipPoints,
                    this.relationshipMaxPoints,
                    Component.translatable(rankKey)
            );
            labelColor = 0xFFFFB3CF;
        }
        guiGraphics.drawCenteredString(this.font, label, this.width / 2, barY - 11, labelColor);

        // Outer border and dark track
        guiGraphics.fill(barX - 1, barY - 1, barX + barWidth + 1, barY + barHeight + 1, 0xFF1A0D14);
        guiGraphics.fill(barX, barY, barX + barWidth, barY + barHeight, 0xFF331B27);
        if (fillWidth > 0) {
            int fillColor = percent >= 100 ? 0xFFFFC14D : 0xFFFF4D8D;
            int highlightColor = percent >= 100 ? 0xFFFFE699 : 0xFFFF99C2;
            guiGraphics.fill(barX, barY, barX + fillWidth, barY + barHeight, fillColor);
            guiGraphics.fill(barX, barY, barX + fillWidth, barY + 2, highlightColor);
        }
    }

    private void renderEngageRingIndicator(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!this.showEngage || this.engageButtonRightX < 0 || this.engagementRingStack.isEmpty()) {
            return;
        }
        int selfBoxX = this.engageButtonRightX + RING_BOX_GAP;
        int targetBoxX = selfBoxX + RING_BOX_SIZE + RING_BOX_PAIR_GAP;
        int boxY = this.engageButtonY;

        renderItemStatusBox(guiGraphics, selfBoxX, boxY, this.engagementRingStack, this.selfHasEngagementRing);
        renderItemStatusBox(guiGraphics, targetBoxX, boxY, this.engagementRingStack, this.targetHasEngagementRing);

        if (isInsideBox(selfBoxX, boxY, mouseX, mouseY)) {
            String key = this.selfHasEngagementRing
                    ? "screen.mcaromanticinteraction.ring.self_ok"
                    : "screen.mcaromanticinteraction.ring.self_missing";
            guiGraphics.renderTooltip(this.font, Component.translatable(key), mouseX, mouseY);
        } else if (isInsideBox(targetBoxX, boxY, mouseX, mouseY)) {
            String key = this.targetHasEngagementRing
                    ? "screen.mcaromanticinteraction.ring.target_ok"
                    : "screen.mcaromanticinteraction.ring.target_missing";
            guiGraphics.renderTooltip(this.font, Component.translatable(key, this.targetName), mouseX, mouseY);
        }
    }

    private void renderBouquetIndicator(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!this.showDeclare || this.declareButtonRightX < 0 || this.bouquetStack.isEmpty()) {
            return;
        }
        int boxX = this.declareButtonRightX + RING_BOX_GAP;
        int boxY = this.declareButtonY;
        renderItemStatusBox(guiGraphics, boxX, boxY, this.bouquetStack, this.selfHasBouquet);

        if (isInsideBox(boxX, boxY, mouseX, mouseY)) {
            String key = this.selfHasBouquet
                    ? "screen.mcaromanticinteraction.bouquet.self_ok"
                    : "screen.mcaromanticinteraction.bouquet.self_missing";
            guiGraphics.renderTooltip(this.font, Component.translatable(key), mouseX, mouseY);
        }
    }

    private void renderEngagementRingIndicators(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!this.showMarry || this.marryButtonRightX < 0 || this.weddingRingStack.isEmpty()) {
            return;
        }
        int selfBoxX = this.marryButtonRightX + RING_BOX_GAP;
        int targetBoxX = selfBoxX + RING_BOX_SIZE + RING_BOX_PAIR_GAP;
        int boxY = this.marryButtonY;

        renderItemStatusBox(guiGraphics, selfBoxX, boxY, this.weddingRingStack, this.selfHasRing);
        renderItemStatusBox(guiGraphics, targetBoxX, boxY, this.weddingRingStack, this.targetHasRing);

        if (isInsideBox(selfBoxX, boxY, mouseX, mouseY)) {
            String key = this.selfHasRing
                    ? "screen.mcaromanticinteraction.wedding_ring.self_ok"
                    : "screen.mcaromanticinteraction.wedding_ring.self_missing";
            guiGraphics.renderTooltip(this.font, Component.translatable(key), mouseX, mouseY);
        } else if (isInsideBox(targetBoxX, boxY, mouseX, mouseY)) {
            String key = this.targetHasRing
                    ? "screen.mcaromanticinteraction.wedding_ring.target_ok"
                    : "screen.mcaromanticinteraction.wedding_ring.target_missing";
            guiGraphics.renderTooltip(this.font, Component.translatable(key, this.targetName), mouseX, mouseY);
        }
    }

    private void renderDivorcePapersIndicator(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!this.showDivorce || this.divorceButtonRightX < 0 || this.divorcePapersStack.isEmpty()) {
            return;
        }
        int selfBoxX = this.divorceButtonRightX + RING_BOX_GAP;
        int targetBoxX = selfBoxX + RING_BOX_SIZE + RING_BOX_PAIR_GAP;
        int boxY = this.divorceButtonY;
        renderItemStatusBox(guiGraphics, selfBoxX, boxY, this.divorcePapersStack, this.selfHasDivorcePapers);
        renderItemStatusBox(guiGraphics, targetBoxX, boxY, this.divorcePapersStack, this.targetHasDivorcePapers);

        if (isInsideBox(selfBoxX, boxY, mouseX, mouseY)) {
            String key = this.selfHasDivorcePapers
                    ? "screen.mcaromanticinteraction.divorce_papers.self_ok"
                    : "screen.mcaromanticinteraction.divorce_papers.self_missing";
            guiGraphics.renderTooltip(this.font, Component.translatable(key), mouseX, mouseY);
        } else if (isInsideBox(targetBoxX, boxY, mouseX, mouseY)) {
            String key = this.targetHasDivorcePapers
                    ? "screen.mcaromanticinteraction.divorce_papers.target_ok"
                    : "screen.mcaromanticinteraction.divorce_papers.target_missing";
            guiGraphics.renderTooltip(this.font, Component.translatable(key, this.targetName), mouseX, mouseY);
        }
    }

    private static void renderItemStatusBox(GuiGraphics guiGraphics, int x, int y, ItemStack stack, boolean hasItem) {
        guiGraphics.blitSprite(BUTTON_SPRITE, x, y, RING_BOX_SIZE, RING_BOX_SIZE);
        guiGraphics.renderItem(stack, x + 2, y + 2);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0f, 0.0f, 250.0f);
        if (hasItem) {
            drawCheckmark(guiGraphics, x + 11, y + 12);
        } else {
            drawRedCross(guiGraphics, x + 12, y + 12);
        }
        guiGraphics.pose().popPose();
    }

    private static void drawCheckmark(GuiGraphics guiGraphics, int ox, int oy) {
        int[][] pixels = {{0, 3}, {1, 4}, {2, 5}, {3, 4}, {4, 3}, {5, 2}, {6, 1}};
        for (int[] p : pixels) {
            guiGraphics.fill(ox + p[0] + 1, oy + p[1] + 1, ox + p[0] + 2, oy + p[1] + 2, 0xFF103810);
            guiGraphics.fill(ox + p[0], oy + p[1], ox + p[0] + 1, oy + p[1] + 1, 0xFF55FF55);
        }
    }

    private static void drawRedCross(GuiGraphics guiGraphics, int ox, int oy) {
        for (int i = 0; i < 6; i++) {
            guiGraphics.fill(ox + i + 1, oy + i + 1, ox + i + 2, oy + i + 2, 0xFF401010);
            guiGraphics.fill(ox + (5 - i) + 1, oy + i + 1, ox + (5 - i) + 2, oy + i + 2, 0xFF401010);
            guiGraphics.fill(ox + i, oy + i, ox + i + 1, oy + i + 1, 0xFFFF5555);
            guiGraphics.fill(ox + (5 - i), oy + i, ox + (5 - i) + 1, oy + i + 1, 0xFFFF5555);
        }
    }

    private static boolean isInsideBox(int x, int y, int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + RING_BOX_SIZE && mouseY >= y && mouseY < y + RING_BOX_SIZE;
    }

    private void renderTitleImage(GuiGraphics guiGraphics) {
        int x = (this.width - TITLE_WIDTH) / 2;
        RenderSystem.enableBlend();
        guiGraphics.blit(TITLE_TEXTURE, x, TITLE_Y, 0.0f, 0.0f, TITLE_WIDTH, TITLE_HEIGHT, TITLE_WIDTH, TITLE_HEIGHT);
        RenderSystem.disableBlend();
    }

    private void renderDisabledReasons(GuiGraphics guiGraphics) {
        if (this.placedReasons.isEmpty()) {
            return;
        }
        int centerXScaled = Math.round((this.width / REASON_SCALE) / 2.0f);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(REASON_SCALE, REASON_SCALE, 1.0f);
        for (PlacedReason reason : this.placedReasons) {
            int scaledY = Math.round(reason.y() / REASON_SCALE);
            guiGraphics.drawCenteredString(this.font, reason.text(), centerXScaled, scaledY, COLOR_REASON);
        }
        guiGraphics.pose().popPose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
