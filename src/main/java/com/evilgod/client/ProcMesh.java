package com.evilgod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/**
 * รูปทรง 3 มิติที่สร้างจากโค้ด เก็บเป็นสามเหลี่ยม แต่ละจุดมี x, y, z, u, v
 * วาดผ่าน VertexConsumer ของ Minecraft ไม่ใช้ไฟล์โมเดลและไม่ใช้ particle
 */
public final class ProcMesh {
    /** ค่าแสงเต็มที่ ทำให้วัตถุดูเรืองแสง */
    public static final int FULL_BRIGHT = 0xF000F0;

    private final List<float[]> tris = new ArrayList<>();

    public static float[] pt(float x, float y, float z) {
        return new float[]{x, y, z, 0F, 0F};
    }

    public static float[] pt(float x, float y, float z, float u, float v) {
        return new float[]{x, y, z, u, v};
    }

    public ProcMesh tri(float[] a, float[] b, float[] c) {
        float[] t = new float[15];
        System.arraycopy(a, 0, t, 0, 5);
        System.arraycopy(b, 0, t, 5, 5);
        System.arraycopy(c, 0, t, 10, 5);
        tris.add(t);
        return this;
    }

    public ProcMesh quad(float[] a, float[] b, float[] c, float[] d) {
        return tri(a, b, c).tri(a, c, d);
    }

    public ProcMesh append(ProcMesh other) {
        tris.addAll(other.tris);
        return this;
    }

    /** วาดลงในท่าปัจจุบันของ PoseStack */
    public void draw(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        Matrix4f pose = ps.last().pose();
        Matrix3f normal = ps.last().normal();
        int cr = toByte(r), cg = toByte(g), cb = toByte(b), ca = toByte(a);
        for (float[] t : tris) {
            float e1x = t[5] - t[0], e1y = t[6] - t[1], e1z = t[7] - t[2];
            float e2x = t[10] - t[0], e2y = t[11] - t[1], e2z = t[12] - t[2];
            Vector3f n = normal.transform(new Vector3f(
                    e1y * e2z - e1z * e2y, e1z * e2x - e1x * e2z, e1x * e2y - e1y * e2x));
            if (n.lengthSquared() > 1e-10F) {
                n.normalize();
            }
            for (int k = 0; k < 3; k++) {
                int o = k * 5;
                Vector4f p = pose.transform(new Vector4f(t[o], t[o + 1], t[o + 2], 1F));
                vc.vertex(p.x, p.y, p.z).color(cr, cg, cb, ca).uv(t[o + 3], t[o + 4])
                        .overlayCoords(overlay).uv2(light).normal(n.x, n.y, n.z).endVertex();
            }
        }
    }

