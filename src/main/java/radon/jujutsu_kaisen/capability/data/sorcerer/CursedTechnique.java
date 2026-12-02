package radon.jujutsu_kaisen.capability.data.sorcerer;

import net.minecraft.network.chat.Component;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.ability.JJKAbilities;

public enum CursedTechnique {
    SHOCKWAVE(null, JJKAbilities.SHOCKWAVE.get()),
    SKY_STRIKE(null, JJKAbilities.SKY_STRIKE.get()),
    BRAIN_TRANSPLANT(null, JJKAbilities.BODY_STEAL.get()),
    ANGEL(null, JJKAbilities.ANGEL_WINGS.get(), JJKAbilities.JACOBS_LADDER.get(), JJKAbilities.MAXIMUM_OUTPUT_JACOBS_LADDER.get(), JJKAbilities.BARRIER_TRAVEL.get()),
    CURSE_MANIPULATION(null, JJKAbilities.CURSE_ABSORPTION.get(), JJKAbilities.RELEASE_CURSE.get(), JJKAbilities.RELEASE_CURSES.get(), JJKAbilities.SUMMON_ALL.get(), JJKAbilities.ENHANCE_CURSE.get(),
            JJKAbilities.MAXIMUM_UZUMAKI.get(), JJKAbilities.MINI_UZUMAKI.get(), JJKAbilities.WORM_CURSE_GRAB.get(),JJKAbilities.FISH_SWARM.get()),
    LIMITLESS(JJKAbilities.UNLIMITED_VOID.get(), JJKAbilities.INFINITY.get(), JJKAbilities.RED.get(), JJKAbilities.BLUE_STILL.get(),
            JJKAbilities.BLUE_MOTION.get(), JJKAbilities.BLUE_FISTS.get(), JJKAbilities.HOLLOW_PURPLE.get(), JJKAbilities.TELEPORT.get(), JJKAbilities.FLY.get()),
    SHRINE(JJKAbilities.MALEVOLENT_SHRINE.get(), JJKAbilities.DISMANTLE.get(), JJKAbilities.DISMANTLE_NET.get(), JJKAbilities.DISMANTLE_SKATING.get(), JJKAbilities.CLEAVE.get(),
            JJKAbilities.SPIDERWEB.get(), JJKAbilities.FIRE_ARROW.get()),
    CURSED_SPEECH(null,JJKAbilities.RETURN.get(),JJKAbilities.SHUT_IT.get(),JJKAbilities.BLINK.get(),JJKAbilities.BURN_UP.get() ,JJKAbilities.RUN_AWAY.get(), JJKAbilities.DONT_MOVE.get(), JJKAbilities.GET_CRUSHED.get(), JJKAbilities.BLAST_AWAY.get(), JJKAbilities.EXPLODE.get(), JJKAbilities.DIE.get()),
    MIMICRY(null, JJKAbilities.RIKA.get(), JJKAbilities.MIMICRY.get(), JJKAbilities.COMMAND_PURE_LOVE.get()),
    DISASTER_FLAMES(JJKAbilities.COFFIN_OF_THE_IRON_MOUNTAIN.get(), JJKAbilities.EMBER_INSECTS.get(), JJKAbilities.EMBER_INSECT_FLIGHT.get(), JJKAbilities.VOLCANO.get(),
            JJKAbilities.MAXIMUM_METEOR.get(), JJKAbilities.DISASTER_FLAMES.get(), JJKAbilities.FLAMETHROWER.get(), JJKAbilities.FIREBALL.get(), JJKAbilities.FIRE_BEAM.get()),
    DISASTER_TIDES(JJKAbilities.HORIZON_OF_THE_CAPTIVATING_SKANDHA.get(), JJKAbilities.DISASTER_TIDES.get(), JJKAbilities.WATER_SHIELD.get(), JJKAbilities.DEATH_SWARM.get(), JJKAbilities.FISH_SHIKIGAMI.get(),
            JJKAbilities.WATER_TORRENT.get(), JJKAbilities.EEL_GRAPPLE.get()),
    DISASTER_PLANTS(JJKAbilities.SHINING_SEA_OF_FLOWERS.get(), JJKAbilities.FOREST_PLATFORM.get(), JJKAbilities.FOREST_SPIKES.get(), JJKAbilities.WOOD_SHIELD.get(), JJKAbilities.CURSED_BUD.get(),
            JJKAbilities.FOREST_WAVE.get(), JJKAbilities.FOREST_ROOTS.get(), JJKAbilities.FOREST_DASH.get(), JJKAbilities.DISASTER_PLANT.get()),
    IDLE_TRANSFIGURATION(JJKAbilities.SELF_EMBODIMENT_OF_PERFECTION.get(), JJKAbilities.IDLE_TRANSFIGURATION.get(), JJKAbilities.SOUL_DECIMATION.get(), JJKAbilities.SOUL_REINFORCEMENT.get(),
            JJKAbilities.SOUL_RESTORATION.get(), JJKAbilities.ARM_BLADE.get(), JJKAbilities.GUN.get(), JJKAbilities.HORSE_LEGS.get(), JJKAbilities.WINGS.get(), JJKAbilities.SHRINK.get() , JJKAbilities.TRANSFIGURED_SOUL_SMALL.get(),
            JJKAbilities.TRANSFIGURED_SOUL_NORMAL.get(), JJKAbilities.TRANSFIGURED_SOUL_LARGE.get(), JJKAbilities.POLYMORPHIC_SOUl_ISOMER.get(), JJKAbilities.INSTANT_SPIRIT_BODY_OF_DISTORTED_KILLING.get(), JJKAbilities.BODY_REPEL.get(),
            JJKAbilities.TRANSFIGURED_SOUL_NORMAL.get(), JJKAbilities.TRANSFIGURED_SOUL_LARGE.get(), JJKAbilities.POLYMORPHIC_SOUl_ISOMER.get(), JJKAbilities.INSTANT_SPIRIT_BODY_OF_DISTORTED_KILLING.get()),

