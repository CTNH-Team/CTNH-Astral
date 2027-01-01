package com.ctnh.ctnhastral.client.emi;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.integration.emi.orevein.GTOreVeinEmiCategory;
import com.gregtechceu.gtceu.integration.xei.widgets.GTOreVeinWidget;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.IngredientIO;
import com.lowdragmc.lowdraglib.utils.LocalizationUtils;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.common.ore.MoonVein;
import com.ctnh.ctnhastral.common.ore.OreGrade;
import com.ctnh.ctnhastral.common.ore.PlanetMiningTools;
import com.ctnh.ctnhastral.common.universe.CACelestialBodies;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreBlocks;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreItems;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Index lunar deposits alongside GT veins without registering another world generator. */
final class LunarVeinDiagram extends ModularEmiRecipe<WidgetGroup> {

    private static final String KEY = "emi.ctnhastral.vein.";
    private static final String GT = "gtceu.ore_vein_diagram.";
    private static final ResourceLocation MOON = CTNHAstral.id("textures/environment/planets/moon.png");
    private final MoonVein vein;
    private final List<EmiStack> outputs = new ArrayList<>();

    static void register(EmiRegistry registry) {
        registry.addWorkstation(GTOreVeinEmiCategory.CATEGORY, EmiStack.of(PlanetMiningTools.PROSPECTOR.asStack()));
        for (MoonVein vein : MoonVein.values()) registry.addRecipe(new LunarVeinDiagram(vein));
    }

    private LunarVeinDiagram(MoonVein vein) {
        super(() -> diagram(vein));
        this.vein = vein;
        for (var kind : vein.minerals) {
            for (var prefix : TagPrefix.ORES.keySet()) index(ChemicalHelper.get(prefix, kind.material()));
            for (var grade : List.of(OreGrade.POOR, OreGrade.NORMAL, OreGrade.RICH)) {
                if (vein.poorOnly() && grade == OreGrade.RICH) continue;
                index(AstralOreItems.raw(kind, grade));
                if (vein.poorOnly() && grade != OreGrade.POOR) continue;
                index(AstralOreBlocks.oreStack(kind, grade));
            }
        }
    }

    private void index(ItemStack stack) {
        if (!stack.isEmpty()) outputs.add(EmiStack.of(stack));
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return GTOreVeinEmiCategory.CATEGORY;
    }

    @Override
    public ResourceLocation getId() {
        return CTNHAstral.id("/ore_vein_diagram/" + vein.id);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    private static WidgetGroup diagram(MoonVein vein) {
        int width = GTOreVeinWidget.width;
        var group = new WidgetGroup(0, 0, width, 160);
        group.setClientSideWidget();
        group.addWidget(new ImageWidget(5, 0, width - 10, 16,
                new TextTexture("vein.ctnhastral." + vein.id).setType(TextTexture.TextType.LEFT_ROLL)
                        .setWidth(width - 10)));
        int count = vein.minerals.size();
        var items = new CustomItemStackHandler(count);
        for (int i = 0; i < count; i++) {
            items.setStackInSlot(i, AstralOreItems.raw(vein.minerals.get(i),
                    vein.poorOnly() ? OreGrade.POOR : OreGrade.NORMAL));
            var slot = new SlotWidget(items, i, (width - count * 18) / 2 + i * 18, 18, false, false);
            String chance = vein.mineralWeight(i) + "%";
            slot.setOnAddedTooltips((stack, tips) -> tips.add(Component.translatable(GT + "chance", chance)));
            group.addWidget(slot.setIngredientIO(IngredientIO.OUTPUT));
        }
        String range = vein.inLavaTube() ? "tube" : vein.allowsShallow() ? "both" : "deep";
        group.addWidget(new LabelWidget(5, 40, LocalizationUtils.format(GT + "spawn_range")));
        group.addWidget(new LabelWidget(5, 50, LocalizationUtils.format(KEY + range)));
        group.addWidget(new LabelWidget(5, 60, LocalizationUtils.format(GT + "weight", vein.weight())));
        group.addWidget(new LabelWidget(5, 70,
                LocalizationUtils.format(KEY + (vein.allowsShallow() ? "deep_bedrock" : "bedrock"))));
        group.addWidget(new LabelWidget(5, 80, LocalizationUtils.format(GT + "dimensions")));
        group.addWidget(new ImageWidget(6, 91, 16, 16, (graphics, mx, my, x, y, w, h) -> {
            // Project the same 32px top and two adjoining faces as PlanetSkyRenderer.
            face(graphics, x + 1, y + 4, 1, 0, -3.5f, 3.5f, 1);
            face(graphics, x + 1, y + 4, 0, 1, 3.5f, 8, .83f);
            face(graphics, x + 8, y + 7.5f, 1, 1, -3.5f, 8, .63f);
            graphics.setColor(1, 1, 1, 1);
        }).setHoverTooltips(CACelestialBodies.MOON.name()));
        return group;
    }

    private static void face(GuiGraphics graphics, float x, float y, int col, int row, float slope, float height,
                             float shade) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPoseMatrix(new Matrix4f().m00(7f / 32).m01(slope / 32).m10(row == 0 ? 7f / 32 : 0).m11(height / 32));
        graphics.setColor(shade, shade, shade, 1);
        graphics.blit(MOON, 0, 0, col * 32, row * 32, 32, 32, 128, 96);
        pose.popPose();
    }
}
