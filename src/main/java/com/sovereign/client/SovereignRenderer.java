package com.sovereign.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sovereign.SovereignMod;
import com.sovereign.entity.SovereignEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class SovereignRenderer extends MobRenderer<SovereignEntity, SovereignModel> {
    private static final ResourceLocation TEX_P1 = new ResourceLocation(SovereignMod.MODID, "textures/entity/sovereign_p1.png");
    private static final ResourceLocation TEX_P2 = new ResourceLocation(SovereignMod.MODID, "textures/entity/sovereign_p2.png");
    private static final BlockState[] LAYERS = {
            Blocks.BEDROCK.defaultBlockState(), Blocks.STONE.defaultBlockState(),
            Blocks.DIRT.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState()};

    public SovereignRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SovereignModel(ctx.bakeLayer(SovereignModel.LAYER)), 1.8F);
        this.addLayer(new SovereignGlowLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(SovereignEntity e) {
        return e.getPhase() == 2 ? TEX_P2 : TEX_P1;
    }

    @Override
    protected RenderType getRenderType(SovereignEntity e, boolean visible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(getTextureLocation(e));
    }

    @Override
    protected void scale(SovereignEntity e, PoseStack ps, float pt) {
        float s = e.getPhase() == 2 ? 2.7F : 1.9F;
        if (e.getState() == SovereignEntity.ST_P2_AWAKEN) {
            float t = e.getStateTick() + pt;
            s *= 0.6F + 0.4F * Mth.clamp(t / 40.0F, 0.0F, 1.0F);
        }
        ps.scale(s, s, s);
    }

    @Override
    public void render(SovereignEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        super.render(e, yaw, pt, ps, buf, light);
        renderInfinity(e, pt, ps, buf);
        renderWorldCube(e, pt, ps, buf);
    }

    private void renderInfinity(SovereignEntity e, float pt, PoseStack ps, MultiBufferSource buf) {
        if (e.getInfinityTicks() <= 0) {
            return;
        }
        Font font = this.getFont();
        float time = e.tickCount + pt;
        String[] frames = {"\u221E", "INFINITY", "\u221E ERROR \u221E", "\u221E\u221E\u221E"};
        String s = frames[((int) (time * 1.5F)) % frames.length];
        int color = ((int) (time * 2.0F)) % 2 == 0 ? 0xFFFF2020 : 0xFFFFFFFF;
        float jitter = Mth.sin(time * 9.0F) * 0.12F;
        ps.pushPose();
        ps.translate(jitter, e.getBbHeight() + 0.8F, 0.0F);
        ps.mulPose(this.entityRenderDispatcher.cameraOrientation());
        ps.scale(-0.07F, -0.07F, 0.07F);
        float w = font.width(s) / 2.0F;
        font.drawInBatch(s, -w + 1.5F, 1.0F, 0xFF22FFFF, false, ps.last().pose(), buf, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        font.drawInBatch(s, -w, 0.0F, color, false, ps.last().pose(), buf, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
        ps.popPose();
    }

    private void renderWorldCube(SovereignEntity e, float pt, PoseStack ps, MultiBufferSource buf) {
        if (e.getState() != SovereignEntity.ST_WORLD_END) {
            return;
        }
        float t = e.getStateTick() + pt;
        if (t < 6.0F || t >= SovereignEntity.WORLD_END_BLAST_AT) {
            return;
        }
        float appear = Mth.clamp((t - 6.0F) / 30.0F, 0.0F, 1.0F);
        float squeeze = Mth.clamp((t - 80.0F) / 60.0F, 0.0F, 1.0F);
        float size = Mth.lerp(appear, 0.1F, 4.0F) * (1.0F - 0.88F * squeeze * squeeze);
        double yaw = Math.toRadians(Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot));
        ps.pushPose();
        ps.translate(-Math.sin(yaw) * 2.6D, 4.4D, Math.cos(yaw) * 2.6D);
        ps.mulPose(Axis.YP.rotationDegrees(t * 4.0F));
        float s = size / 4.0F;
        ps.scale(s, s, s);
        float j = squeeze * 0.15F;
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                for (int z = 0; z < 4; z++) {
                    ps.pushPose();
                    ps.translate(x - 2.0F + (Mth.sin(t * 3.1F + x * y) * j), y - 2.0F, z - 2.0F + (Mth.cos(t * 2.7F + z) * j));
                    Minecraft.getInstance().getBlockRenderer().renderSingleBlock(LAYERS[y], ps, buf, 0xF000F0, OverlayTexture.NO_OVERLAY);
                    ps.popPose();
                }
            }
        }
        ps.popPose();
    }
}
