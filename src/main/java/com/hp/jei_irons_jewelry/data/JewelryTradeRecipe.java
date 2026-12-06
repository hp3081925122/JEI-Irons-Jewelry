package com.hp.jei_irons_jewelry.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

// 珠宝商村民与流浪商人交易分组的共享模型，供 JEI 与 EMI 共用。
public record JewelryTradeRecipe(
        ResourceLocation tradeGroupId,
        Component merchantTitle,
        Component tierSubtitle,
        ItemStack headerIcon,
        List<TradeOfferEntry> offers
) {
    // 单条交易展示项（支持循环材料槽位与区间价格说明）。
    public record TradeOfferEntry(
            List<ItemStack> primaryInputs,
            List<ItemStack> secondaryInputs,
            List<ItemStack> outputs,
            Component description,
            List<Component> extraTooltip
    ) {
    }
}
