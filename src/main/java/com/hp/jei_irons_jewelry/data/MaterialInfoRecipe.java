package com.hp.jei_irons_jewelry.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

// 珠宝材料属性与品质图鉴的共享展示与查询模型，供 JEI 与 EMI 共用。
public record MaterialInfoRecipe(
        ResourceLocation materialId,
        Component displayName,
        double quality,
        List<ItemStack> ingredients,
        List<Component> categoryTags,
        List<BonusEntry> bonuses,
        List<CompatiblePattern> compatiblePatterns
) {
    // 材料在对应加成类型下提供的具体词条条目。
    public record BonusEntry(
            Component parameterName,
            Component summary
    ) {
    }

    // 兼容当前材料的饰品图案与对应部件信息。
    public record CompatiblePattern(
            ResourceLocation patternId,
            Component patternName,
            ItemStack exampleJewelry,
            List<PartUsage> usages
    ) {
    }

    // 材料在某图案中的单个部件用法。
    public record PartUsage(
            Component partName,
            int materialCost,
            boolean primaryQualityPart
    ) {
    }
}
