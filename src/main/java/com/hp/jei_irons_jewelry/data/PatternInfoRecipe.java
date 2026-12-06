package com.hp.jei_irons_jewelry.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 饰品图案详情与工匠卷轴获取途径的共享模型，供 JEI 与 EMI 共用。
public record PatternInfoRecipe(
        ResourceLocation patternId,
        Component displayName,
        ItemStack exampleJewelry,
        @Nullable ItemStack artisanScroll,
        boolean unlockedByDefault,
        double qualityMultiplier,
        Component slotTypeName,
        List<PartDetail> parts,
        List<Component> acquireSources
) {
    // 图案中的单个部件槽位、允许材料与对应词条说明。
    public record PartDetail(
            Component partName,
            int materialCost,
            boolean primaryQualityPart,
            List<ItemStack> allowedIngredients,
            List<Component> allowedMaterialNames,
            List<Component> bonuses
    ) {
    }
}
