package radon.jujutsu_kaisen.entity.effect;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.entity.JJKEntities;
import radon.jujutsu_kaisen.entity.UltimatePuppetEntity;

public class UltraCannonEntity extends GraniteBlastEntity {
    public static final double RANGE = 80.0D;
    public static final int DURATION = 3 * 20;

    private static final float WIDTH = 2.0F;
    private static final float TOTAL = 32.0F;
    private static final float JITTER = 0.15F;
    private static final int DAMAGE_INTERVAL = 5;
    private static final float FLARE_LENGTH = 6.0F;
    private static final float FLARE_START = 0.1F;

    private static final Vector3f COLOR = new Vector3f(1.0F, 0.08F, 0.06F);

    private static final EntityDataAccessor<Float> DATA_AIM_Y = SynchedEntityData.defineId(UltraCannonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_AIM_X = SynchedEntityData.defineId(UltraCannonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_LEFT = SynchedEntityData.defineId(UltraCannonEntity.class, EntityDataSerializers.BOOLEAN);

    public UltraCannonEntity(EntityType<? extends Projectile> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public UltraCannonEntity(LivingEntity owner, float power, float yRot, float xRot) {
        this(JJKEntities.ULTRA_CANNON.get(), owner, power, yRot, xRot, false);
    }

    protected UltraCannonEntity(EntityType<? extends Projectile> pType, LivingEntity owner, float power, float yRot, float xRot, boolean left) {
        super(pType, owner, power, 1.0F);

        this.entityData.set(DATA_AIM_Y, yRot);
        this.entityData.set(DATA_AIM_X, xRot);
        this.entityData.set(DATA_LEFT, left);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(DATA_AIM_Y, 0.0F);
        this.entityData.define(DATA_AIM_X, 0.0F);
        this.entityData.define(DATA_LEFT, false);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);

        pCompound.putFloat("aim_y", this.entityData.get(DATA_AIM_Y));
        pCompound.putFloat("aim_x", this.entityData.get(DATA_AIM_X));
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);

        this.entityData.set(DATA_AIM_Y, pCompound.getFloat("aim_y"));
        this.entityData.set(DATA_AIM_X, pCompound.getFloat("aim_x"));
    }

    @Override
    public @Nullable Vector3f getBeamColor() {
        return COLOR;
    }

    @Override
    public float getScale() {
        return WIDTH;
    }

    @Override
    protected double getRange() {
        return RANGE;
    }

    @Override
    protected float getBaseDamage() {
        if (!this.on) return 0.0F;

        float jitter = 1.0F + (this.random.nextFloat() * 2.0F - 1.0F) * JITTER;

        return (TOTAL / (this.getDuration() + 1)) * jitter;
    }

    @Override
    protected int getDamageInterval() {
        return DAMAGE_INTERVAL;
    }

    @Override
    public int getDuration() {
        return DURATION;
    }

    @Override
    public int getCharge() {
        return 1;
    }

    @Override
    protected double getDestructionRadius() {
        return this.getScale();
    }

    @Override
    protected boolean shouldExplode() {
        return false;
    }

    @Override
    protected boolean hasAimAssist() {
        return false;
    }

    @Override
    protected boolean shouldSwing() {
        return false;
    }

    @Override
    protected boolean bypassesInvulnerability() {
        return true;
    }

    @Override
    public float getFlareLength() {
        return FLARE_LENGTH;
    }

    @Override
    public float getFlareStart() {
        return FLARE_START;
    }

    @Override
    protected float getAimYRot(LivingEntity owner) {
        return this.entityData.get(DATA_AIM_Y);
    }

    @Override
    protected float getAimXRot(LivingEntity owner) {
        return this.entityData.get(DATA_AIM_X);
    }

    @Override
    protected Vec3 calculateSpawnPos(LivingEntity owner) {
        float yRot = this.entityData.get(DATA_AIM_Y);
        float xRot = this.entityData.get(DATA_AIM_X);

        Vec3 hand = owner.getVehicle() instanceof UltimatePuppetEntity puppet
                ? puppet.getHand(yRot, xRot, this.entityData.get(DATA_LEFT))
                : owner.getEyePosition().add(Vec3.directionFromRotation(xRot, yRot));

        return hand.subtract(0.0D, this.getBbHeight() / 2.0F, 0.0D);
    }

    @Override
    protected @Nullable Ability getSource() {
        return JJKAbilities.ULTRA_CANNON.get();
    }
}
