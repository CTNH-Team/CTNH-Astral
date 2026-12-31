package com.ctnh.ctnhastral.common.ore;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.data.recipe.CustomTags;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.data.worldgen.ore.PlanetOres;
import com.ctnh.ctnhastral.data.worldgen.ore.PlanetVeinLayout;
import com.ctnh.ctnhastral.registry.worldgen.AstralOreBlocks;
import com.tterrag.registrate.util.entry.ItemEntry;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import static com.ctnh.ctnhastral.CTNHAstral.REGISTRATE;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.ASSEMBLER_RECIPES;

public final class PlanetMiningTools {

    private static final String KEY = "mining.ctnhastral.";
    public static final ItemEntry<Item> PROSPECTOR = REGISTRATE.<Item>item("planetary_prospector", Prospector::new)
            .cnlang("行星矿脉勘探仪")
            .model((ctx, prov) -> prov.generated(ctx, CTNHAstral.id("item/planetary_prospector")))
            .register();
    public static final ItemEntry<Item> DRILL_I = drill(1, "I");
    public static final ItemEntry<Item> DRILL_II = drill(2, "II");
    public static final ItemEntry<Item> DRILL_III = drill(3, "III");
    public static final ItemEntry<Item> DRILL_IV = drill(4, "IV");

    private PlanetMiningTools() {}

    public static void addRecipes(Consumer<FinishedRecipe> consumer) {
        ASSEMBLER_RECIPES.recipeBuilder(PROSPECTOR.getId())
                .inputItems(GTItems.SENSOR_HV.asStack(2))
                .inputItems(GTItems.EMITTER_HV.asStack())
                .inputItems(CustomTags.HV_CIRCUITS, 2)
                .inputItems(TagPrefix.plate, GTMaterials.StainlessSteel, 3)
                .inputFluids(GTMaterials.SolderingAlloy.getFluid(144))
                .outputItems(PROSPECTOR.asStack())
                .duration(200).EUt(GTValues.VA[GTValues.HV]).save(consumer);

        drillRecipe(consumer, DRILL_I, GTValues.HV, GTMaterials.StainlessSteel,
                GTItems.ELECTRIC_MOTOR_HV, GTItems.ELECTRIC_PISTON_HV);
        drillRecipe(consumer, DRILL_II, GTValues.EV, GTMaterials.Titanium,
                GTItems.ELECTRIC_MOTOR_EV, GTItems.ELECTRIC_PISTON_EV);
        drillRecipe(consumer, DRILL_III, GTValues.IV, GTMaterials.TungstenSteel,
                GTItems.ELECTRIC_MOTOR_IV, GTItems.ELECTRIC_PISTON_IV);
        drillRecipe(consumer, DRILL_IV, GTValues.LuV, GTMaterials.RhodiumPlatedPalladium,
                GTItems.ELECTRIC_MOTOR_LuV, GTItems.ELECTRIC_PISTON_LuV);
    }

    private static void drillRecipe(Consumer<FinishedRecipe> consumer, ItemEntry<Item> drill, int voltage,
                                    Material metal, ItemEntry<Item> motor, ItemEntry<Item> piston) {
        ASSEMBLER_RECIPES.recipeBuilder(drill.getId())
                .inputItems(motor.asStack(2))
                .inputItems(piston.asStack())
                .inputItems(CustomTags.CIRCUITS_ARRAY[voltage], 2)
                .inputItems(TagPrefix.plate, metal, 4)
                .inputItems(TagPrefix.gem, GTMaterials.Diamond, 2)
                .inputFluids(GTMaterials.SolderingAlloy.getFluid(288))
                .outputItems(drill.asStack())
                .duration(400).EUt(GTValues.VA[voltage]).save(consumer);
    }

    private static ItemEntry<Item> drill(int tier, String numeral) {
        String name = "bedrock_drill_" + tier;
        return REGISTRATE.<Item>item(name, p -> new Drill(p, tier))
                .cnlang("手持基岩矿机 " + numeral)
                .lang("Bedrock Drill " + numeral)
                .model((ctx, prov) -> prov.generated(ctx, CTNHAstral.id("item/" + name)))
                .register();
    }

    public static void init() {
        REGISTRATE.addRawLang(KEY + "scan", "Use to survey the vein in your current chunk.", "右键勘探所在区块的矿脉。");
        REGISTRATE.addRawLang(KEY + "drill", "Use on bedrock ore or the bedrock directly above it.",
                "右键基岩矿石或其正上方的基岩开采。");
        REGISTRATE.addRawLang(KEY + "efficiency", "Higher tiers conserve reserves without changing grade.",
                "等级越高，储量消耗越低，矿石品位不变。");
        REGISTRATE.addRawLang(KEY + "none", "No mineralization detected here.", "此处未探测到矿化迹象。");
        REGISTRATE.addRawLang(KEY + "partial", "Survey incomplete. Explore the surrounding chunks and retry.",
                "勘探数据不全，请探索相邻区块后重试。");
        REGISTRATE.addRawLang(KEY + "grades", "%s × %s chunks | Poor %s%% · Normal %s%% · Rich %s%%",
                "%s × %s 区块 | 贫瘠 %s%% · 普通 %s%% · 富集 %s%%");
        REGISTRATE.addRawLang(KEY + "bedrock", "Bedrock chunk [%s, %s] | %s basic extractions left",
                "基岩矿区块 [%s, %s] | 剩余储量相当于基础开采 %s 次");
        REGISTRATE.addRawLang(KEY + "absent", "No bedrock deposit.", "未发现基岩矿藏。");
        REGISTRATE.addRawLang(KEY + "empty", "This deposit is depleted.", "该基岩矿藏已枯竭。");
    }

