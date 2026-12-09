package com.ctnh.ctnhastral.client.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.common.universe.CACelestialBodies;
import com.ctnh.ctnhastral.common.universe.CelestialBody;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Surface views of the existing celestial registry. Cube-net planet maps and the
 * separation of surface positions, apparent sizes and lighting follow the approach
 * in Galacticraft-1.21.1's SurfaceCelestialRenderer / SolarSystemSkyRenderer.
 * See resources/licenses/galacticraft-sky.txt for source and asset attribution.
 */
public final class PlanetSkyRenderer {

    private static final float SKY_DISTANCE = 100.0F;
    private static final double EARTH_RADIUS = 6.371e6;
    // Star-map orbits are deliberately fast. Surface skies use a slower clock.
    private static final long ORBIT_TIME_DIVISOR = 5;
    private static final Vec3[] NORMALS = {
            new Vec3(0, 0, 1), new Vec3(1, 0, 0), new Vec3(0, 0, -1), new Vec3(-1, 0, 0),
            new Vec3(0, 1, 0), new Vec3(0, -1, 0)
    };

    private record Sighting(CelestialBody body, Vec3 offset, double distance) {}

    private PlanetSkyRenderer() {}

    public static void render(ClientLevel level, float partialTick, PoseStack poses) {
        render(level, partialTick, poses, 1, false);
    }

    public static void render(ClientLevel level, float partialTick, PoseStack poses, float opacity,
                              boolean overworld) {
        if (opacity <= 0.001F) return;
        CelestialBody observer = CACelestialBodies.get(level.dimension());
        if (observer == null) return;

        long time = level.getGameTime();
        Vec3 origin = position(observer, time, partialTick);
        Vec3 sunlight = position(CACelestialBodies.SOL, time, partialTick).subtract(origin).normalize();
        if (sunlight.lengthSqr() < 1.0e-8) return;

        // Put the system's Sun on the local daylight path, independent of camera yaw/pitch.
        Quaternionf skyFrame = new Quaternionf().rotationTo(vector(sunlight), new Vector3f(0, 1, 0));
        float dayAngle = level.getTimeOfDay(partialTick) * (float) (Math.PI * 2);
        Quaternionf daily = overworld ?
                new Quaternionf().rotationY((float) (-Math.PI / 2)).rotateX(dayAngle) :
                new Quaternionf().rotationZ(dayAngle);
        skyFrame.premul(daily);
        List<Sighting> sightings = new ArrayList<>();
        for (CelestialBody body : CACelestialBodies.all()) {
            if (!body.isPlanet() || body == observer) continue;
            if (isAstralSystem(body) != isAstralSystem(observer)) continue;
            // The vanilla sky already supplies the Overworld's Moon.
            if (overworld && body == CACelestialBodies.MOON) continue;
            Vec3 offset = position(body, time, partialTick).subtract(origin);
            if (offset.lengthSqr() > 1.0e-8) sightings.add(new Sighting(body, offset, offset.length()));
        }
        sightings.sort(Comparator.comparingDouble(Sighting::distance).reversed());

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        try {
            for (Sighting sighting : sightings) {
                CelestialBody body = sighting.body();
                Vec3 direction = transform(skyFrame, sighting.offset().normalize());
                if (observer == CACelestialBodies.MOON && body == CACelestialBodies.EARTH) {
                    // A fixed homeworld landmark, as on Galacticraft's tidally locked Moon.
                    double zenith = Math.toRadians(46), azimuth = Math.toRadians(32);
                    direction = new Vec3(Math.sin(zenith) * Math.cos(azimuth), Math.cos(zenith),
                            Math.sin(zenith) * Math.sin(azimuth));
                }
                if (overworld && direction.y <= 0) continue;
                float horizonOpacity = overworld ? (float) Math.min(1, direction.y / 0.12) : 1;
                RenderSystem.setShaderColor(1, 1, 1, opacity * horizonOpacity);
                double diameter = apparentDiameter(observer, sighting);
                float halfSize = (float) (SKY_DISTANCE * Math.tan(Math.toRadians(diameter * 0.5)));
                Vec3 center = direction.scale(SKY_DISTANCE);
                Vec3 light = transform(skyFrame,
                        position(CACelestialBodies.SOL, time, partialTick)
                                .subtract(position(body, time, partialTick)).normalize());
                Quaternionf spin = new Quaternionf().rotationY(
                        (float) (((time % 24000L) + partialTick) / 24000.0 * Math.PI * 2));
                drawPlanet(poses.last().pose(), body, center, halfSize, spin, light);
            }
        } finally {
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
        }
    }

