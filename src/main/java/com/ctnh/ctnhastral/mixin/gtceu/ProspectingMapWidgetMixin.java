package com.ctnh.ctnhastral.mixin.gtceu;

import com.gregtechceu.gtceu.api.gui.misc.ProspectorMode;
import com.gregtechceu.gtceu.api.gui.widget.ProspectingMapWidget;

import net.minecraft.world.level.chunk.LevelChunk;

import com.ctnh.ctnhastral.data.worldgen.ore.PlanetOres;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreBlocks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ProspectingMapWidget.class, remap = false)
public abstract class ProspectingMapWidgetMixin {

    // Hide grade-specific block IDs in GTM's standard ore view.
    @WrapOperation(method = "detectAndSendChanges",
                   at = @At(value = "INVOKE",
                            target = "Lcom/gregtechceu/gtceu/api/gui/misc/ProspectorMode;scan([[[Ljava/lang/Object;Lnet/minecraft/world/level/chunk/LevelChunk;)V"))
    private void ctnhastral$scanMinerals(ProspectorMode<?> mode, Object[][][] data, LevelChunk chunk,
                                         Operation<Void> original) {
        original.call(mode, data, chunk);
        if (mode == ProspectorMode.ORE && PlanetOres.isMoon(chunk.getLevel()))
            AstralOreBlocks.normalizeScan((String[][][]) data);
    }
}
