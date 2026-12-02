package radon.jujutsu_kaisen.client.render.entity.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.entity.effect.BloodBagThrowEntity;
import radon.jujutsu_kaisen.item.JJKItems;

public class BloodBagThrowRenderer extends EntityRenderer<BloodBagThrowEntity> {
    private static final float SPIN = 26.0F;
    private static final float SCALE = 0.8F;

    private final ItemRenderer items;

    private ItemStack stack = ItemStack.EMPTY;

    public BloodBagThrowRenderer(EntityRendererProvider.Context pContext) {
        super(pContext);

        this.items = pContext.getItemRenderer();
    }

    @Override
    public void render(@NotNull BloodBagThrowEntity pEntity, float pEntityYaw, float pPartialTick,
                       @NotNull PoseStack pPoseStack, @NotNull MultiBufferSource pBuffer, int pPackedLight) {
        if (this.stack.isEmpty()) this.stack = new ItemStack(JJKItems.BLOOD_BAG.get());

        float age = pEntity.tickCount + pPartialTick;

        pPoseStack.pushPose();
        pPoseStack.translate(0.0F, pEntity.getBbHeight() * 0.5F, 0.0F);
        pPoseStack.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(pPartialTick, pEntity.yRotO, pEntity.getYRot())));
        pPoseStack.mulPose(Axis.XP.rotationDegrees(age * SPIN));
        pPoseStack.scale(SCALE, SCALE, SCALE);

        this.items.renderStatic(this.stack, ItemDisplayContext.GROUND, pPackedLight, OverlayTexture.NO_OVERLAY,
                pPoseStack, pBuffer, pEntity.level(), pEntity.getId());

        pPoseStack.popPose();

        super.render(pEntity, pEntityYaw, pPartialTick, pPoseStack, pBuffer, pPackedLight);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull BloodBagThrowEntity pEntity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
