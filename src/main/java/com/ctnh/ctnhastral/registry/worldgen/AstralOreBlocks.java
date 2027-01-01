package com.ctnh.ctnhastral.registry.worldgen;

import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet;
import com.gregtechceu.gtceu.utils.FormattingUtil;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.common.Tags;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.client.render.SiliconCrystalColors;
import com.ctnh.ctnhastral.common.ore.MoonVein;
import com.ctnh.ctnhastral.common.ore.OreGrade;
import com.ctnh.ctnhastral.common.ore.OreKind;
import com.tterrag.registrate.util.entry.BlockEntry;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

import static com.ctnh.ctnhastral.CTNHAstral.REGISTRATE;

/** The collectible block identifies the mineral and grade. Only its local host varies in the world. */
public final class AstralOreBlocks {

    private enum Host implements StringRepresentable {

        MOON_STONE(MoonBlocks.MOON_STONE, "stones/moon_stone"),
        MOON_COBBLESTONE(MoonBlocks.MOON_COBBLESTONE, "stones/moon_cobblestone"),
        ANORTHOSITE(MoonBlocks.MOON_ANORTHOSITE),
        BROKEN_ANORTHOSITE(MoonBlocks.MOON_BROKEN_ANORTHOSITE),
        BASALT(MoonBlocks.MOON_BASALT),
        FRACTURED(MoonBlocks.MOON_FRACTURED_BASALT),
        VESICULAR(MoonBlocks.MOON_VESICULAR_BASALT),
        COOLED(MoonBlocks.MOON_COOLED_BASALT),
        DEEP(MoonBlocks.DEEP_MOON_BASALT),
        DEEP_FRACTURED(MoonBlocks.DEEP_MOON_FRACTURED_BASALT),
        DEEP_VESICULAR(MoonBlocks.DEEP_MOON_VESICULAR_BASALT),
        SILICON_CRUST(MoonBlocks.SILICON_CRUST, "silicon_crystal/silicon_crust"),
        BRECCIA(MoonBlocks.SILICON_BRECCIA, "silicon_crystal/silicon_breccia"),
        MARS_STONE(MarsBlocks.MARS_STONE, "mars/stone/black_basalt"),
        BLACK_BASALT(MarsBlocks.BLACK_BASALT, "mars/stone/black_basalt"),
        HEMATITE(MarsBlocks.HEMATITE_SOIL, "mars/dirt/hematite_soil"),
        RUST(MarsBlocks.RUST_BLOCK, "mars/stone/rust_block"),
        OBSIDIAN(MarsBlocks.OBSIDIAN_CHANNEL, "mars/stone/obsidian_channel"),
        SULFURIC(MarsBlocks.SULFURIC_CRUST, "mars/stone/sulfuric_crust"),
        ASTRAL_STONE(AstralBlocks.ASTRAL_STONE, "stones/astral_stone"),
        ASTRAL_COBBLESTONE(AstralBlocks.ASTRAL_COBBLESTONE, "stones/astral_cobblestone");

        final BlockEntry<Block> entry;
        final ResourceLocation texture;

        Host(BlockEntry<Block> entry) {
            this(entry, "moon/geology/" + entry.getId().getPath());
        }

        Host(BlockEntry<Block> entry, String texture) {
            this.entry = entry;
            this.texture = CTNHAstral.id("block/" + texture);
        }

        @Override
        public String getSerializedName() {
            return entry.getId().getPath();
        }
    }

    private static final EnumProperty<Host> HOST = EnumProperty.create("host", Host.class);
    private static final Map<OreKind, Map<OreGrade, BlockEntry<OreBlock>>> ORES = new EnumMap<>(OreKind.class);
    private static final Map<String, OreKind> SCAN_IDS = new HashMap<>();
    private static final Map<MoonVein, Map<OreKind, BlockEntry<OreBlock>>> BEDROCK = new EnumMap<>(MoonVein.class);
    private static final Map<MoonVein, BlockEntry<OreBlock>> DEPLETED = new EnumMap<>(MoonVein.class);

    private AstralOreBlocks() {}

    private static class OreBlock extends Block {