    private static int toByte(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255F)));
    }

    // ---------- รูปทรงพื้นฐาน ----------

    /** ท่อหรือกรวยเรียว จาก p0 (รัศมี r0) ไป p1 (รัศมี r1) */
    public static ProcMesh tube(float[] p0, float[] p1, float r0, float r1, int seg) {
        ProcMesh m = new ProcMesh();
        float ax = p1[0] - p0[0], ay = p1[1] - p0[1], az = p1[2] - p0[2];
        float len = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        if (len < 1e-6F) {
            return m;
        }
        ax /= len;
        ay /= len;
        az /= len;
        float[] n1 = Math.abs(ax) < 0.9F ? cross(ax, ay, az, 1F, 0F, 0F) : cross(ax, ay, az, 0F, 1F, 0F);
        normalize(n1);
        float[] n2 = cross(ax, ay, az, n1[0], n1[1], n1[2]);
        normalize(n2);
        for (int i = 0; i < seg; i++) {
            float u0 = i / (float) seg, u1 = (i + 1) / (float) seg;
            float a0 = (float) (2 * Math.PI * u0), a1 = (float) (2 * Math.PI * u1);
            m.quad(ring(p0, n1, n2, r0, a0, 0F, u0), ring(p1, n1, n2, r1, a0, 1F, u0),
                    ring(p1, n1, n2, r1, a1, 1F, u1), ring(p0, n1, n2, r0, a1, 0F, u1));
        }
        return m;
    }

    /** ทรงรี (ลำตัว หัว มือ) */
    public static ProcMesh ellipsoid(float cx, float cy, float cz, float rx, float ry, float rz, int rings, int seg) {
        ProcMesh m = new ProcMesh();
        for (int i = 0; i < rings; i++) {
            float ph0 = (float) (Math.PI * i / rings), ph1 = (float) (Math.PI * (i + 1) / rings);
            for (int j = 0; j < seg; j++) {
                float th0 = (float) (2 * Math.PI * j / seg), th1 = (float) (2 * Math.PI * (j + 1) / seg);
                m.quad(sph(cx, cy, cz, rx, ry, rz, ph0, th0), sph(cx, cy, cz, rx, ry, rz, ph0, th1),
                        sph(cx, cy, cz, rx, ry, rz, ph1, th1), sph(cx, cy, cz, rx, ry, rz, ph1, th0));
            }
        }
        return m;
    }

    /** วงแหวนแนวนอนรอบแกน Y (ใช้เป็นฮาโล) */
    public static ProcMesh torus(float bigR, float smallR, int ms, int ns) {
        ProcMesh m = new ProcMesh();
        for (int i = 0; i < ms; i++) {
            for (int j = 0; j < ns; j++) {
                m.quad(torusPt(bigR, smallR, i, j, ms, ns), torusPt(bigR, smallR, i + 1, j, ms, ns),
                        torusPt(bigR, smallR, i + 1, j + 1, ms, ns), torusPt(bigR, smallR, i, j + 1, ms, ns));
            }
        }
        return m;
    }

    /**
     * ปีกแบบมีเยื่อและก้านปีก คืนค่า [เยื่อ, ก้าน]
     * span = ความยาวปีก (บล็อก), feathers = จำนวนขนที่ขอบท้าย, flap = มุมกระพือ (บวก = ยกขึ้น),
     * fan = มุมกางรอบแกนดิ่ง, root = จุดรากปีก, left = ปีกซ้าย, yDown = แกน Y ชี้ลง (ใช้กับโมเดลผู้เล่น)
     */
    public static ProcMesh[] wing(float span, int feathers, float flap, float fan, float[] root,
                                  boolean left, boolean yDown, int nu, int nv) {
        float[][][] p = new float[nu + 1][nv + 1][];
        float sx = left ? -1F : 1F;
        float cf = (float) Math.cos(fan), sf = (float) Math.sin(fan);
        for (int i = 0; i <= nu; i++) {
            float u = i / (float) nu;
            float chord = span * (0.55F * (float) Math.pow(1F - u, 0.8) + 0.07F);
            float zc = span * 0.14F * u;
            float sc = (float) Math.pow((Math.sin(2 * Math.PI * feathers * u) + 1) * 0.5, 2);
            for (int j = 0; j <= nv; j++) {
                float v = j / (float) nv;
                float x = span * u;
                float z = zc + (v - 0.5F) * chord * (1F + 0.3F * (float) Math.pow(v, 4) * sc);
                float y = span * 0.05F * (float) Math.sin(Math.PI * v) * (1F - 0.5F * u) - span * 0.07F * v * u;
                float a = flap - 0.35F * u;
                float xr = x * (float) Math.cos(a) - y * (float) Math.sin(a);
                float yr = x * (float) Math.sin(a) + y * (float) Math.cos(a);
                float xf = xr * cf + z * sf;
                float zf = -xr * sf + z * cf;
                p[i][j] = new float[]{
                        root[0] + sx * xf,
                        yDown ? root[1] - yr : root[1] + yr,
                        root[2] + zf, u, v};
            }
        }

        float rad = span * 0.03F;
        ProcMesh membrane = new ProcMesh();
        ProcMesh arm = new ProcMesh();
        for (int i = 0; i < nu; i++) {
            arm.append(tube(p[i][0], p[i + 1][0], rad, rad * 0.6F, 5));
        }
        for (int j : new int[]{nv / 3, 2 * nv / 3}) {
            for (int i = 0; i < nu; i++) {
                arm.append(tube(p[i][j], p[i + 1][j], rad * 0.45F, rad * 0.35F, 4));
            }
        }
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                membrane.quad(p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1]);
            }
        }
        return new ProcMesh[]{membrane, arm};
    }

    /** ดาบใบเดียว: ปลายแหลม ใบเรียว โค้งเล็กน้อยตามด้านข้าง (side = +1 หรือ -1) */
    public static ProcMesh blade(float side) {
        ProcMesh m = new ProcMesh();
        int n = 12;
        float[][] right = new float[n + 1][], front = new float[n + 1][];
        float[][] left = new float[n + 1][], back = new float[n + 1][];
        for (int i = 0; i <= n; i++) {
            float s = i / (float) n;
            float y = 0.24F + 0.76F * s;
            float cx = side * 0.05F * s * s;
            float w = 0.065F * (1F - 0.7F * s);
            float t = 0.014F * (1F - 0.5F * s);
            right[i] = pt(cx + w, y, 0F, s, 0F);
            front[i] = pt(cx, y, t, s, 0.5F);
            left[i] = pt(cx - w, y, 0F, s, 1F);
            back[i] = pt(cx, y, -t, s, 0.5F);
        }
        for (int i = 0; i < n; i++) {
            m.quad(right[i], front[i], front[i + 1], right[i + 1]);
            m.quad(front[i], left[i], left[i + 1], front[i + 1]);
            m.quad(left[i], back[i], back[i + 1], left[i + 1]);
            m.quad(back[i], right[i], right[i + 1], back[i + 1]);
        }
        float[] tip = pt(side * 0.05F, 1.04F, 0F, 1F, 0.5F);
        m.tri(right[n], front[n], tip).tri(front[n], left[n], tip)
                .tri(left[n], back[n], tip).tri(back[n], right[n], tip);
        return m;
    }

    /** ด้ามและการ์ดโค้ง (ใช้ร่วมกันทั้งสองเล่ม) */
    public static ProcMesh hilt() {
        ProcMesh m = new ProcMesh();
        int g = 6;
        float[] prev = null;
        for (int k = 0; k <= g; k++) {
            float x = -0.11F + 0.22F * k / g;
            float[] cur = pt(x, 0.22F + 0.03F * (float) Math.sin(Math.PI * k / g), 0F);
            if (prev != null) {
                m.append(tube(prev, cur, 0.018F, 0.018F, 6));
            }
            prev = cur;
        }
        m.append(tube(pt(0F, 0.22F, 0F), pt(0F, 0.06F, 0F), 0.02F, 0.022F, 8));
        m.append(ellipsoid(0F, 0.045F, 0F, 0.03F, 0.035F, 0.03F, 5, 8));
        return m;
    }

    // ---------- ตัวช่วยภายใน ----------

    private static float[] cross(float ax, float ay, float az, float bx, float by, float bz) {
        return new float[]{ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx};
    }

    private static void normalize(float[] v) {
        float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l > 1e-8F) {
            v[0] /= l;
            v[1] /= l;
            v[2] /= l;
        }
    }

    private static float[] ring(float[] c, float[] n1, float[] n2, float r, float a, float v, float u) {
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        return new float[]{
                c[0] + r * (ca * n1[0] + sa * n2[0]),
                c[1] + r * (ca * n1[1] + sa * n2[1]),
                c[2] + r * (ca * n1[2] + sa * n2[2]),
                u, v};
    }

    private static float[] sph(float cx, float cy, float cz, float rx, float ry, float rz, float phi, float th) {
        float sp = (float) Math.sin(phi);
        return pt(cx + rx * sp * (float) Math.cos(th),
                cy + ry * (float) Math.cos(phi),
                cz + rz * sp * (float) Math.sin(th),
                th / (float) (2 * Math.PI), phi / (float) Math.PI);
    }

    private static float[] torusPt(float bigR, float smallR, int i, int j, int ms, int ns) {
        float th = (float) (2 * Math.PI * i / ms), ph = (float) (2 * Math.PI * j / ns);
        float rr = bigR + smallR * (float) Math.cos(ph);
        return pt(rr * (float) Math.cos(th), smallR * (float) Math.sin(ph), rr * (float) Math.sin(th),
                i / (float) ms, j / (float) ns);
    }
}
