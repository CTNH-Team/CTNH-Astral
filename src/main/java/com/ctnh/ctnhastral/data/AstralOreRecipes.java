package com.ctnh.ctnhastral.data;

import com.gregtechceu.gtceu.common.data.GTRecipeCategories;

import net.minecraft.data.recipes.FinishedRecipe;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreItems;

import java.util.function.Consumer;

import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.MACERATOR_RECIPES;

final class AstralOreRecipes {

    private AstralOreRecipes() {}

    static void init(Consumer<FinishedRecipe> provider) {
        for (var material : AstralOreItems.materials()) {
            for (var grade : AstralOreItems.CUSTOM_GRADES) {
                String id = "planetary_ore/" + material.getModid() + "/" + material.getName() + "/" +
                        grade.getSerializedName() + "/crush";
                MACERATOR_RECIPES.recipeBuilder(CTNHAstral.id(id))
                        .inputItems(AstralOreItems.raw(material, grade))
                        .outputItems(AstralOreItems.crushed(material, grade))
                        .category(GTRecipeCategories.ORE_CRUSHING)
                        .duration(400).EUt(2).save(provider);
            }
        }
    }
}
