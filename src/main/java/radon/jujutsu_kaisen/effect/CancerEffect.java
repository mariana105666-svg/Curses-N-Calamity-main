package radon.jujutsu_kaisen.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import radon.jujutsu_kaisen.effect.base.JJKEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class CancerEffect extends JJKEffect {
    private static final String[] NUMERALS = { "I", "II", "III", "IV" };

    private static final int TEXT_OFFSET = 28;
    private static final int NAME_COLOUR = 0xFFFFFF;
    private static final int DURATION_COLOUR = 0x7F7F7F;

    public CancerEffect(MobEffectCategory pCategory, int pColor) {
        super(pCategory, pColor);
    }

    public static Component name(MobEffectInstance instance) {
        int stage = Mth.clamp(instance.getAmplifier(), 0, NUMERALS.length - 1);

        return Component.translatable(instance.getDescriptionId()).append(" ")
                .append(Component.translatable(instance.getDescriptionId() + ".stage", NUMERALS[stage]));
    }

    @Override
    public List<ItemStack> getCurativeItems() {
        return new ArrayList<>();
    }

    @Override
    public void initializeClient(Consumer<IClientMobEffectExtensions> consumer) {
        consumer.accept(new IClientMobEffectExtensions() {
            @Override
            public boolean renderInventoryText(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen,
                                               GuiGraphics guiGraphics, int x, int y, int blitOffset) {
                Font font = Minecraft.getInstance().font;

                guiGraphics.drawString(font, name(instance), x + TEXT_OFFSET, y + 6, NAME_COLOUR);
                guiGraphics.drawString(font, MobEffectUtil.formatDuration(instance, 1.0F), x + TEXT_OFFSET, y + 16, DURATION_COLOUR);

                return true;
            }
        });
    }
}