    RATIO(null, JJKAbilities.COLLAPSE.get(), JJKAbilities.RATIO_RULE.get(), JJKAbilities.BISECTION.get()),

    TEN_SHADOWS(JJKAbilities.CHIMERA_SHADOW_GARDEN.get(),
            JJKAbilities.SWITCH_MODE.get(),
            JJKAbilities.RELEASE_SHIKIGAMI.get(),
            JJKAbilities.SHADOW_STORAGE.get(),
            JJKAbilities.SHADOW_TRAVEL.get(),

            JJKAbilities.NUE_LIGHTNING.get(), JJKAbilities.PIERCING_WATER.get(), JJKAbilities.WHEEL.get(), JJKAbilities.GREAT_SERPENT_GRAB.get(),

            JJKAbilities.DIVINE_DOGS.get(), JJKAbilities.DIVINE_DOG_TOTALITY.get(), JJKAbilities.TOAD.get(), JJKAbilities.TOAD_FUSION.get(),
            JJKAbilities.GREAT_SERPENT.get(), JJKAbilities.NUE.get(), JJKAbilities.NUE_TOTALITY.get(),
            JJKAbilities.MAX_ELEPHANT.get(), JJKAbilities.RABBIT_ESCAPE.get(), JJKAbilities.TRANQUIL_DEER.get(),
            JJKAbilities.PIERCING_BULL.get(), JJKAbilities.AGITO.get(), JJKAbilities.MAHORAGA.get()),
    BOOGIE_WOOGIE(null, JJKAbilities.SWAP_SELF.get(), JJKAbilities.SWAP_OTHERS.get(), JJKAbilities.FEINT.get(), JJKAbilities.CE_THROW.get(), JJKAbilities.ITEM_SWAP.get(), JJKAbilities.SHUFFLE.get()),
    MYTHICAL_BEAST_AMBER(null,JJKAbilities.MYTHICAL_BEAST_AMBER.get(), JJKAbilities.EMF_BLAST.get(), JJKAbilities.ELECTRIC_BEAM.get() ),
    TECHNIQUELESS(null),
    PROJECTION_SORCERY(JJKAbilities.TIME_CELL_MOON_PALACE.get(), JJKAbilities.PROJECTION_SORCERY.get(), JJKAbilities.TWENTY_FOUR_FRAME_RULE.get(), JJKAbilities.AIR_FRAME.get()),

