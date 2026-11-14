package radon.jujutsu_kaisen.client.gui.overlay;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import radon.jujutsu_kaisen.client.ClientBloodClotHandler;
import radon.jujutsu_kaisen.blood.FlowingRedScaleHandler;

public class BloodClotOverlay {
    private static final int WIDTH = 100;
    private static final int HEIGHT = 5;

    private static final int BOTTOM_GAP = 82;
    private static final int LABEL_GAP = 3;

    private static final int BACKGROUND = 0xC0000000;
    private static final int BORDER = 0xFF000000;

    private static final int SAFE = 0xFF8B1A1A;
    private static final int WARN = 0xFFC43A2A;
    private static final int SEVERE = 0xFFE05A1E;
    private static final int CRITICAL = 0xFFFF2D2D;

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null || mc.options.hideGui) return;

        float ratio = ClientBloodClotHandler.ratio();

        if (ratio <= 0.0F) return;

        int x = (screenWidth - WIDTH) / 2;
        int y = screenHeight - BOTTOM_GAP;

        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, BORDER);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, BACKGROUND);

        int colour = SAFE;

        if (ratio >= FlowingRedScaleHandler.CRITICAL) colour = CRITICAL;
        else if (ratio >= FlowingRedScaleHandler.SEVERE) colour = SEVERE;
        else if (ratio >= FlowingRedScaleHandler.WARN) colour = WARN;

        int filled = Mth.ceil(WIDTH * Mth.clamp(ratio, 0.0F, 1.0F));

        if (filled > 0) graphics.fill(x, y, x + filled, y + HEIGHT, colour);

        Component label = Component.translatable("gui.jujutsu_kaisen.blood_clot_risk",
                Mth.floor(ratio * 100.0F));

        graphics.drawCenteredString(mc.font, label, screenWidth / 2,
                y - LABEL_GAP - mc.font.lineHeight, 0xFFFFFFFF);
    };
}
