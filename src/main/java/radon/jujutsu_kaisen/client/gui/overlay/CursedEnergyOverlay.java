package radon.jujutsu_kaisen.client.gui.overlay;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.client.particle.ParticleColors;
import radon.jujutsu_kaisen.client.gui.OverlayPosition;
import radon.jujutsu_kaisen.config.ConfigHolder;

import java.util.ArrayList;
import java.util.List;

public class CursedEnergyOverlay {
    public static ResourceLocation BAR = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/gui/overlay/energy_bar.png");

    public static ResourceLocation BLACK_FLASH_BAR = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/gui/overlay/blackflash_bar.png");

    public static ResourceLocation BACKGROUND = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/gui/overlay/energy_bar_background.png");

    private static final int BAR_WIDTH = 236;

    private static final int BAR_HEIGHT = 42;

    private static final float BAR_SCALE = 0.5F;

    private static final int FILL_TRIM = 1;

    private static final int BOTTOM_MARGIN = 8;

    private static final int SIDE_MARGIN = 20;

    private static final int LABEL_GAP = 6;

    private static final int READOUT_INSET = 29;

    private static final int DRAWN_WIDTH = Math.round(BAR_WIDTH * BAR_SCALE);
    private static final int DRAWN_HEIGHT = Math.round(BAR_HEIGHT * BAR_SCALE);

    private static final float SCALE = 0.6F;
    private static final float ENERGY_PER_YEAR = 1000.0F;

    public static ResourceLocation SD_TUBE = new ResourceLocation(JujutsuKaisen.MOD_ID, "textures/gui/overlay/sd_tube.png");

    private static final int TUBE_TEXTURE = 16;
    private static final int SIMPLE_DOMAIN_COLOR = 0xFF000000 | 9756159;
    private static final int CHARGE_BAR_WIDTH = 80;
    private static final int CHARGE_BAR_HEIGHT = 4;
    private static final int CHARGE_SPACE = 14;
    private static final int INTEGRITY_WIDTH = 70;
    private static final int INTEGRITY_HEIGHT = 8;
    private static final double CHARGE_SEARCH = 16.0D;

