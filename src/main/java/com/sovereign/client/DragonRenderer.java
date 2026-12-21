package com.sovereign.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.sovereign.SovereignMod;
import com.sovereign.entity.DragonEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

public class DragonRenderer extends EntityRenderer<DragonEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(SovereignMod.MODID, "heavenly_dragon"), "main");
    private static final ResourceLocation TEX = new ResourceLocation(SovereignMod.MODID, "textures/entity/dragon.png");
    private static final ResourceLocation GLOW = new ResourceLocation(SovereignMod.MODID, "textures/entity/dragon_glow.png");
    private static final ResourceLocation SOLID = new ResourceLocation(SovereignMod.MODID, "textures/entity/solid.png");
    private static final int FULL = 0xF000F0;

    private final ModelPart seg;
    private final ModelPart head;
    private final ModelPart claw;
    private final ModelPart bar;
    private final ModelPart ring;

    public DragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        ModelPart root = ctx.bakeLayer(LAYER);
        this.seg = root.getChild("seg");
        this.head = root.getChild("head");
        this.claw = root.getChild("claw");
        this.bar = root.getChild("bar");
        this.ring = root.getChild("ring");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("seg", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -6.0F, 8.0F, 8.0F, 12.0F)
                .texOffs(0, 20).addBox(-1.0F, -6.0F, -4.0F, 2.0F, 2.0F, 8.0F), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 30).addBox(-6.0F, -5.0F, -16.0F, 12.0F, 8.0F, 16.0F)
                .texOffs(0, 54).addBox(-5.0F, 3.0F, -15.0F, 10.0F, 3.0F, 14.0F)
                .texOffs(56, 30).addBox(-5.0F, -9.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .addBox(3.0F, -9.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .addBox(-9.0F, -3.0F, -3.0F, 4.0F, 1.0F, 10.0F)
                .addBox(5.0F, -3.0F, -3.0F, 4.0F, 1.0F, 10.0F), PartPose.ZERO);
        root.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(56, 0).addBox(-1.5F, -1.5F, -8.0F, 3.0F, 3.0F, 10.0F), PartPose.ZERO);
        root.addOrReplaceChild("bar", CubeListBuilder.create().texOffs(56, 14).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 16.0F), PartPose.ZERO);
        PartDefinition ringDef = root.addOrReplaceChild("ring", CubeListBuilder.create(), PartPose.ZERO);
        int n = 16;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0D * i / n;
            ringDef.addOrReplaceChild("s" + i, CubeListBuilder.create().texOffs(96, 0).addBox(-3.0F, -0.75F, -0.75F, 6.0F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation((float) (Math.cos(a) * 10.0D), (float) (Math.sin(a) * 10.0D), 0.0F, 0.0F, 0.0F, (float) (a + Math.PI / 2.0D)));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public boolean shouldRender(DragonEntity e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(DragonEntity e) {
        return TEX;
    }

    @Override
    public void render(DragonEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        float time = e.tickCount + pt;
        if (time < DragonEntity.RIFT_END + 32) {
            renderRift(time, ps, buf);
        }
        for (int i = DragonEntity.SEGMENTS - 1; i >= 0; i--) {
            float tt = time - i * DragonEntity.SPACING;
            if (tt < DragonEntity.RIFT_END) {
                continue;
            }
            Vec3 p = DragonEntity.head(tt);
            Vec3 d = DragonEntity.head(tt + 0.6F).subtract(DragonEntity.head(tt - 0.6F)).normalize();
            ps.pushPose();
            ps.translate(p.x, p.y, p.z);
            ps.mulPose(Axis.YP.rotation((float) Math.atan2(-d.x, -d.z)));
            ps.mulPose(Axis.XP.rotation((float) Math.asin(Mth.clamp(d.y, -1.0D, 1.0D))));
            ps.scale(-1.0F, -1.0F, 1.0F);
            float s = i == 0 ? 3.4F : 2.6F * (1.0F - 0.55F * i / DragonEntity.SEGMENTS);
            ps.scale(s, s, s);
            ModelPart part = i == 0 ? head : seg;
            part.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), FULL, OverlayTexture.NO_OVERLAY);
            if (i == 0) {
                head.render(ps, buf.getBuffer(RenderType.eyes(GLOW)), FULL, OverlayTexture.NO_OVERLAY);
            }
            if (i == 3) {
                ps.pushPose();
                ps.scale(1.5F, 1.5F, 1.5F);
                ps.mulPose(Axis.ZP.rotation(time * 0.15F));
                ring.render(ps, buf.getBuffer(RenderType.eyes(GLOW)), FULL, OverlayTexture.NO_OVERLAY);
                ps.popPose();
            }
            if (i == 10 || i == 22) {
                for (int side = -1; side <= 1; side += 2) {
                    ps.pushPose();
                    ps.translate(side * 6.0F, 3.0F, -2.0F);
                    ps.mulPose(Axis.YP.rotation(side * 0.7F));
                    claw.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), FULL, OverlayTexture.NO_OVERLAY);
                    ps.translate(0.0F, 0.0F, -8.0F);
                    ps.scale(0.55F, 0.55F, 0.55F);
                    ps.mulPose(Axis.ZP.rotation(-time * 0.25F * side));
                    ring.render(ps, buf.getBuffer(RenderType.eyes(GLOW)), FULL, OverlayTexture.NO_OVERLAY);
                    ps.popPose();
                }
            }
            ps.popPose();
        }
    }

    private void renderRift(float time, PoseStack ps, MultiBufferSource buf) {
        Vec3 c = DragonEntity.head(DragonEntity.RIFT_END);
        float open = Mth.clamp(time / 45.0F, 0.0F, 1.0F);
        float close = 1.0F - Mth.clamp((time - (DragonEntity.RIFT_END + 8)) / 24.0F, 0.0F, 1.0F);
        float k = open * close;
        if (k <= 0.01F) {
            return;
        }
        ps.pushPose();
        ps.translate(c.x, c.y, c.z);
        Random rnd = new Random(1234L);
        for (int b = 0; b < 9; b++) {
            double ang = b * 0.7D + rnd.nextDouble() * 0.4D;
            double py = 0.0D;
            double pz = 0.0D;
            for (int s = 0; s < 6; s++) {
                double dir = ang + (rnd.nextDouble() - 0.5D) * 1.1D;
                double len = (3.0D + rnd.nextDouble() * 2.5D) * k;
                double dy = Math.cos(dir);
                double dz = Math.sin(dir);
                ps.pushPose();
                ps.translate(0.0D, py + dy * len * 0.5D, pz + dz * len * 0.5D);
                ps.mulPose(Axis.XP.rotation((float) Math.atan2(-dy, dz)));
                float w = 1.2F + 1.4F * (1.0F - s / 6.0F);
                ps.scale(w, w, (float) len * 1.05F);
                bar.render(ps, buf.getBuffer(RenderType.eyes(GLOW)), FULL, OverlayTexture.NO_OVERLAY,
                        1.0F, 1.0F, 1.0F, 0.6F + 0.4F * Mth.sin(time * 1.7F + b + s));
                ps.popPose();
                py += dy * len;
                pz += dz * len;
            }
        }
        com.mojang.blaze3d.vertex.VertexConsumer solid = buf.getBuffer(RenderType.entityTranslucent(SOLID));
        Geo.sphere(ps, solid, 2.6F * k, 0x000000, 1.0F, FULL, true, 8, 12);
        ps.popPose();
    }
}
