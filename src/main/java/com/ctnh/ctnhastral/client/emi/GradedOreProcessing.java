package com.ctnh.ctnhastral.client.emi;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.integration.emi.oreprocessing.GTOreProcessingEmiCategory;
import com.gregtechceu.gtceu.integration.xei.entry.item.ItemStackList;
import com.gregtechceu.gtceu.integration.xei.widgets.GTOreByProduct;
import com.gregtechceu.gtceu.integration.xei.widgets.GTOreByProductWidget;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.ctnh.ctnhastral.common.ore.OreGrade;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreItems;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;

@EmiEntrypoint
public final class GradedOreProcessing implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        LunarVeinDiagram.register(registry);
        if (ConfigHolder.INSTANCE.compat.hideOreProcessingDiagrams) return;
        for (Material material : AstralOreItems.materials()) {
            if (material.hasFlag(MaterialFlags.NO_ORE_PROCESSING_TAB)) continue;
            for (OreGrade grade : AstralOreItems.CUSTOM_GRADES) {
                registry.addRecipe(new Diagram(material, grade));
            }
        }
    }

    private static final class Diagram extends ModularEmiRecipe<GTOreByProductWidget> {

        private final ResourceLocation id;

        Diagram(Material material, OreGrade grade) {
            // GT calls setRecipe during construction, before LDLib indexes the widget's slots.
            super(() -> new GTOreByProductWidget(material) {

                @Override
                public void setRecipe(GTOreByProduct ignored) {
                    super.setRecipe(new GradedProducts(material, grade));
                }
            });
            id = material.getResourceLocation().withPrefix("/ore_processing/" + grade.getSerializedName() + "/");
        }

        @Override
        public EmiRecipeCategory getCategory() {
            return GTOreProcessingEmiCategory.CATEGORY;
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public boolean supportsRecipeTree() {
            return false;
        }
    }

    private static final class GradedProducts extends GTOreByProduct {

        GradedProducts(Material material, OreGrade grade) {
            super(material);
            // Keep GT's slot order for all downstream machines, byproducts and chance overlays.
            itemInputs.set(0, ItemStackList.of(AstralOreItems.raw(material, grade)));
            itemInputs.set(1, ItemStackList.of(ItemStack.EMPTY));
            itemOutputs.set(0, ItemStack.EMPTY);
            itemOutputs.set(1, AstralOreItems.crushed(material, grade));
            itemOutputs.set(2, ItemStack.EMPTY);
        }

        @Override
        public boolean hasDirectSmelt() {
            return false;
        }
    }
}
