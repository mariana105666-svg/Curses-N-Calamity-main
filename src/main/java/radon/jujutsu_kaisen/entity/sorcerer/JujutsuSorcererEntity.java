package radon.jujutsu_kaisen.entity.sorcerer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import radon.jujutsu_kaisen.entity.SpawnPressure;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import radon.jujutsu_kaisen.blood.BloodManipulationHandler;
import radon.jujutsu_kaisen.item.BloodBagItem;
import radon.jujutsu_kaisen.item.JJKItems;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.capability.data.sorcerer.CursedTechnique;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.JujutsuType;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererGrade;
import radon.jujutsu_kaisen.entity.sorcerer.base.SorcererEntity;

import java.util.ArrayList;
import java.util.List;

public class JujutsuSorcererEntity extends SorcererEntity {
    public static final int VARIANTS = 7;

    private static final float MAX_EXPERIENCE = 14000.0F;
    private static final float SPAWN_RARITY = 0.25F;
    private static final int GRADE_WEIGHT = 6;
    private static final int SPECIAL_GRADE_WEIGHT = 2;

    private static final CursedTechnique[] TECHNIQUES = {
            CursedTechnique.TECHNIQUELESS,
            CursedTechnique.BLOOD_MANIPULATION,
            CursedTechnique.CURSED_SPEECH,
            CursedTechnique.BOOGIE_WOOGIE,
            CursedTechnique.LIMITLESS,
            CursedTechnique.CONSTRUCTION,
            CursedTechnique.MYTHICAL_BEAST_AMBER,
            CursedTechnique.RATIO,
            CursedTechnique.CURSED_ENERGY_DISCHARGE
    };
    private static final int[] TECHNIQUE_WEIGHTS = { 30, 15, 15, 4, 4, 4, 4, 4, 4 };

    private static final int BLOOD_BAGS = 20;

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(JujutsuSorcererEntity.class, EntityDataSerializers.INT);

    private float experience;
    @Nullable
    private CursedTechnique technique;
    private boolean reverse;
    private boolean domain;
    private boolean supplied;
    private int reserve;

    public JujutsuSorcererEntity(EntityType<? extends PathfinderMob> pType, Level pLevel) {
        super(pType, pLevel);

        this.roll();
    }

    private void roll() {
        SorcererGrade[] grades = SorcererGrade.values();
        int[] gradeWeights = new int[grades.length];

        for (int i = 0; i < grades.length; i++) {
            gradeWeights[i] = grades[i] == SorcererGrade.SPECIAL_GRADE ? SPECIAL_GRADE_WEIGHT : GRADE_WEIGHT;
        }
        SorcererGrade grade = grades[this.pick(gradeWeights)];

        float min = grade.getRequiredExperience();
        float max = grade == SorcererGrade.SPECIAL_GRADE ? Math.max(min, MAX_EXPERIENCE) : grade.getNext().getRequiredExperience();
        this.experience = max > min ? min + this.random.nextFloat() * (max - min) : min;

        this.technique = TECHNIQUES[this.pick(TECHNIQUE_WEIGHTS)];

        this.rollGifts(grade);

        this.entityData.set(DATA_VARIANT, this.random.nextInt(VARIANTS));
    }

    private void rollGifts(SorcererGrade grade) {
        boolean strong = grade.ordinal() >= SorcererGrade.GRADE_1.ordinal();
        this.reverse = strong && this.random.nextBoolean();
        this.domain = strong && this.technique != null && this.technique.getDomain() != null && this.random.nextInt(5) == 0;
    }

    private void empower(int pressure) {
        float min = SpawnPressure.minExperience(pressure);
        this.experience = min + this.random.nextFloat() * (SpawnPressure.MAX_EXPERIENCE - min);
        this.rollGifts(SorcererGrade.SPECIAL_GRADE);
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor pLevel, @NotNull DifficultyInstance pDifficulty, @NotNull MobSpawnType pReason, @Nullable SpawnGroupData pSpawnData, @Nullable CompoundTag pDataTag) {
        if (SpawnPressure.applies(pReason)) {
            int pressure = SpawnPressure.count(pLevel, this.position());

            if (pressure > 0 && this.random.nextFloat() < SpawnPressure.specialChance(pressure)) {
                this.empower(pressure);
            }
        }
        return super.finalizeSpawn(pLevel, pDifficulty, pReason, pSpawnData, pDataTag);
    }

