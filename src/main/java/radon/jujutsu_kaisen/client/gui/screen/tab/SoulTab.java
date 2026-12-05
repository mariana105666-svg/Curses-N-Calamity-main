package radon.jujutsu_kaisen.client.gui.screen.tab;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.client.gui.screen.JujutsuScreen;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.client.visual.ClientVisualHandler;
import radon.jujutsu_kaisen.limb.Limb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SoulTab extends JJKTab {
    private static final Component TITLE = Component.translatable(String.format("gui.%s.soul", JujutsuKaisen.MOD_ID));
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/advancements/backgrounds/stone.png");

    private static final int CELL = 2;
    private static final int MAX_CELLS = 12000;

    private static final int ARMS = 3;
    private static final float TWIST = 3.2F;
    private static final float SPEED = 1.1F;

    private static final float[] DEEP = {0.04F, 0.01F, 0.09F};
    private static final float[] MID = {0.33F, 0.09F, 0.55F};
    private static final float[] BRIGHT = {0.78F, 0.45F, 1.0F};

    public SoulTab(Minecraft minecraft, JujutsuScreen screen, JJKTabType type, int index, int page) {
        super(minecraft, screen, type, index, page, Items.SOUL_LANTERN.getDefaultInstance(), TITLE, BACKGROUND, false);
    }

    private static final int[] TIMER_SECONDS = {0, 5, 10, 15};

    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 14;
    private static final int BUTTON_GAP = 2;
    private static final int PANEL_PADDING = 4;
    private static final int PANEL_GAP = 6;
    private static final float TITLE_SCALE = 0.75F;

    private static final int PANEL_FILL = 0xB0100818;
    private static final int PANEL_BORDER = 0xFF000000;
    private static final int SELECTED = 0xFFE8C020;

    private int timerChoice() {
        if (this.minecraft.player == null) return 0;

        ISorcererData cap = this.minecraft.player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return 0;

        for (int i = 0; i < TIMER_SECONDS.length; i++) {
            if (TIMER_SECONDS[i] == cap.getIdleTimer()) return i;
        }
        return 0;
    }

    private void choose(int seconds) {
        if (this.minecraft.player == null) return;

        this.minecraft.player.getCapability(SorcererDataHandler.INSTANCE).ifPresent(cap -> cap.setIdleTimer(seconds));

        radon.jujutsu_kaisen.network.PacketHandler.sendToServer(new radon.jujutsu_kaisen.network.packet.c2s.SetIdleTimerC2SPacket(seconds));
    }

    private final List<Button> timerButtons = new ArrayList<>();

    private boolean hasIdleTransfiguration() {
        if (this.minecraft.player == null) return false;

        ISorcererData cap = this.minecraft.player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && cap.hasTechnique(CursedTechnique.IDLE_TRANSFIGURATION);
    }

    private static Component timerLabel(int seconds) {
        return seconds == 0
                ? Component.translatable(String.format("gui.%s.idle_timer.instant", JujutsuKaisen.MOD_ID))
                : Component.translatable(String.format("gui.%s.idle_timer.seconds", JujutsuKaisen.MOD_ID), seconds);
    }

    @Override
    public void addWidgets() {
        this.timerButtons.clear();

        if (!this.hasIdleTransfiguration()) return;

        for (int i = 0; i < TIMER_SECONDS.length; i++) {
            int seconds = TIMER_SECONDS[i];

            Button button = Button.builder(timerLabel(TIMER_SECONDS[i]), b -> this.choose(seconds))
                    .size(BUTTON_WIDTH, BUTTON_HEIGHT).pos(0, 0).build();

            this.timerButtons.add(button);
            this.addRenderableWidget(button);
        }
    }

    private void drawTimerPanel(GuiGraphics graphics, int x, int y, int width, int height, int figureRight) {
        if (this.timerButtons.isEmpty()) return;

        Component title = Component.translatable(String.format("gui.%s.idle_timer", JujutsuKaisen.MOD_ID));

        int titleHeight = Math.round(this.minecraft.font.lineHeight * TITLE_SCALE);
        int titleWidth = Math.round(this.minecraft.font.width(title) * TITLE_SCALE);

        int inner = Math.max(BUTTON_WIDTH, titleWidth);
        int panelWidth = inner + PANEL_PADDING * 2;
        int panelHeight = PANEL_PADDING * 2 + titleHeight + PANEL_PADDING
                + TIMER_SECONDS.length * BUTTON_HEIGHT + (TIMER_SECONDS.length - 1) * BUTTON_GAP;

        int panelX = Math.min(figureRight + PANEL_GAP, x + width - panelWidth - 2);
        int panelY = y + (height - panelHeight) / 2;

        graphics.fill(panelX - 1, panelY - 1, panelX + panelWidth + 1, panelY + panelHeight + 1, PANEL_BORDER);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL_FILL);

        graphics.pose().pushPose();
        graphics.pose().translate(panelX + (panelWidth - titleWidth) / 2.0F, panelY + PANEL_PADDING, 0.0F);
        graphics.pose().scale(TITLE_SCALE, TITLE_SCALE, 1.0F);
        graphics.drawString(this.minecraft.font, title, 0, 0, 0xFFFFFF, true);
        graphics.pose().popPose();

        int selected = this.timerChoice();

        int buttonX = panelX + (panelWidth - BUTTON_WIDTH) / 2;
        int buttonY = panelY + PANEL_PADDING + titleHeight + PANEL_PADDING;

        for (int i = 0; i < this.timerButtons.size(); i++) {
            Button button = this.timerButtons.get(i);

            button.setX(buttonX);
            button.setY(buttonY);

            if (i == selected) {
                graphics.fill(buttonX - 1, buttonY - 1, buttonX + BUTTON_WIDTH + 1, buttonY + BUTTON_HEIGHT + 1, SELECTED);
            }
            buttonY += BUTTON_HEIGHT + BUTTON_GAP;
        }
    }

    @Override
    public void drawContents(GuiGraphics graphics, int x, int y) {
        int width = JujutsuScreen.insideWidth();
        int height = JujutsuScreen.insideHeight();

        JujutsuScreen.scissor(graphics, x, y, width, height);

        float time = (Util.getMillis() % 3600000L) / 1000.0F;

        int cell = CELL;

        while ((width / cell) * (height / cell) > MAX_CELLS) cell++;

        float cx = width / 2.0F;
        float cy = height / 2.0F;
        float reach = (float) Math.sqrt(cx * cx + cy * cy);

        Matrix4f matrix = graphics.pose().last().pose();
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());

        for (int px = 0; px < width; px += cell) {
            for (int py = 0; py < height; py += cell) {
                float dx = px + cell / 2.0F - cx;
                float dy = py + cell / 2.0F - cy;

                float r = (float) Math.sqrt(dx * dx + dy * dy) / reach;
                float theta = (float) Mth.atan2(dy, dx);

                float spiral = Mth.sin(theta * ARMS + (float) Math.log(r + 0.02F) * TWIST * 2.0F + time * SPEED * 2.0F);
                float ripple = Mth.sin(r * 28.0F - time * SPEED * 3.0F + theta * 2.0F) * 0.25F;

                float band = Mth.clamp((spiral + ripple) * 0.5F + 0.5F, 0.0F, 1.0F);
                float glow = (float) Math.pow(1.0F - Mth.clamp(r, 0.0F, 1.0F), 1.6F);
                float eye = Mth.clamp((r - 0.03F) / 0.08F, 0.0F, 1.0F);

                float light = Mth.clamp(band * (0.25F + 0.85F * glow), 0.0F, 1.0F) * eye;

                float[] c = shade(light);

                quad(buffer, matrix, x + px, y + py, Math.min(cell, width - px), Math.min(cell, height - py), c);
            }
        }

        graphics.flush();

        int figureRight = this.drawFigure(graphics, x, y, width, height);

        this.drawTimerPanel(graphics, x, y, width, height, figureRight);

        graphics.disableScissor();
    }

    private static final int FIGURE_WIDTH = 16;
    private static final int FIGURE_HEIGHT = 32;
    private static final float FIGURE_FILL = 0.75F;

    private static final int OUTLINE = 0xFF000000;
    private static final int BODY = 0x66A0A0A0;

    private static final int PENDING = 0xD0E8C020;
    private static final int PERMANENT = 0xD0C01818;
    private static final int HIGHLIGHT = 0xFFFFFFFF;

    private final int[][] pendingAreas = new int[Limb.values().length][];

    private static final int[][] PARTS = {
            {4, 0, 8, 8},
            {4, 8, 8, 12},
            {0, 8, 4, 12},
            {12, 8, 4, 12},
            {4, 20, 4, 12},
            {8, 20, 4, 12}
    };

    private static final Limb[] LIMBS = {null, null, Limb.RIGHT_ARM, Limb.LEFT_ARM, Limb.RIGHT_LEG, Limb.LEFT_LEG};

    private void drawDamage(GuiGraphics graphics, Limb limb, int x0, int y0, int x1, int y1) {
        if (this.minecraft.player == null) return;

        ClientVisualHandler.ClientData data = ClientVisualHandler.get(this.minecraft.player);

        if (data == null) return;

        int i = limb.ordinal();

        float cap = Mth.clamp(data.soulCaps[i], 0.0F, 1.0F);
        float remaining = Mth.clamp(data.limbs[i], 0.0F, 1.0F);

        int span = y1 - y0 - 1;
        int top = y0 + 1;

        int capY = top + Math.round(span * cap);

        if (cap < 1.0F) graphics.fill(x0 + 1, capY, x1, y1, PERMANENT);

        if (data.soulMarked[i] && remaining < cap) {
            graphics.fill(x0 + 1, top + Math.round(span * remaining), x1, capY, PENDING);
            this.pendingAreas[i] = new int[]{x0 + 1, top + Math.round(span * remaining), x1, capY};
        }
    }

    private int drawFigure(GuiGraphics graphics, int x, int y, int width, int height) {
        Arrays.fill(this.pendingAreas, null);

        int unit = Math.max(1, Math.round(height * FIGURE_FILL / FIGURE_HEIGHT));

        int left = x + (width - FIGURE_WIDTH * unit) / 2;
        int top = y + (height - FIGURE_HEIGHT * unit) / 2;

        for (int p = 0; p < PARTS.length; p++) {
            int[] part = PARTS[p];

            int x0 = left + part[0] * unit;
            int y0 = top + part[1] * unit;
            int x1 = x0 + part[2] * unit;
            int y1 = y0 + part[3] * unit;

            graphics.fill(x0 + 1, y0 + 1, x1, y1, BODY);

            if (LIMBS[p] != null) this.drawDamage(graphics, LIMBS[p], x0, y0, x1, y1);
        }

        for (int[] part : PARTS) {
            int x0 = left + part[0] * unit;
            int y0 = top + part[1] * unit;
            int x1 = x0 + part[2] * unit;
            int y1 = y0 + part[3] * unit;

            graphics.fill(x0, y0, x1 + 1, y0 + 1, OUTLINE);
            graphics.fill(x0, y1, x1 + 1, y1 + 1, OUTLINE);
            graphics.fill(x0, y0, x0 + 1, y1 + 1, OUTLINE);
            graphics.fill(x1, y0, x1 + 1, y1 + 1, OUTLINE);
        }

        return left + FIGURE_WIDTH * unit + 1;
    }

    @Override
    public void drawTooltips(GuiGraphics graphics, int mouseX, int mouseY, int offsetX, int offsetY) {
        super.drawTooltips(graphics, mouseX, mouseY, offsetX, offsetY);

        if (this.minecraft.player == null || this.minecraft.level == null) return;

        ClientVisualHandler.ClientData data = ClientVisualHandler.get(this.minecraft.player);

        if (data == null) return;

        for (Limb limb : Limb.values()) {
            int[] area = this.pendingAreas[limb.ordinal()];

            if (area == null) continue;
            if (mouseX < area[0] || mouseX >= area[2] || mouseY < area[1] || mouseY >= area[3]) continue;

            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 300.0F);
            graphics.fill(area[0] - 1, area[1] - 1, area[2] + 1, area[1], HIGHLIGHT);
            graphics.fill(area[0] - 1, area[3], area[2] + 1, area[3] + 1, HIGHLIGHT);
            graphics.fill(area[0] - 1, area[1], area[0], area[3], HIGHLIGHT);
            graphics.fill(area[2], area[1], area[2] + 1, area[3], HIGHLIGHT);
            graphics.pose().popPose();

            long ticks = Math.max(0L, data.soulDeadlines[limb.ordinal()] - this.minecraft.level.getGameTime());
            int seconds = (int) Math.ceil(ticks / 20.0D);

            graphics.renderTooltip(this.minecraft.font, Component.translatable(String.format("gui.%s.soul_heal_time", JujutsuKaisen.MOD_ID), seconds), mouseX, mouseY);
            break;
        }
    }

    private static float[] shade(float light) {
        if (light < 0.5F) return mix(DEEP, MID, light / 0.5F);

        return mix(MID, BRIGHT, (light - 0.5F) / 0.5F);
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[]{
                a[0] + (b[0] - a[0]) * t,
                a[1] + (b[1] - a[1]) * t,
                a[2] + (b[2] - a[2]) * t
        };
    }

    private static void quad(VertexConsumer buffer, Matrix4f matrix, float x, float y, float w, float h, float[] c) {
        buffer.vertex(matrix, x, y, 0.0F).color(c[0], c[1], c[2], 1.0F).endVertex();
        buffer.vertex(matrix, x, y + h, 0.0F).color(c[0], c[1], c[2], 1.0F).endVertex();
        buffer.vertex(matrix, x + w, y + h, 0.0F).color(c[0], c[1], c[2], 1.0F).endVertex();
        buffer.vertex(matrix, x + w, y, 0.0F).color(c[0], c[1], c[2], 1.0F).endVertex();
    }
}
