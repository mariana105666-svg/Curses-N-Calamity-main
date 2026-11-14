package radon.jujutsu_kaisen.ability.construction;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Transformation;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.config.ConfigHolder;
import radon.jujutsu_kaisen.item.JJKItems;
import radon.jujutsu_kaisen.util.EntityUtil;

import java.util.UUID;

public class InsectArmor extends Transformation {
    private static final UUID ATTACK_DAMAGE_UUID = UUID.fromString("5a1e8c47-3b96-4d2f-9a07-6c4e1b38d5f2");
    private static final UUID MOVEMENT_SPEED_UUID = UUID.fromString("8f3d2a16-7c54-4e89-b1a3-02d7f6c94e8b");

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
        if (!owner.getCapability(SorcererDataHandler.INSTANCE).isPresent()) return false;

        ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

        return cap.getTechniqueMastery() >= ISorcererData.TECHNIQUE_MASTERY_MAX;
    }

    @Override
    public void run(LivingEntity owner) {
    }

    @Override
    public boolean isReplacement() {
        return true;
    }

    @Override
    public Item getItem() {
        return JJKItems.INSECT_ARMOR.get();
    }

    @Override
    public Part getBodyPart() {
        return Part.BODY;
    }

    @Override
    public void applyModifiers(LivingEntity owner) {
        EntityUtil.applyModifier(owner, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_UUID, "Insect armor damage",
                ConfigHolder.SERVER.insectArmorDamage.get(), AttributeModifier.Operation.MULTIPLY_TOTAL);
        EntityUtil.applyModifier(owner, Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED_UUID, "Insect armor speed",
                ConfigHolder.SERVER.insectArmorSpeed.get(), AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void removeModifiers(LivingEntity owner) {
        EntityUtil.removeModifier(owner, Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE_UUID);
        EntityUtil.removeModifier(owner, Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED_UUID);
    }

    @Override
    public void onEnabled(LivingEntity owner) {
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.ARMOR_EQUIP_TURTLE, SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    @Override
    public void onDisabled(LivingEntity owner) {
        if (!owner.level().isClientSide && owner instanceof net.minecraft.world.entity.player.Player player) {
            radon.jujutsu_kaisen.construction.InsectArmorHandler.stop(player);
        }

        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    @Override
    public float getCost(LivingEntity owner) {
        return 6.5F;
    }

    @Override
    public MenuType getMenuType() {
        return MenuType.RADIAL;
    }

    @Override
    public Classification getClassification() {
        return Classification.NONE;
    }
}