    private int pick(int[] weights) {
        int total = 0;

        for (int weight : weights) {
            total += weight;
        }
        int roll = this.random.nextInt(total);

        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];

            if (roll < 0) return i;
        }
        return weights.length - 1;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(DATA_VARIANT, 0);
    }

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);

        pCompound.putInt("variant", this.getVariant());
        pCompound.putFloat("sorcerer_experience", this.experience);
        pCompound.putInt("sorcerer_technique", this.technique == null ? -1 : this.technique.ordinal());
        pCompound.putBoolean("sorcerer_reverse", this.reverse);
        pCompound.putBoolean("sorcerer_domain", this.domain);
        pCompound.putBoolean("blood_supplied", this.supplied);
        pCompound.putInt("blood_reserve", this.reserve);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);

        if (!pCompound.contains("sorcerer_experience")) return;

        this.entityData.set(DATA_VARIANT, Math.floorMod(pCompound.getInt("variant"), VARIANTS));
        this.experience = pCompound.getFloat("sorcerer_experience");

        int technique = pCompound.getInt("sorcerer_technique");
        CursedTechnique[] techniques = CursedTechnique.values();
        this.technique = technique >= 0 && technique < techniques.length ? techniques[technique] : null;

        this.reverse = pCompound.getBoolean("sorcerer_reverse");
        this.domain = pCompound.getBoolean("sorcerer_domain");
        this.supplied = pCompound.getBoolean("blood_supplied");
        this.reserve = pCompound.getInt("blood_reserve");

        if (this.technique == null || !List.of(TECHNIQUES).contains(this.technique)) {
            this.technique = CursedTechnique.TECHNIQUELESS;
            this.domain = false;
        }
    }

    @Override
    public void init(ISorcererData data) {
        super.init(data);

        if (this.technique == CursedTechnique.CONSTRUCTION && data.getMetalFormingMastery() < ISorcererData.METAL_SPIKES_MASTERY) {
            data.setMetalFormingMastery(ISorcererData.METAL_SPIKES_MASTERY);
        }

        if (this.technique == CursedTechnique.BLOOD_MANIPULATION && !this.supplied && !this.level().isClientSide) {
            this.supplied = true;
            this.reserve = BLOOD_BAGS;
            this.restock();
        }
    }

    private void restock() {
        if (this.reserve <= 0) return;

        ItemStack offhand = this.getOffhandItem();

        if (offhand.isEmpty()) {
            ItemStack stack = BloodBagItem.create(BloodManipulationHandler.type(this));
            int count = Math.min(this.reserve, stack.getMaxStackSize());

            stack.setCount(count);
            this.reserve -= count;

            this.setItemSlot(EquipmentSlot.OFFHAND, stack);
            return;
        }

        if (!offhand.is(JJKItems.BLOOD_BAG.get())) return;

        int room = Math.min(this.reserve, offhand.getMaxStackSize() - offhand.getCount());

        if (room <= 0) return;

        offhand.grow(room);
        this.reserve -= room;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();

        if (this.technique == CursedTechnique.BLOOD_MANIPULATION) this.restock();
    }

    @Override
    public boolean canUseAbility(Ability ability) {
        return ability != JJKAbilities.TRUE_SPHERE.get() && ability != JJKAbilities.METAL_SURF.get();
    }

    @Override
    protected boolean isCustom() {
        return false;
    }

    @Override
    protected float getSpawnRarity() {
        return SPAWN_RARITY;
    }

    @Override
    protected boolean isUniqueSpawn() {
        return false;
    }

    @Override
    public float getExperience() {
        return this.experience;
    }

    @Override
    public @Nullable CursedTechnique getTechnique() {
        return this.technique;
    }

    @Override
    public JujutsuType getJujutsuType() {
        return JujutsuType.SORCERER;
    }

    @Override
    public boolean canUseReverse() {
        return this.reverse;
    }

    @Override
    public List<Ability> getUnlocked() {
        List<Ability> unlocked = new ArrayList<>();

        if (this.reverse) {
            unlocked.add(JJKAbilities.RCT1.get());
        }
        if (this.domain && this.technique != null && this.technique.getDomain() != null) {
            unlocked.add(this.technique.getDomain());
        }
        return unlocked;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SorcererEntity.createAttributes();
    }
}
