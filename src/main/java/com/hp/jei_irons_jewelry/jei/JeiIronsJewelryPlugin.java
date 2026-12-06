package com.hp.jei_irons_jewelry.jei;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.JewelryDataCache;
import com.hp.jei_irons_jewelry.data.JewelryTradeRecipe;
import com.hp.jei_irons_jewelry.data.MaterialInfoRecipe;
import com.hp.jei_irons_jewelry.data.PatternInfoRecipe;
import io.redspace.ironsjewelry.core.data.JewelryData;
import io.redspace.ironsjewelry.core.data.StoredPatternData;
import io.redspace.ironsjewelry.registry.ItemRegistry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.advanced.ISimpleRecipeManagerPlugin;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.jei.runtime.IndexedLookupPlugin;
import org.hp.hpslib.jei.runtime.RuntimeRecipeSync;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// 注册 JEI Irons Jewelry 的材料图鉴、图案详情与珠宝交易分类，并通过 HPSlib 托管运行时热同步。
@JeiPlugin
public final class JeiIronsJewelryPlugin implements IModPlugin {
    private static final ResourceLocation UID = JeiIronsJewelry.id("jei_plugin");

    private static final RuntimeRecipeSync<MaterialInfoRecipe> MATERIAL_SYNC = new RuntimeRecipeSync<>(MaterialInfoCategory.RECIPE_KEY);
    private static final RuntimeRecipeSync<PatternInfoRecipe> PATTERN_SYNC = new RuntimeRecipeSync<>(PatternInfoCategory.RECIPE_KEY);
    private static final RuntimeRecipeSync<JewelryTradeRecipe> TRADE_SYNC = new RuntimeRecipeSync<>(JewelryTradeCategory.RECIPE_KEY);

    private static final IndexedLookupPlugin<MaterialInfoRecipe> MATERIAL_LOOKUP =
            new IndexedLookupPlugin<>(JewelryDataCache::getMaterialRecipes, MaterialInfoRecipe::ingredients);

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new MaterialInfoCategory(guiHelper, JewelryDataCache.getMaterialCategoryIcon()),
                new PatternInfoCategory(guiHelper, JewelryDataCache.getPatternCategoryIcon()),
                new JewelryTradeCategory(guiHelper, JewelryDataCache.getTradeCategoryIcon())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        JewelryDataCache.Snapshot snapshot = JewelryDataCache.getOrBuild();
        MaterialInfoCategory.RECIPE_KEY.registerRecipes(registration, snapshot.materials());
        PatternInfoCategory.RECIPE_KEY.registerRecipes(registration, snapshot.patterns());
        JewelryTradeCategory.RECIPE_KEY.registerRecipes(registration, snapshot.trades());

        MATERIAL_SYNC.markRegistered(snapshot.materials());
        PATTERN_SYNC.markRegistered(snapshot.patterns());
        TRADE_SYNC.markRegistered(snapshot.trades());
        MATERIAL_LOOKUP.invalidateCache();
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        ItemStack station = JewelryDataCache.getStationIcon();
        ItemStack guide = JewelryDataCache.getGuideIcon();

        MaterialInfoCategory.RECIPE_KEY.registerCatalyst(registration, station);
        MaterialInfoCategory.RECIPE_KEY.registerCatalyst(registration, guide);

        PatternInfoCategory.RECIPE_KEY.registerCatalyst(registration, station);
        PatternInfoCategory.RECIPE_KEY.registerCatalyst(registration, guide);

        JewelryTradeCategory.RECIPE_KEY.registerCatalyst(registration, station);
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        MaterialInfoCategory.RECIPE_KEY.registerLookupPlugin(registration, MATERIAL_LOOKUP);
        PatternInfoCategory.RECIPE_KEY.registerLookupPlugin(registration, new PatternLookupPlugin());
        JewelryTradeCategory.RECIPE_KEY.registerLookupPlugin(registration, new TradeLookupPlugin());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        MATERIAL_SYNC.onRuntimeAvailable(jeiRuntime);
        PATTERN_SYNC.onRuntimeAvailable(jeiRuntime);
        TRADE_SYNC.onRuntimeAvailable(jeiRuntime);

        if (MATERIAL_SYNC.getRegisteredCount() == 0
                && PATTERN_SYNC.getRegisteredCount() == 0
                && TRADE_SYNC.getRegisteredCount() == 0) {
            refreshRuntimeRecipes();
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        MATERIAL_SYNC.onRuntimeUnavailable();
        PATTERN_SYNC.onRuntimeUnavailable();
        TRADE_SYNC.onRuntimeUnavailable();
        MATERIAL_LOOKUP.invalidateCache();
    }

    // 数据包或标签重载后安全刷新 JEI 中的三类配方。
    public static void refreshRuntimeRecipes() {
        if (MATERIAL_SYNC.getRuntime().isEmpty()) {
            return;
        }
        JewelryDataCache.Snapshot snapshot = JewelryDataCache.getOrBuild();
        MATERIAL_SYNC.replaceRecipes(snapshot.materials());
        PATTERN_SYNC.replaceRecipes(snapshot.patterns());
        TRADE_SYNC.replaceRecipes(snapshot.trades());
        MATERIAL_LOOKUP.invalidateCache();
    }

