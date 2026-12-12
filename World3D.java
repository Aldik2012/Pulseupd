package dev.catalman.pulse;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Real 3D visuals drawn in the world (translucent geometry in theme colours):
 * jump rings, hit bubbles, target ring and orbs, block overlay, trails, nimbus and china hat.
 * Purely cosmetic: it only reads state and draws.
 */
public class World3D {
    private static final class Timed {
        final double x, y, z, size;
        final long t;
        Timed(double x, double y, double z, double size, long t) { this.x = x; this.y = y; this.z = z; this.size = size; this.t = t; }
    }

    private static final List<Timed> RINGS = new ArrayList<>();
    private static final List<Timed> BUBBLES = new ArrayList<>();
    private static final List<double[]> TRAIL = new ArrayList<>(); // x, y, z, time

    // per-frame render state
    private static double camX, camY, camZ;
    private static VertexConsumer vc;
    private static Matrix4f mat;

    // ---------------------------------------------------------------- triggers
    public static void jump(double x, double y, double z) {
        RINGS.add(new Timed(x, y, z, 1, System.currentTimeMillis()));
    }

    public static void bubble(Entity e) {
        BUBBLES.add(new Timed(e.getX(), e.getY() + e.getHeight() * 0.5, e.getZ(), e.getWidth(), System.currentTimeMillis()));
        if (BUBBLES.size() > 8) BUBBLES.remove(0);
    }