    private static class Prospector extends Item {

        private Prospector(Properties properties) {
            super(properties.durability(512));
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable(KEY + "scan").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!PlanetOres.isMoon(level)) return InteractionResultHolder.pass(stack);
            if (level instanceof ServerLevel server) {
                survey(server, player);
                player.getCooldowns().addCooldown(this, 20);
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        private static void survey(ServerLevel level, Player player) {
            ChunkPos chunk = player.chunkPosition();
            boolean shallow = report(level, player, PlanetOres.shallowSite(level, chunk.x, chunk.z));
            boolean deep = report(level, player, PlanetOres.site(level, chunk.x, chunk.z));
            if (!shallow && !deep)
                player.displayClientMessage(Component.translatable(KEY + "none"), true);
        }

        private static boolean report(ServerLevel level, Player player, PlanetVeinLayout.Site site) {
            if (site == null) return false;
            int[] counts = PlanetReserves.composition(level, site.id());
            if (counts.length == 0) return false;
            if (!PlanetReserves.ready(level, site.id(), site.size() * site.size())) {
                player.displayClientMessage(Component.translatable(KEY + "partial"), true);
                return true;
            }
            int total = Arrays.stream(counts).sum();
            if (total == 0) return false;
            // Read the initial distribution, not the ore blocks left after hand mining.
            int[] grades = new int[3];
            var minerals = Component.empty();
            for (OreKind kind : OreKind.values()) {
                int amount = 0;
                for (int i = 0; i < grades.length; i++) {
                    int weight = counts[kind.ordinal() * grades.length + i];
                    grades[i] += weight;
                    amount += weight;
                }
                if (amount == 0) continue;
                if (!minerals.getSiblings().isEmpty()) minerals.append(" · ");
                minerals.append(kind.material().getLocalizedName()).append(" " + percent(amount, total) + "%");
            }
            var vein = PlanetOres.plan(level, site).vein();
            player.displayClientMessage(Component.literal(site.shallow() ? "↑ " : "↓ ")
                    .append(Component.translatable("vein.ctnhastral." + vein.id))
                    .append(" | ").append(minerals).withStyle(ChatFormatting.AQUA), false);
            player.displayClientMessage(Component.translatable(KEY + "grades", site.size(), site.size(),
                    percent(grades[0], total), percent(grades[1], total), percent(grades[2], total)), false);
            player.displayClientMessage(PlanetReserves.hasBedrock(level, site.id()) ?
                    Component.translatable(KEY + "bedrock", site.bedrockChunkX(), site.bedrockChunkZ(),
                            PlanetReserves.remaining(level, site.id())) :
                    Component.translatable(KEY + "absent"), false);
            return true;
        }

        private static double percent(int count, int total) {
            return Math.round(1000.0 * count / total) / 10.0;
        }
    }

    private static class Drill extends Item {

        private final int tier;

        private Drill(Properties properties, int tier) {
            super(properties.durability(512 * tier));
            this.tier = tier;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable(KEY + "drill").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable(KEY + "efficiency").withStyle(ChatFormatting.GRAY));
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            BlockPos target = context.getClickedPos();
            Player player = context.getPlayer();
            Level level = context.getLevel();
            if (player == null || !player.mayBuild() || !PlanetOres.isMoon(level)) return InteractionResult.PASS;
            BlockPos pos = target.atY(level.getMinBuildHeight());
            if (target.getY() > pos.getY() + 4 ||
                    (!target.equals(pos) && !level.getBlockState(target).is(Blocks.BEDROCK)) ||
                    !AstralOreBlocks.isBedrock(level.getBlockState(pos)))
                return InteractionResult.PASS;
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            ChunkPos chunk = new ChunkPos(pos);
            var site = PlanetOres.site(server, chunk.x, chunk.z);
            if (site == null || !site.hasBedrock() || chunk.x != site.bedrockChunkX() ||
                    chunk.z != site.bedrockChunkZ() || !site.bedrock(pos.getX(), pos.getZ()))
                return InteractionResult.FAIL;
            if (!PlanetReserves.ready(server, site.id(), site.size() * site.size())) {
                player.displayClientMessage(Component.translatable(KEY + "partial"), true);
                return InteractionResult.FAIL;
            }
            ItemStack output = PlanetReserves.mine(server, site.id(), pos, tier);
            if (output.isEmpty()) {
                player.displayClientMessage(Component.translatable(KEY + "empty"), true);
                return InteractionResult.FAIL;
            }
            if (!player.getInventory().add(output)) player.drop(output, false);
            player.getCooldowns().addCooldown(this, 24 - tier * 4);
            context.getItemInHand().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(context.getHand()));
            return InteractionResult.CONSUME;
        }
    }
}
