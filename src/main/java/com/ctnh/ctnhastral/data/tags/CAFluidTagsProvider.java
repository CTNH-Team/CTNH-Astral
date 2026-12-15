package com.ctnh.ctnhastral.data.tags;

import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.FluidTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

import com.ctnh.ctnhastral.CTNHAstral;
import com.ctnh.ctnhastral.common.space.CASpaceTiers;
import com.ctnh.ctnhastral.common.space.RocketFuelTypes;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * 火箭燃料等级标签。
 *
 * <p>
 * {@code ctnhastral:rocket_fuel/tierN} 表示该流体可以作为 N 级火箭燃料使用（热值 / 密度取该等级的默认值）。
 * 正式燃料内容就位前，tier2 / tier3 先用现成流体占位，方便验证"目的地等级 ≤ 燃料等级"的门槛。
 * </p>
 */
public class CAFluidTagsProvider extends FluidTagsProvider {

    public CAFluidTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                               @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, CTNHAstral.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // 内置燃料也打上等级标签，方便数据包/整合包按标签统一查询
        tag(RocketFuelTypes.tierTag(CASpaceTiers.MOON)).add(GTMaterials.RocketFuel.getFluid());
        // 占位：tier2 用高标号柴油，tier3 用偏二甲肼；后续换成正式的 CTNH 燃料即可
        tag(RocketFuelTypes.tierTag(CASpaceTiers.MARS)).add(GTMaterials.CetaneBoostedDiesel.getFluid());
        tag(RocketFuelTypes.tierTag(CASpaceTiers.VENUS)).add(GTMaterials.Dimethylhydrazine.getFluid());
    }
}
