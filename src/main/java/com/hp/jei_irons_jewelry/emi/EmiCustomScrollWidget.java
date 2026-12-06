package com.hp.jei_irons_jewelry.emi;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.emi.emi.api.recipe.EmiRecipe;
import net.minecraft.client.gui.GuiGraphics;
import org.hp.hpslib.emi.EmiScrollEntry;
import org.hp.hpslib.emi.EmiScrollPanelWidget;

import java.util.List;
import java.util.function.Consumer;

// 复用 HPSlib 的 EmiScrollPanelWidget，将共享滚动文本与排版绘制平移到裁剪视口坐标系内。
public final class EmiCustomScrollWidget extends EmiScrollPanelWidget {
    private static final int SCROLL_STEP = 18;
    private final Consumer<GuiGraphics> contentDrawer;

    public EmiCustomScrollWidget(
            EmiRecipe recipe,
            List<EmiScrollEntry> entries,
            int x,
            int y,
            int width,
            int height,
            int contentHeight,
            Consumer<GuiGraphics> contentDrawer
    ) {
        super(recipe, entries, x, y, width, height, contentHeight, SCROLL_STEP, true);
        this.contentDrawer = contentDrawer;
    }

    @Override
    protected void renderExtraViewport(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta, int currentScrollOffset) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y - currentScrollOffset, 0.0D);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        contentDrawer.accept(guiGraphics);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        guiGraphics.pose().popPose();
    }
}
