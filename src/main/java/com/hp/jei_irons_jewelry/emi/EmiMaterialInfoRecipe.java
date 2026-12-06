package com.hp.jei_irons_jewelry.emi;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.JewelryTextHelper;
import com.hp.jei_irons_jewelry.data.MaterialInfoRecipe;
import com.hp.jei_irons_jewelry.render.MaterialPageRenderer;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.emi.EmiScrollEntry;
import org.hp.hpslib.layout.EmiLayout;

import java.util.ArrayList;
import java.util.List;

// 珠宝材料图鉴的原生 EMI 信息页，与 JEI 共享布局与数据模型。
public final class EmiMaterialInfoRecipe implements EmiRecipe {
    private final MaterialInfoRecipe recipe;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;

    public EmiMaterialInfoRecipe(MaterialInfoRecipe recipe) {
        this.recipe = recipe;
        List<EmiStack> stacks = new ArrayList<>(recipe.ingredients().size());
        for (ItemStack item : recipe.ingredients()) {
            if (!item.isEmpty()) {
                stacks.add(EmiStack.of(item));
            }
        }
        this.inputs = List.copyOf(stacks);
        this.outputs = List.copyOf(stacks);
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return EmiIronsJewelryPlugin.MATERIALS;
    }

    @Override
    public ResourceLocation getId() {
        return JeiIronsJewelry.id("/materials/" + recipe.materialId().getNamespace() + "/" + recipe.materialId().getPath());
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
        return MaterialPageRenderer.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return EmiLayout.fitHeight(MaterialPageRenderer.PREFERRED_HEIGHT, MaterialPageRenderer.MIN_HEIGHT);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addDrawable(
                0,
                0,
                MaterialPageRenderer.WIDTH,
                MaterialPageRenderer.HEADER_Y + MaterialPageRenderer.HEADER_HEIGHT,
                (guiGraphics, mouseX, mouseY, delta) -> MaterialPageRenderer.drawHeader(recipe, guiGraphics)
        );

        EmiIngredient materialIngredient = EmiIngredient.of(inputs);
        var headerSlot = widgets.addSlot(materialIngredient, MaterialPageRenderer.HEADER_SLOT_X, MaterialPageRenderer.HEADER_SLOT_Y)
                .drawBack(true)
                .recipeContext(this);
        headerSlot.appendTooltip(Component.translatable(
                "jei.jei_irons_jewelry.material.quality",
                JewelryTextHelper.formatNumber(recipe.quality())
        ).withStyle(ChatFormatting.GOLD));
        if (!recipe.categoryTags().isEmpty()) {
            headerSlot.appendTooltip(Component.translatable(
                    "jei.jei_irons_jewelry.material.tags",
                    JewelryTextHelper.joinComponents(recipe.categoryTags(), " / ", ChatFormatting.GRAY)
            ).withStyle(ChatFormatting.GRAY));
        }

        MaterialPageRenderer.LayoutMetrics metrics = MaterialPageRenderer.measureLayout(recipe);
        List<EmiScrollEntry> entries = new ArrayList<>(recipe.compatiblePatterns().size());
        for (int index = 0; index < recipe.compatiblePatterns().size(); index++) {
            MaterialInfoRecipe.CompatiblePattern compatible = recipe.compatiblePatterns().get(index);
            int col = index % MaterialPageRenderer.PATTERN_GRID_COLUMNS;
            int row = index / MaterialPageRenderer.PATTERN_GRID_COLUMNS;
            int slotX = MaterialPageRenderer.PATTERN_GRID_LEFT + col * 18;
            int slotY = metrics.patternGridY() + row * 18;
            entries.add(EmiScrollEntry.slot(
                    slotX,
                    slotY,
                    EmiStack.of(compatible.exampleJewelry()),
                    MaterialPageRenderer.buildCompatiblePatternTooltipLines(compatible)
            ));
        }

        int viewportHeight = Math.max(40, widgets.getHeight() - MaterialPageRenderer.CONTENT_Y - MaterialPageRenderer.CONTENT_BOTTOM_MARGIN);
        widgets.add(new EmiCustomScrollWidget(
                this,
                entries,
                MaterialPageRenderer.CONTENT_X,
                MaterialPageRenderer.CONTENT_Y,
                MaterialPageRenderer.CONTENT_WIDTH,
                viewportHeight,
                metrics.contentHeight(),
                guiGraphics -> MaterialPageRenderer.drawScrollableContent(recipe, metrics, guiGraphics)
        ));
    }
}
