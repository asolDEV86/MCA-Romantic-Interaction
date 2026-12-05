package com.mcaromanticinteraction.client;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.network.DivorceSignaturePayload;
import com.mcaromanticinteraction.network.DivorceSignatureSubmitPayload;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.sounds.SoundEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Divorce paper signature screen shown after paying for a divorce (writable)
 * or when right-clicking a signed "Divorcio firmado" paper (read-only).
 */
public class DivorceSignatureScreen extends Screen {
    private static final ResourceLocation PAPER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "textures/gui/divorce_paper.png");

    private static final int TEX_SIZE = 64;
    private static final int PAPER_SCALE = 3;
    private static final int DISPLAY_SIZE = TEX_SIZE * PAPER_SCALE;
    private static final int VISIBLE_TOP_TEX_Y = 9;
    private static final int VISIBLE_BOTTOM_TEX_Y = 57;
    private static final int BUTTON_WIDTH = 120;
    private static final int BUTTON_HEIGHT = 20;

    private static final int COLOR_TITLE = 0xFFFFFFFF;
    private static final int COLOR_SUBTITLE = 0xFFD8D8D8;
    private static final int COLOR_INK = 0xFF1E1A16;

    private final String spouseName;
    private final boolean readOnly;
    private final boolean[][] drawableMask = new boolean[TEX_SIZE][TEX_SIZE];
    private final boolean[][] pixels = new boolean[TEX_SIZE][TEX_SIZE];

    private int paperX;
    private int paperY;
    private boolean hasDrawnPixel = false;
    private int activeButton = -1;
    private int lastTexX = -1;
    private int lastTexY = -1;
    private Button finishButton;

    public DivorceSignatureScreen(String spouseName) {
        this(spouseName, false, null);
    }

    private DivorceSignatureScreen(String spouseName, boolean readOnly, byte[] compressedSignature) {
        super(Component.translatable("screen.mcaromanticinteraction.divorce_signature.title"));
        this.spouseName = spouseName;
        this.readOnly = readOnly;
        loadDrawableMask();
        if (readOnly && compressedSignature != null) {
            decompressPixels(compressedSignature, this.pixels);
            this.hasDrawnPixel = hasAnyPixel();
        }
    }

    public static void open(DivorceSignaturePayload payload) {
        Minecraft.getInstance().setScreen(new DivorceSignatureScreen(payload.spouseName()));
    }

    public static void openReadOnly(String spouseName, byte[] compressedSignature) {
        Minecraft.getInstance().setScreen(new DivorceSignatureScreen(spouseName, true, compressedSignature));
    }

    private void loadDrawableMask() {
        boolean[][] opaque = new boolean[TEX_SIZE][TEX_SIZE];
        boolean loaded = false;
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(PAPER_TEXTURE);
        if (resource.isPresent()) {
            try (InputStream stream = resource.get().open();
                 NativeImage image = NativeImage.read(stream)) {
                int w = Math.min(TEX_SIZE, image.getWidth());
                int h = Math.min(TEX_SIZE, image.getHeight());
                for (int x = 0; x < w; x++) {
                    for (int y = 0; y < h; y++) {
                        int alpha = (image.getPixelRGBA(x, y) >>> 24) & 0xFF;
                        opaque[x][y] = alpha > 128;
                    }
                }
                loaded = true;
            } catch (IOException ignored) {
            }
        }

        if (!loaded) {
            for (int x = 15; x <= 51; x++) {
                for (int y = 10; y <= 55; y++) {
                    this.drawableMask[x][y] = true;
                }
            }
            return;
        }

        for (int x = 1; x < TEX_SIZE - 1; x++) {
            for (int y = 1; y < TEX_SIZE - 1; y++) {
                this.drawableMask[x][y] = opaque[x][y]
                        && opaque[x - 1][y]
                        && opaque[x + 1][y]
                        && opaque[x][y - 1]
                        && opaque[x][y + 1];
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        int visibleHeight = (VISIBLE_BOTTOM_TEX_Y - VISIBLE_TOP_TEX_Y) * PAPER_SCALE;
        int headerSpace = 38;
        int footerSpace = 8 + BUTTON_HEIGHT;
        int totalVisibleHeight = headerSpace + visibleHeight + footerSpace;

        int topStartY = Math.max(8, (this.height - totalVisibleHeight) / 2);
        int visibleTopY = topStartY + headerSpace;

        this.paperX = this.width / 2 - 34 * PAPER_SCALE;
        this.paperY = visibleTopY - VISIBLE_TOP_TEX_Y * PAPER_SCALE;

        int buttonX = (this.width - BUTTON_WIDTH) / 2;
        int buttonY = this.paperY + VISIBLE_BOTTOM_TEX_Y * PAPER_SCALE + 8;

        String buttonKey = this.readOnly
                ? "screen.mcaromanticinteraction.divorce_signature.close"
                : "screen.mcaromanticinteraction.divorce_signature.finish";
        this.finishButton = Button.builder(
                Component.translatable(buttonKey),
                b -> finishOrClose()
        ).bounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        this.finishButton.active = this.readOnly || this.hasDrawnPixel;
        this.addRenderableWidget(this.finishButton);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int visibleTopY = this.paperY + VISIBLE_TOP_TEX_Y * PAPER_SCALE;
        int paperCenterX = this.paperX + 34 * PAPER_SCALE;
        guiGraphics.drawCenteredString(
                this.font,
                this.title,
                paperCenterX,
                visibleTopY - 34,
                COLOR_TITLE
        );
        String promptKey = this.readOnly
                ? "screen.mcaromanticinteraction.divorce_signature.signed_subtitle"
                : "screen.mcaromanticinteraction.divorce_signature.prompt";
        guiGraphics.drawCenteredString(
                this.font,
                Component.translatable(promptKey, this.spouseName),
                paperCenterX,
                visibleTopY - 21,
                COLOR_SUBTITLE
        );

        RenderSystem.enableBlend();
        guiGraphics.blit(
                PAPER_TEXTURE,
                this.paperX,
                this.paperY,
                0.0f,
                0.0f,
                DISPLAY_SIZE,
                DISPLAY_SIZE,
                DISPLAY_SIZE,
                DISPLAY_SIZE
        );
        RenderSystem.disableBlend();

        for (int tx = 0; tx < TEX_SIZE; tx++) {
            for (int ty = 0; ty < TEX_SIZE; ty++) {
                if (this.pixels[tx][ty]) {
                    int sx = this.paperX + tx * PAPER_SCALE;
                    int sy = this.paperY + ty * PAPER_SCALE;
                    guiGraphics.fill(sx, sy, sx + PAPER_SCALE, sy + PAPER_SCALE, COLOR_INK);
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.readOnly && (button == 0 || button == 1)) {
            int tx = toTexX(mouseX);
            int ty = toTexY(mouseY);
            if (isInsideDrawablePaper(tx, ty)) {
                this.activeButton = button;
                setPixel(tx, ty, button == 0);
                this.lastTexX = tx;
                this.lastTexY = ty;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!this.readOnly && this.activeButton != -1 && button == this.activeButton) {
            int tx = toTexX(mouseX);
            int ty = toTexY(mouseY);
            boolean draw = button == 0;
            if (isInsideDrawablePaper(tx, ty)) {
                if (this.lastTexX >= 0 && this.lastTexY >= 0) {
                    drawLine(this.lastTexX, this.lastTexY, tx, ty, draw);
                } else {
                    setPixel(tx, ty, draw);
                }
                this.lastTexX = tx;
                this.lastTexY = ty;
            } else {
                this.lastTexX = -1;
                this.lastTexY = -1;
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == this.activeButton) {
            this.activeButton = -1;
            this.lastTexX = -1;
            this.lastTexY = -1;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return this.readOnly;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int toTexX(double mouseX) {
        return Math.floorDiv((int) Math.floor(mouseX) - this.paperX, PAPER_SCALE);
    }

    private int toTexY(double mouseY) {
        return Math.floorDiv((int) Math.floor(mouseY) - this.paperY, PAPER_SCALE);
    }

    private boolean isInsideDrawablePaper(int tx, int ty) {
        if (tx < 0 || tx >= TEX_SIZE || ty < 0 || ty >= TEX_SIZE) {
            return false;
        }
        return this.drawableMask[tx][ty];
    }

    private void drawLine(int x0, int y0, int x1, int y1, boolean draw) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            setPixel(x1, y1, draw);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int px = Math.round(x0 + (x1 - x0) * (i / (float) steps));
            int py = Math.round(y0 + (y1 - y0) * (i / (float) steps));
            setPixel(px, py, draw);
        }
    }

    private void setPixel(int tx, int ty, boolean draw) {
        if (!isInsideDrawablePaper(tx, ty)) {
            return;
        }
        if (this.pixels[tx][ty] == draw) {
            return;
        }
        this.pixels[tx][ty] = draw;
        if (draw) {
            if (!this.hasDrawnPixel) {
                this.hasDrawnPixel = true;
                if (this.finishButton != null) {
                    this.finishButton.active = true;
                }
            }
        } else {
            this.hasDrawnPixel = hasAnyPixel();
            if (this.finishButton != null) {
                this.finishButton.active = this.hasDrawnPixel;
            }
        }
    }

    private boolean hasAnyPixel() {
        for (int x = 0; x < TEX_SIZE; x++) {
            for (int y = 0; y < TEX_SIZE; y++) {
                if (this.pixels[x][y]) {
                    return true;
                }
            }
        }
        return false;
    }

    private void finishOrClose() {
        if (this.readOnly) {
            this.onClose();
            return;
        }
        if (!this.hasDrawnPixel) {
            return;
        }
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F)
        );
        ClientPlayNetworking.send(
                new DivorceSignatureSubmitPayload(this.spouseName, compressPixels(this.pixels))
        );
        this.onClose();
    }

    private static byte[] compressPixels(boolean[][] grid) {
        int totalBits = TEX_SIZE * TEX_SIZE;
        byte[] raw = new byte[(totalBits + 7) / 8];
        int bit = 0;
        for (int x = 0; x < TEX_SIZE; x++) {
            for (int y = 0; y < TEX_SIZE; y++) {
                if (grid[x][y]) {
                    raw[bit >> 3] |= (1 << (bit & 7));
                }
                bit++;
            }
        }
        Deflater deflater = new Deflater();
        deflater.setInput(raw);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[256];
        while (!deflater.finished()) {
            int count = deflater.deflate(buf);
            out.write(buf, 0, count);
        }
        deflater.end();
        return out.toByteArray();
    }

    private static void decompressPixels(byte[] compressed, boolean[][] grid) {
        Inflater inflater = new Inflater();
        inflater.setInput(compressed);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[256];
        try {
            while (!inflater.finished()) {
                int count = inflater.inflate(buf);
                if (count == 0) {
                    break;
                }
                out.write(buf, 0, count);
            }
        } catch (DataFormatException ignored) {
            return;
        } finally {
            inflater.end();
        }
        byte[] raw = out.toByteArray();
        int bit = 0;
        for (int x = 0; x < TEX_SIZE; x++) {
            for (int y = 0; y < TEX_SIZE; y++) {
                int byteIdx = bit >> 3;
                if (byteIdx < raw.length && (raw[byteIdx] & (1 << (bit & 7))) != 0) {
                    grid[x][y] = true;
                }
                bit++;
            }
        }
    }
}
