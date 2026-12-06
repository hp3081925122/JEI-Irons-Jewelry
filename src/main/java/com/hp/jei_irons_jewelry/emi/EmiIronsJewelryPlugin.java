package com.hp.jei_irons_jewelry.emi;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.JewelryDataCache;
import com.hp.jei_irons_jewelry.data.JewelryTradeRecipe;
import com.hp.jei_irons_jewelry.data.MaterialInfoRecipe;
import com.hp.jei_irons_jewelry.data.PatternInfoRecipe;
import io.redspace.ironsjewelry.core.data.JewelryData;
import io.redspace.ironsjewelry.core.data.StoredPatternData;
import io.redspace.ironsjewelry.registry.ItemRegistry;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.world.item.ItemStack;

// 注册 JEI Irons Jewelry 的原生 EMI 分类、工作台催化剂、精确组件对比规则与信息页。
@EmiEntrypoint
public final class EmiIronsJewelryPlugin implements EmiPlugin {
    // 复用与 JEI 完全一致的分类 ID，防止 JEMI 对复杂滚动界面生成重复桥接页。
    public static final EmiRecipeCategory MATERIALS = new EmiRecipeCategory(
            JeiIronsJewelry.id("materials"),
            EmiStack.of(JewelryDataCache.getMaterialCategoryIcon())
    );
    public static final EmiRecipeCategory PATTERNS = new EmiRecipeCategory(
            JeiIronsJewelry.id("patterns"),
            EmiStack.of(JewelryDataCache.getPatternCategoryIcon())
    );
    public static final EmiRecipeCategory TRADES = new EmiRecipeCategory(
            JeiIronsJewelry.id("trades"),
            EmiStack.of(JewelryDataCache.getTradeCategoryIcon())
    );

    @Override
    public void register(EmiRegistry registry) {
        registerComparisons(registry);

        registry.addCategory(MATERIALS);
        registry.addCategory(PATTERNS);
        registry.addCategory(TRADES);

        EmiStack station = EmiStack.of(JewelryDataCache.getStationIcon());
        EmiStack guide = EmiStack.of(JewelryDataCache.getGuideIcon());
        registry.addWorkstation(MATERIALS, station);
        registry.addWorkstation(MATERIALS, guide);
        registry.addWorkstation(PATTERNS, station);
        registry.addWorkstation(PATTERNS, guide);
        registry.addWorkstation(TRADES, station);

        JewelryDataCache.Snapshot snapshot = JewelryDataCache.rebuild();

        for (MaterialInfoRecipe material : snapshot.materials()) {
            registry.addRecipe(new EmiMaterialInfoRecipe(material));
        }

        for (PatternInfoRecipe pattern : snapshot.patterns()) {
            if (!pattern.exampleJewelry().isEmpty()) {
                registry.addEmiStack(EmiStack.of(pattern.exampleJewelry()));
            }
            if (pattern.artisanScroll() != null && !pattern.artisanScroll().isEmpty()) {
                registry.addEmiStack(EmiStack.of(pattern.artisanScroll()));
            }
            registry.addRecipe(new EmiPatternInfoRecipe(pattern));
        }

        for (JewelryTradeRecipe trade : snapshot.trades()) {
            registry.addRecipe(new EmiJewelryTradeRecipe(trade));
        }
    }

    // 按饰品图案 ID 区分戒指、项链与工匠卷轴，确保 EMI 中查询精准命中对应图案。
    private static void registerComparisons(EmiRegistry registry) {
        Comparison scrollComparison = Comparison.compareData(stack -> {
            ItemStack itemStack = stack.getItemStack();
            if (StoredPatternData.has(itemStack)) {
                var stored = StoredPatternData.get(itemStack);
                if (stored != null && stored.getKey() != null) {
                    return stored.getKey().location().toString();
                }
            }
            return "";
        });
        registry.setDefaultComparison(ItemRegistry.RECIPE.get(), scrollComparison);

        Comparison jewelryComparison = Comparison.compareData(stack -> {
            ItemStack itemStack = stack.getItemStack();
            JewelryData data = JewelryData.get(itemStack);
            if (data.isValid() && data.pattern() != null && data.pattern().getKey() != null) {
                return data.pattern().getKey().location().toString();
            }
            return "";
        });
        registry.setDefaultComparison(ItemRegistry.RING.get(), jewelryComparison);
        registry.setDefaultComparison(ItemRegistry.NECKLACE.get(), jewelryComparison);
    }
}
