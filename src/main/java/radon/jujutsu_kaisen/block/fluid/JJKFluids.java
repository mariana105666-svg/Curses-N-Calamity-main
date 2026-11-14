package radon.jujutsu_kaisen.block.fluid;

import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.block.JJKBlocks;

public class JJKFluids {
    public static DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, JujutsuKaisen.MOD_ID);

    public static final RegistryObject<FlowingFluid> CHIMERA_SHADOW_GARDEN_SOURCE = FLUIDS.register("chimera_shadow_garden_source",
            () -> new ChimeraShadowGardenFluid.Source(JJKFluids.CHIMERA_SHADOW_GARDEN_PROPERTIES));
    public static final RegistryObject<FlowingFluid> CHIMERA_SHADOW_GARDEN_FLOWING = FLUIDS.register("chimera_shadow_garden_flowing",
            () -> new ChimeraShadowGardenFluid.Flowing(JJKFluids.CHIMERA_SHADOW_GARDEN_PROPERTIES));

    public static final ForgeFlowingFluid.Properties CHIMERA_SHADOW_GARDEN_PROPERTIES = new ForgeFlowingFluid.Properties(
            JJKFluidTypes.CHIMERA_SHADOW_GARDEN, CHIMERA_SHADOW_GARDEN_SOURCE, CHIMERA_SHADOW_GARDEN_FLOWING)
            .block(JJKBlocks.CHIMERA_SHADOW_GARDEN);

    public static final RegistryObject<FlowingFluid> BLOOD_SOURCE = FLUIDS.register("blood_source",
            () -> new BloodFluid.Source(JJKFluids.BLOOD_PROPERTIES));
    public static final RegistryObject<FlowingFluid> BLOOD_FLOWING = FLUIDS.register("blood_flowing",
            () -> new BloodFluid.Flowing(JJKFluids.BLOOD_PROPERTIES));

    public static final ForgeFlowingFluid.Properties BLOOD_PROPERTIES = new ForgeFlowingFluid.Properties(
            JJKFluidTypes.BLOOD, BLOOD_SOURCE, BLOOD_FLOWING)
            .block(JJKBlocks.BLOOD);

    public static final RegistryObject<FlowingFluid> FAKE_WATER_SOURCE = FLUIDS.register("fake_water_source",
            () -> new FakeWaterFluid.Source(JJKFluids.FAKE_WATER_PROPERTIES));
    public static final RegistryObject<FlowingFluid> FAKE_WATER_FLOWING = FLUIDS.register("fake_water_flowing",
            () -> new FakeWaterFluid.Flowing(JJKFluids.FAKE_WATER_PROPERTIES));

    public static final ForgeFlowingFluid.Properties FAKE_WATER_PROPERTIES = new ForgeFlowingFluid.Properties(
            JJKFluidTypes.FAKE_WATER, FAKE_WATER_SOURCE, FAKE_WATER_FLOWING)
            .block(JJKBlocks.FAKE_WATER_DURATION);
}
