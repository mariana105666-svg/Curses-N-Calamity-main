package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import net.minecraft.world.item.enchantment.Enchantment;
import radon.jujutsu_kaisen.construction.ConstructionEntry;
import radon.jujutsu_kaisen.construction.ConstructionHandler;
import radon.jujutsu_kaisen.construction.ConstructionValues;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.s2c.OpenConstructionS2CPacket;

import java.util.HashMap;
import java.util.Map;

public class ItemConstruction extends Ability {
    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.INSTANT;
    }

    @Override
    public void run(LivingEntity owner) {
        if (!(owner instanceof ServerPlayer player)) return;

        Map<ConstructionEntry, Float> catalogue = new HashMap<>();

        for (Map.Entry<Item, Float> entry : ConstructionHandler.catalogue(player).entrySet()) {
            catalogue.put(ConstructionEntry.of(entry.getKey()), entry.getValue());
        }
        catalogue.putAll(ConstructionHandler.potionCatalogue(player));

        Map<Enchantment, Integer> levels = ConstructionHandler.enchantments(player);
        Map<Enchantment, Float> prices = new HashMap<>();

        for (Enchantment enchantment : levels.keySet()) {
            prices.put(enchantment, ConstructionValues.enchantmentBase(enchantment));
        }

        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.4F);

        PacketHandler.sendToClient(new OpenConstructionS2CPacket(catalogue, levels, prices), player);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 0.0F;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.J2TSU;
    }
}
