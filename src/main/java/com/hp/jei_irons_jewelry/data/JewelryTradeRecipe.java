package com.hp.jei_irons_jewelry.data;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

// 珠宝商村民与流浪商人交易分组的展示与查询模型。
public record JewelryTradeRecipe(
        Identifier tradeGroupId,
        Component merchantTitle,
        Component tierSubtitle,
        ItemStack headerIcon,
        List<TradeOfferEntry> offers
) {
    // 单条交易展示项（支持循环材料槽位与价格说明）。
    public record TradeOfferEntry(
            List<ItemStack> primaryInputs,
            List<ItemStack> secondaryInputs,
            List<ItemStack> outputs,
            Component description,
            List<Component> extraTooltip
    ) {
    }
}