    /** Star-map parentage currently groups both systems under Sol; sky visibility must not. */
    private static boolean isAstralSystem(CelestialBody body) {
        return body == CACelestialBodies.ASTRAL_PLANET || body == CACelestialBodies.ASTRAL_ORBIT;
    }

    private static Vec3 position(CelestialBody body, long time, float partialTick) {
        long orbitTime = time / ORBIT_TIME_DIVISOR;
        float orbitPartialTick = ((time % ORBIT_TIME_DIVISOR) + partialTick) / ORBIT_TIME_DIVISOR;
        Vec3 local = new Vec3(body.position().x(orbitTime, orbitPartialTick), 0,
                body.position().y(orbitTime, orbitPartialTick));
        CelestialBody parent = body.parent();
        return parent == null ? local : local.add(position(parent, time, partialTick));
    }

    private static double apparentDiameter(CelestialBody observer, Sighting sighting) {
        double referenceDiameter = 3.5;
        double referenceDistance = 75;
        if (observer == CACelestialBodies.MOON && sighting.body() == CACelestialBodies.EARTH) {
            referenceDiameter = 16;
        } else if (observer.parent() == sighting.body()) {
            referenceDiameter = 48;
            referenceDistance = observer.position().distance();
        }
        // Star-map distances are not metres. Compress their range while preserving
        // continuous near/far scaling, rather than pinning worlds to fixed sizes.
        double radiusScale = sighting.body().radius() / EARTH_RADIUS;
        double distanceScale = Math.sqrt(referenceDistance / sighting.distance());
        return Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(referenceDiameter * 0.5)) *
                radiusScale * distanceScale));
    }

    private static void drawPlanet(Matrix4f matrix, CelestialBody body, Vec3 center, float halfSize,
                                   Quaternionf spin, Vec3 light) {
        boolean cubeNet = body == CACelestialBodies.EARTH || body == CACelestialBodies.MOON ||
                body == CACelestialBodies.MARS || body == CACelestialBodies.VENUS;
        ResourceLocation texture = cubeNet ?
                CTNHAstral.id("textures/environment/planets/" + body.id().getPath() + ".png") :
                body.display().texture();
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int face = 0; face < NORMALS.length; face++) {
            Vec3 normal = NORMALS[face];
            if (transform(spin, normal).dot(center) >= -halfSize) continue;
            Vec3 right = face >= 4 ? new Vec3(0, 0, -1) : new Vec3(normal.z, 0, -normal.x);
            Vec3 down = face >= 4 ? new Vec3(normal.y, 0, 0) : new Vec3(0, -1, 0);
            int column = face < 4 ? face : 1;
            int row = face < 4 ? 1 : face == 4 ? 0 : 2;
            vertex(buffer, matrix, normal.subtract(right).subtract(down), normal, 0, 0,
                    column, row, cubeNet, center, halfSize, spin, light);
            vertex(buffer, matrix, normal.add(right).subtract(down), normal, 1, 0,
                    column, row, cubeNet, center, halfSize, spin, light);
            vertex(buffer, matrix, normal.add(right).add(down), normal, 1, 1,
                    column, row, cubeNet, center, halfSize, spin, light);
            vertex(buffer, matrix, normal.subtract(right).add(down), normal, 0, 1,
                    column, row, cubeNet, center, halfSize, spin, light);
        }
        // Opaque night sides cover the background stars as well as the lit surface.
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, Vec3 point, Vec3 normal,
                               float u, float v, int column, int row, boolean cubeNet, Vec3 center,
                               float size, Quaternionf spin, Vec3 light) {
        Vec3 rotated = transform(spin, point);
        Vec3 shadeNormal = transform(spin, point.normalize().add(normal.scale(0.25)).normalize());
        float brightness = (float) (0.16 + 0.84 * Math.max(0, shadeNormal.dot(light)));
        Vec3 position = center.add(rotated.scale(size));
        // Stay inside each 32px face of the 128x96 cube net to avoid adjacent-face bleed.
        float textureU = cubeNet ? (column + (0.5F + u * 31) / 32) / 4 : u;
        float textureV = cubeNet ? (row + (0.5F + v * 31) / 32) / 3 : v;
        buffer.vertex(matrix, (float) position.x, (float) position.y, (float) position.z)
                .uv(textureU, textureV).color(brightness, brightness, brightness, 1).endVertex();
    }

    private static Vector3f vector(Vec3 value) {
        return new Vector3f((float) value.x, (float) value.y, (float) value.z);
    }

    private static Vec3 transform(Quaternionf rotation, Vec3 value) {
        Vector3f result = rotation.transform(vector(value));
        return new Vec3(result.x, result.y, result.z);
    }
}