    @org.jetbrains.annotations.Nullable
    private static UltimatePuppetEntity findCharging(Minecraft mc) {
        if (mc.level == null || mc.player == null) return null;

        for (UltimatePuppetEntity puppet : mc.level.getEntitiesOfClass(UltimatePuppetEntity.class, mc.player.getBoundingBox().inflate(CHARGE_SEARCH))) {
            if (puppet.getTubeCharger() == mc.player.getId()) return puppet;
        }
        return null;
    }
    private static final int TUBE_SIZE = 12;
    private static final int TUBE_SPACING = 2;
    private static final int TUBE_GAP = 2;
    private static final int TUBE_INSET = 4;
    public static IGuiOverlay OVERLAY = (gui, graphics, partialTicks, width, height) -> {
        Minecraft mc = gui.getMinecraft();

        if (mc.player == null) return;

        if (!mc.player.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return;
        ISorcererData cap = mc.player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        graphics.pose().pushPose();
        graphics.pose().scale(SCALE, SCALE, SCALE);

        List<Component> above = new ArrayList<>();
        above.add(Component.translatable(String.format("gui.%s.cursed_energy_overlay.output", JujutsuKaisen.MOD_ID), Math.round(cap.getOutput() * 100)));
        above.add(Component.translatable(String.format("gui.%s.cursed_energy_overlay.experience", JujutsuKaisen.MOD_ID), cap.getExperience()));

        if (cap.hasTechnique(CursedTechnique.IDLE_TRANSFIGURATION)) {
            above.add(Component.translatable(String.format("gui.%s.cursed_energy_overlay.transfigured_souls", JujutsuKaisen.MOD_ID), cap.getTransfiguredSouls()));
        }

        List<Component> below = new ArrayList<>();

        int burnout = cap.getBurnout();

        if (burnout > 0) {
            below.add(Component.translatable(String.format("gui.%s.cursed_energy_overlay.burnout", JujutsuKaisen.MOD_ID), Math.round((float) burnout / 20)).withStyle(ChatFormatting.DARK_RED));
        }

        for (Ability ability : cap.getToggled()) {
            if (!(ability instanceof Ability.IAttack)) continue;

            int cooldown = cap.getRemainingCooldown(ability);

            if (cooldown > 0) {
                below.add(Component.translatable(String.format("gui.%s.cursed_energy_overlay.cooldown", JujutsuKaisen.MOD_ID), ability.getName(), Math.round((float) cooldown / 20)));
            }
        }

        Ability channeled = cap.getChanneled();

        if (channeled instanceof Ability.IAttack) {
            int cooldown = cap.getRemainingCooldown(channeled);

            if (cooldown > 0) {
                below.add(Component.translatable(String.format("gui.%s.cursed_energy_overlay.cooldown", JujutsuKaisen.MOD_ID), channeled.getName(), Math.round((float) cooldown / 20)));
            }
        }

        int lineHeight = mc.font.lineHeight;

        int total = DRAWN_HEIGHT + (below.isEmpty() ? 0 : lineHeight + below.size() * lineHeight);

        OverlayPosition anchor = ConfigHolder.CLIENT.overlayPosition.get();

        int labelWidth = 0;

        for (Component line : above) {
            labelWidth = Math.max(labelWidth, Math.round(mc.font.width(line) * SCALE));
        }

        int blockWidth = DRAWN_WIDTH + LABEL_GAP + labelWidth;

        int originX = anchor.isRight() ? width - SIDE_MARGIN - blockWidth : SIDE_MARGIN;

        int aboveY = anchor.isTop() ? BOTTOM_MARGIN : height - BOTTOM_MARGIN - total;

        UltimatePuppetEntity riding = mc.player.getVehicle() instanceof UltimatePuppetEntity puppet ? puppet : null;
        UltimatePuppetEntity charging = riding == null ? findCharging(mc) : null;

        boolean tubes = riding != null;

        int cockpitHeight = INTEGRITY_HEIGHT + TUBE_GAP + TUBE_SIZE;

        if (anchor.isTop() && !tubes && charging != null) {
            aboveY += CHARGE_SPACE;
        }
        int textX = originX + DRAWN_WIDTH + LABEL_GAP;
        int textY = aboveY + Math.max(0, (DRAWN_HEIGHT - above.size() * (lineHeight - 1)) / 2);

        for (Component line : above) {
            graphics.drawString(gui.getFont(), line, Math.round(textX * (1.0F / SCALE)), Math.round(textY * (1.0F / SCALE)), 16777215);
            textY += mc.font.lineHeight - 1;
        }
        graphics.pose().popPose();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);

        graphics.pose().pushPose();
        graphics.pose().scale(BAR_SCALE, BAR_SCALE, 1.0F);

        int barX = Math.round(originX / BAR_SCALE);
        int barY = Math.round(aboveY / BAR_SCALE);

        if (cap.getEnergy() > 0.0F) {
            float fraction = Math.min(1.0F, cap.getEnergy() / cap.getMaxEnergy());

            int filled = Math.min(BAR_WIDTH - FILL_TRIM, Math.round(fraction * BAR_WIDTH));

            if (filled > 0) {
                ResourceLocation bar = cap.isInZone()
                        ? BLACK_FLASH_BAR
                        : CursedEnergyBarTexture.get(cap.getCursedEnergyColor());

                graphics.blit(bar, barX, barY, 0, 0,
                        filled, BAR_HEIGHT - FILL_TRIM, BAR_WIDTH, BAR_HEIGHT);
            }
        }

        graphics.blit(BACKGROUND, barX, barY, 0, 0, BAR_WIDTH, BAR_HEIGHT, BAR_WIDTH, BAR_HEIGHT);
        graphics.pose().popPose();

        if (tubes) {
            int integrityY;
            int tubeY;

            if (anchor.isTop()) {
                integrityY = aboveY + DRAWN_HEIGHT + TUBE_GAP;
                tubeY = integrityY + INTEGRITY_HEIGHT + TUBE_GAP;
            } else {
                tubeY = aboveY - TUBE_GAP - TUBE_SIZE;
                integrityY = tubeY - TUBE_GAP - INTEGRITY_HEIGHT;
            }

            float integrity = net.minecraft.util.Mth.clamp(riding.getHealth() / riding.getMaxHealth(), 0.0F, 1.0F);

            int integrityLeft = originX + TUBE_INSET;
            int integrityRight = integrityLeft + INTEGRITY_WIDTH;
            int integrityFill = Math.round(INTEGRITY_WIDTH * integrity);

            graphics.fill(integrityLeft - 1, integrityY - 1, integrityRight + 1, integrityY + INTEGRITY_HEIGHT + 1, 0xFF1E1E22);
            graphics.fill(integrityLeft, integrityY, integrityRight, integrityY + INTEGRITY_HEIGHT, 0xFF3C3C42);

            if (integrityFill > 0) {
                graphics.fill(integrityLeft, integrityY, integrityLeft + integrityFill, integrityY + INTEGRITY_HEIGHT, 0xFF9A9AA2);
            }

            Component integrityLabel = Component.translatable(String.format("gui.%s.cursed_energy_overlay.integrity", JujutsuKaisen.MOD_ID),
                    Math.round(integrity * 100));

            float labelY = integrityY + (INTEGRITY_HEIGHT - mc.font.lineHeight * SCALE) / 2.0F + 0.5F;

            graphics.pose().pushPose();
            graphics.pose().scale(SCALE, SCALE, SCALE);
            graphics.drawString(gui.getFont(), integrityLabel, Math.round((integrityLeft + 2) / SCALE), Math.round(labelY / SCALE), 16777215);
            graphics.pose().popPose();

            int filledTubes = riding.getSimpleDomainTubes();
            float tubeScale = (float) TUBE_SIZE / TUBE_TEXTURE;

            for (int i = 0; i < UltimatePuppetEntity.SD_TUBE_COUNT; i++) {
                int tubeX = originX + TUBE_INSET + i * (TUBE_SIZE + TUBE_SPACING);

                graphics.pose().pushPose();
                graphics.pose().translate(tubeX, tubeY, 0.0F);
                graphics.pose().scale(tubeScale, tubeScale, 1.0F);

                if (i < filledTubes) {
                    graphics.fill(4, 4, 12, 14, SIMPLE_DOMAIN_COLOR);
                    graphics.fill(6, 14, 10, 15, SIMPLE_DOMAIN_COLOR);
                }

                RenderSystem.enableBlend();
                graphics.blit(SD_TUBE, 0, 0, 0.0F, 0.0F, TUBE_TEXTURE, TUBE_TEXTURE, TUBE_TEXTURE, TUBE_TEXTURE);

                graphics.pose().popPose();
            }
        } else if (charging != null) {
            int next = Math.min(UltimatePuppetEntity.SD_TUBE_COUNT, charging.getSimpleDomainTubes() + 1);

            int barTop = aboveY - TUBE_GAP - CHARGE_BAR_HEIGHT;
            int barLeft = originX + TUBE_INSET;
            int barRight = barLeft + CHARGE_BAR_WIDTH;
            int filledWidth = Math.round(CHARGE_BAR_WIDTH * charging.getTubeProgress());

            graphics.fill(barLeft - 1, barTop - 1, barRight + 1, barTop + CHARGE_BAR_HEIGHT + 1, 0xFF1E1E26);
            graphics.fill(barLeft, barTop, barRight, barTop + CHARGE_BAR_HEIGHT, 0xFF3A3A46);

            if (filledWidth > 0) {
                graphics.fill(barLeft, barTop, barLeft + filledWidth, barTop + CHARGE_BAR_HEIGHT, SIMPLE_DOMAIN_COLOR);
            }

            Component label = Component.translatable(String.format("gui.%s.cursed_energy_overlay.charging_tube", JujutsuKaisen.MOD_ID),
                    next, UltimatePuppetEntity.SD_TUBE_COUNT);

            int labelY = barTop - 2 - Math.round(mc.font.lineHeight * SCALE);

            graphics.pose().pushPose();
            graphics.pose().scale(SCALE, SCALE, SCALE);
            graphics.drawString(gui.getFont(), label, Math.round(barLeft / SCALE), Math.round(labelY / SCALE), 16777215);
            graphics.pose().popPose();
        }

        graphics.pose().pushPose();
        graphics.pose().scale(SCALE, SCALE, SCALE);

        if (cap.getEnergy() > 0.0F) {
            float readoutY = aboveY + (DRAWN_HEIGHT - mc.font.lineHeight * SCALE) / 2.0F;

            String readout;

            boolean overflowing = cap.hasTrait(radon.jujutsu_kaisen.capability.data.sorcerer.Trait.HEAVENLY_RESTRICTION_FRAGILE)
                    && cap.getEnergy() >= ENERGY_PER_YEAR;

            if (overflowing || radon.jujutsu_kaisen.entity.UltimatePuppetEntity.isControlling(mc.player)) {
                int years = (int) (cap.getEnergy() / ENERGY_PER_YEAR);

                readout = years == 1 ? "1 Year" : years + " Years";
            } else {
                readout = String.format("%.1f / %.1f", cap.getEnergy(), cap.getMaxEnergy());
            }

            graphics.drawString(gui.getFont(), readout,
                    Math.round((originX + READOUT_INSET - SIDE_MARGIN) * (1.0F / SCALE)), Math.round(readoutY * (1.0F / SCALE)), 16777215);
        }

        aboveY += DRAWN_HEIGHT;

        int belowY = aboveY + mc.font.lineHeight + (tubes && anchor.isTop() ? cockpitHeight + TUBE_GAP : 0);

        for (Component line : below) {
            graphics.drawString(gui.getFont(), line, Math.round(originX * (1.0F / SCALE)), Math.round(belowY * (1.0F / SCALE)), 16777215);
            belowY += mc.font.lineHeight;
        }

        graphics.pose().popPose();

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    };
}
