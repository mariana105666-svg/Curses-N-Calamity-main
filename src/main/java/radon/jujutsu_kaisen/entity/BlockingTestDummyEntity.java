package radon.jujutsu_kaisen.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;

public class BlockingTestDummyEntity extends TestDummyEntity {
    public BlockingTestDummyEntity(EntityType<? extends ArmorStand> pType, Level pLevel) {
        super(pType, pLevel);
    }

    @Override
    public void init(ISorcererData data) {
        super.init(data);

        data.toggle(JJKAbilities.CURSED_ENERGY_FLOW.get());
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        ISorcererData cap = this.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return;

        if (!cap.hasToggled(JJKAbilities.CURSED_ENERGY_FLOW.get())) {
            cap.toggle(JJKAbilities.CURSED_ENERGY_FLOW.get());
        }

        if (!cap.isChanneling(JJKAbilities.CURSED_ENERGY_SHIELD.get())) {
            cap.channel(JJKAbilities.CURSED_ENERGY_SHIELD.get());
        }
    }
}
