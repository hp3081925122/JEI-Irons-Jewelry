package com.hp.jei_irons_jewelry.data;

import io.redspace.ironsjewelry.IronsJewelry;
import io.redspace.ironsjewelry.core.actions.ApplyDamageAction;
import io.redspace.ironsjewelry.core.actions.ApplyFreezeAction;
import io.redspace.ironsjewelry.core.actions.IAction;
import io.redspace.ironsjewelry.core.actions.IgniteAction;
import io.redspace.ironsjewelry.core.data.Bonus;
import io.redspace.ironsjewelry.core.data.MaterialDefinition;
import io.redspace.ironsjewelry.core.data.PatternDefinition;
import io.redspace.ironsjewelry.core.parameters.ActionParameter;
import io.redspace.ironsjewelry.core.parameters.IBonusParameterType;
import io.redspace.ironsjewelry.registry.IronsJewelryRegistries;
import io.redspace.ironsjewelry.registry.ParameterTypeRegistry;
import io.redspace.ironsjewelry.utils.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.hp.hpslib.render.TextWrapUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

// 统一处理材料参数、图案词条、材质标签、动作描述与交易价格区间的人类可读文本格式化。
public final class JewelryTextHelper {
    private JewelryTextHelper() {
    }

    // 格式化品质倍率数字（去除冗余尾零）。
    public static String formatNumber(double value) {
        return Utils.stringTruncation(value, 2);
    }

    // 返回加成参数类型的本地化可读名称；优先使用本模组完整双语翻译，第三方扩展参数回退至其自身语言键。
    public static Component getParameterTypeName(IBonusParameterType<?> parameterType) {
        if (parameterType == ParameterTypeRegistry.ATTRIBUTE_PARAMETER.get()) {
            return Component.translatable("jei.jei_irons_jewelry.param.attribute");
        }
        if (parameterType == ParameterTypeRegistry.ACTION_PARAMETER.get()) {
            return Component.translatable("jei.jei_irons_jewelry.param.action");
        }
        if (parameterType == ParameterTypeRegistry.POSITIVE_EFFECT_PARAMETER.get()) {
            return Component.translatable("jei.jei_irons_jewelry.param.positive_effect");
        }
        if (parameterType == ParameterTypeRegistry.NEGATIVE_EFFECT_PARAMETER.get()) {
            return Component.translatable("jei.jei_irons_jewelry.param.negative_effect");
        }
        ResourceLocation key = IronsJewelryRegistries.PARAMETER_TYPE_REGISTRY.getKey(parameterType);
        if (key != null) {
            String customKey = "jei.jei_irons_jewelry.param." + key.getPath();
            if (TextWrapUtil.hasTranslation(customKey)) {
                return Component.translatable(customKey);
            }
        }
        return Component.translatable(parameterType.getDescriptionId());
    }

    // 将单个参数值格式化为面向玩家的简明效果描述，规避主模组缺失中文键造成的中英混杂。
    public static Optional<Component> formatParameterValue(IBonusParameterType<?> parameterType, Object value) {
        if (value instanceof ActionParameter.ActionRunnable runnable) {
            return Optional.of(formatActionSummary(runnable.action(), runnable.targetSelf()));
        }
        Optional<Component> simple = parameterType.getSimpleDescriptionCast(value);
        if (simple.isPresent() && !simple.get().getString().isBlank()) {
            return simple.map(component -> Component.literal(component.getString()));
        }
        return Optional.empty();
    }

