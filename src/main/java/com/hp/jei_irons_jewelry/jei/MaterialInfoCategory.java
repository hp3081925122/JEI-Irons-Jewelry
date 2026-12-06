package com.hp.jei_irons_jewelry.jei;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.JewelryTextHelper;
import com.hp.jei_irons_jewelry.data.MaterialInfoRecipe;
import com.hp.jei_irons_jewelry.render.MaterialPageRenderer;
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
import net.minecraft.ChatFormatting;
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
import java.util.Set;

// JEI 分类：展示珠宝材料的品质倍率、可赋予的词条参数以及可制作的饰品图案网格。
public final class MaterialInfoCategory extends AbstractJeiCategory<MaterialInfoRecipe> {
    public static final JeiRecipeKey<MaterialInfoRecipe> RECIPE_KEY =
            JeiRecipeKey.create(JeiIronsJewelry.MOD_ID, "materials", MaterialInfoRecipe.class);

    private static final String HEADER_SLOT_NAME = "material_item";

    public MaterialInfoCategory(IGuiHelper guiHelper, ItemStack iconStack) {
        super(
                RECIPE_KEY,
                Component.translatable("jei.jei_irons_jewelry.category.materials"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack)
        );
    }

    @Override
    public int getWidth() {
        return MaterialPageRenderer.WIDTH;
    }

    @Override
    public int getHeight() {
        return JeiLayout.fitHeight(MaterialPageRenderer.PREFERRED_HEIGHT, MaterialPageRenderer.MIN_HEIGHT);
    }

    @Override
    protected ResourceLocation getRecipeId(MaterialInfoRecipe recipe) {
        return JeiIronsJewelry.id("materials/" + recipe.materialId().getNamespace() + "/" + recipe.materialId().getPath());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MaterialInfoRecipe recipe, IFocusGroup focuses) {
        JeiSlotCompat.addItems(
                builder.addSlot(RecipeIngredientRole.INPUT, MaterialPageRenderer.HEADER_SLOT_X + 1, MaterialPageRenderer.HEADER_SLOT_Y + 1)
                        .setStandardSlotBackground()
                        .setSlotName(HEADER_SLOT_NAME),
                recipe.ingredients()
        ).addRichTooltipCallback((slot, tooltip) -> addMaterialTooltip(recipe, tooltip));

        for (MaterialInfoRecipe.CompatiblePattern compatible : recipe.compatiblePatterns()) {
            JeiSlotCompat.addItem(
                    builder.addSlot(RecipeIngredientRole.RENDER_ONLY, MaterialPageRenderer.CONTENT_X + MaterialPageRenderer.PATTERN_GRID_LEFT + 1, MaterialPageRenderer.CONTENT_Y + 20)
                            .setStandardSlotBackground(),
                    compatible.exampleJewelry()
            ).addRichTooltipCallback((slot, tooltip) -> addCompatiblePatternTooltip(compatible, tooltip));
        }

        // 同时注册隐形输入与输出，使材料物品按 U 或 R 均可快速检索其图鉴页。
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.INPUT, recipe.ingredients());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.OUTPUT, recipe.ingredients());
    }

    @Override
    public void draw(MaterialInfoRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        MaterialPageRenderer.drawHeader(recipe, guiGraphics);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MaterialInfoRecipe recipe, IFocusGroup focuses) {
        MaterialPageRenderer.LayoutMetrics metrics = MaterialPageRenderer.measureLayout(recipe);
        List<IRecipeSlotDrawable> patternSlots = JeiSlotCompat.collectSlotsExcludingNames(builder, Set.of(HEADER_SLOT_NAME));
        List<SlotPlacement> placements = new ArrayList<>(patternSlots.size());
        for (int index = 0; index < patternSlots.size(); index++) {
            int col = index % MaterialPageRenderer.PATTERN_GRID_COLUMNS;
            int row = index / MaterialPageRenderer.PATTERN_GRID_COLUMNS;
            int slotX = MaterialPageRenderer.PATTERN_GRID_LEFT + col * 18 + 1;
            int slotY = metrics.patternGridY() + row * 18 + 1;
            placements.add(new SlotPlacement(slotX, slotY));
        }

        int viewportHeight = getHeight() - MaterialPageRenderer.CONTENT_Y - MaterialPageRenderer.CONTENT_BOTTOM_MARGIN;
        ScrollableSlotPanelWidget.builder(MaterialPageRenderer.CONTENT_X, MaterialPageRenderer.CONTENT_Y, MaterialPageRenderer.CONTENT_WIDTH, viewportHeight)
                .contentHeight(metrics.contentHeight())
                .slots(patternSlots, placements)
                .contentDrawer((guiGraphics, visibleTop, visibleBottom) -> {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    MaterialPageRenderer.drawScrollableContent(recipe, metrics, guiGraphics);
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                })
                .build()
                .register(builder, patternSlots);
    }

    private static void addMaterialTooltip(MaterialInfoRecipe recipe, ITooltipBuilder tooltip) {
        tooltip.add(Component.translatable("jei.jei_irons_jewelry.material.quality", JewelryTextHelper.formatNumber(recipe.quality())).withStyle(ChatFormatting.GOLD));
        if (!recipe.categoryTags().isEmpty()) {
            tooltip.add(Component.translatable(
                    "jei.jei_irons_jewelry.material.tags",
                    JewelryTextHelper.joinComponents(recipe.categoryTags(), " / ", ChatFormatting.GRAY)
            ).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void addCompatiblePatternTooltip(MaterialInfoRecipe.CompatiblePattern compatible, ITooltipBuilder tooltip) {
        for (Component line : MaterialPageRenderer.buildCompatiblePatternTooltipLines(compatible)) {
            tooltip.add(line);
        }
    }
}