    /** Called every client tick: records the trail path. */
    public static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        if (ModuleManager.on("Trails")) {
            double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
            double[] last = TRAIL.isEmpty() ? null : TRAIL.get(TRAIL.size() - 1);
            if (last == null || (x - last[0]) * (x - last[0]) + (y - last[1]) * (y - last[1]) + (z - last[2]) * (z - last[2]) > 0.0016) {
                TRAIL.add(new double[] {x, y, z, now});
            }
        }
        while (!TRAIL.isEmpty() && (now - (long) TRAIL.get(0)[3] > 1400 || TRAIL.size() > 60)) TRAIL.remove(0);
    }

    // ---------------------------------------------------------------- colours
    private static int theme(int i) { return ColorUtil.THEMES[ColorUtil.theme][i & 1]; }

    private static int argb(float alpha, int rgb) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255f)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    /** Smooth theme gradient: t in any range, animated by the pulse phase. */
    private static int grad(double t, float alpha) {
        double k = (Math.sin(t) + 1) / 2;
        return argb(alpha, ColorUtil.lerp(theme(0), theme(1), k));
    }

    // ---------------------------------------------------------------- primitives
    private static void v(double x, double y, double z, int color) {
        vc.vertex(mat, (float) (x - camX), (float) (y - camY), (float) (z - camZ)).color(color);
    }

    /** One quad, emitted with both windings so it is visible from both sides. */
    private static void quad(double x1, double y1, double z1, int c1, double x2, double y2, double z2, int c2,
                             double x3, double y3, double z3, int c3, double x4, double y4, double z4, int c4) {
        v(x1, y1, z1, c1); v(x2, y2, z2, c2); v(x3, y3, z3, c3); v(x4, y4, z4, c4);
        v(x4, y4, z4, c4); v(x3, y3, z3, c3); v(x2, y2, z2, c2); v(x1, y1, z1, c1);
    }

    /** Flat ring in the XZ plane with an animated colour gradient around it. */
    private static void ring(double cx, double cy, double cz, double rIn, double rOut, int seg, float alpha, double phase) {
        for (int i = 0; i < seg; i++) {
            double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
            int c0 = grad(a0 * 2 + phase, alpha), c1 = grad(a1 * 2 + phase, alpha);
            quad(cx + Math.cos(a0) * rIn, cy, cz + Math.sin(a0) * rIn, c0,
                 cx + Math.cos(a0) * rOut, cy, cz + Math.sin(a0) * rOut, c0,
                 cx + Math.cos(a1) * rOut, cy, cz + Math.sin(a1) * rOut, c1,
                 cx + Math.cos(a1) * rIn, cy, cz + Math.sin(a1) * rIn, c1);
        }
    }

    private static void sphere(double cx, double cy, double cz, double r, int lat, int lon, float alpha, double phase) {
        for (int i = 0; i < lat; i++) {
            double p0 = -Math.PI / 2 + i * Math.PI / lat, p1 = -Math.PI / 2 + (i + 1) * Math.PI / lat;
            int ca = grad(i * 0.7 + phase, alpha), cb = grad((i + 1) * 0.7 + phase, alpha);
            for (int j = 0; j < lon; j++) {
                double t0 = j * Math.PI * 2 / lon, t1 = (j + 1) * Math.PI * 2 / lon;
                quad(cx + r * Math.cos(p0) * Math.cos(t0), cy + r * Math.sin(p0), cz + r * Math.cos(p0) * Math.sin(t0), ca,
                     cx + r * Math.cos(p0) * Math.cos(t1), cy + r * Math.sin(p0), cz + r * Math.cos(p0) * Math.sin(t1), ca,
                     cx + r * Math.cos(p1) * Math.cos(t1), cy + r * Math.sin(p1), cz + r * Math.cos(p1) * Math.sin(t1), cb,
                     cx + r * Math.cos(p1) * Math.cos(t0), cy + r * Math.sin(p1), cz + r * Math.sin(t0) * Math.cos(p1), cb);
            }
        }
    }

    private static void box(double x1, double y1, double z1, double x2, double y2, double z2, int c) {
        quad(x1, y1, z1, c, x2, y1, z1, c, x2, y2, z1, c, x1, y2, z1, c); // north
        quad(x1, y1, z2, c, x2, y1, z2, c, x2, y2, z2, c, x1, y2, z2, c); // south
        quad(x1, y1, z1, c, x1, y1, z2, c, x1, y2, z2, c, x1, y2, z1, c); // west
        quad(x2, y1, z1, c, x2, y1, z2, c, x2, y2, z2, c, x2, y2, z1, c); // east
        quad(x1, y1, z1, c, x2, y1, z1, c, x2, y1, z2, c, x1, y1, z2, c); // bottom
        quad(x1, y2, z1, c, x2, y2, z1, c, x2, y2, z2, c, x1, y2, z2, c); // top
    }

    private static void edge(double x1, double y1, double z1, double x2, double y2, double z2, double t, int c) {
        box(Math.min(x1, x2) - t, Math.min(y1, y2) - t, Math.min(z1, z2) - t,
            Math.max(x1, x2) + t, Math.max(y1, y2) + t, Math.max(z1, z2) + t, c);
    }

    private static void cone(double cx, double baseY, double cz, double apexY, double r, int seg, float alpha, double phase) {
        for (int i = 0; i < seg; i++) {
            double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
            int c0 = grad(a0 * 2 + phase, alpha), c1 = grad(a1 * 2 + phase, alpha);
            quad(cx, apexY, cz, c0,
                 cx, apexY, cz, c1,
                 cx + Math.cos(a1) * r, baseY, cz + Math.sin(a1) * r, c1,
                 cx + Math.cos(a0) * r, baseY, cz + Math.sin(a0) * r, c0);
        }
    }

    // ---------------------------------------------------------------- render
    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        boolean any = !RINGS.isEmpty() || !BUBBLES.isEmpty() || !TRAIL.isEmpty()
                || ModuleManager.on("Target ESP") || ModuleManager.on("Block Overlay")
                || ModuleManager.on("Nimbus") || ModuleManager.on("China Hat");
        if (!any) return;

        ColorUtil.tick();
        long now = System.currentTimeMillis();
        float td = mc.getRenderTickCounter().getTickProgress(false);
        Vec3d cam = ctx.worldState().cameraRenderState.pos;
        camX = cam.x; camY = cam.y; camZ = cam.z;
        MatrixStack ms = ctx.matrices();
        mat = ms.peek().getPositionMatrix();
        vc = ctx.consumers().getBuffer(RenderLayers.debugFilledBox());
        double phase = now / 500.0;

        // Jump circles: two expanding rings on the ground
        for (int i = RINGS.size() - 1; i >= 0; i--) {
            Timed r = RINGS.get(i);
            float age = (now - r.t) / 700f;
            if (age >= 1f) { RINGS.remove(i); continue; }
            float fade = 1f - age;
            double rad = 0.3 + age * 1.5;
            ring(r.x, r.y + 0.02, r.z, rad, rad + 0.14, 40, fade * 0.85f, phase);
            ring(r.x, r.y + 0.02, r.z, rad * 0.55, rad * 0.55 + 0.07, 32, fade * 0.5f, phase + 2);
        }

        // Hit bubble: translucent expanding sphere
        for (int i = BUBBLES.size() - 1; i >= 0; i--) {
            Timed b = BUBBLES.get(i);
            float age = (now - b.t) / 450f;
            if (age >= 1f) { BUBBLES.remove(i); continue; }
            double rad = 0.3 + age * (0.8 + b.size);
            sphere(b.x, b.y, b.z, rad, 8, 16, (1f - age) * 0.42f, phase);
        }

        // Target ESP: pulsing ground ring + three orbiting orbs (depth tested like any other object)
        if (ModuleManager.on("Target ESP")) {
            LivingEntity t = Hud.currentTarget(mc);
            if (t != null) {
                Vec3d p = t.getLerpedPos(td);
                double w = t.getWidth(), h = t.getHeight();
                double rad = w * 0.8 + 0.2 + Math.sin(now / 220.0) * 0.04;
                ring(p.x, p.y + 0.03, p.z, rad, rad + 0.11, 36, 0.9f, phase);
                for (int k = 0; k < 3; k++) {
                    double a = now / 500.0 + k * Math.PI * 2 / 3;
                    double ox = p.x + Math.cos(a) * (rad + 0.1);
                    double oz = p.z + Math.sin(a) * (rad + 0.1);
                    double oy = p.y + h * 0.5 + Math.sin(now / 380.0 + k * 2.1) * h * 0.38;
                    box(ox - 0.06, oy - 0.06, oz - 0.06, ox + 0.06, oy + 0.06, oz + 0.06, grad(phase + k, 0.95f));
                }
            }
        }

        // Block overlay: tinted body + glowing edges around the targeted block
        if (ModuleManager.on("Block Overlay") && mc.crosshairTarget != null
                && mc.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = ((BlockHitResult) mc.crosshairTarget).getBlockPos();
            BlockState st = mc.world.getBlockState(pos);
            VoxelShape shape = st.getOutlineShape(mc.world, pos);
            if (!shape.isEmpty()) {
                Box b = shape.getBoundingBox().offset(pos).expand(0.003);
                box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, grad(phase, 0.2f));
                int ec = grad(phase + 1, 0.95f);
                double e = 0.012;
                edge(b.minX, b.minY, b.minZ, b.maxX, b.minY, b.minZ, e, ec);
                edge(b.minX, b.minY, b.maxZ, b.maxX, b.minY, b.maxZ, e, ec);
                edge(b.minX, b.maxY, b.minZ, b.maxX, b.maxY, b.minZ, e, ec);
                edge(b.minX, b.maxY, b.maxZ, b.maxX, b.maxY, b.maxZ, e, ec);
                edge(b.minX, b.minY, b.minZ, b.minX, b.minY, b.maxZ, e, ec);
                edge(b.maxX, b.minY, b.minZ, b.maxX, b.minY, b.maxZ, e, ec);
                edge(b.minX, b.maxY, b.minZ, b.minX, b.maxY, b.maxZ, e, ec);
                edge(b.maxX, b.maxY, b.minZ, b.maxX, b.maxY, b.maxZ, e, ec);
                edge(b.minX, b.minY, b.minZ, b.minX, b.maxY, b.minZ, e, ec);
                edge(b.maxX, b.minY, b.minZ, b.maxX, b.maxY, b.minZ, e, ec);
                edge(b.minX, b.minY, b.maxZ, b.minX, b.maxY, b.maxZ, e, ec);
                edge(b.maxX, b.minY, b.maxZ, b.maxX, b.maxY, b.maxZ, e, ec);
            }
        }

        // Trails: a glowing ribbon behind the player that fades out
        if (TRAIL.size() > 1) {
            for (int i = 0; i + 1 < TRAIL.size(); i++) {
                double[] a = TRAIL.get(i), b = TRAIL.get(i + 1);
                float fa = Math.max(0f, 1f - (now - (long) a[3]) / 1400f) * 0.7f;
                float fb = Math.max(0f, 1f - (now - (long) b[3]) / 1400f) * 0.7f;
                int ca = grad(i * 0.25 + phase, fa), cb = grad((i + 1) * 0.25 + phase, fb);
                quad(a[0], a[1] + 0.05, a[2], ca, a[0], a[1] + 0.45, a[2], ca,
                     b[0], b[1] + 0.45, b[2], cb, b[0], b[1] + 0.05, b[2], cb);
            }
        }

        // Nimbus / China hat: third person only
        if (!mc.options.getPerspective().isFirstPerson()
                && (ModuleManager.on("Nimbus") || ModuleManager.on("China Hat"))) {
            Vec3d p = mc.player.getLerpedPos(td);
            double top = p.y + mc.player.getHeight();
            if (ModuleManager.on("Nimbus")) {
                ring(p.x, top + 0.24, p.z, 0.25, 0.34, 32, 0.95f, phase);
                ring(p.x, top + 0.24, p.z, 0.34, 0.42, 32, 0.28f, phase + 1);
            }
            if (ModuleManager.on("China Hat")) {
                cone(p.x, top + 0.1, p.z, top + 0.55, 0.55, 28, 0.6f, phase);
                ring(p.x, top + 0.1, p.z, 0.5, 0.56, 28, 0.95f, phase + 1);
            }
        }
    }
}
