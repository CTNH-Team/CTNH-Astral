package com.ctnh.ctnhastral.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.client.event.RenderLevelStageEvent;

/** Adds planets after the vanilla sky, before terrain, clouds and weather. */
public final class OverworldPlanetSky {

    private OverworldPlanetSky() {}

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || !Level.OVERWORLD.equals(level.dimension())) return;
        if (event.getCamera().getFluidInCamera() != FogType.NONE) return;
        if (minecraft.player == null || minecraft.player.isSpectator() &&
                level.getBlockState(event.getCamera().getBlockPosition()).isSolidRender(level,
                        event.getCamera().getBlockPosition()))
            return;
        float partialTick = event.getPartialTick();
        float night = Mth.clamp(level.getStarBrightness(partialTick) * 2, 0, 1);
        float weather = (1 - level.getRainLevel(partialTick)) * (1 - level.getThunderLevel(partialTick));
        float opacity = night * weather;
        if (opacity <= 0.001F) return;
        // Sky geometry must not inherit the terrain's distance fog. The terrain pass
        // configures its own fog again after AFTER_SKY.
        FogRenderer.setupNoFog();
        PlanetSkyRenderer.render(level, partialTick, event.getPoseStack(), opacity, true);
    }
}
