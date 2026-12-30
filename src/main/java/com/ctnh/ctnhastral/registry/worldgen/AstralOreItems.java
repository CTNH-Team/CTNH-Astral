package com.ctnh.ctnhastral.registry.worldgen;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconType;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTMaterialItems;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.MissingMappingsEvent;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.common.ore.OreGrade;
import com.ctnh.ctnhastral.common.ore.OreKind;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;

import static com.ctnh.ctnhastral.CTNHAstral.REGISTRATE;

@Mod.EventBusSubscriber(modid = CTNHAstral.MODID)
public final class AstralOreItems {

    public static final List<OreGrade> CUSTOM_GRADES = List.of(OreGrade.POOR, OreGrade.RICH);
    private static final TagPrefix POOR = prefix("poor", "Poor Raw %s");
    private static final TagPrefix RICH = prefix("rich", "Rich Raw %s");

    private AstralOreItems() {}

    public static void init() {
        REGISTRATE.addRawLang(POOR.getUnlocalizedName(), POOR.langValue, "贫瘠粗%s");
        REGISTRATE.addRawLang(RICH.getUnlocalizedName(), RICH.langValue, "富集粗%s");
    }

    // GT generates the items under each material's own registry. Keep the tags separate from ordinary raw ore.
    private static TagPrefix prefix(String grade, String name) {
        return new TagPrefix(grade + "Raw", true)
                .idPattern(grade + "_raw_%s")
                .defaultTagPath(grade + "_raw_materials/%s")
                .unformattedTagPath(grade + "_raw_materials")
                .langValue(name)
                .materialIconType(new MaterialIconType(grade + "RawOre"))
                .unificationEnabled(true)
                .generateItem(true)
                .generationCondition(TagPrefix.Conditions.hasOreProperty);
    }

    public static Collection<Material> materials() {
        return GTMaterialItems.MATERIAL_ITEMS.row(POOR).keySet();
    }

    public static ItemStack raw(Material material, OreGrade grade) {
        return ChemicalHelper.get(switch (grade) {
            case POOR -> POOR;
            case NORMAL -> TagPrefix.rawOre;
            case RICH -> RICH;
            default -> throw new IllegalArgumentException("Not a raw ore grade: " + grade);
        }, material);
    }

    public static ItemStack raw(OreKind kind, OreGrade grade) {
        return raw(kind.material(), grade);
    }

    public static ItemStack crushed(Material material, OreGrade grade) {
        int count = material.getProperty(PropertyKey.ORE).getOreMultiplier() * grade.crushedCount();
        return ChemicalHelper.get(TagPrefix.crushed, material, count);
    }

    /** Keep existing stacks when opening worlds from the separate processing chain. */
    @SubscribeEvent
    public static void remapOldItems(MissingMappingsEvent event) {
        var missing = event.getMappings(Registries.ITEM, CTNHAstral.MODID);
        if (missing.isEmpty()) return;
        var replacements = new HashMap<String, Item>();
        for (OreKind kind : OreKind.values()) {
            String name = kind.getSerializedName();
            replacements.put("raw_" + name, raw(kind, OreGrade.NORMAL).getItem());
            for (var grade : CUSTOM_GRADES) {
                replacements.put(grade.getSerializedName() + "_raw_" + name, raw(kind, grade).getItem());
            }
            for (String prefix : List.of("", "poor_", "rich_")) {
                replacements.put(prefix + "crushed_" + name,
                        ChemicalHelper.get(TagPrefix.crushed, kind.material()).getItem());
                replacements.put(prefix + "purified_" + name,
                        ChemicalHelper.get(TagPrefix.crushedPurified, kind.material()).getItem());
                replacements.put(prefix + "centrifuged_" + name,
                        ChemicalHelper.get(TagPrefix.crushedRefined, kind.material()).getItem());
            }
        }
        for (var mapping : missing) {
            var item = replacements.get(mapping.getKey().getPath());
            if (item != null) mapping.remap(item);
        }
    }

    /** Bedrock extraction and the macerator share GT's material multiplier. */
    public static ItemStack product(OreKind kind, OreGrade grade, int stage) {
        if (grade.crushedCount() == 0) throw new IllegalArgumentException("Expected a mined ore grade: " + grade);
        if (stage == 0) return raw(kind, grade);
        TagPrefix prefix = switch (stage) {
            case 1 -> TagPrefix.crushed;
            case 2 -> TagPrefix.crushedPurified;
            case 3 -> TagPrefix.crushedRefined;
            case 4 -> TagPrefix.dustTiny;
            default -> throw new IllegalArgumentException("Unknown processing stage: " + stage);
        };
        int multiplier = kind.material().getProperty(PropertyKey.ORE).getOreMultiplier();
        return ChemicalHelper.get(prefix, kind.material(), grade.crushedCount() * multiplier);
    }
}
