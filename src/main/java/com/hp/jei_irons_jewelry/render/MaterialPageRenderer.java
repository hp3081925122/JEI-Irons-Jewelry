package com.hp.jei_irons_jewelry.render;

import com.hp.jei_irons_jewelry.data.JewelryTextHelper;
import com.hp.jei_irons_jewelry.data.MaterialInfoRecipe;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.hp.hpslib.render.HpslibUiTheme;
import org.hp.hpslib.render.JeiScrollbarAssets;
import org.hp.hpslib.render.PanelRenderer;
import org.hp.hpslib.render.TextWrapUtil;

import java.util.ArrayList;
import java.util.List;

// 材料图鉴页面的排版测量与绘制逻辑。
public final class MaterialPageRenderer {
    public static final int WIDTH = 196;
    public static final int PREFERRED_HEIGHT = 192;
    public static final int MIN_HEIGHT = 122;

    public static final int HEADER_X = 4;
    public static final int HEADER_Y = 4;
    public static final int HEADER_WIDTH = 188;
    public static final int HEADER_HEIGHT = 44;
    public static final int HEADER_SLOT_X = HEADER_X + 8;
    public static final int HEADER_SLOT_Y = HEADER_Y + 13;
    public static final int HEADER_TEXT_X = HEADER_X + 32;
    public static final int HEADER_TEXT_WIDTH = HEADER_WIDTH - 38;

    public static final int CONTENT_X = 4;
    public static final int CONTENT_Y = 52;
    public static final int CONTENT_WIDTH = 188;
    public static final int CONTENT_BOTTOM_MARGIN = 4;

    public static final int VIEWPORT_INNER_WIDTH = CONTENT_WIDTH - JeiScrollbarAssets.SCROLLBAR_EXTRA_WIDTH;
    public static final int PAD_X = 6;
    public static final int TEXT_WIDTH = VIEWPORT_INNER_WIDTH - PAD_X * 2;
    public static final int LINE_HEIGHT = 10;
    public static final int PATTERN_GRID_COLUMNS = 8;
    public static final int PATTERN_GRID_LEFT = (VIEWPORT_INNER_WIDTH - PATTERN_GRID_COLUMNS * 18) / 2;

    private MaterialPageRenderer() {
    }

    public static void drawHeader(MaterialInfoRecipe recipe, GuiGraphicsExtractor guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int titleColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int sectionColor = theme.resolveSectionTextColor(0xFF4A4A4A);

        PanelRenderer.drawPanel(guiGraphics, HEADER_X, HEADER_Y, HEADER_WIDTH, HEADER_HEIGHT, theme);
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, recipe.displayName(), HEADER_TEXT_X, HEADER_Y + 6, HEADER_TEXT_WIDTH, 10, titleColor, 1);

        Component qualityLine = Component.translatable(
                "jei.jei_irons_jewelry.material.quality",
                JewelryTextHelper.formatNumber(recipe.quality())
        );
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, qualityLine, HEADER_TEXT_X, HEADER_Y + 18, HEADER_TEXT_WIDTH, 10, 0xFF9A6700, 1);

        Component tagLine = recipe.categoryTags().isEmpty()
                ? Component.translatable("jei.jei_irons_jewelry.material.tags_none")
                : Component.translatable(
                        "jei.jei_irons_jewelry.material.tags",
                        JewelryTextHelper.joinComponents(recipe.categoryTags(), " / ", ChatFormatting.RESET)
                );
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, tagLine, HEADER_TEXT_X, HEADER_Y + 30, HEADER_TEXT_WIDTH, 10, sectionColor, 1);
    }

    public static void drawScrollableContent(MaterialInfoRecipe recipe, LayoutMetrics metrics, GuiGraphicsExtractor guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int headerColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int bodyColor = theme.resolveSectionTextColor(0xFF3A3A3A);

        int cursorY = 6;
        guiGraphics.text(font, Component.translatable("jei.jei_irons_jewelry.material.bonuses_header"), PAD_X, cursorY, headerColor, false);
        cursorY += 12;

        if (recipe.bonuses().isEmpty()) {
            guiGraphics.text(font, Component.translatable("jei.jei_irons_jewelry.material.no_bonuses"), PAD_X, cursorY, bodyColor, false);
        } else {
            for (MaterialInfoRecipe.BonusEntry entry : recipe.bonuses()) {
                Component line = formatBonusLine(entry);
                int lines = TextWrapUtil.drawWrapped(guiGraphics, font, line, PAD_X, cursorY, TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
                cursorY += lines * LINE_HEIGHT + 2;
            }
        }

        guiGraphics.text(font, Component.translatable("jei.jei_irons_jewelry.material.patterns_header"), PAD_X, metrics.patternHeaderY(), headerColor, false);
        if (recipe.compatiblePatterns().isEmpty()) {
            guiGraphics.text(font, Component.translatable("jei.jei_irons_jewelry.material.no_patterns"), PAD_X, metrics.patternGridY(), bodyColor, false);
        }
    }

    public static LayoutMetrics measureLayout(MaterialInfoRecipe recipe) {
        Font font = Minecraft.getInstance().font;
        int cursorY = 6 + 12;
        if (recipe.bonuses().isEmpty()) {
            cursorY += LINE_HEIGHT + 2;
        } else {
            for (MaterialInfoRecipe.BonusEntry entry : recipe.bonuses()) {
                int lines = TextWrapUtil.lineCount(font, formatBonusLine(entry), TEXT_WIDTH);
                cursorY += lines * LINE_HEIGHT + 2;
            }
        }
        int patternHeaderY = cursorY + 4;
        int patternGridY = patternHeaderY + 12;
        int patternRows = recipe.compatiblePatterns().isEmpty()
                ? 1
                : (recipe.compatiblePatterns().size() + PATTERN_GRID_COLUMNS - 1) / PATTERN_GRID_COLUMNS;
        int contentHeight = recipe.compatiblePatterns().isEmpty()
                ? patternGridY + LINE_HEIGHT + 6
                : patternGridY + patternRows * 18 + 6;
        return new LayoutMetrics(patternHeaderY, patternGridY, contentHeight);
    }

    public static Component formatBonusLine(MaterialInfoRecipe.BonusEntry entry) {
        MutableComponent prefix = entry.parameterName().copy().withStyle(ChatFormatting.DARK_AQUA);
        return Component.translatable("jei.jei_irons_jewelry.material.bonus_line", prefix, Component.literal(entry.summary().getString()));
    }

    public static List<Component> buildCompatiblePatternTooltipLines(MaterialInfoRecipe.CompatiblePattern compatible) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("jei.jei_irons_jewelry.material.pattern_tooltip_title", compatible.patternName()).withStyle(ChatFormatting.GOLD));
        for (MaterialInfoRecipe.PartUsage usage : compatible.usages()) {
            String key = usage.primaryQualityPart()
                    ? "jei.jei_irons_jewelry.material.pattern_part_primary"
                    : "jei.jei_irons_jewelry.material.pattern_part";
            lines.add(Component.translatable(key, usage.partName(), usage.materialCost())
                    .withStyle(usage.primaryQualityPart() ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
        }
        return lines;
    }

    public record LayoutMetrics(int patternHeaderY, int patternGridY, int contentHeight) {
    }
}
