package com.ctnh.ctnhastral.data;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.fluids.FluidBuilder;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.registry.worldgen.MarsBlocks;
import com.ctnh.ctnhastral.registry.worldgen.MoonBlocks;

import static com.ctnh.ctnhastral.CTNHAstral.REGISTRATE;
import static com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags.*;
import static com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet.METALLIC;
import static com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet.ROUGH;
import static com.gregtechceu.gtceu.api.data.chemical.material.properties.BlastProperty.GasTier.HIGHEST;

public class CAMaterials {

    public static Material Moonstone;
    public static Material Marsstone;
    public static Material Venusstone;
    public static Material Mercurystone;
    public static Material Glaciostone;
    public static Material AstralStone;

    public static Material Zircon;
    public static Material MeteoricTroilite;

    public static Material Anorthite;
    public static Material Enstatite;
    public static Material Diopside;
    public static Material Spinel;
    public static Material Troilite;
    public static Material Kamacite;
    public static Material Taenite;
    public static Material LunarSiliconCrystal;
    public static Material Armalcolite;
    public static Material Tranquillityite;
    public static Material Changesite;

    public static Material Starlight;
    public static Material Starmetal;
    public static Material Seawater;
    public static Material MoonEnrichedBrine;

    public static Material Acid;

    public static void init() {
        Moonstone = REGISTRATE.material(CTNHAstral.id("moon_stone"))
                .cnlang("月石")
                .dust()
                .color(0xababab).secondaryColor(0x757575).iconSet(ROUGH)
                .flags(DECOMPOSITION_BY_CENTRIFUGING)
                .buildAndRegister();

        Marsstone = REGISTRATE.material(CTNHAstral.id("mars_stone"))
                .cnlang("火星石")
                .dust()
                .color(0xababab).secondaryColor(0x757575).iconSet(ROUGH)
                .flags(DECOMPOSITION_BY_CENTRIFUGING)
                .buildAndRegister();

        Venusstone = REGISTRATE.material(CTNHAstral.id("venus_stone"))
                .cnlang("金星石")
                .dust()
                .color(0xababab).secondaryColor(0x757575).iconSet(ROUGH)
                .flags(DECOMPOSITION_BY_CENTRIFUGING)
                .buildAndRegister();
        Mercurystone = REGISTRATE.material(CTNHAstral.id("mercury_stone"))
                .cnlang("水星石")
                .dust()
                .color(0xababab).secondaryColor(0x757575).iconSet(ROUGH)
                .flags(DECOMPOSITION_BY_CENTRIFUGING)
                .buildAndRegister();

        Glaciostone = REGISTRATE.material(CTNHAstral.id("glacio_stone"))
                .cnlang("霜原石")
                .dust()
                .color(0xababab).secondaryColor(0x757575).iconSet(ROUGH)
                .flags(DECOMPOSITION_BY_CENTRIFUGING)
                .buildAndRegister();

        AstralStone = REGISTRATE.material(CTNHAstral.id("astral_stone"))
                .cnlang("星辉石")
                .dust()
                .color(0xc6b2e8)
                .iconSet(ROUGH)
                .buildAndRegister();

        Zircon = REGISTRATE.material(CTNHAstral.id("zircon"))
                .cnlang("锆石")
                .gem()
                .ore()
                .addOreByproducts(GTMaterials.SiliconDioxide, GTMaterials.Yttrium)
                .color(0xEB9E3F)
                .iconSet(MaterialIconSet.GEM_VERTICAL)
                .components(GTMaterials.Zirconium, 1, GTMaterials.Silicon, 1, GTMaterials.Oxygen, 4)
                .buildAndRegister();
        MeteoricTroilite = REGISTRATE.material(CTNHAstral.id("meteoric_troilite"))
                .cnlang("陨硫铁镍")
                .ore()
                .color(0x696969).secondaryColor(0x2F4F4F)
                .iconSet(METALLIC)
                .flags(DECOMPOSITION_BY_ELECTROLYZING)
                .components(GTMaterials.Iron, 1, GTMaterials.Nickel, 1, GTMaterials.Sulfur, 1)
                .addOreByproducts(GTMaterials.Nickel, GTMaterials.Platinum, GTMaterials.Iridium)
                .buildAndRegister();

        // Fixed compositions for lunar processing; separation is handled by dedicated recipes.
        Anorthite = REGISTRATE.material(CTNHAstral.id("anorthite"))
                .cnlang("钙长石")
                .dust(1)
                .ore()
                .color(0xE6E2D7)
                .iconSet(ROUGH)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Calcium, 1, GTMaterials.Aluminium, 2, GTMaterials.Silicon, 2,
                        GTMaterials.Oxygen, 8)
                .buildAndRegister();
        Enstatite = REGISTRATE.material(CTNHAstral.id("enstatite"))
                .cnlang("顽火辉石")
                .dust(1)
                .ore()
                .color(0xB4B984)
                .iconSet(ROUGH)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Magnesium, 1, GTMaterials.Silicon, 1, GTMaterials.Oxygen, 3)
                .buildAndRegister();
        Diopside = REGISTRATE.material(CTNHAstral.id("diopside"))
                .cnlang("透辉石")
                .dust(1)
                .ore()
                .color(0x76A788)
                .iconSet(ROUGH)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Calcium, 1, GTMaterials.Magnesium, 1, GTMaterials.Silicon, 2,
                        GTMaterials.Oxygen, 6)
                .buildAndRegister();
        Spinel = REGISTRATE.material(CTNHAstral.id("spinel"))
                .cnlang("镁铝尖晶石")
                .gem(1)
                .ore()
                .color(0xC97699)
                .iconSet(MaterialIconSet.GEM_VERTICAL)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Magnesium, 1, GTMaterials.Aluminium, 2, GTMaterials.Oxygen, 4)
                .buildAndRegister();
        Troilite = REGISTRATE.material(CTNHAstral.id("troilite"))
                .cnlang("陨硫铁")
                .dust(1)
                .ore()
                .color(0xA88A55)
                .iconSet(METALLIC)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Iron, 1, GTMaterials.Sulfur, 1)
                .buildAndRegister();
        Kamacite = REGISTRATE.material(CTNHAstral.id("kamacite"))
                .cnlang("铁纹石")
                .dust(1)
                .ore()
                .color(0xA2ACB6)
                .iconSet(METALLIC)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Iron, 9, GTMaterials.Nickel, 1)
                .buildAndRegister();
        Taenite = REGISTRATE.material(CTNHAstral.id("taenite"))
                .cnlang("镍纹石")
                .dust(1)
                .ore()
                .color(0xD4C9AC)
                .iconSet(METALLIC)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Iron, 2, GTMaterials.Nickel, 1)
                .buildAndRegister();
        LunarSiliconCrystal = REGISTRATE.material(CTNHAstral.id("lunar_silicon_crystal"))
                .cnlang("硅晶矿")
                .formula("◇SiO₂·✧", false)
                .gem(1)
                .ore()
                .color(0x9CCFF3)
                .iconSet(MaterialIconSet.QUARTZ)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Silicon, 1, GTMaterials.Oxygen, 2)
                .buildAndRegister();
        Armalcolite = REGISTRATE.material(CTNHAstral.id("armalcolite"))
                .cnlang("镁铁钛矿")
                .dust(1)
                .ore()
                .color(0x736788)
                .iconSet(METALLIC)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Magnesium, 1, GTMaterials.Iron, 1, GTMaterials.Titanium, 4,
                        GTMaterials.Oxygen, 10)
                .buildAndRegister();
        Tranquillityite = REGISTRATE.material(CTNHAstral.id("tranquillityite"))
                .cnlang("静海石")
                .gem(1)
                .ore()
                .color(0x996053)
                .iconSet(MaterialIconSet.GEM_HORIZONTAL)
                .flags(DISABLE_DECOMPOSITION)
                .components(GTMaterials.Iron, 8, GTMaterials.Zirconium, 2, GTMaterials.Titanium, 3,
                        GTMaterials.Silicon, 3, GTMaterials.Oxygen, 24)
                .buildAndRegister();
        Changesite = REGISTRATE.material(CTNHAstral.id("changesite"))
                .cnlang("嫦娥石")
                .gem(1)
                .ore()
                .color(0xE9B5ED)
                .iconSet(MaterialIconSet.GEM_VERTICAL)
                .flags(DISABLE_DECOMPOSITION)
                .formula("Ca8YFe(PO4)7", true)
                .components(GTMaterials.Calcium, 8, GTMaterials.Yttrium, 1, GTMaterials.Iron, 1,
                        GTMaterials.Phosphorus, 7, GTMaterials.Oxygen, 28)
                .buildAndRegister();

        Starlight = REGISTRATE.material(CTNHAstral.id("starlight"))
                .cnlang("星能液")
                .liquid(new FluidBuilder().temperature(50).textures(true, true).block())
                .buildAndRegister();
        Starmetal = REGISTRATE.material(CTNHAstral.id("starmetal"))
                .cnlang("炫星")
                .ingot()
                .liquid(new FluidBuilder().textures(true, true).block())
                .plasma()
                .addOreByproducts(GTMaterials.Sapphire, GTMaterials.Polonium)
                .radioactiveHazard(6)
                .blastTemp(21800, HIGHEST)
                .element(CAElements.STARMETAL)
                .color(0xf4f4f4)
                .iconSet(MaterialIcons.StarsteelIcon)
                .flags(GENERATE_PLATE, GENERATE_ROD, GENERATE_GEAR, GENERATE_SMALL_GEAR, GENERATE_BOLT_SCREW,
                        GENERATE_FOIL,
                        GENERATE_ROTOR)
                .cableProperties(GTValues.V[GTValues.OpV], 4, 256)
                .buildAndRegister();
        Seawater = REGISTRATE.material(CTNHAstral.id("seawater"))
                .cnlang("海水")
                .liquid(new FluidBuilder().temperature(288).block().textures(true, true))
                .color(0x3B7BB0)
                .flags(DISABLE_DECOMPOSITION)
                .buildAndRegister()
                .setFormula("Cl?Br?I?[H2O]", false);
        MoonEnrichedBrine = REGISTRATE.material(CTNHAstral.id("moon_enriched_brine"))
                .lang("Moon Enriched Brine")
                .cnlang("月海富集卤水")
                .formula("(NaCl)16(MgCl2)2(CaCl2)(LiCl)6+Br?+I?+H2O")
                .liquid(new FluidBuilder().temperature(288).block().textures(true, true))
                .color(0x2D5274)
                .flags(DISABLE_DECOMPOSITION)
                .buildAndRegister();
        Acid = REGISTRATE.material(CTNHAstral.id("acid"))
                .cnlang("酸液")
                .liquid(new FluidBuilder().textures(true, true).block())
                .buildAndRegister();
    }

    public static void tagPrefixIgnore() {
        // Natural host rock, like GT's Stone; not a storage block containing nine dusts.
        TagPrefix.rock.setIgnoredBlock(Moonstone, MoonBlocks.MOON_STONE.get());
        TagPrefix.block.setIgnoredBlock(Marsstone, MarsBlocks.MARS_STONE.get());
    }

    public static class MaterialIcons {

        public static MaterialIconSet StarsteelIcon = new MaterialIconSet("starsteel", METALLIC);
    }
}
