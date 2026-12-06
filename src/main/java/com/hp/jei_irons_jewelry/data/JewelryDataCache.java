package com.hp.jei_irons_jewelry.data;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import io.redspace.ironsjewelry.IronsJewelry;
import io.redspace.ironsjewelry.core.MaterialModifierDataHandler;
import io.redspace.ironsjewelry.core.data.Bonus;
import io.redspace.ironsjewelry.core.data.JewelryData;
import io.redspace.ironsjewelry.core.data.MaterialDefinition;
import io.redspace.ironsjewelry.core.data.PartDefinition;
import io.redspace.ironsjewelry.core.data.PartIngredient;
import io.redspace.ironsjewelry.core.data.PatternDefinition;
import io.redspace.ironsjewelry.core.parameters.IBonusParameterType;
import io.redspace.ironsjewelry.item.PatternRecipeItem;
import io.redspace.ironsjewelry.registry.BlockRegistry;
import io.redspace.ironsjewelry.registry.IronsJewelryRegistries;
import io.redspace.ironsjewelry.registry.ItemRegistry;
import io.redspace.ironsjewelry.registry.ParameterTypeRegistry;
import io.redspace.ironsjewelry.utils.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import org.hp.hpslib.render.TextWrapUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// 统一从 Iron's Gems 'n Jewelry 的动态数据注册表与标签构建共享缓存，供 JEI 各分类页面复用。
public final class JewelryDataCache {
    private static final TagKey<PatternDefinition> TAG_DEFAULT_PATTERNS = patternTag("default_patterns");
    private static final TagKey<PatternDefinition> TAG_GENERIC_LOOTABLE = patternTag("generic_lootable");
    private static final TagKey<PatternDefinition> TAG_HIGH_QUALITY_LOOTABLE = patternTag("high_quality_lootable");
    private static final TagKey<PatternDefinition> TAG_NETHER_LOOTABLE = patternTag("nether_lootable");
    private static final TagKey<PatternDefinition> TAG_GENERIC_SELLABLE = patternTag("generic_sellable_patterns");
    private static final TagKey<PatternDefinition> TAG_HIGH_QUALITY_SELLABLE = patternTag("high_quality_sellable_patterns");
    private static final TagKey<PatternDefinition> TAG_TRADER_SELLABLE = patternTag("trader_sellable");
    private static final TagKey<PatternDefinition> TAG_WANDERING_SELLABLE = patternTag("wandering_trader_sellable_patterns");

    private static final TagKey<Item> TAG_BUYABLE_GEMS = itemTag("jeweler_buyable_gems");
    private static final TagKey<Item> TAG_SELLABLE_GEMS = itemTag("jeweler_sellable_gems");

    private static volatile Snapshot snapshot = Snapshot.EMPTY;

    private JewelryDataCache() {
    }

    // 清空缓存（退出世界或服务端停止时调用）。
    public static void clear() {
        snapshot = Snapshot.EMPTY;
    }

    // 强制依据当前客户端 RegistryAccess 重新采集全部数据。
    public static Snapshot rebuild() {
        RegistryAccess access = resolveRegistryAccess();
        if (access == null) {
            snapshot = Snapshot.EMPTY;
            return snapshot;
        }
        Snapshot built = buildSnapshot(access);
        snapshot = built;
        return built;
    }

    // 获取最新缓存；若当前为空且客户端已连接世界则自动延迟构建。
    public static Snapshot getOrBuild() {
        Snapshot current = snapshot;
        if (!current.isEmpty()) {
            return current;
        }
        RegistryAccess access = resolveRegistryAccess();
        if (access == null) {
            return Snapshot.EMPTY;
        }
        synchronized (JewelryDataCache.class) {
            if (snapshot.isEmpty()) {
                snapshot = buildSnapshot(access);
            }
            return snapshot;
        }
    }

    public static List<MaterialInfoRecipe> getMaterialRecipes() {
        return getOrBuild().materials();
    }

    public static List<PatternInfoRecipe> getPatternRecipes() {
        return getOrBuild().patterns();
    }

    public static List<JewelryTradeRecipe> getTradeRecipes() {
        return getOrBuild().trades();
    }

    public static ItemStack getStationIcon() {
        return new ItemStack(BlockRegistry.JEWELCRAFTING_STATION_BLOCK.get());
    }

    public static ItemStack getGuideIcon() {
        return new ItemStack(ItemRegistry.JEWELCRAFTING_GUIDE.get());
    }

