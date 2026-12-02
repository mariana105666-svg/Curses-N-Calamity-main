package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.entity.ClosedDomainExpansionEntity;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.s2c.SyncSorcererDataS2CPacket;

import java.util.List;

public abstract class ThreefoldSureHit extends Ability implements Ability.IToggled {
    public static List<Ability> all() {
        return List.of(JJKAbilities.THREEFOLD_TRUE_SPHERE.get(), JJKAbilities.THREEFOLD_METAL_SPIKES.get(), JJKAbilities.THREEFOLD_METAL_CAGE.get());
    }

    public static @Nullable ClosedDomainExpansionEntity getDomain(LivingEntity owner) {
        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return null;

        for (DomainExpansionEntity domain : cap.getSummonsByClass(DomainExpansionEntity.class)) {
            if (domain.isRemoved()) continue;
            if (domain.getAbility() != JJKAbilities.THREEFOLD_AFFLICTION.get()) continue;
            if (domain instanceof ClosedDomainExpansionEntity closed) return closed;
        }
        return null;
    }

    public static boolean inDomain(LivingEntity owner) {
        if (owner.level().isClientSide) return JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_AFFLICTION.get());

        ClosedDomainExpansionEntity domain = getDomain(owner);

        return domain != null && domain.isCompleted();
    }

    public static boolean deploy(LivingEntity owner, Ability sureHit) {
        if (owner.level().isClientSide || !inDomain(owner)) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return false;

        if (!cap.hasToggled(sureHit) && (owner instanceof Player || all().stream().noneMatch(cap::hasToggled))) {
            cap.toggle(sureHit);
        }

        if (owner instanceof ServerPlayer player) {
            PacketHandler.sendToClient(new SyncSorcererDataS2CPacket(cap.serializeNBT()), player);
        }
        return true;
    }

    @Override
    public boolean isTechnique() {
        return false;
    }

    @Override
    public boolean isScalable(LivingEntity owner) {
        return false;
    }

    @Override
    public boolean usesHands() {
        return false;
    }

    @Override
    public boolean shouldTrigger(PathfinderMob owner, @Nullable LivingEntity target) {
        return false;
    }

    @Override
    public ActivationType getActivationType(LivingEntity owner) {
        return ActivationType.TOGGLED;
    }

    @Override
    public boolean isValid(LivingEntity owner) {
        if (!super.isValid(owner)) return false;

        return JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_AFFLICTION.get());
    }

    @Override
    public Status getStatus(LivingEntity owner) {
        if (!owner.level().isClientSide && !JJKAbilities.hasToggled(owner, this)) {
            ClosedDomainExpansionEntity domain = getDomain(owner);

            if (domain == null || !domain.isCompleted()) return Status.FAILURE;
        }
        return super.getStatus(owner);
    }

    @Override
    public void run(LivingEntity owner) {

    }

    @Override
    public void onEnabled(LivingEntity owner) {
        if (owner.level().isClientSide) return;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        if (cap == null) return;

        for (Ability other : all()) {
            if (other != this && cap.hasToggled(other)) cap.toggle(other);
        }

        if (owner instanceof ServerPlayer player) {
            PacketHandler.sendToClient(new SyncSorcererDataS2CPacket(cap.serializeNBT()), player);
        }

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.PLAYERS, 1.2F, 0.5F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {

    }

    @Override
    public int getCooldown() {
        return 0;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.NONE;
    }

    @Override
    public Classification getClassification() {
        return Classification.NONE;
    }
}
