package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.EygarsElderGuardian;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;

/**
 * The dead Elder Guardian's skin, repainted on the CPU (ordinary cut-out rendering, like the Wither's): first its
 * colours pale; then it dissolves texel by texel in a precomputed order (elder_guardian_dissolve_order.png, from
 * g2/dissolve_tex.py: fin and tail tips first, the arms, the body, the head) behind a pale turquoise front; the
 * eye's texels (order 255) stay to the end, dimming, flare once and go out.
 */
public final class GuardianDissolveTexture {
    private static final ResourceLocation ID = EygarsElderGuardian.id("dynamic/guardian_dissolve");
    private static final ResourceLocation SKIN = EygarsElderGuardian.id("textures/entity/elder_guardian.png");
    private static final ResourceLocation ORDER = EygarsElderGuardian.id("textures/entity/elder_guardian_dissolve_order.png");
    private static final int STEPS = 120;

    private static int w, h;
    private static int[] skin;
    private static byte[] order;
    private static DynamicTexture tex;
    private static int lastKey = -1;
    private static boolean failed;

    private GuardianDissolveTexture() {}

    private static NativeImage read(ResourceLocation id) throws Exception {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(id)) {
            return NativeImage.read(in);
        }
    }

    private static boolean ensure() {
        if (tex != null) return true;
        if (failed) return false;
        try (NativeImage s = read(SKIN); NativeImage o = read(ORDER)) {
            w = s.getWidth(); h = s.getHeight();
            if (o.getWidth() != w || o.getHeight() != h) throw new IllegalStateException("dissolve order map does not match the skin");
            skin = new int[w * h]; order = new byte[w * h];
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) {
                    skin[y * w + x] = s.getPixelRGBA(x, y);
                    order[y * w + x] = (byte) (o.getPixelRGBA(x, y) & 0xFF);
                }
            tex = new DynamicTexture(new NativeImage(w, h, false));
            Minecraft.getInstance().getTextureManager().register(ID, tex);
            lastKey = -1;
            return true;
        } catch (Exception ex) {
            failed = true;
            EygarsElderGuardian.LOG.warn("guardian dissolve textures could not be loaded", ex);
            return false;
        }
    }

    /**
     * @param pale 0..1 how far the colours have drained
     * @param p    0..1 dissolve progress (fins first, head last)
     * @param eye  brightness of the eye (1 = alive, 0 = gone; above 1 = the last flare)
     */
    public static ResourceLocation at(float pale, float p, float eye) {
        if (!ensure()) return null;
        int key = Math.round(pale * 20) * 1_000_000 + Math.max(0, Math.min(STEPS, (int) (p * STEPS))) * 1000 + Math.max(0, Math.min(999, Math.round(eye * 40)));
        if (key != lastKey) {
            lastKey = key;
            paint(Math.round(pale * 20) / 20f, Math.max(0, Math.min(STEPS, (int) (p * STEPS))) / (float) STEPS, Math.round(eye * 40) / 40f);
            tex.upload();
        }
        return ID;
    }

    private static int abgr(int r, int g, int b, int a) { return (a << 24) | (b << 16) | (g << 8) | r; }

    private static void paint(float pale, float p, float eye) {
        NativeImage img = tex.getPixels();
        if (img == null) return;
        float a = p * 260f, rim = 10f;
        // drained colours: towards a pale grey-green (the life leaves the skin)
        float pr = 0.30f * pale;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                int c = skin[i];
                int o = order[i] & 0xFF;
                int r = c & 0xFF, g = (c >> 8) & 0xFF, b = (c >> 16) & 0xFF;
                int out;
                if ((c >>> 24) == 0 || o == 0) {
                    out = 0;
                } else if (o == 255) {
                    // the eye: dims with the life in it, one last flare, then gone
                    if (eye <= 0.02f) out = 0;
                    else {
                        float k = Math.min(1.6f, eye);
                        float add = Math.max(0f, k - 1f);
                        out = abgr(Math.min(255, (int) (r * Math.min(1f, k) + 255 * add)), Math.min(255, (int) (g * Math.min(1f, k) + 230 * add)), Math.min(255, (int) (b * Math.min(1f, k) + 160 * add)), 255);
                    }
                } else if (o > a + rim) {
                    out = abgr((int) (r + (200 - r) * pr), (int) (g + (214 - g) * pr), (int) (b + (206 - b) * pr), 255);
                } else if (o > a) {
                    // the dissolving front: pale turquoise, like the glow of a prismarine lantern
                    float k = (o - a) / rim;
                    out = abgr((int) (170 - 60 * k), (int) (245 - 60 * k), (int) (228 - 50 * k), 255);
                } else {
                    out = 0;
                }
                img.setPixelRGBA(x, y, out);
            }
        }
    }
}
