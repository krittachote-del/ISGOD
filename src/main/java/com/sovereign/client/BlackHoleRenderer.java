package com.sovereign.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sovereign.SovereignMod;
import com.sovereign.entity.BlackHoleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public class BlackHoleRenderer extends EntityRenderer<BlackHoleEntity> {
    private static final ResourceLocation SOLID = new ResourceLocation(SovereignMod.MODID, "textures/entity/solid.png");
    private static final int FULL = 0xF000F0;
    private static final BlockState[] LAYERS = {
            Blocks.BEDROCK.defaultBlockState(), Blocks.STONE.defaultBlockState(),
            Blocks.DIRT.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState()};

    public BlackHoleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public boolean shouldRender(BlackHoleEntity e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(BlackHoleEntity e) {
        return SOLID;
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    @Override
    public void render(BlackHoleEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        float time = e.tickCount + pt;
        float fade = 1.0F - ease((time - (BlackHoleEntity.LIFE - 30)) / 30.0F);
        ps.pushPose();
        ps.translate(0.0D, BlackHoleEntity.CENTER_Y, 0.0D);

        // 1) a miniature Minecraft world is created, then pulled into the singularity
        float ws = time < 25.0F ? ease(time / 25.0F) : 1.0F - ease((time - 55.0F) / 40.0F);
        if (ws > 0.01F) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(time * 6.0F));
            ps.mulPose(Axis.XP.rotationDegrees(20.0F));
            float s = 5.0F * ws / 4.0F;
            ps.scale(s, s, s);
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) {
                    for (int z = 0; z < 4; z++) {
                        ps.pushPose();
                        ps.translate(x - 2.0F, y - 2.0F, z - 2.0F);
                        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(LAYERS[y], ps, buf, FULL, OverlayTexture.NO_OVERLAY);
                        ps.popPose();
                    }
                }
            }
            ps.popPose();
        }

        // 2) the black hole, its glowing rim and its accretion disc
        float grow = ease((time - 55.0F) / 40.0F) * fade;
        if (grow > 0.01F) {
            float r = 7.0F * grow;
            Geo.sphere(ps, buf.getBuffer(RenderType.entityTranslucent(SOLID)), r, 0x000000, 1.0F, FULL, true, 14, 20);
            Geo.sphere(ps, buf.getBuffer(RenderType.lightning()), r * 1.12F, 0x7A3CFF, 0.18F * grow, 0, false, 8, 14);
            ps.pushPose();
            ps.mulPose(Axis.XP.rotationDegrees(14.0F));
            ps.mulPose(Axis.YP.rotationDegrees(time * 4.0F));
            Geo.disc(ps, r * 1.25F, r * 2.4F, 48, 0xFFB347, 0.85F * grow, time);
            Geo.disc(ps, r * 2.4F, r * 3.6F, 48, 0x8A5CFF, 0.5F * grow, time * 0.6F);
            ps.popPose();
        }
        ps.popPose();

        // 3) endless universes thrown at Minecraft, each ending in a big bang
        long seed = e.getUUID().getLeastSignificantBits();
        int first = Math.max(0, (int) Math.floor((time - BlackHoleEntity.FIRST_IMPACT - 26.0F) / BlackHoleEntity.STEP));
        int last = Math.min(BlackHoleEntity.IMPACTS - 1,
                (int) Math.floor((time - BlackHoleEntity.FIRST_IMPACT + BlackHoleEntity.FALL) / BlackHoleEntity.STEP));
        for (int i = first; i <= last; i++) {
            float local = time - (BlackHoleEntity.FIRST_IMPACT + i * BlackHoleEntity.STEP - BlackHoleEntity.FALL);
            if (local < 0.0F) {
                continue;
            }
            float[] imp = BlackHoleEntity.impact(seed, i);
            int gy = e.level().getHeight(Heightmap.Types.MOTION_BLOCKING,
                    (int) Math.floor(e.getX() + imp[0]), (int) Math.floor(e.getZ() + imp[1]));
            double iy = gy - e.getY();
            int rgb = Mth.hsvToRgb(imp[2], 0.65F, 1.0F);
            if (local < BlackHoleEntity.FALL) {
                float p = local / BlackHoleEntity.FALL;
                for (int tr = 0; tr < 5; tr++) {
                    float q = Math.max(0.0F, p - tr * 0.045F);
                    float f = (float) Math.pow(q, 1.5D);
                    ps.pushPose();
                    ps.translate(imp[0] * f, BlackHoleEntity.CENTER_Y + (iy - BlackHoleEntity.CENTER_Y) * f, imp[1] * f);
                    float sc = 1.0F - tr * 0.15F;
                    Geo.sphere(ps, buf.getBuffer(RenderType.lightning()), 2.4F * sc, rgb, 0.35F, 0, false, 6, 10);
                    if (tr == 0) {
                        Geo.sphere(ps, buf.getBuffer(RenderType.entityTranslucent(SOLID)), 1.3F, rgb, 1.0F, FULL, true, 8, 12);
                        ps.mulPose(Axis.XP.rotationDegrees(65.0F));
                        ps.mulPose(Axis.YP.rotationDegrees(time * 25.0F));
                        Geo.disc(ps, 1.8F, 3.4F, 24, rgb, 0.9F, time);
                    }
                    ps.popPose();
                }
            } else {
                float age = local - BlackHoleEntity.FALL;
                if (age < 22.0F) {
                    float k = age / 22.0F;
                    ps.pushPose();
                    ps.translate(imp[0], iy, imp[1]);
                    Geo.sphere(ps, buf.getBuffer(RenderType.lightning()), 2.0F + k * 17.0F, rgb, 0.45F * (1.0F - k), 0, false, 10, 16);
                    Geo.sphere(ps, buf.getBuffer(RenderType.lightning()), 4.0F * (1.0F - k) + 0.5F, 0xFFFFFF, 0.9F * (1.0F - k), 0, false, 8, 12);
                    ps.popPose();
                }
            }
        }
    }
}
