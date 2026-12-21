package com.sovereign.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sovereign.SovereignMod;
import com.sovereign.entity.SovereignEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Muscular figure, crown + halo, three rotating magic rings behind, 6 pairs of wings (P1), arm seals (P2). */
public class SovereignModel extends EntityModel<SovereignEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(SovereignMod.MODID, "sovereign"), "main");

    private static final int WINGS = 6;
    private static final int FEATHERS = 5;
    private static final float[] WING_ROLL = {-1.25F, -0.85F, -0.45F, -0.1F, 0.3F, 0.7F};
    private static final float[] WING_LEN = {30.0F, 34.0F, 36.0F, 34.0F, 30.0F, 26.0F};
    private static final float[] WING_Y = {-27.0F, -25.0F, -23.0F, -21.0F, -19.0F, -17.0F};

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart halo;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart[] rings = new ModelPart[3];
    private final ModelPart[] armRings = new ModelPart[4];
    private final ModelPart[] wingR = new ModelPart[WINGS];
    private final ModelPart[] wingL = new ModelPart[WINGS];
    private final ModelPart[][] featR = new ModelPart[WINGS][FEATHERS];
    private final ModelPart[][] featL = new ModelPart[WINGS][FEATHERS];
    private float fade = 1.0F;

    public SovereignModel(ModelPart baked) {
        this.root = baked.getChild("root");
        this.head = root.getChild("head");
        this.halo = head.getChild("halo");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        for (int i = 0; i < 3; i++) {
            rings[i] = root.getChild("ring" + i);
        }
        armRings[0] = rightArm.getChild("ar0");
        armRings[1] = rightArm.getChild("ar1");
        armRings[2] = leftArm.getChild("ar0");
        armRings[3] = leftArm.getChild("ar1");
        for (int i = 0; i < WINGS; i++) {
            wingR[i] = root.getChild("wing_r" + i);
            wingL[i] = root.getChild("wing_l" + i);
            for (int k = 0; k < FEATHERS; k++) {
                featR[i][k] = wingR[i].getChild("f" + k);
                featL[i][k] = wingL[i].getChild("f" + k);
            }
        }
    }

    private static void ringXY(PartDefinition holder, float radius, int segs, int u, int v) {
        float len = Math.round(2.0D * radius * Math.sin(Math.PI / segs)) + 1.0F;
        for (int i = 0; i < segs; i++) {
            double a = Math.PI * 2.0D * i / segs;
            holder.addOrReplaceChild("s" + i,
                    CubeListBuilder.create().texOffs(u, v).addBox(-len / 2.0F, -1.0F, -1.0F, len, 2.0F, 2.0F),
                    PartPose.offsetAndRotation((float) (Math.cos(a) * radius), (float) (Math.sin(a) * radius), 0.0F,
                            0.0F, 0.0F, (float) (a + Math.PI / 2.0D)));
        }
    }

    private static void ringXZ(PartDefinition holder, float radius, int segs, int u, int v) {
        float len = Math.round(2.0D * radius * Math.sin(Math.PI / segs)) + 1.0F;
        for (int i = 0; i < segs; i++) {
            double a = Math.PI * 2.0D * i / segs;
            holder.addOrReplaceChild("s" + i,
                    CubeListBuilder.create().texOffs(u, v).addBox(-len / 2.0F, -0.75F, -0.75F, len, 1.5F, 1.5F),
                    PartPose.offsetAndRotation((float) (Math.cos(a) * radius), 0.0F, (float) (Math.sin(a) * radius),
                            0.0F, (float) (-(a + Math.PI / 2.0D)), 0.0F));
        }
    }

    private static void runes(PartDefinition holder, float radius, int n, int u, int v, double phase) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0D * (i + phase) / n;
            holder.addOrReplaceChild("r" + i, CubeListBuilder.create().texOffs(u, v).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 2.0F),
                    PartPose.offsetAndRotation((float) (Math.cos(a) * (radius + 5.0F)), (float) (Math.sin(a) * (radius + 5.0F)), 0.0F,
                            0.0F, 0.0F, (float) (a + Math.PI / 4.0D)));
        }
    }

    private static void star(PartDefinition holder, float radius, int u, int v) {
        float side = Math.round(radius * Math.sqrt(3.0D)) + 1.0F;
        for (int j = 0; j < 6; j++) {
            double mid = Math.toRadians(30.0D + 60.0D * j);
            holder.addOrReplaceChild("t" + j, CubeListBuilder.create().texOffs(u, v).addBox(-side / 2.0F, -0.75F, -0.75F, side, 1.5F, 1.5F),
                    PartPose.offsetAndRotation((float) (Math.cos(mid) * radius / 2.0D), (float) (Math.sin(mid) * radius / 2.0D), 0.0F,
                            0.0F, 0.0F, (float) (mid + Math.PI / 2.0D)));
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(32, 0)
                .addBox(-4.0F, -12.0F, -4.0F, 1.0F, 4.0F, 1.0F)
                .addBox(-2.0F, -14.0F, -4.0F, 1.0F, 6.0F, 1.0F)
                .addBox(1.0F, -14.0F, -4.0F, 1.0F, 6.0F, 1.0F)
                .addBox(3.0F, -12.0F, -4.0F, 1.0F, 4.0F, 1.0F)
                .addBox(-4.0F, -12.0F, 3.0F, 1.0F, 4.0F, 1.0F)
                .addBox(-2.0F, -14.0F, 3.0F, 1.0F, 6.0F, 1.0F)
                .addBox(1.0F, -14.0F, 3.0F, 1.0F, 6.0F, 1.0F)
                .addBox(3.0F, -12.0F, 3.0F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, -25.0F, 0.0F));
        ringXZ(head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0.0F, -17.0F, 0.0F)), 9.0F, 14, 40, 0);

        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-6.0F, -13.0F, -3.0F, 12.0F, 13.0F, 6.0F)
                .texOffs(40, 24).addBox(-2.0F, -10.0F, -3.6F, 4.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, -12.0F, 0.0F));

        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 14.0F, 5.0F)
                .texOffs(0, 72).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 3.0F, 8.0F),
                PartPose.offset(-8.5F, -23.0F, 0.0F));
        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(24, 48).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 14.0F, 5.0F)
                .texOffs(0, 72).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 3.0F, 8.0F),
                PartPose.offset(8.5F, -23.0F, 0.0F));
        PartDefinition[] arms = {rArm, lArm};
        for (PartDefinition arm : arms) {
            ringXZ(arm.addOrReplaceChild("ar0", CubeListBuilder.create(), PartPose.offset(0.0F, 2.0F, 0.0F)), 7.0F, 12, 128, 8);
            ringXZ(arm.addOrReplaceChild("ar1", CubeListBuilder.create(), PartPose.offset(0.0F, 9.0F, 0.0F)), 6.0F, 12, 128, 8);
        }

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(48, 48).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(-3.5F, -12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(72, 48).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 12.0F, 5.0F), PartPose.offset(3.5F, -12.0F, 0.0F));

        PartDefinition r0 = root.addOrReplaceChild("ring0", CubeListBuilder.create(), PartPose.offset(0.0F, -19.0F, 11.0F));
        ringXY(r0, 36.0F, 40, 96, 0);
        runes(r0, 36.0F, 8, 96, 24, 0.0D);
        PartDefinition r1 = root.addOrReplaceChild("ring1", CubeListBuilder.create(), PartPose.offset(0.0F, -19.0F, 11.0F));
        ringXY(r1, 28.0F, 32, 96, 8);
        runes(r1, 28.0F, 6, 96, 24, 0.5D);
        PartDefinition r2 = root.addOrReplaceChild("ring2", CubeListBuilder.create(), PartPose.offset(0.0F, -19.0F, 11.0F));
        ringXY(r2, 20.0F, 24, 96, 16);
        star(r2, 17.0F, 96, 32);

        for (int i = 0; i < WINGS; i++) {
            for (int side = 0; side < 2; side++) {
                boolean right = side == 0;
                float sign = right ? 1.0F : -1.0F;
                PartDefinition w = root.addOrReplaceChild((right ? "wing_r" : "wing_l") + i, CubeListBuilder.create(),
                        PartPose.offsetAndRotation(sign * 4.0F, WING_Y[i], 4.0F, 0.0F, -sign * 0.35F, sign * WING_ROLL[i]));
                for (int k = 0; k < FEATHERS; k++) {
                    float len = WING_LEN[i] * (1.0F - k * 0.07F);
                    CubeListBuilder cb = CubeListBuilder.create().texOffs(0, 96 + k * 4);
                    if (right) {
                        cb.addBox(0.0F, -1.0F, -0.5F, len, 2.0F, 1.0F);
                    } else {
                        cb.addBox(-len, -1.0F, -0.5F, len, 2.0F, 1.0F);
                    }
                    w.addOrReplaceChild("f" + k, cb, PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, sign * (k - 2) * 0.1F));
                }
            }
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    @Override
    public void setupAnim(SovereignEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        int state = e.getState();
        boolean p2 = e.getPhase() == 2;
        float t = e.getStateTick() + (age - e.tickCount);

        root.setPos(0.0F, 24.0F, 0.0F);
        root.setRotation(0.0F, 0.0F, 0.0F);
        fade = 1.0F;

        float walk = limbSwing * 0.6662F;
        float amt = Math.min(limbSwingAmount, 1.0F);
        float breathe = Mth.sin(age * 0.05F) * 0.04F;
        head.yRot = netHeadYaw * 0.017453292F;
        head.xRot = headPitch * 0.017453292F;
        rightLeg.xRot = Mth.cos(walk) * 1.1F * amt;
        leftLeg.xRot = Mth.cos(walk + Mth.PI) * 1.1F * amt;
        rightArm.xRot = Mth.cos(walk + Mth.PI) * 0.7F * amt;
        leftArm.xRot = Mth.cos(walk) * 0.7F * amt;
        rightArm.zRot = 0.12F + breathe;
        leftArm.zRot = -0.12F - breathe;
        rightArm.yRot = 0.0F;
        leftArm.yRot = 0.0F;
        body.yRot = 0.0F;
        if (this.attackTime > 0.0F) {
            rightArm.xRot = -1.3F - Mth.sin(this.attackTime * Mth.PI) * 1.5F;
            rightArm.zRot = 0.0F;
            body.yRot = Mth.sin(Mth.sqrt(this.attackTime) * Mth.TWO_PI) * 0.2F;
        }
        if (p2) {
            root.y = 24.0F - (4.0F + Mth.sin(age * 0.06F) * 2.0F);
        }
        float fold = 0.0F;

        if (state == SovereignEntity.ST_P1_DEATH) {
            float kneel = ease(t / 40.0F);
            float fall = ease((t - 50.0F) / 40.0F);
            float dis = Mth.clamp((t - 90.0F) / 50.0F, 0.0F, 1.0F);
            root.y = 24.0F + 8.0F * kneel;
            rightLeg.xRot = -1.45F * kneel;
            leftLeg.xRot = 1.2F * kneel;
            head.xRot = 0.7F * kneel;
            rightArm.xRot = -0.35F * kneel;
            leftArm.xRot = -0.2F * kneel;
            root.xRot = 1.45F * fall;
            fade = 1.0F - dis * dis;
            fold = ease(t / 45.0F);
        } else if (state == SovereignEntity.ST_P2_AWAKEN) {
            fade = Mth.clamp(t / 25.0F, 0.0F, 1.0F);
            float rise = ease(t / 60.0F) * (1.0F - ease((t - 60.0F) / 40.0F));
            root.y = 24.0F - 14.0F * rise;
            rightArm.zRot = 0.2F + 0.9F * rise;
            leftArm.zRot = -0.2F - 0.9F * rise;
        } else if (state == SovereignEntity.ST_WORLD_END) {
            float up = ease(t / 25.0F);
            float sq = Mth.clamp((t - 80.0F) / 60.0F, 0.0F, 1.0F);
            float shake = Mth.sin(age * 2.3F) * 0.03F * sq;
            rightArm.xRot = -1.35F * up - 0.1F * sq + shake;
            leftArm.xRot = -1.35F * up - 0.1F * sq - shake;
            rightArm.zRot = 0.35F * up * (1.0F - sq);
            leftArm.zRot = -0.35F * up * (1.0F - sq);
            head.xRot = -0.25F * up;
            if (t > WORLD_BLAST) {
                rightArm.xRot = -0.2F;
                leftArm.xRot = -0.2F;
                rightArm.zRot = 1.25F;
                leftArm.zRot = -1.25F;
            }
        } else if (state == SovereignEntity.ST_FINAL) {
            rightArm.zRot = 1.3F;
            leftArm.zRot = -1.3F;
            rightArm.xRot = -0.2F;
            leftArm.xRot = -0.2F;
            root.y = 24.0F - 6.0F * Mth.sin(age * 0.08F);
            float g = Mth.sin(age * 7.3F) * Mth.sin(age * 3.1F);
            if (g > 0.6F) {
                root.x = g * 3.0F;
            }
        }

        halo.yRot = age * 0.04F;
        rings[0].zRot = age * 0.012F;
        rings[1].zRot = -age * 0.02F;
        rings[2].zRot = age * 0.035F;
        for (int j = 0; j < 4; j++) {
            armRings[j].visible = p2;
            armRings[j].yRot = age * ((j % 2 == 0) ? 0.1F : -0.14F);
        }
        for (int i = 0; i < WINGS; i++) {
            wingR[i].visible = !p2;
            wingL[i].visible = !p2;
            float roll = Mth.lerp(fold, WING_ROLL[i] + Mth.sin(age * 0.07F + i * 0.55F) * 0.12F, 1.35F);
            float sweep = 0.35F + Mth.sin(age * 0.05F + i) * 0.06F;
            wingR[i].zRot = roll;
            wingL[i].zRot = -roll;
            wingR[i].yRot = -sweep;
            wingL[i].yRot = sweep;
            for (int k = 0; k < FEATHERS; k++) {
                float f = (k - 2) * 0.1F + Mth.sin(age * 0.11F + k * 0.6F + i) * 0.04F;
                featR[i][k].zRot = f;
                featL[i][k].zRot = -f;
            }
        }
    }

    private static final int WORLD_BLAST = SovereignEntity.WORLD_END_BLAST_AT;

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        if (fade <= 0.01F) {
            return;
        }
        root.render(ps, vc, light, overlay, r, g, b, a * fade);
    }
}
