package com.hp.jei_irons_jewelry.render;

import com.hp.jei_irons_jewelry.data.JewelryTradeRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.hp.hpslib.render.HpslibUiTheme;
import org.hp.hpslib.render.JeiScrollbarAssets;
import org.hp.hpslib.render.PanelRenderer;
import org.hp.hpslib.render.TextWrapUtil;

import java.util.ArrayList;
import java.util.List;

// 珠宝商与流浪商人交易页面的共享排版测量与绘制逻辑，不依赖 JEI/EMI 特定类型，供两侧共用。
public final class TradePageRenderer {
    public static final int WIDTH = 196;
    public static final int PREFERRED_HEIGHT = 192;
    public static final int MIN_HEIGHT = 122;

    public static final int HEADER_X = 4;
    public static final int HEADER_Y = 4;
    public static final int HEADER_WIDTH = 188;
    public static final int HEADER_HEIGHT = 36;
    public static final int HEADER_SLOT_X = HEADER_X + 8;
    public static final int HEADER_SLOT_Y = HEADER_Y + 9;
    public static final int HEADER_TEXT_X = HEADER_X + 32;
    public static final int HEADER_TEXT_WIDTH = HEADER_WIDTH - 38;

    public static final int CONTENT_X = 4;
    public static final int CONTENT_Y = 44;
    public static final int CONTENT_WIDTH = 188;
    public static final int CONTENT_BOTTOM_MARGIN = 4;

    public static final int VIEWPORT_INNER_WIDTH = CONTENT_WIDTH - JeiScrollbarAssets.SCROLLBAR_EXTRA_WIDTH;
    public static final int PAD_X = 6;
    public static final int INPUT_SLOT_X = PAD_X;
    public static final int ARROW_X = PAD_X + 21;
    public static final int OUTPUT_SLOT_X = PAD_X + 33;
    public static final int TEXT_X = PAD_X + 55;
    public static final int TEXT_WIDTH = VIEWPORT_INNER_WIDTH - TEXT_X - 4;
    public static final int LINE_HEIGHT = 10;

    private TradePageRenderer() {
    }

    public static void drawHeader(JewelryTradeRecipe recipe, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int titleColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int sectionColor = theme.resolveSectionTextColor(0xFF4A4A4A);

        PanelRenderer.drawPanel(guiGraphics, HEADER_X, HEADER_Y, HEADER_WIDTH, HEADER_HEIGHT, theme);
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, recipe.merchantTitle(), HEADER_TEXT_X, HEADER_Y + 7, HEADER_TEXT_WIDTH, 10, titleColor, 1);
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, recipe.tierSubtitle(), HEADER_TEXT_X, HEADER_Y + 20, HEADER_TEXT_WIDTH, 10, sectionColor, 1);
    }

    public static void drawScrollableContent(JewelryTradeRecipe recipe, LayoutMetrics metrics, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int titleColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int subColor = theme.resolveSectionTextColor(0xFF4A4A4A);

        List<JewelryTradeRecipe.TradeOfferEntry> offers = recipe.offers();
        for (int index = 0; index < offers.size(); index++) {
            JewelryTradeRecipe.TradeOfferEntry offer = offers.get(index);
            int rowY = metrics.offerRowY().get(index);
            guiGraphics.drawString(font, "→", ARROW_X, rowY + 5, subColor, false);

            int titleLines = TextWrapUtil.drawWrapped(guiGraphics, font, offer.description(), TEXT_X, rowY, TEXT_WIDTH, LINE_HEIGHT, titleColor, 2);
            if (!offer.extraTooltip().isEmpty()) {
                Component hint = offer.extraTooltip().getFirst();
                int hintColor = hint.getStyle().getColor() != null && hint.getStyle().getColor().getValue() == 0x55FF55
                        ? 0xFF1F7A2E
                        : subColor;
                TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, Component.literal(hint.getString()), TEXT_X, rowY + titleLines * LINE_HEIGHT, TEXT_WIDTH, LINE_HEIGHT, hintColor, 1);
            }
        }
    }

    public static LayoutMetrics measureLayout(JewelryTradeRecipe recipe) {
        Font font = Minecraft.getInstance().font;
        int cursorY = 6;
        List<Integer> rowY = new ArrayList<>(recipe.offers().size());
        for (JewelryTradeRecipe.TradeOfferEntry offer : recipe.offers()) {
            rowY.add(cursorY);
            int titleLines = Math.min(2, TextWrapUtil.lineCount(font, offer.description(), TEXT_WIDTH));
            int extraLines = offer.extraTooltip().isEmpty() ? 0 : 1;
            int rowHeight = Math.max(20, (titleLines + extraLines) * LINE_HEIGHT);
            cursorY += rowHeight + 5;
        }
        return new LayoutMetrics(List.copyOf(rowY), Math.max(24, cursorY + 2));
    }

    public record LayoutMetrics(List<Integer> offerRowY, int contentHeight) {
    }
}
