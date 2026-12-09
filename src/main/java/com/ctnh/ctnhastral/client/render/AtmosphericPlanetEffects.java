package com.ctnh.ctnhastral.client.render;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;

/** A scattering-colored sky veil over the shared stars and planetary models. */
public final class AtmosphericPlanetEffects extends MoonEffects {

    private final boolean venus;

    public AtmosphericPlanetEffects(boolean venus) {
        this.venus = venus;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack poses, Camera camera,
                             Matrix4f projection, boolean foggy, Runnable setupFog) {
        super.renderSky(level, ticks, partialTick, poses, camera, projection, foggy, setupFog);
        float angle = level.getTimeOfDay(partialTick) * Mth.TWO_PI;
        float sunHeight = Mth.cos(angle);
        float daylight = (float) Mth.smoothstep(Mth.clamp((sunHeight + 0.18F) / 0.48F, 0, 1));
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        try {
            drawAtmosphere(poses.last().pose(), daylight);
            drawSun(poses.last().pose(), angle, sunHeight);
        } finally {
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
        }
        return true;
    }

    private void drawAtmosphere(Matrix4f matrix, float daylight) {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int rings = 18, segments = 64;
        for (int ring = 0; ring < rings; ring++) {
            double e0 = -Math.PI / 2 + Math.PI * ring / rings;
            double e1 = -Math.PI / 2 + Math.PI * (ring + 1) / rings;
            for (int segment = 0; segment < segments; segment++) {
                double a0 = Math.PI * 2 * segment / segments;
                double a1 = Math.PI * 2 * (segment + 1) / segments;
                skyVertex(buffer, matrix, a0, e0, daylight);
                skyVertex(buffer, matrix, a1, e0, daylight);
                skyVertex(buffer, matrix, a1, e1, daylight);
                skyVertex(buffer, matrix, a0, e1, daylight);
            }
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    private void skyVertex(BufferBuilder buffer, Matrix4f matrix, double azimuth, double elevation, float daylight) {
        float horizon = (float) Math.pow(1 - Math.abs(Math.sin(elevation)), 3);
        Vec3 zenith = venus ? new Vec3(0.60, 0.39, 0.13) : new Vec3(0.42, 0.17, 0.10);
        Vec3 haze = venus ? new Vec3(0.90, 0.66, 0.29) : new Vec3(0.78, 0.40, 0.25);
        Vec3 color = zenith.lerp(haze, horizon).scale(0.035 + daylight * 0.965);
        // Venus remains optically thick at night; Mars reveals its stars after sunset.
        float opacity = venus ? 0.995F : Mth.lerp(daylight, 0.06F + horizon * 0.12F, 0.92F + horizon * 0.06F);
        float radius = 150;
        buffer.vertex(matrix, (float) (radius * Math.cos(elevation) * Math.cos(azimuth)),
                (float) (radius * Math.sin(elevation)),
                (float) (radius * Math.cos(elevation) * Math.sin(azimuth)))
                .color((float) color.x, (float) color.y, (float) color.z, opacity).endVertex();
    }

    private void drawSun(Matrix4f matrix, float angle, float sunHeight) {
        float visibility = (float) Mth.smoothstep(Mth.clamp((sunHeight + 0.10F) / 0.20F, 0, 1));
        if (visibility <= 0) return;
        Vec3 direction = new Vec3(-Mth.sin(angle), sunHeight, 0);
        Vec3 right = new Vec3(Mth.cos(angle), Mth.sin(angle), 0);
        Vec3 up = new Vec3(0, 0, 1);
        float lowSun = 1 - Mth.clamp(Math.abs(sunHeight) / 0.5F, 0, 1);
        Vec3 halo = venus ? new Vec3(1, 0.77, 0.37) :
                new Vec3(1, 0.61, 0.35).lerp(new Vec3(0.44, 0.65, 1), lowSun);
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        disc(matrix, direction, right, up, venus ? 32 : 15, halo, visibility * (venus ? 0.20F : 0.10F));
        disc(matrix, direction, right, up, venus ? 19 : 8, halo, visibility * (venus ? 0.32F : 0.18F));
        disc(matrix, direction, right, up, venus ? 8 : 3, halo, visibility * 0.38F);
        // A soft diffuse disc through Venus's cloud deck, a sharper disc through Martian dust.
        disc(matrix, direction, right, up, venus ? 1.8F : 0.9F,
                venus ? new Vec3(1, 0.90, 0.64) : new Vec3(1, 0.96, 0.86), visibility * 0.95F);
    }

    private static void disc(Matrix4f matrix, Vec3 direction, Vec3 right, Vec3 up,
                             float radius, Vec3 color, float opacity) {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Vec3 center = direction.scale(100);
        discVertex(buffer, matrix, center, color, opacity);
        for (int segment = 0; segment <= 64; segment++) {
            double angle = segment * Math.PI * 2 / 64;
            discVertex(buffer, matrix, center.add(right.scale(Math.cos(angle) * radius))
                    .add(up.scale(Math.sin(angle) * radius)), color, 0);
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void discVertex(BufferBuilder buffer, Matrix4f matrix, Vec3 point, Vec3 color, float alpha) {
        buffer.vertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .color((float) color.x, (float) color.y, (float) color.z, alpha).endVertex();
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        Vec3 color = venus ? new Vec3(0.72, 0.49, 0.20) : new Vec3(0.66, 0.31, 0.18);
        return color.scale(0.035 + Mth.clamp(brightness, 0, 1) * 0.965);
    }
}
