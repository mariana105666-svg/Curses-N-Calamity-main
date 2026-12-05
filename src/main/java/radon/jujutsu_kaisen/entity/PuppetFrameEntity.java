package radon.jujutsu_kaisen.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.item.JJKItems;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Predicate;

public class PuppetFrameEntity extends Entity implements GeoEntity {
    public static final int LEGS = 0;
    public static final int TORSO = 1;
    public static final int ARMS = 2;
    public static final int HEAD = 3;

    private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(PuppetFrameEntity.class, EntityDataSerializers.INT);

    private static final double RENDER_DISTANCE = 256.0D;

    private record Cost(Predicate<ItemStack> match, int count, Component name) {
    }

    private static final Cost IRON_40 = iron(40);

    private static Cost iron(int count) {
        return new Cost(stack -> stack.is(Items.IRON_INGOT), count, Items.IRON_INGOT.getDescription());
    }

    private static final List<List<Cost>> COSTS = List.of(
            List.of(IRON_40),
            List.of(iron(64), new Cost(PuppetFrameEntity::isFlesh, 4,
                    Component.translatable(String.format("chat.%s.puppet_frame.cursed_flesh", JujutsuKaisen.MOD_ID)))),
            List.of(IRON_40),
            List.of(new Cost(stack -> stack.is(Items.ENDER_EYE), 6, Items.ENDER_EYE.getDescription()), iron(30))
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private final int[] deposits = new int[2];

    public PuppetFrameEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public PuppetFrameEntity(Level level, Vec3 position, float yaw) {
        this(JJKEntities.PUPPET_FRAME.get(), level);

        this.moveTo(position.x, position.y, position.z, yaw, 0.0F);
    }

    private static boolean isFlesh(ItemStack stack) {
        Item item = stack.getItem();

        return item == JJKItems.SORCERER_FLESH.get() || item == JJKItems.CURSE_FLESH.get() || item == JJKItems.MERGED_FLESH.get();
    }

    public int getStage() {
        return this.entityData.get(DATA_STAGE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STAGE, LEGS);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        this.entityData.set(DATA_STAGE, Mth.clamp(pCompound.getInt("stage"), LEGS, HEAD));

        int[] saved = pCompound.getIntArray("deposits");

        for (int i = 0; i < this.deposits.length; i++) {
            this.deposits[i] = i < saved.length ? saved[i] : 0;
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        pCompound.putInt("stage", this.getStage());
        pCompound.putIntArray("deposits", this.deposits);
    }

    @Override
    public @NotNull InteractionResult interact(@NotNull Player pPlayer, @NotNull InteractionHand pHand) {
        if (pHand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        if (!this.level().isClientSide) {
            this.tryBuild(pPlayer);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    private static boolean hasPuppetManipulation(Player player) {
        ISorcererData cap = player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElse(null);

        return cap != null && cap.hasTechnique(CursedTechnique.PUPPET_MANIPULATION);
    }

    private static int count(Inventory inventory, Predicate<ItemStack> match) {
        int total = 0;

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);

            if (!stack.isEmpty() && match.test(stack)) total += stack.getCount();
        }
        return total;
    }

    private static void consume(Inventory inventory, Predicate<ItemStack> match, int amount) {
        for (int i = 0; i < inventory.getContainerSize() && amount > 0; i++) {
            ItemStack stack = inventory.getItem(i);

            if (stack.isEmpty() || !match.test(stack)) continue;

            int taken = Math.min(amount, stack.getCount());

            stack.shrink(taken);
            amount -= taken;
        }
        inventory.setChanged();
    }

    private void tryBuild(Player player) {
        if (!hasPuppetManipulation(player)) {
            player.displayClientMessage(Component.translatable(String.format("chat.%s.ultimate_puppet.no_technique", JujutsuKaisen.MOD_ID)), true);
            return;
        }

        int stage = this.getStage();
        List<Cost> costs = COSTS.get(stage);

        boolean free = player.getAbilities().instabuild;
        boolean complete = true;
        boolean deposited = false;

        MutableComponent progress = null;

        for (int i = 0; i < costs.size(); i++) {
            Cost cost = costs.get(i);

            int stored = free ? cost.count() : this.deposits[i];
            int needed = cost.count() - stored;

            if (needed > 0) {
                int taken = Math.min(needed, count(player.getInventory(), cost.match()));

                if (taken > 0) {
                    consume(player.getInventory(), cost.match(), taken);
                    stored += taken;
                    deposited = true;
                }
                this.deposits[i] = stored;
            }

            if (stored < cost.count()) complete = false;

            Component line = Component.literal(stored + "/" + cost.count() + " ").append(cost.name());

            progress = progress == null ? line.copy() : progress.append(", ").append(line);
        }

        if (!complete) {
            player.displayClientMessage(Component.translatable(String.format("chat.%s.puppet_frame.progress", JujutsuKaisen.MOD_ID), progress), true);

            if (deposited) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 1.5F, 0.8F);
            }
            return;
        }

        java.util.Arrays.fill(this.deposits, 0);

        if (!(this.level() instanceof ServerLevel level)) return;

        AABB bounds = this.getBoundingBox();

        level.sendParticles(ParticleTypes.CLOUD, this.getX(), bounds.minY + bounds.getYsize() * 0.5D, this.getZ(), 40,
                bounds.getXsize() / 3.0D, bounds.getYsize() / 3.0D, bounds.getZsize() / 3.0D, 0.05D);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 2.0F, 0.6F + stage * 0.1F);

        if (stage < HEAD) {
            this.entityData.set(DATA_STAGE, stage + 1);
            return;
        }

        UltimatePuppetEntity puppet = JJKEntities.ULTIMATE_PUPPET.get().create(level);

        if (puppet == null) return;

        puppet.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
        puppet.setYBodyRot(this.getYRot());
        puppet.setYHeadRot(this.getYRot());

        level.addFreshEntity(puppet);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 3.0F, 0.5F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3.0F, 0.8F);

        this.discard();
    }

    @Override
    public boolean hurt(@NotNull DamageSource pSource, float pAmount) {
        if (!this.level().isClientSide && this.canRemove(pSource)) {
            if (this.level() instanceof ServerLevel level) {
                AABB bounds = this.getBoundingBox();

                level.sendParticles(ParticleTypes.POOF, this.getX(), bounds.minY + bounds.getYsize() * 0.5D, this.getZ(), 30,
                        bounds.getXsize() / 3.0D, bounds.getYsize() / 3.0D, bounds.getZsize() / 3.0D, 0.02D);
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 1.5F, 0.6F);
            }
            this.discard();
            return true;
        }
        return false;
    }

    private boolean isEmpty() {
        if (this.getStage() != LEGS) return false;

        for (int deposit : this.deposits) {
            if (deposit > 0) return false;
        }
        return true;
    }

    private boolean canRemove(DamageSource source) {
        if (!(source.getEntity() instanceof Player player) || source.getDirectEntity() != player) return false;
        if (player.getAbilities().instabuild) return true;

        return hasPuppetManipulation(player) && this.isEmpty();
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource pSource) {
        return !this.canRemove(pSource);
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double pDistance) {
        return pDistance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(UltimatePuppetEntity.WIDTH);
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