    // 提取饰品或工匠卷轴物品栈中精确绑定的图案 ID。
    private static @Nullable ResourceLocation extractPatternId(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (StoredPatternData.has(stack)) {
            var stored = StoredPatternData.get(stack);
            if (stored != null && stored.getKey() != null) {
                return stored.getKey().location();
            }
        }
        JewelryData data = JewelryData.get(stack);
        if (data.isValid() && data.pattern() != null && data.pattern().getKey() != null) {
            return data.pattern().getKey().location();
        }
        return null;
    }

    // 按精确图案组件匹配工匠卷轴与饰品，避免同类戒指/项链返回全部图案。
    private static final class PatternLookupPlugin implements ISimpleRecipeManagerPlugin<PatternInfoRecipe> {
        @Override
        public boolean isHandledInput(ITypedIngredient<?> ingredient) {
            return !findMatching(ingredient).isEmpty();
        }

        @Override
        public boolean isHandledOutput(ITypedIngredient<?> ingredient) {
            return !findMatching(ingredient).isEmpty();
        }

        @Override
        public List<PatternInfoRecipe> getRecipesForInput(ITypedIngredient<?> ingredient) {
            return findMatching(ingredient);
        }

        @Override
        public List<PatternInfoRecipe> getRecipesForOutput(ITypedIngredient<?> ingredient) {
            return findMatching(ingredient);
        }

        @Override
        public List<PatternInfoRecipe> getAllRecipes() {
            return JewelryDataCache.getPatternRecipes();
        }

        private static List<PatternInfoRecipe> findMatching(ITypedIngredient<?> ingredient) {
            ItemStack stack = ingredient.getItemStack().orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) {
                return List.of();
            }
            List<PatternInfoRecipe> all = JewelryDataCache.getPatternRecipes();
            if (all.isEmpty()) {
                return List.of();
            }
            ResourceLocation exactPatternId = extractPatternId(stack);
            if (exactPatternId != null) {
                List<PatternInfoRecipe> matched = new ArrayList<>(1);
                for (PatternInfoRecipe recipe : all) {
                    if (recipe.patternId().equals(exactPatternId)) {
                        matched.add(recipe);
                    }
                }
                return matched;
            }
            if (stack.is(ItemRegistry.RECIPE.get())) {
                List<PatternInfoRecipe> scrollRecipes = new ArrayList<>();
                for (PatternInfoRecipe recipe : all) {
                    if (recipe.artisanScroll() != null) {
                        scrollRecipes.add(recipe);
                    }
                }
                return scrollRecipes;
            }
            if (stack.is(ItemRegistry.RING.get()) || stack.is(ItemRegistry.NECKLACE.get())) {
                List<PatternInfoRecipe> byItemType = new ArrayList<>();
                for (PatternInfoRecipe recipe : all) {
                    if (recipe.exampleJewelry().is(stack.getItem())) {
                        byItemType.add(recipe);
                    }
                }
                return byItemType;
            }
            return List.of();
        }
    }

    // 交易查询插件：支持对普通宝石/金属按物品匹配，对工匠卷轴与成品饰品按精确图案匹配。
    private static final class TradeLookupPlugin implements ISimpleRecipeManagerPlugin<JewelryTradeRecipe> {
        @Override
        public boolean isHandledInput(ITypedIngredient<?> ingredient) {
            return !findMatching(ingredient, true).isEmpty();
        }

        @Override
        public boolean isHandledOutput(ITypedIngredient<?> ingredient) {
            return !findMatching(ingredient, false).isEmpty();
        }

        @Override
        public List<JewelryTradeRecipe> getRecipesForInput(ITypedIngredient<?> ingredient) {
            return findMatching(ingredient, true);
        }

        @Override
        public List<JewelryTradeRecipe> getRecipesForOutput(ITypedIngredient<?> ingredient) {
            return findMatching(ingredient, false);
        }

        @Override
        public List<JewelryTradeRecipe> getAllRecipes() {
            return JewelryDataCache.getTradeRecipes();
        }

        private static List<JewelryTradeRecipe> findMatching(ITypedIngredient<?> ingredient, boolean checkInputs) {
            ItemStack query = ingredient.getItemStack().orElse(ItemStack.EMPTY);
            if (query.isEmpty()) {
                return List.of();
            }
            ResourceLocation queryPattern = extractPatternId(query);
            List<JewelryTradeRecipe> result = new ArrayList<>();
            for (JewelryTradeRecipe recipe : JewelryDataCache.getTradeRecipes()) {
                if (matchesGroup(recipe, query, queryPattern, checkInputs)) {
                    result.add(recipe);
                }
            }
            return result;
        }

        private static boolean matchesGroup(
                JewelryTradeRecipe recipe,
                ItemStack query,
                @Nullable ResourceLocation queryPattern,
                boolean checkInputs
        ) {
            for (JewelryTradeRecipe.TradeOfferEntry offer : recipe.offers()) {
                List<ItemStack> candidates = checkInputs ? offer.primaryInputs() : offer.outputs();
                for (ItemStack candidate : candidates) {
                    if (matchesStack(candidate, query, queryPattern)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static boolean matchesStack(ItemStack candidate, ItemStack query, @Nullable ResourceLocation queryPattern) {
            if (!candidate.is(query.getItem())) {
                return false;
            }
            if (queryPattern != null) {
                ResourceLocation candidatePattern = extractPatternId(candidate);
                return candidatePattern != null && candidatePattern.equals(queryPattern);
            }
            return true;
        }
    }
}