    public static ItemStack getMaterialCategoryIcon() {
        return new ItemStack(ItemRegistry.RUBY.get());
    }

    public static ItemStack getPatternCategoryIcon() {
        return new ItemStack(ItemRegistry.RECIPE.get());
    }

    public static ItemStack getTradeCategoryIcon() {
        return new ItemStack(Items.EMERALD);
    }

    private static @Nullable RegistryAccess resolveRegistryAccess() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return null;
        }
        if (minecraft.level != null) {
            return minecraft.level.registryAccess();
        }
        if (minecraft.getConnection() != null) {
            return minecraft.getConnection().registryAccess();
        }
        return null;
    }

    private static Snapshot buildSnapshot(RegistryAccess access) {
        Optional<Registry<MaterialDefinition>> materialOpt = access.lookup(IronsJewelryRegistries.Keys.MATERIAL_REGISTRY_KEY);
        Optional<Registry<PatternDefinition>> patternOpt = access.lookup(IronsJewelryRegistries.Keys.PATTERN_REGISTRY_KEY);
        if (materialOpt.isEmpty() || patternOpt.isEmpty()) {
            return Snapshot.EMPTY;
        }

        Registry<MaterialDefinition> materialRegistry = materialOpt.get();
        Registry<PatternDefinition> patternRegistry = patternOpt.get();

        List<Holder.Reference<MaterialDefinition>> enabledMaterials = materialRegistry.listElements()
                .filter(holder -> !holder.value().isIngredientEmpty())
                .sorted(Comparator
                        .comparingDouble((Holder.Reference<MaterialDefinition> holder) -> holder.value().quality())
                        .reversed()
                        .thenComparing(holder -> holder.key().identifier().toString()))
                .toList();

        List<Holder.Reference<PatternDefinition>> allPatterns = patternRegistry.listElements()
                .sorted(Comparator
                        .comparing((Holder.Reference<PatternDefinition> holder) -> !holder.value().unlockedByDefault())
                        .thenComparingDouble(holder -> holder.value().qualityMultiplier())
                        .thenComparing(holder -> holder.key().identifier().toString()))
                .toList();

        Map<Identifier, ItemStack> exampleJewelryByPattern = new LinkedHashMap<>();
        for (Holder.Reference<PatternDefinition> patternHolder : allPatterns) {
            exampleJewelryByPattern.put(
                    patternHolder.key().identifier(),
                    createSafeExampleJewelry(access, materialRegistry, patternHolder, enabledMaterials)
            );
        }

        List<MaterialInfoRecipe> materials = buildMaterials(enabledMaterials, allPatterns, exampleJewelryByPattern);
        List<PatternInfoRecipe> patterns = buildPatterns(allPatterns, enabledMaterials, exampleJewelryByPattern);
        List<JewelryTradeRecipe> trades = buildTrades(allPatterns, enabledMaterials, exampleJewelryByPattern);

        return new Snapshot(List.copyOf(materials), List.copyOf(patterns), List.copyOf(trades));
    }

    private static List<MaterialInfoRecipe> buildMaterials(
            List<Holder.Reference<MaterialDefinition>> enabledMaterials,
            List<Holder.Reference<PatternDefinition>> allPatterns,
            Map<Identifier, ItemStack> exampleJewelryByPattern
    ) {
        List<MaterialInfoRecipe> recipes = new ArrayList<>(enabledMaterials.size());
        for (Holder.Reference<MaterialDefinition> materialHolder : enabledMaterials) {
            MaterialDefinition material = materialHolder.value();
            Identifier materialId = materialHolder.key().identifier();
            List<ItemStack> ingredients = collectUniqueMaterialStacks(material, 1);
            if (ingredients.isEmpty()) {
                continue;
            }

            List<Component> tagNames = JewelryTextHelper.collectMaterialTagNames(materialHolder);
            List<MaterialInfoRecipe.BonusEntry> bonuses = collectMaterialBonuses(materialHolder);
            List<MaterialInfoRecipe.CompatiblePattern> compatiblePatterns = collectCompatiblePatterns(
                    materialHolder,
                    allPatterns,
                    exampleJewelryByPattern
            );

            recipes.add(new MaterialInfoRecipe(
                    materialId,
                    Component.translatable(material.descriptionId()),
                    material.quality(),
                    ingredients,
                    tagNames,
                    bonuses,
                    compatiblePatterns
            ));
        }
        return recipes;
    }

    private static List<MaterialInfoRecipe.BonusEntry> collectMaterialBonuses(Holder<MaterialDefinition> materialHolder) {
        Map<IBonusParameterType<?>, Object> params = MaterialModifierDataHandler.getParametersWithOverrides(materialHolder);
        if (params.isEmpty()) {
            return List.of();
        }
        List<Map.Entry<IBonusParameterType<?>, Object>> ordered = new ArrayList<>(params.entrySet());
        ordered.sort(Comparator.comparingInt(entry -> parameterSortOrder(entry.getKey())));

        List<MaterialInfoRecipe.BonusEntry> entries = new ArrayList<>(ordered.size());
        for (Map.Entry<IBonusParameterType<?>, Object> entry : ordered) {
            IBonusParameterType<?> paramType = entry.getKey();
            if (paramType == null || paramType.isEmpty()) {
                continue;
            }
            Optional<Component> summary = JewelryTextHelper.formatParameterValue(paramType, entry.getValue());
            if (summary.isPresent()) {
                entries.add(new MaterialInfoRecipe.BonusEntry(
                        JewelryTextHelper.getParameterTypeName(paramType),
                        summary.get()
                ));
            }
        }
        return List.copyOf(entries);
    }

    private static int parameterSortOrder(IBonusParameterType<?> parameterType) {
        if (parameterType == ParameterTypeRegistry.ATTRIBUTE_PARAMETER.get()) {
            return 0;
        }
        if (parameterType == ParameterTypeRegistry.ACTION_PARAMETER.get()) {
            return 1;
        }
        if (parameterType == ParameterTypeRegistry.POSITIVE_EFFECT_PARAMETER.get()) {
            return 2;
        }
        if (parameterType == ParameterTypeRegistry.NEGATIVE_EFFECT_PARAMETER.get()) {
            return 3;
        }
        return 10;
    }

    private static List<MaterialInfoRecipe.CompatiblePattern> collectCompatiblePatterns(
            Holder<MaterialDefinition> materialHolder,
            List<Holder.Reference<PatternDefinition>> allPatterns,
            Map<Identifier, ItemStack> exampleJewelryByPattern
    ) {
        List<MaterialInfoRecipe.CompatiblePattern> compatible = new ArrayList<>();
        for (Holder.Reference<PatternDefinition> patternHolder : allPatterns) {
            PatternDefinition pattern = patternHolder.value();
            List<MaterialInfoRecipe.PartUsage> usages = new ArrayList<>();
            for (PartIngredient partIngredient : pattern.partTemplate()) {
                Holder<PartDefinition> part = partIngredient.part();
                if (part.value().canUseMaterial(materialHolder)) {
                    boolean primary = isPrimaryPart(pattern, part);
                    usages.add(new MaterialInfoRecipe.PartUsage(
                            Component.translatable(part.value().descriptionId()),
                            partIngredient.materialCost(),
                            primary
                    ));
                }
            }
            if (!usages.isEmpty()) {
                Identifier patternId = patternHolder.key().identifier();
                ItemStack preview = exampleJewelryByPattern.getOrDefault(patternId, ItemStack.EMPTY).copy();
                compatible.add(new MaterialInfoRecipe.CompatiblePattern(
                        patternId,
                        Component.translatable(pattern.descriptionId()),
                        preview,
                        List.copyOf(usages)
                ));
            }
        }
        return List.copyOf(compatible);
    }

    private static List<PatternInfoRecipe> buildPatterns(
            List<Holder.Reference<PatternDefinition>> allPatterns,
            List<Holder.Reference<MaterialDefinition>> enabledMaterials,
            Map<Identifier, ItemStack> exampleJewelryByPattern
    ) {
        List<PatternInfoRecipe> recipes = new ArrayList<>(allPatterns.size());
        for (Holder.Reference<PatternDefinition> patternHolder : allPatterns) {
            PatternDefinition pattern = patternHolder.value();
            Identifier patternId = patternHolder.key().identifier();
            ItemStack exampleJewelry = exampleJewelryByPattern.getOrDefault(patternId, ItemStack.EMPTY).copy();
            ItemStack scroll = pattern.unlockedByDefault() ? null : PatternRecipeItem.of(patternHolder);

            List<PatternInfoRecipe.PartDetail> parts = new ArrayList<>(pattern.partTemplate().size());
            for (PartIngredient partIngredient : pattern.partTemplate()) {
                Holder<PartDefinition> partHolder = partIngredient.part();
                PartDefinition part = partHolder.value();
                boolean primary = isPrimaryPart(pattern, partHolder);
                int cost = Math.max(1, partIngredient.materialCost());

                List<ItemStack> allowedIngredients = new ArrayList<>();
                List<Component> allowedNames = new ArrayList<>();
                Set<Item> seenItems = new LinkedHashSet<>();
                for (Holder.Reference<MaterialDefinition> materialHolder : enabledMaterials) {
                    if (!part.canUseMaterial(materialHolder)) {
                        continue;
                    }
                    allowedNames.add(Component.translatable(materialHolder.value().descriptionId()));
                    for (ItemStack stack : collectUniqueMaterialStacks(materialHolder.value(), cost)) {
                        if (seenItems.add(stack.getItem())) {
                            allowedIngredients.add(stack);
                        }
                    }
                }

                List<Component> bonuses = new ArrayList<>(partIngredient.bonuses().size());
                for (Bonus bonus : partIngredient.bonuses()) {
                    bonuses.add(JewelryTextHelper.formatPartBonus(pattern, bonus));
                }

                parts.add(new PatternInfoRecipe.PartDetail(
                        Component.translatable(part.descriptionId()),
                        cost,
                        primary,
                        List.copyOf(allowedIngredients),
                        List.copyOf(allowedNames),
                        List.copyOf(bonuses)
                ));
            }

            List<Component> acquireSources = buildPatternAcquireSources(patternHolder);

            recipes.add(new PatternInfoRecipe(
                    patternId,
                    Component.translatable(pattern.descriptionId()),
                    exampleJewelry,
                    scroll,
                    pattern.unlockedByDefault(),
                    pattern.qualityMultiplier(),
                    JewelryTextHelper.getSlotTypeName(pattern),
                    List.copyOf(parts),
                    acquireSources
            ));
        }
        return recipes;
    }

    private static List<Component> buildPatternAcquireSources(Holder.Reference<PatternDefinition> patternHolder) {
        PatternDefinition pattern = patternHolder.value();
        List<Component> sources = new ArrayList<>();
        if (pattern.unlockedByDefault()) {
            sources.add(Component.translatable("jei.jei_irons_jewelry.source.default_unlocked"));
            return List.copyOf(sources);
        }

        int[] priceRange = JewelryTextHelper.computePatternEmeraldRange(pattern);
        Component priceText = JewelryTextHelper.formatEmeraldPriceRange(priceRange[0], priceRange[1]);

        if (patternHolder.is(TAG_GENERIC_LOOTABLE)) {
            sources.add(Component.translatable("jei.jei_irons_jewelry.source.generic_loot"));
        }
        if (patternHolder.is(TAG_HIGH_QUALITY_LOOTABLE)) {
            sources.add(Component.translatable("jei.jei_irons_jewelry.source.high_quality_loot"));
        }
        if (patternHolder.is(TAG_NETHER_LOOTABLE)) {
            sources.add(Component.translatable("jei.jei_irons_jewelry.source.nether_loot"));
        }
        if (patternHolder.is(TAG_GENERIC_SELLABLE)) {
            sources.add(Component.translatable("jei.jei_irons_jewelry.source.jeweler_journeyman", priceText));
        }
        if (patternHolder.is(TAG_HIGH_QUALITY_SELLABLE)) {
            sources.add(Component.translatable("jei.jei_irons_jewelry.source.jeweler_master", priceText));
        }
        if (patternHolder.is(TAG_WANDERING_SELLABLE)) {
            sources.add(Component.translatable("jei.jei_irons_jewelry.source.wandering_trader", priceText));
        }

        if (sources.isEmpty()) {
            String guideKey = pattern.descriptionId() + ".guide";
            if (TextWrapUtil.hasTranslation(guideKey)) {
                sources.add(Component.translatable(guideKey));
            } else {
                sources.add(Component.translatable("jei.jei_irons_jewelry.source.scroll_unknown"));
            }
        }
        return List.copyOf(sources);
    }

    private static List<JewelryTradeRecipe> buildTrades(
            List<Holder.Reference<PatternDefinition>> allPatterns,
            List<Holder.Reference<MaterialDefinition>> enabledMaterials,
            Map<Identifier, ItemStack> exampleJewelryByPattern
    ) {
        List<JewelryTradeRecipe> groups = new ArrayList<>();

        List<ItemStack> buyableGems6 = collectTagItems(TAG_BUYABLE_GEMS, 6);
        List<ItemStack> sellableGems1 = collectTagItems(TAG_SELLABLE_GEMS, 1);

        List<Holder.Reference<PatternDefinition>> defaultPatterns = filterPatternsByTag(allPatterns, TAG_DEFAULT_PATTERNS);
        List<Holder.Reference<PatternDefinition>> traderPatterns = filterPatternsByTag(allPatterns, TAG_TRADER_SELLABLE);
        List<Holder.Reference<PatternDefinition>> genericSellPatterns = filterPatternsByTag(allPatterns, TAG_GENERIC_SELLABLE);
        List<Holder.Reference<PatternDefinition>> masterSellPatterns = filterPatternsByTag(allPatterns, TAG_HIGH_QUALITY_SELLABLE);
        List<Holder.Reference<PatternDefinition>> wanderingSellPatterns = filterPatternsByTag(allPatterns, TAG_WANDERING_SELLABLE);

        double[] qualityBounds = computeMaterialQualityBounds(enabledMaterials);

        // 1 级：新手珠宝商
        List<JewelryTradeRecipe.TradeOfferEntry> noviceOffers = new ArrayList<>();
        noviceOffers.add(new JewelryTradeRecipe.TradeOfferEntry(
                List.of(new ItemStack(Items.GOLD_INGOT, 6)),
                List.of(),
                List.of(new ItemStack(Items.EMERALD, 1)),
                Component.translatable("jei.jei_irons_jewelry.trade.buy_metal"),
                List.of(Component.translatable("jei.jei_irons_jewelry.trade.max_uses", 12).withStyle(ChatFormatting.GRAY))
        ));
        noviceOffers.add(new JewelryTradeRecipe.TradeOfferEntry(
                List.of(new ItemStack(Items.COPPER_INGOT, 9)),
                List.of(),
                List.of(new ItemStack(Items.EMERALD, 1)),
                Component.translatable("jei.jei_irons_jewelry.trade.buy_metal"),
                List.of(Component.translatable("jei.jei_irons_jewelry.trade.max_uses", 12).withStyle(ChatFormatting.GRAY))
        ));
        addJewelrySellOffer(noviceOffers, defaultPatterns, exampleJewelryByPattern, qualityBounds, 2, "jei.jei_irons_jewelry.trade.sell_default_jewelry");
        groups.add(new JewelryTradeRecipe(
                JeiIronsJewelry.id("trades/jeweler_novice"),
                Component.translatable("entity.minecraft.villager.irons_jewelry.jeweler"),
                Component.translatable("jei.jei_irons_jewelry.trade.tier_1"),
                new ItemStack(BlockRegistry.JEWELCRAFTING_STATION_BLOCK.get()),
                List.copyOf(noviceOffers)
        ));

        // 2 级：学徒珠宝商
        List<JewelryTradeRecipe.TradeOfferEntry> apprenticeOffers = new ArrayList<>();
        if (!buyableGems6.isEmpty()) {
            apprenticeOffers.add(new JewelryTradeRecipe.TradeOfferEntry(
                    buyableGems6,
                    List.of(),
                    List.of(new ItemStack(Items.EMERALD, 1)),
                    Component.translatable("jei.jei_irons_jewelry.trade.buy_gems"),
                    List.of(Component.translatable("jei.jei_irons_jewelry.trade.max_uses", 12).withStyle(ChatFormatting.GRAY))
            ));
        }
        if (!sellableGems1.isEmpty()) {
            apprenticeOffers.add(new JewelryTradeRecipe.TradeOfferEntry(
                    List.of(new ItemStack(Items.EMERALD, 10)),
                    List.of(),
                    sellableGems1,
                    Component.translatable("jei.jei_irons_jewelry.trade.sell_gems"),
                    List.of(Component.translatable("jei.jei_irons_jewelry.trade.max_uses", 4).withStyle(ChatFormatting.GRAY))
            ));
        }
        if (!apprenticeOffers.isEmpty()) {
            groups.add(new JewelryTradeRecipe(
                    JeiIronsJewelry.id("trades/jeweler_apprentice"),
                    Component.translatable("entity.minecraft.villager.irons_jewelry.jeweler"),
                    Component.translatable("jei.jei_irons_jewelry.trade.tier_2"),
                    new ItemStack(ItemRegistry.RUBY.get()),
                    List.copyOf(apprenticeOffers)
            ));
        }

        // 3 级：老手珠宝商
        List<JewelryTradeRecipe.TradeOfferEntry> journeymanOffers = new ArrayList<>();
        addPatternScrollOffers(journeymanOffers, genericSellPatterns, 1);
        addJewelrySellOffer(journeymanOffers, traderPatterns, exampleJewelryByPattern, qualityBounds, 2, "jei.jei_irons_jewelry.trade.sell_jewelry");
        if (!journeymanOffers.isEmpty()) {
            groups.add(new JewelryTradeRecipe(
                    JeiIronsJewelry.id("trades/jeweler_journeyman"),
                    Component.translatable("entity.minecraft.villager.irons_jewelry.jeweler"),
                    Component.translatable("jei.jei_irons_jewelry.trade.tier_3"),
                    new ItemStack(ItemRegistry.RECIPE.get()),
                    List.copyOf(journeymanOffers)
            ));
        }

        // 4 级：专家珠宝商
        List<JewelryTradeRecipe.TradeOfferEntry> expertOffers = new ArrayList<>();
        if (!sellableGems1.isEmpty()) {
            expertOffers.add(new JewelryTradeRecipe.TradeOfferEntry(
                    List.of(new ItemStack(Items.EMERALD, 8)),
                    List.of(),
                    sellableGems1,
                    Component.translatable("jei.jei_irons_jewelry.trade.sell_gems_discount"),
                    List.of(Component.translatable("jei.jei_irons_jewelry.trade.max_uses", 6).withStyle(ChatFormatting.GRAY))
            ));
        }
        addJewelrySellOffer(expertOffers, traderPatterns, exampleJewelryByPattern, qualityBounds, 2, "jei.jei_irons_jewelry.trade.sell_jewelry");
        if (!expertOffers.isEmpty()) {
            groups.add(new JewelryTradeRecipe(
                    JeiIronsJewelry.id("trades/jeweler_expert"),
                    Component.translatable("entity.minecraft.villager.irons_jewelry.jeweler"),
                    Component.translatable("jei.jei_irons_jewelry.trade.tier_4"),
                    new ItemStack(ItemRegistry.SAPPHIRE.get()),
                    List.copyOf(expertOffers)
            ));
        }

        // 5 级：大师珠宝商
        List<JewelryTradeRecipe.TradeOfferEntry> masterOffers = new ArrayList<>();
        addPatternScrollOffers(masterOffers, masterSellPatterns, 1);
        addJewelrySellOffer(masterOffers, traderPatterns, exampleJewelryByPattern, qualityBounds, 2, "jei.jei_irons_jewelry.trade.sell_jewelry");
        if (!masterOffers.isEmpty()) {
            groups.add(new JewelryTradeRecipe(
                    JeiIronsJewelry.id("trades/jeweler_master"),
                    Component.translatable("entity.minecraft.villager.irons_jewelry.jeweler"),
                    Component.translatable("jei.jei_irons_jewelry.trade.tier_5"),
                    new ItemStack(Items.EMERALD),
                    List.copyOf(masterOffers)
            ));
        }

        // 流浪商人交易（对齐 26.1.2 数据驱动 wandering_trader/common 与 uncommon 交易池）
        List<JewelryTradeRecipe.TradeOfferEntry> wanderingOffers = new ArrayList<>();
        if (!sellableGems1.isEmpty()) {
            wanderingOffers.add(new JewelryTradeRecipe.TradeOfferEntry(
                    List.of(new ItemStack(Items.EMERALD, 6)),
                    List.of(),
                    sellableGems1,
                    Component.translatable("jei.jei_irons_jewelry.trade.sell_gems"),
                    List.of(Component.translatable("jei.jei_irons_jewelry.trade.max_uses", 8).withStyle(ChatFormatting.GRAY))
            ));
        }
        addPatternScrollOffers(wanderingOffers, wanderingSellPatterns, 2);
        addJewelrySellOffer(wanderingOffers, traderPatterns, exampleJewelryByPattern, qualityBounds, 4, "jei.jei_irons_jewelry.trade.sell_jewelry");
        if (!wanderingOffers.isEmpty()) {
            groups.add(new JewelryTradeRecipe(
                    JeiIronsJewelry.id("trades/wandering_trader"),
                    Component.translatable("entity.minecraft.wandering_trader"),
                    Component.translatable("jei.jei_irons_jewelry.trade.wandering_subtitle"),
                    new ItemStack(Items.WANDERING_TRADER_SPAWN_EGG),
                    List.copyOf(wanderingOffers)
            ));
        }

        return groups;
    }

    private static void addPatternScrollOffers(
            List<JewelryTradeRecipe.TradeOfferEntry> offers,
            List<Holder.Reference<PatternDefinition>> patterns,
            int maxUses
    ) {
        for (Holder.Reference<PatternDefinition> holder : patterns) {
            PatternDefinition pattern = holder.value();
            int[] range = JewelryTextHelper.computePatternEmeraldRange(pattern);
            ItemStack scroll = PatternRecipeItem.of(holder);
            ItemStack emeraldDisplay = JewelryTextHelper.createEmeraldDisplayStack(range[0]);
            Component priceText = JewelryTextHelper.formatEmeraldPriceRange(range[0], range[1]);

            offers.add(new JewelryTradeRecipe.TradeOfferEntry(
                    List.of(emeraldDisplay),
                    List.of(),
                    List.of(scroll),
                    Component.translatable(pattern.descriptionId()),
                    List.of(
                            Component.translatable("jei.jei_irons_jewelry.trade.price_line", priceText).withStyle(ChatFormatting.GREEN),
                            Component.translatable("jei.jei_irons_jewelry.trade.max_uses", maxUses).withStyle(ChatFormatting.GRAY)
                    )
            ));
        }
    }

    private static void addJewelrySellOffer(
            List<JewelryTradeRecipe.TradeOfferEntry> offers,
            List<Holder.Reference<PatternDefinition>> patterns,
            Map<Identifier, ItemStack> exampleJewelryByPattern,
            double[] qualityBounds,
            int maxUses,
            String descKey
    ) {
        if (patterns.isEmpty()) {
            return;
        }
        List<ItemStack> samples = new ArrayList<>(patterns.size());
        int minPrice = Integer.MAX_VALUE;
        int maxPrice = 0;
        for (Holder.Reference<PatternDefinition> holder : patterns) {
            ItemStack example = exampleJewelryByPattern.get(holder.key().identifier());
            if (example != null && !example.isEmpty()) {
                samples.add(example.copy());
            }
            PatternDefinition pattern = holder.value();
            int partCount = pattern.partTemplate().size();
            double minCost = (12.0D * pattern.qualityMultiplier() + partCount * 4.0D * qualityBounds[0])
                    * (pattern.partForQuality().isPresent() ? qualityBounds[0] : 1.0D);
            double maxCost = (12.0D * pattern.qualityMultiplier() + partCount * 4.0D * qualityBounds[1])
                    * (pattern.partForQuality().isPresent() ? qualityBounds[1] : 1.0D);
            minPrice = Math.min(minPrice, Math.max(1, (int) minCost));
            maxPrice = Math.max(maxPrice, Math.max(1, (int) maxCost));
        }
        if (samples.isEmpty()) {
            return;
        }
        if (minPrice == Integer.MAX_VALUE) {
            minPrice = 16;
            maxPrice = 48;
        }
        Component priceText = JewelryTextHelper.formatEmeraldPriceRange(minPrice, maxPrice);
        offers.add(new JewelryTradeRecipe.TradeOfferEntry(
                List.of(JewelryTextHelper.createEmeraldDisplayStack(minPrice)),
                List.of(),
                List.copyOf(samples),
                Component.translatable(descKey),
                List.of(
                        Component.translatable("jei.jei_irons_jewelry.trade.price_line", priceText).withStyle(ChatFormatting.GREEN),
                        Component.translatable("jei.jei_irons_jewelry.trade.price_depends_material").withStyle(ChatFormatting.GRAY),
                        Component.translatable("jei.jei_irons_jewelry.trade.max_uses", maxUses).withStyle(ChatFormatting.GRAY)
                )
        ));
    }

    private static double[] computeMaterialQualityBounds(List<Holder.Reference<MaterialDefinition>> enabledMaterials) {
        double minQuality = Double.MAX_VALUE;
        double maxQuality = 0.0D;
        for (Holder.Reference<MaterialDefinition> holder : enabledMaterials) {
            double q = holder.value().quality();
            if (q > 0.0D) {
                minQuality = Math.min(minQuality, q);
                maxQuality = Math.max(maxQuality, q);
            }
        }
        if (minQuality == Double.MAX_VALUE) {
            return new double[]{1.0D, 2.0D};
        }
        return new double[]{minQuality, Math.max(minQuality, maxQuality)};
    }

    private static List<Holder.Reference<PatternDefinition>> filterPatternsByTag(
            List<Holder.Reference<PatternDefinition>> allPatterns,
            TagKey<PatternDefinition> tag
    ) {
        List<Holder.Reference<PatternDefinition>> matched = new ArrayList<>();
        for (Holder.Reference<PatternDefinition> holder : allPatterns) {
            if (holder.is(tag)) {
                matched.add(holder);
            }
        }
        return matched;
    }

    private static List<ItemStack> collectTagItems(TagKey<Item> tagKey, int count) {
        Optional<HolderSet.Named<Item>> tagOpt = BuiltInRegistries.ITEM.get(tagKey);
        if (tagOpt.isEmpty()) {
            return List.of();
        }
        List<ItemStack> result = new ArrayList<>();
        Set<Item> seen = new LinkedHashSet<>();
        for (Holder<Item> holder : tagOpt.get()) {
            Item item = holder.value();
            if (seen.add(item)) {
                result.add(new ItemStack(item, Math.max(1, count)));
            }
        }
        return List.copyOf(result);
    }

    private static List<ItemStack> collectUniqueMaterialStacks(MaterialDefinition material, int count) {
        List<ItemStack> result = new ArrayList<>();
        Set<Item> seen = new LinkedHashSet<>();
        material.getIngredientItems().forEach(holder -> {
            Item item = holder.value();
            if (seen.add(item)) {
                result.add(new ItemStack(item, Math.max(1, count)));
            }
        });
        return List.copyOf(result);
    }

    private static boolean isPrimaryPart(PatternDefinition pattern, Holder<PartDefinition> part) {
        return pattern.partForQuality().map(primary -> primary.equals(part)).orElse(false);
    }

    private static ItemStack createSafeExampleJewelry(
            RegistryAccess access,
            Registry<MaterialDefinition> materialRegistry,
            Holder.Reference<PatternDefinition> patternHolder,
            List<Holder.Reference<MaterialDefinition>> enabledMaterials
    ) {
        try {
            if (Minecraft.getInstance().level != null
                    && materialRegistry.get(IronsJewelry.id("example")).isPresent()) {
                return Utils.createExampleJewelryItem(access, patternHolder);
            }
        } catch (RuntimeException exception) {
            JeiIronsJewelry.LOGGER.debug("Fallback to safe example jewelry builder for {}", patternHolder.key().identifier(), exception);
        }

        PatternDefinition pattern = patternHolder.value();
        ItemStack output = new ItemStack(pattern.jewelryType().item());
        Optional<Holder.Reference<MaterialDefinition>> fallbackMaterial = materialRegistry.get(IronsJewelry.id("example"));
        if (fallbackMaterial.isEmpty() && !enabledMaterials.isEmpty()) {
            fallbackMaterial = Optional.of(enabledMaterials.getFirst());
        }
        if (fallbackMaterial.isPresent()) {
            Holder<MaterialDefinition> material = fallbackMaterial.get();
            Map<Holder<PartDefinition>, Holder<MaterialDefinition>> parts = pattern.partTemplate().stream()
                    .map(PartIngredient::part)
                    .collect(Collectors.toMap(Function.identity(), ignored -> material, (first, second) -> first));
            JewelryData.set(output, JewelryData.renderable(patternHolder, parts));
        }
        var bonuses = pattern.getPatternBonusesTooltip();
        if (!bonuses.isEmpty()) {
            bonuses.set(0, Component.translatable("tooltip.irons_jewelry.bonus_crafted_header").withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE));
            bonuses.add(0, Component.empty());
            output.set(DataComponents.LORE, new ItemLore(
                    bonuses.stream().map(c -> (Component) c.withStyle(c.getStyle().withItalic(false))).toList()
            ));
        }
        return output;
    }

    private static TagKey<PatternDefinition> patternTag(String path) {
        return TagKey.create(IronsJewelryRegistries.Keys.PATTERN_REGISTRY_KEY, IronsJewelry.id(path));
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, IronsJewelry.id(path));
    }

    // 不可变数据快照。
    public record Snapshot(
            List<MaterialInfoRecipe> materials,
            List<PatternInfoRecipe> patterns,
            List<JewelryTradeRecipe> trades
    ) {
        public static final Snapshot EMPTY = new Snapshot(List.of(), List.of(), List.of());

        public boolean isEmpty() {
            return materials.isEmpty() && patterns.isEmpty() && trades.isEmpty();
        }
    }
}
