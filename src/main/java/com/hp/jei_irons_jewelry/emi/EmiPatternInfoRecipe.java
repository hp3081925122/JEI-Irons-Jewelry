package com.hp.jei_irons_jewelry.emi;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.PatternInfoRecipe;
import com.hp.jei_irons_jewelry.render.PatternPageRenderer;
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

// 饰品图案详情与工匠卷轴获取的原生 EMI 信息页，与 JEI 共享布局与数据模型。
public final class EmiPatternInfoRecipe implements EmiRecipe {
    private final PatternInfoRecipe recipe;
    private final List<EmiIngredient> inputs;
    private final List<EmiStack> outputs;

    public EmiPatternInfoRecipe(PatternInfoRecipe recipe) {
        this.recipe = recipe;
        List<EmiStack> lookupStacks = new ArrayList<>(2);
        if (!recipe.exampleJewelry().isEmpty()) {
            lookupStacks.add(EmiStack.of(recipe.exampleJewelry()));
        }
        if (recipe.artisanScroll() != null && !recipe.artisanScroll().isEmpty()) {
            lookupStacks.add(EmiStack.of(recipe.artisanScroll()));
        }
        this.inputs = List.copyOf(lookupStacks);
        this.outputs = List.copyOf(lookupStacks);
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return EmiIronsJewelryPlugin.PATTERNS;
    }

    @Override
    public ResourceLocation getId() {
        return JeiIronsJewelry.id("/patterns/" + recipe.patternId().getNamespace() + "/" + recipe.patternId().getPath());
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
        return PatternPageRenderer.WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return EmiLayout.fitHeight(PatternPageRenderer.PREFERRED_HEIGHT, PatternPageRenderer.MIN_HEIGHT);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addDrawable(
                0,
                0,
                PatternPageRenderer.WIDTH,
                PatternPageRenderer.HEADER_Y + PatternPageRenderer.HEADER_HEIGHT,
                (guiGraphics, mouseX, mouseY, delta) -> PatternPageRenderer.drawHeader(recipe, guiGraphics)
        );

        widgets.addSlot(EmiStack.of(recipe.exampleJewelry()), PatternPageRenderer.JEWELRY_SLOT_X, PatternPageRenderer.HEADER_SLOT_Y)
                .drawBack(true)
                .recipeContext(this);

        if (recipe.artisanScroll() != null && !recipe.artisanScroll().isEmpty()) {
            widgets.addSlot(EmiStack.of(recipe.artisanScroll()), PatternPageRenderer.SCROLL_SLOT_X, PatternPageRenderer.HEADER_SLOT_Y)
                    .drawBack(true)
                    .recipeContext(this);
        }

        PatternPageRenderer.LayoutMetrics metrics = PatternPageRenderer.measureLayout(recipe);
        List<EmiScrollEntry> entries = new ArrayList<>(recipe.parts().size());
        for (int index = 0; index < recipe.parts().size(); index++) {
            PatternInfoRecipe.PartDetail part = recipe.parts().get(index);
            int rowY = metrics.partRowY().get(index);
            EmiIngredient partIngredient = toIngredient(part.allowedIngredients());
            if (!partIngredient.isEmpty()) {
                entries.add(EmiScrollEntry.slot(
                        PatternPageRenderer.PAD_X,
                        rowY,
                        partIngredient,
                        PatternPageRenderer.buildPartTooltipLines(part)
                ));
            }
        }

        int viewportHeight = Math.max(40, widgets.getHeight() - PatternPageRenderer.CONTENT_Y - PatternPageRenderer.CONTENT_BOTTOM_MARGIN);
        widgets.add(new EmiCustomScrollWidget(
                this,
                entries,
                PatternPageRenderer.CONTENT_X,
                PatternPageRenderer.CONTENT_Y,
                PatternPageRenderer.CONTENT_WIDTH,
                viewportHeight,
                metrics.contentHeight(),
                guiGraphics -> PatternPageRenderer.drawScrollableContent(recipe, metrics, guiGraphics)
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
