package com.ctnh.ctnhastral;

import com.gregtechceu.gtceu.api.addon.GTAddon;
import com.gregtechceu.gtceu.api.addon.IGTAddon;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;

import net.minecraft.data.recipes.FinishedRecipe;

import com.ctnh.ctnhastral.common.ore.PlanetMiningTools;
import com.ctnh.ctnhastral.data.CAElements;
import com.ctnh.ctnhastral.data.CARecipes;
import com.ctnh.ctnhastral.data.CATagPrefixes;
import com.ctnh.ctnhastral.registry.CABlocks;
import com.ctnh.ctnhastral.registry.CAItems;
import com.ctnh.ctnhastral.registry.CTNHBlockInfo;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreBlocks;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreItems;

import java.util.function.Consumer;

@GTAddon
public class CTNHAstralGTAddon implements IGTAddon {

    @Override
    public GTRegistrate getRegistrate() {
        return CTNHAstral.REGISTRATE;
    }

    @Override
    public void initializeAddon() {}

    @Override
    public String addonModId() {
        return "ctnhastral";
    }

    @Override
    public void registerTagPrefixes() {
        CABlocks.init();
        CAItems.init();
        AstralOreItems.init();
        AstralOreBlocks.init();
        PlanetMiningTools.init();
        CTNHBlockInfo.init();
        CATagPrefixes.init();
    }

    @Override
    public void registerElements() {
        CAElements.init();
    }

    @Override
    public void addRecipes(Consumer<FinishedRecipe> provider) {
        CARecipes.init(provider);
    }
}
