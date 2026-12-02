package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.effect.JJKEffects;
import radon.jujutsu_kaisen.effect.base.JJKEffectUtil;
import radon.jujutsu_kaisen.entity.JJKEntities;

import java.util.UUID;

public class MetalCageEntity extends LivingEntity {
    public static final float HEALTH = 70.0F;

    private static final float SUFFOCATION = 8.0F;
    private static final int SUFFOCATION_INTERVAL = 20;
    private static final int RECAGE_DELAY = 100;
    private static final String COOLDOWN = "cnc_metal_cage_cooldown";

    @Nullable
    private UUID ownerUUID;
    @Nullable
    private UUID victimUUID;

    public MetalCageEntity(EntityType<? extends LivingEntity> pType, Level pLevel) {
        super(pType, pLevel);

        this.setNoGravity(true);
    }

    public MetalCageEntity(LivingEntity owner, LivingEntity victim) {
        this(JJKEntities.METAL_CAGE.get(), owner.level());

        this.ownerUUID = owner.getUUID();
        this.victimUUID = victim.getUUID();

        this.moveTo(victim.getX(), victim.getY(), victim.getZ(), victim.getYRot(), 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public static boolean isProtected(LivingEntity victim) {
        return JJKAbilities.hasToggled(victim, JJKAbilities.FALLING_BLOSSOM_EMOTION.get())
                || JJKAbilities.hasToggled(victim, JJKAbilities.SIMPLE_DOMAIN.get());
    }

    public static void capture(LivingEntity owner, LivingEntity victim) {
        if (victim instanceof MetalCageEntity) return;
        if (isProtected(victim)) return;
        if (victim.getPersistentData().getLong(COOLDOWN) > victim.level().getGameTime()) return;

        AABB area = victim.getBoundingBox().inflate(2.0D);

        if (!victim.level().getEntitiesOfClass(MetalCageEntity.class, area, cage -> cage.isHolding(victim)).isEmpty()) return;

        victim.level().addFreshEntity(new MetalCageEntity(owner, victim));

        victim.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    public boolean isHolding(LivingEntity victim) {
        return victim.getUUID().equals(this.victimUUID);
    }

    @Nullable
    private LivingEntity resolve(@Nullable UUID identifier) {
        if (identifier == null || !(this.level() instanceof ServerLevel level)) return null;

        return level.getEntity(identifier) instanceof LivingEntity living ? living : null;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        LivingEntity owner = this.resolve(this.ownerUUID);
        LivingEntity victim = this.resolve(this.victimUUID);

        if (owner == null || victim == null || victim.isRemoved() || victim.isDeadOrDying()
                || !JJKAbilities.hasToggled(owner, JJKAbilities.THREEFOLD_METAL_CAGE.get())) {
            this.discard();
            return;
        }

        if (isProtected(victim)) {
            this.shatter(victim);
            return;
        }

        this.setPos(victim.getX(), victim.getY(), victim.getZ());

        victim.setDeltaMovement(0.0D, Math.min(0.0D, victim.getDeltaMovement().y), 0.0D);
        victim.hurtMarked = true;
        victim.fallDistance = 0.0F;

        JJKEffectUtil.addEffect(victim, new MobEffectInstance(JJKEffects.STUN.get(), 10, 0, false, false, false));

        if (this.tickCount % SUFFOCATION_INTERVAL == 0) {
            victim.hurt(this.level().damageSources().inWall(), SUFFOCATION);
        }
    }

    private void shatter(LivingEntity victim) {
        victim.getPersistentData().putLong(COOLDOWN, this.level().getGameTime() + RECAGE_DELAY);

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ANVIL_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);

        this.discard();
    }

    @Override
    public void die(@NotNull DamageSource pDamageSource) {
        super.die(pDamageSource);

        if (this.level().isClientSide) return;

        LivingEntity victim = this.resolve(this.victimUUID);

        if (victim != null) this.shatter(victim);
    }

    @Override
    protected void tickDeath() {
        if (!this.level().isClientSide && !this.isRemoved()) this.discard();
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(@NotNull net.minecraft.world.entity.Entity pEntity) {

    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < 16384.0D;
    }

    @Override
    public @NotNull Iterable<ItemStack> getArmorSlots() {
        return NonNullList.withSize(4, ItemStack.EMPTY);
    }

    @Override
    public @NotNull ItemStack getItemBySlot(@NotNull EquipmentSlot pSlot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(@NotNull EquipmentSlot pSlot, @NotNull ItemStack pStack) {

    }

    @Override
    public @NotNull HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);

        if (this.ownerUUID != null) pCompound.putUUID("owner", this.ownerUUID);
        if (this.victimUUID != null) pCompound.putUUID("victim", this.victimUUID);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);

        if (pCompound.hasUUID("owner")) this.ownerUUID = pCompound.getUUID("owner");
        if (pCompound.hasUUID("victim")) this.victimUUID = pCompound.getUUID("victim");
    }
}
