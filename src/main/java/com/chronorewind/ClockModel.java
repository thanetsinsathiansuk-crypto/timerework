package com.chronorewind;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** โมเดลนาฬิกา 3D สร้างจากโค้ดทั้งหมด ไม่ใช้โมเดลหรือเท็กซ์เจอร์ของเกม */
public class ClockModel {
    private static final String[] ROMAN =
            {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
    private static final int GOLD = 0xFFC24A, CYAN = 0x4AD8FF, WHITE = 0xE8F6FF, VIOLET = 0x9A6CFF;

    static void draw(Matrix4f m, VertexConsumer vc, float time) {
        float pulse = 0.85f + 0.15f * (float) Math.sin(time * 0.15f);
        // วงแหวนนอกแบบแบ่งท่อน และวงใน
        for (int i = 0; i < 24; i++) arc(m, vc, i * 15 + 1, i * 15 + 14, 2.85f, 3.1f, 0.10f, GOLD, pulse);
        for (int i = 0; i < 48; i++) arc(m, vc, i * 7.5f, i * 7.5f + 7.5f, 2.2f, 2.25f, 0.05f, CYAN, pulse);
        // ขีดบอกนาที
        for (int i = 0; i < 60; i++) {
            float a = i * 6;
            radial(m, vc, a, i % 5 == 0 ? 2.62f : 2.72f, 2.82f, i % 5 == 0 ? 0.035f : 0.015f, 0, 0.09f, WHITE, pulse);
        }
        for (int h = 0; h < 12; h++) numeral(m, vc, ROMAN[h], h * 30, pulse);
        // เฟือง 2 ชั้น หมุนสวนกัน
        gear(m, vc, -time * 1.5f, 1.45f, 16, CYAN, pulse);
        gear(m, vc, time * 2.5f, 0.85f, 10, VIOLET, pulse);
        // เข็มชั่วโมง นาที วินาที (หมุนย้อนกลับ)
        radial(m, vc, -time * 0.25f, -0.25f, 1.35f, 0.07f, 0.11f, 0.16f, GOLD, 1);
        radial(m, vc, -time * 1.5f, -0.3f, 1.95f, 0.045f, 0.17f, 0.21f, WHITE, 1);
        radial(m, vc, -time * 9f, -0.45f, 2.45f, 0.018f, 0.22f, 0.25f, CYAN, 1);
        arc(m, vc, 0, 360, 0, 0.12f, 0.27f, GOLD, 1);
        // ละอองเวลาลอยขึ้น
        for (int i = 0; i < 20; i++) {
            float phase = (time * 0.02f + i * 0.137f) % 1f;
            float a = i * 137.5f + time;
            float r = 0.8f + (i % 7) * 0.33f;
            radial(m, vc, a, r, r + 0.04f, 0.02f, phase * 1.2f, phase * 1.2f + 0.04f, CYAN, 1 - phase);
        }
    }

    private static void gear(Matrix4f m, VertexConsumer vc, float rot, float r, int teeth, int color, float pulse) {
        float step = 360f / teeth;
        for (int i = 0; i < teeth; i++) {
            float a = rot + i * step;
            arc(m, vc, a, a + step, r - 0.12f, r, 0.07f, color, pulse * 0.7f);
            arc(m, vc, a, a + step * 0.5f, r, r + 0.14f, 0.07f, color, pulse * 0.7f);
            if (i % (teeth / 4) == 0) radial(m, vc, a, 0.15f, r - 0.1f, 0.03f, 0, 0.05f, color, pulse * 0.5f);
        }
    }

    // มุมเป็นองศา: 0 = ทิศเหนือ, เพิ่มตามเข็มนาฬิกา
    private static Vec3 polar(float deg, float r, float side, float y) {
        double a = Math.toRadians(deg);
        return new Vec3(Math.sin(a) * r + Math.cos(a) * side, y, -Math.cos(a) * r + Math.sin(a) * side);
    }

    private static void arc(Matrix4f m, VertexConsumer vc, float a0, float a1, float r0, float r1,
                            float h, int color, float alpha) {
        int parts = Math.max(1, (int) Math.ceil((a1 - a0) / 15f));
        float step = (a1 - a0) / parts;
        for (int i = 0; i < parts; i++) {
            float x = a0 + i * step, y = x + step;
            prism(m, vc, polar(x, r0, 0, 0), polar(x, r1, 0, 0), polar(y, r1, 0, 0), polar(y, r0, 0, 0),
                    h, color, alpha);
        }
    }

    private static void radial(Matrix4f m, VertexConsumer vc, float deg, float r0, float r1, float w,
                               float y0, float y1, int color, float alpha) {
        prism(m, vc, polar(deg, r0, -w, y0), polar(deg, r1, -w, y0), polar(deg, r1, w, y0), polar(deg, r0, w, y0),
                y1 - y0, color, alpha);
    }

    private static void numeral(Matrix4f m, VertexConsumer vc, String text, float deg, float pulse) {
        float x = -(text.length() - 1) * 0.055f;
        for (char c : text.toCharArray()) {
            if (c == 'I') {
                stroke(m, vc, deg, x, 2.34f, x, 2.56f, pulse);
            } else if (c == 'V') {
                stroke(m, vc, deg, x - 0.05f, 2.56f, x, 2.34f, pulse);
                stroke(m, vc, deg, x, 2.34f, x + 0.05f, 2.56f, pulse);
            } else {
                stroke(m, vc, deg, x - 0.05f, 2.34f, x + 0.05f, 2.56f, pulse);
                stroke(m, vc, deg, x + 0.05f, 2.34f, x - 0.05f, 2.56f, pulse);
            }
            x += 0.11f;
        }
    }

    private static void stroke(Matrix4f m, VertexConsumer vc, float deg, float s0, float r0,
                               float s1, float r1, float pulse) {
        float ds = s1 - s0, dr = r1 - r0;
        float len = (float) Math.sqrt(ds * ds + dr * dr);
        float ns = -dr / len * 0.014f, nr = ds / len * 0.014f;
        prism(m, vc, polar(deg, r0 + nr, s0 + ns, 0), polar(deg, r1 + nr, s1 + ns, 0),
                polar(deg, r1 - nr, s1 - ns, 0), polar(deg, r0 - nr, s0 - ns, 0), 0.12f, GOLD, pulse);
    }

    private static void prism(Matrix4f m, VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                              float h, int color, float alpha) {
        int r = color >> 16 & 255, g = color >> 8 & 255, bl = color & 255;
        int top = (int) (190 * alpha), side = (int) (100 * alpha);
        Vec3 up = new Vec3(0, h, 0);
        Vec3 e = a.add(up), f = b.add(up), i = c.add(up), j = d.add(up);
        quad(m, vc, top, r, g, bl, e, f, i, j);
        quad(m, vc, side, r, g, bl, a, b, f, e);
        quad(m, vc, side, r, g, bl, b, c, i, f);
        quad(m, vc, side, r, g, bl, c, d, j, i);
        quad(m, vc, side, r, g, bl, d, a, e, j);
    }

    // วาดสองด้าน เพื่อไม่ให้หน้าหายจาก culling
    static void quad(Matrix4f m, VertexConsumer vc, int alpha, int r, int g, int b, Vec3... v) {
        for (int i = 0; i < 4; i++) vertex(m, vc, v[i], r, g, b, alpha);
        for (int i = 3; i >= 0; i--) vertex(m, vc, v[i], r, g, b, alpha);
    }

    private static void vertex(Matrix4f m, VertexConsumer vc, Vec3 v, int r, int g, int b, int a) {
        vc.vertex(m, (float) v.x, (float) v.y, (float) v.z).color(r, g, b, a).endVertex();
    }
}
