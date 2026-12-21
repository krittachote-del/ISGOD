package com.sovereign.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sovereign.SovereignMod;
import com.sovereign.entity.SovereignEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Full-bright pass: white eyes, rings, runes, wing veins and (phase 2) glowing edges. */
public class SovereignGlowLayer extends RenderLayer<SovereignEntity, SovereignModel> {
    private static final ResourceLocation GLOW_P1 = new ResourceLocation(SovereignMod.MODID, "textures/entity/sovereign_p1_glow.png");
    private static final ResourceLocation GLOW_P2 = new ResourceLocation(SovereignMod.MODID, "textures/entity/sovereign_p2_glow.png");

    public SovereignGlowLayer(RenderLayerParent<SovereignEntity, SovereignModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, SovereignEntity e, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        VertexConsumer vc = buf.getBuffer(RenderType.eyes(e.getPhase() == 2 ? GLOW_P2 : GLOW_P1));
        this.getParentModel().renderToBuffer(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
