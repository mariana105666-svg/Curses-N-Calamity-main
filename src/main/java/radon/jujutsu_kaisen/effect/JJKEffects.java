package radon.jujutsu_kaisen.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.effect.base.JJKEffect;

public class JJKEffects {
    public static DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, JujutsuKaisen.MOD_ID);
    public static RegistryObject<MobEffect> STUN = EFFECTS.register("stun", () -> new JJKEffect(MobEffectCategory.NEUTRAL, 0xFFFFFF));
    public static RegistryObject<MobEffect> STAGGER = EFFECTS.register("stagger", () -> new JJKEffect(MobEffectCategory.NEUTRAL, 0xFFFFF0));
    public static RegistryObject<MobEffect> DOMAINSTUN = EFFECTS.register("domainstun", () -> new JJKEffect(MobEffectCategory.NEUTRAL, 0xFFFFF0));
    public static RegistryObject<MobEffect> UNLIMITED_VOID = EFFECTS.register("unlimited_void", () -> new JJKEffect(MobEffectCategory.HARMFUL, 0x000000));
    public static RegistryObject<MobEffect> CURSED_BUD = EFFECTS.register("cursed_bud", () -> new CursedBudEffect(MobEffectCategory.HARMFUL, 0x00FF00));
    public static RegistryObject<MobEffect> INVISIBILITY = EFFECTS.register("invisibility", () -> new JJKEffect(MobEffectCategory.BENEFICIAL, 0x00FF00));
    public static RegistryObject<MobEffect> BLOOD_POISON = EFFECTS.register("blood_poison", () -> new BloodPoisonEffect(MobEffectCategory.HARMFUL, 0x8B0000));
    public static RegistryObject<MobEffect> TRANSFIGURED_SOUL = EFFECTS.register("transfigured_soul", () -> new JJKEffect(MobEffectCategory.HARMFUL, 0xFFFFFF));
    public static RegistryObject<MobEffect> TECHNIQUE_SEAL = EFFECTS.register("technique_seal", () -> new JJKEffect(MobEffectCategory.HARMFUL, 0x94DDFF));
    public static RegistryObject<MobEffect> CANCER =EFFECTS.register("sickness", () -> new CancerEffect(MobEffectCategory.HARMFUL, 0x3B1E2A));
}