        final OreKind kind;
        final OreGrade grade;
        final MoonVein vein;

        OreBlock(Properties properties, OreKind kind, OreGrade grade, MoonVein vein) {
            super(properties);
            this.kind = kind;
            this.grade = grade;
            this.vein = vein;
        }
    }

    private static final class HostedOre extends OreBlock {

        HostedOre(Properties properties, OreKind kind, OreGrade grade) {
            super(properties, kind, grade, null);
            registerDefaultState(defaultBlockState().setValue(HOST, Host.MOON_STONE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(HOST);
        }
    }

    // Resolve suppliers only on the first terrain query, after block registration has finished.
    private static final class Hosts {

        static final Map<Block, Host> BY_BLOCK = new IdentityHashMap<>();
        static {
            for (Host host : Host.values()) BY_BLOCK.put(host.entry.get(), host);
        }
    }

    public static BlockState ore(BlockState host, OreKind kind, OreGrade grade) {
        if (grade.crushedCount() == 0) throw new IllegalArgumentException("Bedrock requires a vein");
        Host rock = Hosts.BY_BLOCK.get(host.getBlock());
        return rock == null ? null : ORES.get(kind).get(grade).getDefaultState().setValue(HOST, rock);
    }

    public static ItemStack oreStack(OreKind kind, OreGrade grade) {
        return ORES.get(kind).get(grade).asStack();
    }

    public static BlockState bedrock(MoonVein vein, long siteId, int x, int z) {
        return BEDROCK.get(vein).get(vein.inclusion(siteId, x, z)).getDefaultState();
    }

    public static boolean legacyBedrock(BlockState state) {
        return isBedrock(state) && ((OreBlock) state.getBlock()).vein == null;
    }

    public static BlockState depleted(BlockState state) {
        if (!(state.getBlock() instanceof OreBlock ore) || ore.grade != OreGrade.BEDROCK) return state;
        return (ore.vein == null ? ORES.get(ore.kind).get(OreGrade.DEPLETED) : DEPLETED.get(ore.vein))
                .getDefaultState();
    }

    public static OreKind kind(BlockState state) {
        return state.getBlock() instanceof OreBlock ore ? ore.kind : null;
    }

    public static OreGrade grade(BlockState state) {
        return state.getBlock() instanceof OreBlock ore ? ore.grade : null;
    }

    public static boolean isBedrock(BlockState state) {
        OreGrade grade = grade(state);
        return grade == OreGrade.BEDROCK || grade == OreGrade.DEPLETED;
    }

    public static void init() {
        for (OreKind kind : OreKind.values()) {
            var grades = new EnumMap<OreGrade, BlockEntry<OreBlock>>(OreGrade.class);
            for (OreGrade grade : OreGrade.values()) {
                // Only the original eight minerals have legacy single-material bedrock IDs.
                if (grade.crushedCount() == 0 && !kind.hasLegacyBedrock()) continue;
                var entry = register(kind, grade, null);
                grades.put(grade, entry);
                if (grade.crushedCount() > 0) SCAN_IDS.put(entry.getId().toString(), kind);
            }
            ORES.put(kind, grades);
        }
        for (MoonVein vein : MoonVein.values()) {
            REGISTRATE.addRawLang("vein.ctnhastral." + vein.id, vein.english, vein.chinese);
            var variants = new EnumMap<OreKind, BlockEntry<OreBlock>>(OreKind.class);
            for (var kind : vein.minerals) variants.put(kind, register(kind, OreGrade.BEDROCK, vein));
            BEDROCK.put(vein, variants);
            DEPLETED.put(vein, register(vein.minerals.get(0), OreGrade.DEPLETED, vein));
        }
    }

    /** Translate GTM's serialized ore scan entries without scanning the same chunk twice. */
    public static void normalizeScan(String[][][] data) {
        for (var row : data) {
            for (var column : row) {
                if (column == null) continue;
                for (int i = 0; i < column.length; i++) {
                    var kind = SCAN_IDS.get(column[i]);
                    if (kind != null) column[i] = "material_" + kind.material();
                }
            }
        }
    }

    private static String overlay(OreKind kind, OreGrade grade) {
        if (grade == OreGrade.BEDROCK || grade == OreGrade.DEPLETED) return grade.getSerializedName();
        var icons = kind.material().getMaterialIconSet();
        String folder = icons == MaterialIconSet.QUARTZ ? "quartz/" : icons == MaterialIconSet.FINE ? "fine/" : "";
        return folder + grade.getSerializedName();
    }

    private static String modelName(OreKind kind, OreGrade grade, Host host) {
        return "block/ore/" + overlay(kind, grade) + "/" + (host == null ? "bedrock" : host.getSerializedName());
    }

    private static BlockEntry<OreBlock> register(OreKind kind, OreGrade grade, MoonVein vein) {
        boolean bedrock = grade == OreGrade.BEDROCK || grade == OreGrade.DEPLETED;
        String prefix = grade == OreGrade.NORMAL ? "" : grade.getSerializedName() + "_";
        String name = (vein == null ? "" : vein.id + "_") + prefix + kind.getSerializedName() + "_ore";
        String suffix = kind.chinese().endsWith("矿") ? "石" : "矿石";
        if (kind == OreKind.LUNAR_SILICON_CRYSTAL || kind == OreKind.ARMALCOLITE) suffix = "";
        String label = grade.chinese() + kind.chinese() + suffix;
        String mineral = kind.getSerializedName().replaceFirst("^moon_", "");
        String english = FormattingUtil.toEnglishName(prefix + mineral + "_ore");
        if (vein != null) {
            if (grade == OreGrade.DEPLETED) {
                name = vein.id + "_depleted_bedrock";
                label = "枯竭基岩矿";
                english = "Depleted Bedrock Ore";
            }
            label = vein.chinese + " · " + label;
            english = vein.english + " · " + english;
        }
        var builder = REGISTRATE.<OreBlock>block(name, p -> bedrock ? new OreBlock(p, kind, grade, vein) :
                new HostedOre(p, kind, grade))
                .cnlang(label).lang(english)
                .initialProperties(() -> bedrock ? Blocks.BEDROCK : Blocks.IRON_ORE)
                .properties(p -> bedrock ? p.noLootTable().pushReaction(PushReaction.BLOCK) : p)
                .color(() -> () -> (state, level, pos, tint) -> {
                    if (tint == 1 && grade != OreGrade.DEPLETED) return kind.material().getLayerARGB(0);
                    if (tint == 0 && !bedrock && state.getValue(HOST) == Host.SILICON_CRUST && pos != null)
                        return SiliconCrystalColors.color(pos.getX(), pos.getY(), pos.getZ(), .30F);
                    return -1;
                })
                .blockstate((ctx, prov) -> prov.getVariantBuilder(ctx.getEntry()).forAllStates(state -> {
                    Host host = bedrock ? null : state.getValue(HOST);
                    ConfiguredModel[] variants = new ConfiguredModel[3];
                    for (int i = 0; i < variants.length; i++) {
                        String variant = i == 0 ? "" : "_" + i;
                        var model = prov.models().withExistingParent(modelName(kind, grade, host) + variant,
                                CTNHAstral.id("block/planetary_ore"))
                                .texture("rock", bedrock ? prov.mcLoc("block/bedrock") : host.texture)
                                .texture("ore", CTNHAstral.id("block/ore/" + overlay(kind, grade) + variant));
                        variants[i] = new ConfiguredModel(model);
                    }
                    return variants;
                }));
        if (bedrock) return builder.loot((tables, block) -> {}).register();
        return builder.tag(BlockTags.MINEABLE_WITH_PICKAXE, Tags.Blocks.ORES)
                .loot((tables, block) -> tables.add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(AstralOreItems.raw(kind, grade).getItem())))))
                .item(BlockItem::new)
                .model((ctx, prov) -> prov.withExistingParent(ctx.getName(),
                        CTNHAstral.id(modelName(kind, grade, Host.MOON_STONE))))
                .color(() -> () -> (stack, tint) -> tint == 1 ? kind.material().getLayerARGB(0) : -1)
                .build().register();
    }
}
