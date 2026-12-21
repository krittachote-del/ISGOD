package com.sovereign.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.sovereign.SovereignMod;
import com.sovereign.entity.BlackHoleEntity;
import com.sovereign.entity.DragonEntity;
import com.sovereign.entity.SkillEntity;
import com.sovereign.entity.SovereignEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * All cutscene visuals are derived from synched entity state (boss state/tick, skill tickCount),
 * so no custom network packets are needed and late joiners see the same thing.
 */
@Mod.EventBusSubscriber(modid = SovereignMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CutsceneClient {
    private static final Random RNG = new Random();
    private static final int STAR_COUNT = 600;
    private static final float[] STARS = new float[STAR_COUNT * 5];

    private static SovereignEntity boss;
    private static SkillEntity skill;
    private static float space;
    private static float spacePrev;

    static {
        Random r = new Random(1337L);
        for (int i = 0; i < STAR_COUNT; i++) {
            double u = r.nextDouble() * 2.0D - 1.0D;
            double th = r.nextDouble() * Math.PI * 2.0D;
            double s = Math.sqrt(1.0D - u * u);
            STARS[i * 5] = (float) (s * Math.cos(th));
            STARS[i * 5 + 1] = (float) u;
            STARS[i * 5 + 2] = (float) (s * Math.sin(th));
            STARS[i * 5 + 3] = 0.25F + r.nextFloat() * 0.9F;
            STARS[i * 5 + 4] = 0.4F + r.nextFloat() * 0.6F;
        }
    }

    private CutsceneClient() {
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float cl(float x) {
        return Mth.clamp(x, 0.0F, 1.0F);
    }

    private static int argb(float a, int rgb) {
        return ((int) (cl(a) * 255.0F) << 24) | (rgb & 0xFFFFFF);
    }

    // ------------------------------------------------------------------ tick

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boss = null;
        skill = null;
        if (mc.level != null && mc.player != null) {
            double bestB = 160.0D * 160.0D;
            double bestS = 200.0D * 200.0D;
            for (Entity en : mc.level.entitiesForRendering()) {
                if (en.isRemoved()) {
                    continue;
                }
                double d = en.distanceToSqr(mc.player);
                if (en instanceof SovereignEntity && d < bestB) {
                    bestB = d;
                    boss = (SovereignEntity) en;
                } else if (en instanceof SkillEntity && d < bestS) {
                    bestS = d;
                    skill = (SkillEntity) en;
                }
            }
        }
        spacePrev = space;
        float target = 0.0F;
        if (boss != null) {
            if (boss.getState() == SovereignEntity.ST_P1_DEATH) {
                target = cl((boss.getStateTick() - 190.0F) / 50.0F);
            } else if (boss.getPhase() == 2) {
                target = 1.0F;
            }
        }
        space += Mth.clamp(target - space, -0.04F, 0.04F);
    }

    // ------------------------------------------------- camera / fov / input

    private static boolean bossCutscene() {
        return boss != null && boss.getState() != SovereignEntity.ST_NORMAL;
    }

    private static float shakeAmount(float t) {
        if (bossCutscene()) {
            int st = boss.getState();
            if (st == SovereignEntity.ST_P1_DEATH) {
                float s = 0.0F;
                if (t > 86.0F && t < 110.0F) {
                    s = 3.0F * (1.0F - (t - 86.0F) / 24.0F);
                }
                if (t > 165.0F) {
                    s = Math.max(s, 1.5F + 3.5F * cl((t - 165.0F) / 85.0F));
                }
                return s;
            }
            if (st == SovereignEntity.ST_P2_AWAKEN) {
                return t < 70.0F ? 5.0F * (1.0F - t / 70.0F) : 0.0F;
            }
            if (st == SovereignEntity.ST_WORLD_END) {
                if (t < 80.0F) {
                    return 0.3F;
                }
                if (t < 140.0F) {
                    return 0.6F + 3.4F * (t - 80.0F) / 60.0F;
                }
                return t < 185.0F ? 9.0F * (1.0F - (t - 140.0F) / 45.0F) : 0.0F;
            }
            return t < 300.0F ? 1.2F + t * 0.006F : 1.8F;
        }
        if (skill instanceof DragonEntity) {
            float s = t < 60.0F ? 0.4F + 3.0F * ease(t / 60.0F) : 0.0F;
            if (t >= 60.0F && t < 80.0F) {
                s = 6.0F * (1.0F - (t - 60.0F) / 20.0F);
            }
            return s;
        }
        if (skill instanceof BlackHoleEntity) {
            if (t < 100.0F) {
                return 0.4F + 3.0F * t / 100.0F;
            }
            return t < BlackHoleEntity.LIFE - 20 ? 1.1F : 0.0F;
        }
        return 0.0F;
    }

    private static float lookBlend(float t) {
        if (bossCutscene()) {
            int st = boss.getState();
            if (st == SovereignEntity.ST_P1_DEATH) {
                return 0.75F * cl(t / 25.0F) * cl((255.0F - t) / 20.0F);
            }
            if (st == SovereignEntity.ST_P2_AWAKEN) {
                return 0.8F * cl((70.0F - t) / 30.0F);
            }
            if (st == SovereignEntity.ST_WORLD_END) {
                return 0.92F * cl(t / 20.0F) * cl((190.0F - t) / 15.0F);
            }
            return 0.9F * cl(t / 20.0F);
        }
        if (skill != null && t < skill.getIntroLen()) {
            return 0.85F * cl(t / 12.0F) * cl((skill.getIntroLen() - t) / 12.0F);
        }
        return 0.0F;
    }

    private static float skillTime(float pt) {
        return skill == null ? 0.0F : skill.tickCount + pt;
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float pt = (float) event.getPartialTick();
        boolean b = bossCutscene();
        if (!b && skill == null) {
            return;
        }
        float t = b ? boss.getStateTick() + pt : skillTime(pt);
        float look = lookBlend(t);
        if (look > 0.0F) {
            Vec3 cam = event.getCamera().getPosition();
            Vec3 tgt = b ? boss.getEyePosition(pt) : skill.getFocus();
            double dx = tgt.x - cam.x;
            double dy = tgt.y - cam.y;
            double dz = tgt.z - cam.z;
            double horiz = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (Mth.atan2(dz, dx) * 57.29577951308232D) - 90.0F;
            float pitch = (float) (-(Mth.atan2(dy, horiz) * 57.29577951308232D));
            event.setYaw(Mth.rotLerp(look, event.getYaw(), yaw));
            event.setPitch(Mth.lerp(look, event.getPitch(), pitch));
        }
        float amp = shakeAmount(t);
        if (amp > 0.0F) {
            event.setYaw(event.getYaw() + (RNG.nextFloat() - 0.5F) * amp);
            event.setPitch(event.getPitch() + (RNG.nextFloat() - 0.5F) * amp);
            event.setRoll(event.getRoll() + (RNG.nextFloat() - 0.5F) * amp * 1.4F);
        }
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (!bossCutscene()) {
            return;
        }
        int st = boss.getState();
        float t = boss.getStateTick() + (float) event.getPartialTick();
        float f = 1.0F;
        if (st == SovereignEntity.ST_P1_DEATH) {
            f = 1.0F - 0.2F * cl(t / 30.0F) * cl((250.0F - t) / 20.0F);
        } else if (st == SovereignEntity.ST_WORLD_END) {
            if (t < 140.0F) {
                f = 1.0F - 0.45F * cl(t / 50.0F);
            } else {
                f = Mth.lerp(cl((t - 140.0F) / 30.0F), 0.55F, 1.0F) + 0.25F * cl(1.0F - (t - 140.0F) / 12.0F);
            }
        } else if (st == SovereignEntity.ST_FINAL) {
            f = 1.0F - 0.5F * cl((t - 150.0F) / 150.0F);
        }
        event.setFOV(event.getFOV() * f);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float a = Mth.lerp((float) event.getPartialTick(), spacePrev, space);
        if (a <= 0.005F) {
            return;
        }
        event.setRed(Mth.lerp(a, event.getRed(), 0.0F));
        event.setGreen(Mth.lerp(a, event.getGreen(), 0.0F));
        event.setBlue(Mth.lerp(a, event.getBlue(), 0.02F));
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!bossCutscene()) {
            return;
        }
        int st = boss.getState();
        if ((st == SovereignEntity.ST_WORLD_END && boss.getStateTick() < 150) || st == SovereignEntity.ST_FINAL) {
            Input in = event.getInput();
            in.leftImpulse = 0.0F;
            in.forwardImpulse = 0.0F;
            in.jumping = false;
            in.shiftKeyDown = false;
        }
    }

    // ------------------------------------------------------------- space sky

    private static void quad(BufferBuilder b, Matrix4f m, float[] v, float r, float g, float bl, float a) {
        for (int i = 0; i < 4; i++) {
            b.vertex(m, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).color(r, g, bl, a).endVertex();
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float a = Mth.lerp(event.getPartialTick(), spacePrev, space);
        if (a <= 0.005F || mc.level == null) {
            return;
        }
        Matrix4f m = event.getPoseStack().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder b = tess.getBuilder();

        float d = 100.0F;
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        quad(b, m, new float[] {-d, -d, -d, d, -d, -d, d, d, -d, -d, d, -d}, 0.01F, 0.0F, 0.03F, a);
        quad(b, m, new float[] {-d, -d, d, -d, d, d, d, d, d, d, -d, d}, 0.01F, 0.0F, 0.03F, a);
        quad(b, m, new float[] {-d, -d, -d, -d, d, -d, -d, d, d, -d, -d, d}, 0.01F, 0.0F, 0.03F, a);
        quad(b, m, new float[] {d, -d, -d, d, -d, d, d, d, d, d, d, -d}, 0.01F, 0.0F, 0.03F, a);
        quad(b, m, new float[] {-d, d, -d, d, d, -d, d, d, d, -d, d, d}, 0.01F, 0.0F, 0.03F, a);
        quad(b, m, new float[] {-d, -d, -d, -d, -d, d, d, -d, d, d, -d, -d}, 0.0F, 0.0F, 0.02F, a);
        BufferUploader.drawWithShader(b.end());

        float time = mc.level.getGameTime() + event.getPartialTick();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < STAR_COUNT; i++) {
            float dx = STARS[i * 5];
            float dy = STARS[i * 5 + 1];
            float dz = STARS[i * 5 + 2];
            float size = STARS[i * 5 + 3];
            float br = STARS[i * 5 + 4] * (0.65F + 0.35F * Mth.sin(time * 0.1F + i));
            float px = dx * 90.0F;
            float py = dy * 90.0F;
            float pz = dz * 90.0F;
            float ux = 0.0F;
            float uy = 1.0F;
            float uz = 0.0F;
            if (Math.abs(dy) > 0.95F) {
                ux = 1.0F;
                uy = 0.0F;
            }
            float t1x = dy * uz - dz * uy;
            float t1y = dz * ux - dx * uz;
            float t1z = dx * uy - dy * ux;
            float l = Mth.sqrt(t1x * t1x + t1y * t1y + t1z * t1z);
            t1x = t1x / l * size;
            t1y = t1y / l * size;
            t1z = t1z / l * size;
            float t2x = (dy * t1z - dz * t1y);
            float t2y = (dz * t1x - dx * t1z);
            float t2z = (dx * t1y - dy * t1x);
            quad(b, m, new float[] {
                    px - t1x - t2x, py - t1y - t2y, pz - t1z - t2z,
                    px + t1x - t2x, py + t1y - t2y, pz + t1z - t2z,
                    px + t1x + t2x, py + t1y + t2y, pz + t1z + t2z,
                    px - t1x + t2x, py - t1y + t2y, pz - t1z + t2z}, 1.0F, 1.0F, 1.0F, a * br);
        }
        BufferUploader.drawWithShader(b.end());

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    // ------------------------------------------------------------------- GUI

    private static void drawCentered(GuiGraphics g, Font font, String s, float cx, float cy, float scale, int argb) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 0.0F);
        ps.scale(scale, scale, 1.0F);
        g.drawString(font, s, -font.width(s) / 2, -font.lineHeight / 2, argb, false);
        ps.popPose();
    }

    private static void bigText(GuiGraphics g, Font font, String s, float cx, float cy, float scale, int rgb, float alpha, float glitch) {
        int a = (int) (cl(alpha) * 255.0F);
        if (a < 6) {
            return;
        }
        if (glitch > 0.0F) {
            drawCentered(g, font, s, cx + (RNG.nextFloat() - 0.5F) * 18.0F * glitch, cy + (RNG.nextFloat() - 0.5F) * 8.0F * glitch, scale, ((a / 2) << 24) | 0xFF2020);
            drawCentered(g, font, s, cx + (RNG.nextFloat() - 0.5F) * 18.0F * glitch, cy + (RNG.nextFloat() - 0.5F) * 8.0F * glitch, scale, ((a / 2) << 24) | 0x20FFFF);
        }
        drawCentered(g, font, s, cx, cy, scale, (a << 24) | (rgb & 0xFFFFFF));
    }

    private static String glitchify(String s, float amount) {
        String pool = "#@%&$?!/|<>=+*";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != ' ' && RNG.nextFloat() < amount) {
                sb.append(pool.charAt(RNG.nextInt(pool.length())));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String typed(String s, float t, float start, float speed) {
        int n = Mth.clamp((int) ((t - start) / speed) + 1, 0, s.length());
        return s.substring(0, n);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth();
        int h = g.guiHeight();
        float pt = event.getPartialTick();
        Font font = mc.font;
        if (bossCutscene()) {
            int st = boss.getState();
            float t = boss.getStateTick() + pt;
            float bars = (st == SovereignEntity.ST_P2_AWAKEN) ? cl((70.0F - t) / 20.0F) : 1.0F;
            drawBars(g, w, h, bars);
            if (st == SovereignEntity.ST_P1_DEATH) {
                drawP1(g, font, w, h, t);
            } else if (st == SovereignEntity.ST_P2_AWAKEN) {
                if (t < 40.0F) {
                    g.fill(0, 0, w, h, argb(1.0F - t / 40.0F, 0xFFFFFF));
                }
            } else if (st == SovereignEntity.ST_WORLD_END) {
                drawWorldEnd(g, font, w, h, t);
            } else {
                drawFinal(g, font, w, h, t);
            }
        } else if (skill != null) {
            float t = skillTime(pt);
            if (t < skill.getIntroLen()) {
                drawBars(g, w, h, cl(t / 10.0F) * cl((skill.getIntroLen() - t) / 10.0F));
                if (skill instanceof DragonEntity) {
                    bigText(g, font, typed("HEAVENLY DRAGON", t, 8.0F, 1.5F), w / 2.0F, h * 0.5F, 3.0F, 0xFFD966, cl((t - 8.0F) / 8.0F) * cl((70.0F - t) / 8.0F), 0.0F);
                } else {
                    bigText(g, font, typed("SINGULARITY", t, 20.0F, 2.0F), w / 2.0F, h * 0.5F, 3.0F, 0xFFFFFF, cl((t - 20.0F) / 8.0F) * cl((100.0F - t) / 10.0F), 0.3F);
                }
            }
        }
    }

    private static void drawBars(GuiGraphics g, int w, int h, float amount) {
        if (amount <= 0.0F) {
            return;
        }
        int bh = (int) (h * 0.12F * amount);
        g.fill(0, 0, w, bh, 0xFF000000);
        g.fill(0, h - bh, w, h, 0xFF000000);
    }

    private static void drawP1(GuiGraphics g, Font font, int w, int h, float t) {
        float cx = w / 2.0F;
        float cy = h * 0.5F;
        if (t >= 100.0F && t < 172.0F) {
            float a = cl((t - 100.0F) / 10.0F) * cl((172.0F - t) / 8.0F);
            bigText(g, font, typed("IS DEATH??", t, 100.0F, 3.0F), cx, cy, 4.0F, 0xFFFFFF, a, 0.0F);
        }
        if (t >= 172.0F && t < 250.0F) {
            float k = t - 172.0F;
            int rgb = ((int) (t * 1.5F)) % 2 == 0 ? 0xFF1A1A : 0xFFFFFF;
            bigText(g, font, "NO!!!!", cx, cy, 5.0F + k * 0.04F, rgb, cl((250.0F - t) / 10.0F), 1.0F);
            for (int i = 0; i < 6; i++) {
                int y = RNG.nextInt(h);
                g.fill(0, y, w, y + 1 + RNG.nextInt(3), argb(0.25F, RNG.nextBoolean() ? 0xFF0000 : 0xFFFFFF));
            }
        }
        if (t >= 244.0F) {
            g.fill(0, 0, w, h, argb((t - 244.0F) / 6.0F, 0xFFFFFF));
        }
    }

    private static void drawWorldEnd(GuiGraphics g, Font font, int w, int h, float t) {
        float cx = w / 2.0F;
        if (t >= 6.0F && t < 100.0F) {
            bigText(g, font, typed("THE WORLD IS END", t, 6.0F, 2.5F), cx, h * 0.78F, 3.0F, 0xFFFFFF, cl((100.0F - t) / 12.0F), t > 80.0F ? 0.5F : 0.0F);
        }
        if (t >= 140.0F && t < 190.0F) {
            g.fill(0, 0, w, h, argb(1.0F - (t - 140.0F) / 35.0F, 0xFFFFFF));
            drawCentered(g, font, "> /difficulty peaceful", 90.0F, h * 0.16F, 1.0F, 0xFF55FF55);
            if (t > 148.0F) {
                drawCentered(g, font, "> /kill @e", 60.0F, h * 0.16F + 12.0F, 1.0F, 0xFF55FF55);
            }
            if (t > 176.0F) {
                drawCentered(g, font, "> /difficulty hard", 80.0F, h * 0.16F + 24.0F, 1.0F, 0xFF55FF55);
            }
        }
    }

    private static void drawFinal(GuiGraphics g, Font font, int w, int h, float t) {
        float cx = w / 2.0F;
        float cy = h * 0.5F;
        float blackA = cl((t - 140.0F) / 60.0F);
        if (blackA > 0.0F) {
            g.fill(0, 0, w, h, argb(blackA, 0x000000));
        }
        if (t >= 150.0F) {
            drawStarfield(g, w, h, t - 150.0F, cl((t - 150.0F) / 40.0F));
        }
        if (t >= 215.0F) {
            drawEye(g, (int) cx, (int) cy, (int) (w * 0.30F), (int) (h * 0.22F), ease((t - 215.0F) / 80.0F), t);
        }
        if (t >= 10.0F && t < 70.0F) {
            bigText(g, font, "OH NO", cx, cy, 5.0F, 0xFFFFFF, cl((t - 10.0F) / 6.0F) * cl((70.0F - t) / 8.0F), 0.4F);
        }
        if (t >= 70.0F && t < 150.0F) {
            bigText(g, font, "THE END IS COMING", cx, cy, 3.6F + 0.2F * Mth.sin(t * 0.4F), 0xFF2020,
                    cl((t - 70.0F) / 8.0F) * cl((150.0F - t) / 10.0F), 0.6F);
        }
        if (t >= 300.0F) {
            String word;
            if (t < 345.0F) {
                word = "CONTINUE";
            } else if (t < 385.0F) {
                word = RNG.nextFloat() < (385.0F - t) / 40.0F ? "CONTINUE" : "END";
            } else {
                word = "END";
            }
            if (t > 340.0F && t < 352.0F) {
                word = glitchify(word, 0.7F);
            }
            boolean err = t > 340.0F;
            bigText(g, font, "TO BE " + word, cx, h * 0.84F, 3.0F, err ? 0xFF2020 : 0xFFFFFF, cl((t - 300.0F) / 10.0F), err ? 1.0F : 0.0F);
        }
    }

    private static void drawStarfield(GuiGraphics g, int w, int h, float t, float alpha) {
        Random r = new Random(4242L);
        int cx = w / 2;
        int cy = h / 2;
        float maxR = w * 0.7F;
        for (int i = 0; i < 260; i++) {
            float ang = r.nextFloat() * 6.2831855F;
            float base = (float) Math.pow(r.nextFloat(), 1.4D) * maxR;
            float rr = (base * (1.0F + t * 0.02F)) % maxR;
            int x = cx + (int) (Mth.cos(ang) * rr);
            int y = cy + (int) (Mth.sin(ang) * rr * 0.62F);
            int size = 1 + (int) (rr / (w * 0.2F));
            g.fill(x, y, x + size, y + size, argb(alpha * cl(rr / (w * 0.15F)), 0xFFFFFF));
        }
    }

    private static void drawEye(GuiGraphics g, int cx, int cy, int rw, int rh, float open, float t) {
        if (open <= 0.02F) {
            return;
        }
        int step = 3;
        float iris = rh * 0.95F;
        float pw = iris * 0.16F * (1.0F + 0.15F * Mth.sin(t * 0.2F));
        for (int x = -rw; x < rw; x += step) {
            float nx = x / (float) rw;
            float lid = (float) Math.pow(Math.max(0.0F, 1.0F - nx * nx), 0.75D) * rh * open;
            if (lid < 1.0F) {
                continue;
            }
            int top = cy - (int) lid;
            int bot = cy + (int) lid;
            g.fill(cx + x, top - 6, cx + x + step, bot + 6, 0x2AFF2020);
            g.fill(cx + x, top, cx + x + step, bot, 0xFF1A0006);
            float ih = (float) Math.sqrt(Math.max(0.0F, iris * iris - (float) x * x));
            float vh = Math.min(ih, lid);
            if (vh > 0.0F) {
                float f = Math.min(1.0F, Math.abs(x) / iris);
                int col = 0xFF000000 | (255 << 16) | (((int) (180.0F * (1.0F - f)) + 30) << 8) | 20;
                g.fill(cx + x, cy - (int) vh, cx + x + step, cy + (int) vh, col);
            }
            if (Math.abs(x) < pw) {
                int ph = (int) Math.min(lid, iris);
                g.fill(cx + x, cy - ph, cx + x + step, cy + ph, 0xFF000000);
            }
        }
    }
}
