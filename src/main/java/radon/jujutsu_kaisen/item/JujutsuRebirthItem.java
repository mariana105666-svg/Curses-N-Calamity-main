package radon.jujutsu_kaisen.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.command.WipeCommand;
import radon.jujutsu_kaisen.config.ConfigHolder;

public class JujutsuRebirthItem extends Item {
    public static final float REQUIRED_EXPERIENCE = 20000.0F;

    private static final byte TOTEM_EVENT = 35;

    public JujutsuRebirthItem(Properties pProperties) {
        super(pProperties);
    }

    public static boolean isEnabled() {
        try {
            return ConfigHolder.SERVER.rebirth.get();
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    private static Component message(String key) {
        return Component.translatable(String.format("item.%s.jujutsu_rebirth.%s", JujutsuKaisen.MOD_ID, key));
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level pLevel, @NotNull Player pPlayer, @NotNull InteractionHand pUsedHand) {
        ItemStack stack = pPlayer.getItemInHand(pUsedHand);

        if (pLevel.isClientSide) return InteractionResultHolder.success(stack);

        if (!isEnabled()) {
            pPlayer.displayClientMessage(message("disabled"), true);
            return InteractionResultHolder.fail(stack);
        }

        ISorcererData cap = pPlayer.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return InteractionResultHolder.fail(stack);

        boolean experienced = cap.getExperience() >= REQUIRED_EXPERIENCE;
        boolean mastered = cap.hasTrait(radon.jujutsu_kaisen.capability.data.sorcerer.Trait.HEAVENLY_RESTRICTION)
                || (cap.hasNode(ISorcererData.CE3_NODE) && cap.getEfficiencyAdvanced() >= ISorcererData.CE3_MAX);

        if (!experienced || !mastered) {
            pPlayer.displayClientMessage(message("locked"), true);
            return InteractionResultHolder.fail(stack);
        }

        if (!(pPlayer instanceof ServerPlayer player)) return InteractionResultHolder.fail(stack);

        WipeCommand.wipe(player);

        if (!player.getAbilities().instabuild) stack.shrink(1);

        pLevel.broadcastEntityEvent(player, TOTEM_EVENT);
        pLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);

        return InteractionResultHolder.consume(stack);
    }
}