    // 格式化动作摘要，补齐主模组未完整汉化的伤害、点燃与冻结简要文本。
    public static Component formatActionSummary(IAction action, boolean targetSelf) {
        if (action instanceof ApplyDamageAction damageAction) {
            String amount = Utils.stringTruncation(damageAction.getDamage(1.0D), 1);
            Component damageTypeName = Component.empty();
            if (damageAction.damageType().getKey() != null) {
                ResourceLocation loc = damageAction.damageType().getKey().location();
                damageTypeName = Component.translatable("damage_type." + loc.getNamespace() + "." + loc.getPath());
            }
            String key = targetSelf ? "jei.jei_irons_jewelry.action.damage_self" : "jei.jei_irons_jewelry.action.damage";
            return Component.translatable(key, amount, damageTypeName);
        }
        if (action instanceof IgniteAction igniteAction) {
            String duration = Utils.timeFromTicks((int) igniteAction.tickDuration().sample(1.0D), 1);
            String key = targetSelf ? "jei.jei_irons_jewelry.action.ignite_self" : "jei.jei_irons_jewelry.action.ignite";
            return Component.translatable(key, duration);
        }
        if (action instanceof ApplyFreezeAction freezeAction) {
            String duration = Utils.timeFromTicks(freezeAction.getFreezeTicks(1.0D), 0);
            String key = targetSelf ? "jei.jei_irons_jewelry.action.freeze_self" : "jei.jei_irons_jewelry.action.freeze";
            return Component.translatable(key, duration);
        }
        ResourceLocation actionId = IronsJewelryRegistries.ACTION_REGISTRY.getKey(action.codec());
        MutableComponent baseName = actionId != null
                ? Component.translatable("action." + actionId.getNamespace() + "." + actionId.getPath() + ".name")
                : Component.translatable("jei.jei_irons_jewelry.param.action");
        Component simple = action.simpleDescription(baseName);
        return Component.literal(simple.getString());
    }

    // 格式化图案单个部件的加成说明（含预设固定效果、倍率与基础冷却）。
    public static Component formatPartBonus(PatternDefinition pattern, Bonus bonus) {
        var bonusType = bonus.bonusType();
        var paramType = bonusType.getParameterType();
        MutableComponent line;
        if (bonus.parameterValue().containsKey(paramType)) {
            Optional<Component> valueText = formatParameterValue(paramType, bonus.parameterValue().get(paramType));
            if (valueText.isPresent()) {
                line = Component.translatable(
                        "jei.jei_irons_jewelry.pattern.bonus_fixed",
                        Component.translatable(bonusType.getDescriptionId()),
                        valueText.get()
                );
            } else {
                line = Component.translatable(bonusType.getDescriptionId());
            }
        } else {
            line = Component.translatable(bonusType.getDescriptionId());
        }

        double effectiveMultiplier = pattern.qualityMultiplier() * bonus.qualityMultiplier();
        if (Math.abs(effectiveMultiplier - 1.0D) > 1.0E-4D && paramType != ParameterTypeRegistry.EMPTY.get()) {
            line.append(Component.translatable("jei.jei_irons_jewelry.pattern.multiplier_suffix", formatNumber(effectiveMultiplier)));
        }

        if (bonus.cooldown().isPresent()) {
            int baseCooldownTicks = Math.max(0, (int) Math.round(bonus.cooldown().get().sample(1.0D)));
            if (baseCooldownTicks > 0) {
                line.append(Component.translatable("jei.jei_irons_jewelry.pattern.cooldown_suffix", Utils.timeFromTicks(baseCooldownTicks, 1)));
            }
        }
        return line;
    }

    // 将材料标签集合转换为人类可读名称列表，自动忽略战利品黑名单与冗余复合标签。
    public static List<Component> collectMaterialTagNames(Holder<MaterialDefinition> holder) {
        List<TagKey<MaterialDefinition>> rawTags = holder.tags().toList();
        boolean hasMetalOrGem = false;
        for (TagKey<MaterialDefinition> tag : rawTags) {
            ResourceLocation id = tag.location();
            if (IronsJewelry.MODID.equals(id.getNamespace()) && ("metal".equals(id.getPath()) || "gem".equals(id.getPath()))) {
                hasMetalOrGem = true;
                break;
            }
        }
        List<Component> result = new ArrayList<>();
        for (TagKey<MaterialDefinition> tag : rawTags) {
            ResourceLocation id = tag.location();
            if (IronsJewelry.MODID.equals(id.getNamespace())) {
                if ("jewelry_loot_blacklist".equals(id.getPath())) {
                    continue;
                }
                if ("metal_or_gem".equals(id.getPath()) && hasMetalOrGem) {
                    continue;
                }
            }
            result.add(formatMaterialTagName(id));
        }
        return List.copyOf(result);
    }

