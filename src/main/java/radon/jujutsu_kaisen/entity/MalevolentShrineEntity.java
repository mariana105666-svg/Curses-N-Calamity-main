package radon.jujutsu_kaisen.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.base.DomainExpansion;
import radon.jujutsu_kaisen.ability.shrine.MalevolentShrine;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import radon.jujutsu_kaisen.effect.base.JJKEffectUtil;
import radon.jujutsu_kaisen.entity.base.DomainExpansionEntity;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.s2c.CameraShakeS2CPacket;
import radon.jujutsu_kaisen.sound.JJKSounds;
import radon.jujutsu_kaisen.util.HelperMethods;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class MalevolentShrineEntity extends OpenDomainExpansionEntity implements GeoEntity {
    private static final int SWEEP = 4;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MalevolentShrineEntity(EntityType<?> pType, Level pLevel) {
        super(pType, pLevel);
    }

    public MalevolentShrineEntity(LivingEntity owner, DomainExpansion ability, int radius, int height) {
        super(JJKEntities.MALEVOLENT_SHRINE.get(), owner, ability, radius, height);
    }


    // @Override
    // public boolean isInsideBarrier(BlockPos pos) {
    //     int width = this.getWidth();
    //     int height = this.getHeight();
    //     BlockPos center = this.blockPosition();
    //     BlockPos relative = pos.subtract(center);
    //     return relative.getY() > -height / 2 && relative.distSqr(Vec3i.ZERO) < width * width;
    // }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
    }

    @Override
    public DomainExpansionEntity checkSureHitEffect() {
        if (this.getTime() < MalevolentShrine.DELAY) return null;
        return super.checkSureHitEffect();
    }

    @Override
    public void doSureHitEffect() {
        super.doSureHitEffect();

        LivingEntity owner = this.getOwner();

        BlockPos center = this.blockPosition();

        int width = this.getRadius();
        int height = this.getHeight();

        if (this.first) {
            ISorcererData cap = owner.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();

            for (int i = 0; i < width; i++) {
                for (int j = 0; j < height; j++) {
                    int horizontal = i;
                    int vertical = j;

                    cap.delayTickEvent(() -> this.carve(owner, center, horizontal, vertical), i * SWEEP + (j % SWEEP));
                }
            }
            this.first = false;
        }

        int size = width * height / 4;
        AABB bounds = this.getBounds();
        int blockcount = 0;
        for (BlockPos pos : BlockPos.randomBetweenClosed(this.random, size, (int) bounds.minX, (int) bounds.minY, (int) bounds.minZ, (int) bounds.maxX, (int) bounds.maxY, (int) bounds.maxZ)) {
            if (!this.isAffected(pos)) continue;
            blockcount++;
            if (blockcount % 2 == 0) { 
                this.ability.onHitBlock(this, owner, pos);
            }
        }
    }

    
    private void carve(LivingEntity owner, BlockPos center, int horizontal, int vertical) {
        if (this.isRemoved()) return;

        int outer = horizontal * horizontal - vertical * vertical;

        if (outer <= 0) return;

        int inner = (horizontal - 1) * (horizontal - 1) - vertical * vertical;

        int reach = (int) Math.sqrt(outer) + 1;

        BlockPos sounded = null;

        for (int x = -reach; x <= reach; x++) {
            int high = outer - x * x - 1;

            if (high < 0) continue;

            int low = inner - x * x;

            int top = (int) Math.sqrt(high);

            while ((top + 1) * (top + 1) <= high) top++;
            while (top > 0 && top * top > high) top--;

            int bottom = low <= 0 ? 0 : (int) Math.sqrt(low);

            while (bottom * bottom < low) bottom++;
            while (bottom > 0 && (bottom - 1) * (bottom - 1) >= low) bottom--;

            for (int z = bottom; z <= top; z++) {
                BlockPos hit = this.cut(owner, center.offset(x, vertical, z));

                if (hit != null) sounded = hit;

                if (z == 0) continue;

                hit = this.cut(owner, center.offset(x, vertical, -z));

                if (hit != null) sounded = hit;
            }
        }

        if (sounded == null || this.random.nextInt(SWEEP) != 0) return;

        owner.level().playSound(null, sounded.getX(), sounded.getY(), sounded.getZ(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.MASTER, 1.0F, (1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F) * 0.5F);
    }

    @Nullable
    private BlockPos cut(LivingEntity owner, BlockPos pos) {
        BlockState state = owner.level().getBlockState(pos);

        if (state.isAir()) return null;

        if (!this.isAffected(pos)) return null;
        if (!HelperMethods.isDestroyable(this.level(), owner, pos)) return null;

        if (state.getFluidState().isEmpty()) {
            owner.level().setBlock(pos, Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        } else {
            this.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        if (this.random.nextInt(10) == 0) {
            ((ServerLevel) owner.level()).sendParticles(ParticleTypes.EXPLOSION, pos.getX(), pos.getY(), pos.getZ(), 0,
                    0.0D, 0.0D, 0.0D, 0.0D);
        }
        return pos;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getTime() == 1) {
            for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBounds())) {
                if (!(entity instanceof ServerPlayer player)) continue;
                JJKEffectUtil.addEffect(player, new MobEffectInstance(MobEffects.BLINDNESS, MalevolentShrine.DELAY, 0, false, false));
                player.level().playSound(null,  player.getX(), player.getY(), player.getZ(), JJKSounds.MALEVOLENT_SHRINE.get(), SoundSource.MASTER, 1.0F, 1.0F);
            }
        }

        if (this.getTime() >= MalevolentShrine.DELAY && this.getTime() % 10 == 0) {
            for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, this.getBounds())) {
                if (!(entity instanceof ServerPlayer player)) continue;
                //PacketDistributor.sendToPlayer(player, new CameraShakeS2CPacket(0.5F, 2.0F, 20));
                PacketHandler.sendToClient(new CameraShakeS2CPacket(0.2F, 3.0F, 20), player);
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {

    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
