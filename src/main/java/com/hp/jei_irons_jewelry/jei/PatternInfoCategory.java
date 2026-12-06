package com.hp.jei_irons_jewelry.jei;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.PatternInfoRecipe;
import com.hp.jei_irons_jewelry.render.PatternPageRenderer;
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

// JEI 分类：展示饰品图案的部件构成、主品质部件、各部件词条倍率及工匠卷轴获取途径。
public final class PatternInfoCategory extends AbstractJeiCategory<PatternInfoRecipe> {
    public static final JeiRecipeKey<PatternInfoRecipe> RECIPE_KEY =
            JeiRecipeKey.create(JeiIronsJewelry.MOD_ID, "patterns", PatternInfoRecipe.class);

    private static final String PART_SLOT_PREFIX = "part_";

    public PatternInfoCategory(IGuiHelper guiHelper, ItemStack iconStack) {
        super(
                RECIPE_KEY,
                Component.translatable("jei.jei_irons_jewelry.category.patterns"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack)
        );
    }

    @Override
    public int getWidth() {
        return PatternPageRenderer.WIDTH;
    }

    @Override
    public int getHeight() {
        return JeiLayout.fitHeight(PatternPageRenderer.PREFERRED_HEIGHT, PatternPageRenderer.MIN_HEIGHT);
    }

    @Override
    protected ResourceLocation getRecipeId(PatternInfoRecipe recipe) {
        return JeiIronsJewelry.id("patterns/" + recipe.patternId().getNamespace() + "/" + recipe.patternId().getPath());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PatternInfoRecipe recipe, IFocusGroup focuses) {
        JeiSlotCompat.addItem(
                builder.addSlot(RecipeIngredientRole.OUTPUT, PatternPageRenderer.JEWELRY_SLOT_X + 1, PatternPageRenderer.HEADER_SLOT_Y + 1)
                        .setStandardSlotBackground()
                        .setSlotName("example_jewelry"),
                recipe.exampleJewelry()
        );

        if (recipe.artisanScroll() != null && !recipe.artisanScroll().isEmpty()) {
            JeiSlotCompat.addItem(
                    builder.addSlot(RecipeIngredientRole.OUTPUT, PatternPageRenderer.SCROLL_SLOT_X + 1, PatternPageRenderer.HEADER_SLOT_Y + 1)
                            .setStandardSlotBackground()
                            .setSlotName("artisan_scroll"),
                    recipe.artisanScroll()
            );
            JeiSlotCompat.addInvisibleItem(builder, RecipeIngredientRole.INPUT, recipe.artisanScroll());
        }

        // 同时允许对示例饰品按 U 查看该图案详情。
        JeiSlotCompat.addInvisibleItem(builder, RecipeIngredientRole.INPUT, recipe.exampleJewelry());

        List<PatternInfoRecipe.PartDetail> parts = recipe.parts();
        for (int index = 0; index < parts.size(); index++) {
            PatternInfoRecipe.PartDetail part = parts.get(index);
            var slotBuilder = builder.addSlot(RecipeIngredientRole.RENDER_ONLY, PatternPageRenderer.CONTENT_X + PatternPageRenderer.PAD_X + 1, PatternPageRenderer.CONTENT_Y + 20)
                    .setStandardSlotBackground()
                    .setSlotName(PART_SLOT_PREFIX + index);
            if (!part.allowedIngredients().isEmpty()) {
                JeiSlotCompat.addItems(slotBuilder, part.allowedIngredients());
            }
            slotBuilder.addRichTooltipCallback((slot, tooltip) -> addPartTooltip(part, tooltip));
        }
    }

    @Override
    public void draw(PatternInfoRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        PatternPageRenderer.drawHeader(recipe, guiGraphics);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, PatternInfoRecipe recipe, IFocusGroup focuses) {
        PatternPageRenderer.LayoutMetrics metrics = PatternPageRenderer.measureLayout(recipe);
        List<IRecipeSlotDrawable> partSlots = new ArrayList<>();
        List<SlotPlacement> placements = new ArrayList<>();
        for (int index = 0; index < recipe.parts().size(); index++) {
            int rowY = metrics.partRowY().get(index);
            builder.getRecipeSlots().findSlotByName(PART_SLOT_PREFIX + index).ifPresent(slot -> {
                partSlots.add(slot);
                placements.add(new SlotPlacement(PatternPageRenderer.PAD_X + 1, rowY + 1));
            });
        }

        int viewportHeight = getHeight() - PatternPageRenderer.CONTENT_Y - PatternPageRenderer.CONTENT_BOTTOM_MARGIN;
        ScrollableSlotPanelWidget.builder(PatternPageRenderer.CONTENT_X, PatternPageRenderer.CONTENT_Y, PatternPageRenderer.CONTENT_WIDTH, viewportHeight)
                .contentHeight(metrics.contentHeight())
                .slots(partSlots, placements)
                .contentDrawer((guiGraphics, visibleTop, visibleBottom) -> {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    PatternPageRenderer.drawScrollableContent(recipe, metrics, guiGraphics);
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                })
                .build()
                .register(builder, partSlots);
    }

    private static void addPartTooltip(PatternInfoRecipe.PartDetail part, ITooltipBuilder tooltip) {
        for (Component line : PatternPageRenderer.buildPartTooltipLines(part)) {
            tooltip.add(line);
        }
    }
}