    CURSED_ENERGY_DISCHARGE(JJKAbilities.SWEET_BURNING_MATSURI.get(), JJKAbilities.GRANITE_BLAST.get(), JJKAbilities.GRANITE_BLAST_VOLLEY.get(), JJKAbilities.GRANITE_RING.get(), JJKAbilities.MAXIMUM_GRANITE_BEAM.get()),

    PUPPET_MANIPULATION(null, JJKAbilities.TUNNEL.get(), JJKAbilities.EXCAVATE.get(), JJKAbilities.FOLLOW.get(), JJKAbilities.CHARGE_BLAST.get(), JJKAbilities.SWORD_ARMS.get(), JJKAbilities.SHIELD_ARMS.get(), JJKAbilities.ULTRA_SPIN.get(), JJKAbilities.PUPPET_1.get(), JJKAbilities.PUPPET_2.get(), JJKAbilities.PUPPET_3.get(), JJKAbilities.PUPPET_4.get(), JJKAbilities.PUPPET_5.get(), JJKAbilities.PUPPET_6.get(), JJKAbilities.PUPPET_7.get(), JJKAbilities.PUPPET_8.get()),

    CONSTRUCTION(JJKAbilities.THREEFOLD_AFFLICTION.get(), JJKAbilities.ITEM_CONSTRUCTION.get(), JJKAbilities.LIQUID_METAL.get(), JJKAbilities.METAL_SPEARS.get(), JJKAbilities.METAL_SURF.get(), JJKAbilities.LIQUID_CRUSH.get(), JJKAbilities.LIQUID_SHIELD.get(), JJKAbilities.METAL_SPIKES.get(), JJKAbilities.TRUE_SPHERE.get(), JJKAbilities.INSECT_ARMOR.get()),

    BLOOD_MANIPULATION(null, JJKAbilities.CONVERGENCE.get(), JJKAbilities.HOMING_PROJECTILES.get(),
            JJKAbilities.FLOWING_RED_SCALE.get(), JJKAbilities.FLOWING_RED_SCALE_STACK.get(), JJKAbilities.BLOOD_HARDENING.get(), JJKAbilities.BLOOD_EDGE.get(),
            JJKAbilities.SLICING_EXORCISM_STREAM.get(), JJKAbilities.CRIMSON_BINDING.get(), JJKAbilities.BLOOD_WAVES.get(),
            JJKAbilities.WING_KING.get(), JJKAbilities.CREATE_BLOOD_BAG.get(),
            JJKAbilities.PIERCING_BLOOD.get(), JJKAbilities.SLICING_EXORCISM_CHAKRAM.get(),
            JJKAbilities.CONVERGENCE_LAUNCH.get(), JJKAbilities.SUPERNOVA.get(), JJKAbilities.CALTROPS.get());

    private final @Nullable Ability domain;
    private final Ability[] abilities;

    CursedTechnique(@Nullable Ability domain, Ability... abilities) {
        this.domain = domain;
        this.abilities = abilities;
    }

    public @Nullable Ability getDomain() {
        return this.domain;
    }

    public Ability[] getAbilities() {
        return this.abilities;
    }

    public static final List<CursedTechnique> CLAN_TECHNIQUES =
        List.of(PROJECTION_SORCERY, TEN_SHADOWS);

    public Component getName() {
        return Component.translatable(String.format("cursed_technique.%s.%s", JujutsuKaisen.MOD_ID, this.name().toLowerCase()));
    }
}
