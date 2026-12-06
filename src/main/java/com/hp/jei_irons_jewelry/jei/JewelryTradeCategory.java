package com.hp.jei_irons_jewelry.jei;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.JewelryTradeRecipe;
import com.hp.jei_irons_jewelry.render.TradePageRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.jei.compat.AbstractJeiCategory;
import org.hp.hpslib.jei.compat.JeiRecipeKey;
import org.hp.hpslib.jei.compat.JeiSlotCompat;
import org.hp.hpslib.jei.widget.ScrollableSlotPanelWidget;
import org.hp.hpslib.jei.widget.SlotPlacement;
import org.hp.hpslib.layout.JeiLayout;

import java.util.ArrayList;
import java.util.List;

// JEI 分类：展示珠宝商村民（1~5 级）与流浪商人的宝石、工匠卷轴与饰品交易列表。
public final class JewelryTradeCategory extends AbstractJeiCategory<JewelryTradeRecipe> {
    public static final JeiRecipeKey<JewelryTradeRecipe> RECIPE_KEY =
            JeiRecipeKey.create(JeiIronsJewelry.MOD_ID, "trades", JewelryTradeRecipe.class);

    private static final String INPUT_SLOT_PREFIX = "trade_in_";
    private static final String OUTPUT_SLOT_PREFIX = "trade_out_";

    public JewelryTradeCategory(IGuiHelper guiHelper, ItemStack iconStack) {
        super(
                RECIPE_KEY,
                Component.translatable("jei.jei_irons_jewelry.category.trades"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack)
        );
    }

    @Override
    public int getWidth() {
        return TradePageRenderer.WIDTH;
    }

    @Override
    public int getHeight() {
        return JeiLayout.fitHeight(TradePageRenderer.PREFERRED_HEIGHT, TradePageRenderer.MIN_HEIGHT);
    }

    @Override
    protected ResourceLocation getRecipeId(JewelryTradeRecipe recipe) {
        return recipe.tradeGroupId();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, JewelryTradeRecipe recipe, IFocusGroup focuses) {
        JeiSlotCompat.addItem(
                builder.addSlot(RecipeIngredientRole.RENDER_ONLY, TradePageRenderer.HEADER_SLOT_X + 1, TradePageRenderer.HEADER_SLOT_Y + 1)
                        .setStandardSlotBackground()
                        .setSlotName("merchant_icon"),
                recipe.headerIcon()
        );

        List<JewelryTradeRecipe.TradeOfferEntry> offers = recipe.offers();
        for (int index = 0; index < offers.size(); index++) {
            JewelryTradeRecipe.TradeOfferEntry offer = offers.get(index);
            var inputSlot = builder.addSlot(RecipeIngredientRole.INPUT, TradePageRenderer.CONTENT_X + TradePageRenderer.INPUT_SLOT_X + 1, TradePageRenderer.CONTENT_Y + 6)
                    .setStandardSlotBackground()
                    .setSlotName(INPUT_SLOT_PREFIX + index);
            if (!offer.primaryInputs().isEmpty()) {
                JeiSlotCompat.addItems(inputSlot, offer.primaryInputs());
            }
            inputSlot.addRichTooltipCallback((slot, tooltip) -> addOfferTooltip(offer, tooltip));

            var outputSlot = builder.addSlot(RecipeIngredientRole.OUTPUT, TradePageRenderer.CONTENT_X + TradePageRenderer.OUTPUT_SLOT_X + 1, TradePageRenderer.CONTENT_Y + 6)
                    .setStandardSlotBackground()
                    .setSlotName(OUTPUT_SLOT_PREFIX + index);
            if (!offer.outputs().isEmpty()) {
                JeiSlotCompat.addItems(outputSlot, offer.outputs());
            }
            outputSlot.addRichTooltipCallback((slot, tooltip) -> addOfferTooltip(offer, tooltip));
        }
    }

    @Override
    public void draw(JewelryTradeRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        TradePageRenderer.drawHeader(recipe, guiGraphics);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, JewelryTradeRecipe recipe, IFocusGroup focuses) {
        TradePageRenderer.LayoutMetrics metrics = TradePageRenderer.measureLayout(recipe);
        List<IRecipeSlotDrawable> scrollSlots = new ArrayList<>();
        List<SlotPlacement> placements = new ArrayList<>();

        for (int index = 0; index < recipe.offers().size(); index++) {
            int rowY = metrics.offerRowY().get(index);
            builder.getRecipeSlots().findSlotByName(INPUT_SLOT_PREFIX + index).ifPresent(slot -> {
                scrollSlots.add(slot);
                placements.add(new SlotPlacement(TradePageRenderer.INPUT_SLOT_X + 1, rowY + 1));
            });
            builder.getRecipeSlots().findSlotByName(OUTPUT_SLOT_PREFIX + index).ifPresent(slot -> {
                scrollSlots.add(slot);
                placements.add(new SlotPlacement(TradePageRenderer.OUTPUT_SLOT_X + 1, rowY + 1));
            });
        }

        int viewportHeight = getHeight() - TradePageRenderer.CONTENT_Y - TradePageRenderer.CONTENT_BOTTOM_MARGIN;
        ScrollableSlotPanelWidget.builder(TradePageRenderer.CONTENT_X, TradePageRenderer.CONTENT_Y, TradePageRenderer.CONTENT_WIDTH, viewportHeight)
                .contentHeight(metrics.contentHeight())
                .slots(scrollSlots, placements)
                .contentDrawer((guiGraphics, visibleTop, visibleBottom) -> {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    TradePageRenderer.drawScrollableContent(recipe, metrics, guiGraphics);
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                })
                .build()
                .register(builder, scrollSlots);
    }

    private static void addOfferTooltip(JewelryTradeRecipe.TradeOfferEntry offer, ITooltipBuilder tooltip) {
        for (Component line : offer.extraTooltip()) {
            tooltip.add(line);
        }
    }
}