    private static Component formatMaterialTagName(ResourceLocation tagId) {
        if (IronsJewelry.MODID.equals(tagId.getNamespace())) {
            String builtinKey = "jei.jei_irons_jewelry.material_tag." + tagId.getPath();
            if (TextWrapUtil.hasTranslation(builtinKey)) {
                return Component.translatable(builtinKey);
            }
        }
        String customKey = "tag.irons_jewelry.material." + tagId.getNamespace() + "." + tagId.getPath();
        if (TextWrapUtil.hasTranslation(customKey)) {
            return Component.translatable(customKey);
        }
        return Component.literal(humanizePath(tagId.getPath()));
    }

    // 将路径段转为首字母大写的词组，避免界面中出现下划线或技术 ID。
    public static String humanizePath(String path) {
        String[] parts = path.replace('/', ' ').replace('_', ' ').trim().split("\\s+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                builder.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return builder.isEmpty() ? path : builder.toString();
    }

    // 返回饰品穿戴槽位的可读名称（优先读取 Curios 槽位本地化，缺失时回退为对应物品名）。
    public static Component getSlotTypeName(PatternDefinition pattern) {
        Optional<String> curiosSlot = pattern.jewelryType().getCuriosSlotIdentifier();
        if (curiosSlot.isPresent()) {
            String key = "curios.identifier." + curiosSlot.get();
            if (TextWrapUtil.hasTranslation(key)) {
                return Component.translatable(key);
            }
        }
        return Component.translatable(pattern.jewelryType().item().value().getDescriptionId());
    }

    // 依照主模组 Trades.calculatePatternPrice 计算工匠卷轴交易的最小与最大绿宝石价格。
    public static int[] computePatternEmeraldRange(PatternDefinition pattern) {
        int partBonus = pattern.partTemplate().size() * 2;
        int minPrice = Math.max(1, (int) ((15 + partBonus) * pattern.qualityMultiplier()));
        int maxPrice = Math.max(minPrice, (int) ((20 + partBonus) * pattern.qualityMultiplier()));
        return new int[]{minPrice, maxPrice};
    }

    // 按绿宝石数量生成用于槽位展示的代表物品栈（超过 64 自动换算为绿宝石块）。
    public static ItemStack createEmeraldDisplayStack(int emeraldAmount) {
        int clamped = Math.max(1, emeraldAmount);
        if (clamped > 64) {
            int blocks = Math.min(64, Math.max(1, clamped / 9));
            return new ItemStack(Items.EMERALD_BLOCK, blocks);
        }
        return new ItemStack(Items.EMERALD, clamped);
    }

    // 生成绿宝石价格区间文本（自动处理单价与区间两种情况）。
    public static Component formatEmeraldPriceRange(int minEmeralds, int maxEmeralds) {
        if (minEmeralds == maxEmeralds) {
            return Component.translatable("jei.jei_irons_jewelry.price.exact", minEmeralds);
        }
        return Component.translatable("jei.jei_irons_jewelry.price.range", minEmeralds, maxEmeralds);
    }

    // 合并多个组件并插入分隔符。
    public static MutableComponent joinComponents(List<Component> items, String separator, ChatFormatting style) {
        MutableComponent joined = Component.empty();
        for (int index = 0; index < items.size(); index++) {
            if (index > 0) {
                joined.append(Component.literal(separator).withStyle(style));
            }
            joined.append(items.get(index).copy().withStyle(style));
        }
        return joined;
    }
}
