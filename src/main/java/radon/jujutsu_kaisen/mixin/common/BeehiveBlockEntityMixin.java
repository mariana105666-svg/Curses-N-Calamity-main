package radon.jujutsu_kaisen.mixin.common;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeehiveBlockEntity.class)
public class BeehiveBlockEntityMixin {
    @Inject(method = "load", at = @At("HEAD"))
    private void cnc$dropBrokenBees(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains("Bees", Tag.TAG_LIST)) return;

        ListTag bees = tag.getList("Bees", Tag.TAG_COMPOUND);

        bees.removeIf(entry -> !((CompoundTag) entry).getCompound("EntityData").contains("id", Tag.TAG_STRING));

        tag.put("Bees", bees);
    }
}
