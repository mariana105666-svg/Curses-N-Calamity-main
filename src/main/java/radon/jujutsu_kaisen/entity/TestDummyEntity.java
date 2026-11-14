package radon.jujutsu_kaisen.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.JujutsuType;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.entity.base.ISorcerer;

public class TestDummyEntity extends ArmorStand implements ISorcerer {
    private static final EntityDataAccessor<Float> DATA_EXPERIENCE =
            SynchedEntityData.defineId(TestDummyEntity.class, EntityDataSerializers.FLOAT);

    private static final float HEALTH = 1024.0F;

    private static final int RESET = 10 * 20;

    private float total;
    private int sinceHit;

    public TestDummyEntity(EntityType<? extends ArmorStand> pType, Level pLevel) {
        super(pType, pLevel);

        this.setInvulnerable(false);
        this.setNoGravity(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(DATA_EXPERIENCE, 0.0F);
    }

    @Override
    public float getExperience() {
        return this.entityData.get(DATA_EXPERIENCE);
    }

    public void setExperience(float experience) {
        this.entityData.set(DATA_EXPERIENCE, experience);

        this.getCapability(SorcererDataHandler.INSTANCE).ifPresent(this::init);
    }

    @Override
    public CursedTechnique getTechnique() {
        return null;
    }

    @Override
    public JujutsuType getJujutsuType() {
        return JujutsuType.SORCERER;
    }

    @Override
    public boolean hasMeleeAttack() {
        return false;
    }

    @Override
    public boolean canChant() {
        return false;
    }

    @Override
    public boolean hasArms() {
        return true;
    }

    @Override
    public boolean canJump() {
        return false;
    }

    @Override
    public void init(ISorcererData data) {
        ISorcerer.super.init(data);

        this.setHealth(this.getMaxHealth());
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();

        this.getCapability(SorcererDataHandler.INSTANCE).ifPresent(this::init);

        this.label();
    }

    public void addDamage(float amount) {
        this.total += amount;
        this.sinceHit = 0;

        this.label();
    }

    private void label() {
        this.setCustomName(Component.literal(String.format("Total: %.1f", this.total)));
        this.setCustomNameVisible(true);
    }

    @Override
    public boolean shouldShowName() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) return;

        if (this.total <= 0.0F) return;

        if (++this.sinceHit < RESET) return;

        this.total = 0.0F;
        this.sinceHit = 0;

        this.label();
    }

    @Override
    public boolean hurt(@NotNull DamageSource pSource, float pAmount) {
        if (this.level().isClientSide) return false;
        if (this.isInvulnerableTo(pSource)) return false;
        if (this.isRemoved()) return false;

        if (this.invulnerableTime > 10 && !pSource.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
            if (pAmount <= this.lastHurt) return false;

            this.actuallyHurt(pSource, pAmount - this.lastHurt);

            this.lastHurt = pAmount;
        } else {
            this.lastHurt = pAmount;
            this.invulnerableTime = 20;

            this.actuallyHurt(pSource, pAmount);

            this.hurtDuration = 10;
            this.hurtTime = this.hurtDuration;
        }

        this.setHealth(this.getMaxHealth());

        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void knockback(double pStrength, double pX, double pZ) {
    }

    @Override
    public void push(double pX, double pY, double pZ) {
    }

    @Override
    public void push(@NotNull net.minecraft.world.entity.Entity pEntity) {
    }

    @Override
    public void setDeltaMovement(@NotNull Vec3 pDeltaMovement) {
        super.setDeltaMovement(new Vec3(0.0D, Math.min(0.0D, pDeltaMovement.y), 0.0D));
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);

        pCompound.putFloat("experience", this.getExperience());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);

        this.entityData.set(DATA_EXPERIENCE, pCompound.getFloat("experience"));
    }
}
