package com.hp.jei_irons_jewelry.emi;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.JewelryTradeRecipe;
import com.hp.jei_irons_jewelry.render.TradePageRenderer;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.emi.EmiScrollEntry;
import org.hp.hpslib.layout.EmiLayout;

import java.util.ArrayList;
import java.util.List;

// 珠宝商村民与流浪商人交易的原生 EMI 信息页，与 JEI 共享布局与数据模型。
public final class EmiJewelryTradeRecipe implements EmiRecipe {
    private final JewelryTradeRecipe recipe;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;

    public EmiJewelryTradeRecipe(JewelryTradeRecipe recipe) {
        this.recipe = recipe;
        List<EmiIngredient> lookupInputs = new ArrayList<>();
        List<EmiStack> lookupOutputs = new ArrayList<>();
        for (JewelryTradeRecipe.TradeOfferEntry offer : recipe.offers()) {
            for (ItemStack stack : offer.primaryInputs()) {
                if (!stack.isEmpty()) {
                    lookupInputs.add(EmiStack.of(stack));
                }
            }
            for (ItemStack stack : offer.outputs()) {
                if (!stack.isEmpty()) {
                    lookupOutputs.add(EmiStack.of(stack));
                }
            }
        }
        this.inputs = List.copyOf(lookupInputs);
        this.outputs = List.copyOf(lookupOutputs);
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return EmiIronsJewelryPlugin.TRADES;
    }

    @Override
    public ResourceLocation getId() {
        ResourceLocation id = recipe.tradeGroupId();
        return JeiIronsJewelry.id("/" + id.getPath());
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public int getDisplayWidth() {
        return TradePageRenderer.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return EmiLayout.fitHeight(TradePageRenderer.PREFERRED_HEIGHT, TradePageRenderer.MIN_HEIGHT);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addDrawable(
                0,
                0,
                TradePageRenderer.WIDTH,
                TradePageRenderer.HEADER_Y + TradePageRenderer.HEADER_HEIGHT,
                (guiGraphics, mouseX, mouseY, delta) -> TradePageRenderer.drawHeader(recipe, guiGraphics)
        );

        widgets.addSlot(EmiStack.of(recipe.headerIcon()), TradePageRenderer.HEADER_SLOT_X, TradePageRenderer.HEADER_SLOT_Y)
                .drawBack(true)
                .recipeContext(this);

        TradePageRenderer.LayoutMetrics metrics = TradePageRenderer.measureLayout(recipe);
        List<EmiScrollEntry> entries = new ArrayList<>(recipe.offers().size() * 2);
        for (int index = 0; index < recipe.offers().size(); index++) {
            JewelryTradeRecipe.TradeOfferEntry offer = recipe.offers().get(index);
            int rowY = metrics.offerRowY().get(index);

            EmiIngredient inIngredient = toIngredient(offer.primaryInputs());
            if (!inIngredient.isEmpty()) {
                entries.add(EmiScrollEntry.slot(TradePageRenderer.INPUT_SLOT_X, rowY, inIngredient, offer.extraTooltip()));
            }
            EmiIngredient outIngredient = toIngredient(offer.outputs());
            if (!outIngredient.isEmpty()) {
                entries.add(EmiScrollEntry.slot(TradePageRenderer.OUTPUT_SLOT_X, rowY, outIngredient, offer.extraTooltip()));
            }
        }

        int viewportHeight = Math.max(40, widgets.getHeight() - TradePageRenderer.CONTENT_Y - TradePageRenderer.CONTENT_BOTTOM_MARGIN);
        widgets.add(new EmiCustomScrollWidget(
                this,
                entries,
                TradePageRenderer.CONTENT_X,
                TradePageRenderer.CONTENT_Y,
                TradePageRenderer.CONTENT_WIDTH,
                viewportHeight,
                metrics.contentHeight(),
                guiGraphics -> TradePageRenderer.drawScrollableContent(recipe, metrics, guiGraphics)
        ));
    }

    private static EmiIngredient toIngredient(List<ItemStack> stacks) {
        if (stacks.isEmpty()) {
            return EmiStack.EMPTY;
        }
        List<EmiStack> emiStacks = new ArrayList<>(stacks.size());
        long amount = Math.max(1, stacks.getFirst().getCount());
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                emiStacks.add(EmiStack.of(stack));
            }
        }
        return emiStacks.isEmpty() ? EmiStack.EMPTY : EmiIngredient.of(emiStacks, amount);
    }
}
