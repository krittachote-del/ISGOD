package com.sovereign.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Tiny geometry helpers (spheres, discs) so powers are real 3D shapes instead of particles. */
public final class Geo {
    private Geo() {
    }

    private static void vert(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z,
                             float nx, float ny, float nz, float r, float g, float b, float a, int light, boolean ent) {
        VertexConsumer c = vc.vertex(m, x, y, z).color(r, g, b, a);
        if (ent) {
            c.uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz);
        }
        c.endVertex();
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, float[] p, float[] nrm,
                             float r, float g, float b, float a, int light, boolean ent) {
        // both windings so it renders regardless of culling
        for (int k = 0; k < 4; k++) {
            vert(vc, m, n, p[k * 3], p[k * 3 + 1], p[k * 3 + 2], nrm[k * 3], nrm[k * 3 + 1], nrm[k * 3 + 2], r, g, b, a, light, ent);
        }
        for (int k = 3; k >= 0; k--) {
            vert(vc, m, n, p[k * 3], p[k * 3 + 1], p[k * 3 + 2], nrm[k * 3], nrm[k * 3 + 1], nrm[k * 3 + 2], r, g, b, a, light, ent);
        }
    }

    /** ent = true for entity formats (needs uv/overlay/light/normal), false for RenderType.lightning(). */
    public static void sphere(PoseStack ps, VertexConsumer vc, float radius, int rgb, float a, int light, boolean ent, int lat, int lon) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        float cr = ((rgb >> 16) & 255) / 255.0F;
        float cg = ((rgb >> 8) & 255) / 255.0F;
        float cb = (rgb & 255) / 255.0F;
        float[] p = new float[12];
        float[] nr = new float[12];
        for (int i = 0; i < lat; i++) {
            float p0 = (float) Math.PI * i / lat - 1.5707964F;
            float p1 = (float) Math.PI * (i + 1) / lat - 1.5707964F;
            for (int j = 0; j < lon; j++) {
                float t0 = 6.2831855F * j / lon;
                float t1 = 6.2831855F * (j + 1) / lon;
                float[][] pts = {{p0, t0}, {p1, t0}, {p1, t1}, {p0, t1}};
                for (int k = 0; k < 4; k++) {
                    float cp = Mth.cos(pts[k][0]);
                    float nx = cp * Mth.cos(pts[k][1]);
                    float ny = Mth.sin(pts[k][0]);
                    float nz = cp * Mth.sin(pts[k][1]);
                    nr[k * 3] = nx;
                    nr[k * 3 + 1] = ny;
                    nr[k * 3 + 2] = nz;
                    p[k * 3] = nx * radius;
                    p[k * 3 + 1] = ny * radius;
                    p[k * 3 + 2] = nz * radius;
                }
                quad(vc, m, n, p, nr, cr, cg, cb, a, light, ent);
            }
        }
    }

    /** Flat swirling annulus in the XZ plane (position-color format, use with RenderType.lightning()). */
    public static void disc(PoseStack ps, VertexConsumer vc, float inner, float outer, int segs, int rgb, float a, float time) {
        Matrix4f m = ps.last().pose();
        float cr = ((rgb >> 16) & 255) / 255.0F;
        float cg = ((rgb >> 8) & 255) / 255.0F;
        float cb = (rgb & 255) / 255.0F;
        float[] nr = new float[12];
        float[] p = new float[12];
        for (int i = 0; i < segs; i++) {
            float a0 = 6.2831855F * i / segs;
            float a1 = 6.2831855F * (i + 1) / segs;
            float bright = 0.35F + 0.65F * (0.5F + 0.5F * Mth.sin(i * 0.9F - time * 0.35F));
            float[][] pts = {{inner, a0}, {outer, a0}, {outer, a1}, {inner, a1}};
            for (int k = 0; k < 4; k++) {
                p[k * 3] = pts[k][0] * Mth.cos(pts[k][1]);
                p[k * 3 + 1] = 0.0F;
                p[k * 3 + 2] = pts[k][0] * Mth.sin(pts[k][1]);
            }
            quad(vc, m, null, p, nr, cr * bright, cg * bright, cb * bright, a, 0, false);
        }
    }
}
