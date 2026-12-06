package com.hp.jei_irons_jewelry.render;

import com.hp.jei_irons_jewelry.data.JewelryTextHelper;
import com.hp.jei_irons_jewelry.data.PatternInfoRecipe;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.hp.hpslib.render.HpslibUiTheme;
import org.hp.hpslib.render.JeiScrollbarAssets;
import org.hp.hpslib.render.PanelRenderer;
import org.hp.hpslib.render.TextWrapUtil;

import java.util.ArrayList;
import java.util.List;

// 饰品图案详情页面的共享排版测量与绘制逻辑，不依赖 JEI/EMI 特定类型，供两侧共用。
public final class PatternPageRenderer {
    public static final int WIDTH = 196;
    public static final int PREFERRED_HEIGHT = 200;
    public static final int MIN_HEIGHT = 124;

    public static final int HEADER_X = 4;
    public static final int HEADER_Y = 4;
    public static final int HEADER_WIDTH = 188;
    public static final int HEADER_HEIGHT = 44;
    public static final int JEWELRY_SLOT_X = HEADER_X + 8;
    public static final int SCROLL_SLOT_X = HEADER_X + 28;
    public static final int HEADER_SLOT_Y = HEADER_Y + 13;

    public static final int CONTENT_X = 4;
    public static final int CONTENT_Y = 52;
    public static final int CONTENT_WIDTH = 188;
    public static final int CONTENT_BOTTOM_MARGIN = 4;

    public static final int VIEWPORT_INNER_WIDTH = CONTENT_WIDTH - JeiScrollbarAssets.SCROLLBAR_EXTRA_WIDTH;
    public static final int PAD_X = 6;
    public static final int PART_TEXT_X = PAD_X + 22;
    public static final int PART_TEXT_WIDTH = VIEWPORT_INNER_WIDTH - PART_TEXT_X - 4;
    public static final int SOURCE_TEXT_X = PAD_X + 7;
    public static final int SOURCE_TEXT_WIDTH = VIEWPORT_INNER_WIDTH - SOURCE_TEXT_X - 4;
    public static final int LINE_HEIGHT = 10;

    private static final int MAX_TOOLTIP_MATERIALS = 10;

    private PatternPageRenderer() {
    }

    public static void drawHeader(PatternInfoRecipe recipe, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int titleColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int sectionColor = theme.resolveSectionTextColor(0xFF4A4A4A);

        PanelRenderer.drawPanel(guiGraphics, HEADER_X, HEADER_Y, HEADER_WIDTH, HEADER_HEIGHT, theme);

        boolean hasScroll = recipe.artisanScroll() != null && !recipe.artisanScroll().isEmpty();
        int textX = hasScroll ? HEADER_X + 52 : HEADER_X + 32;
        int textWidth = HEADER_X + HEADER_WIDTH - 6 - textX;

        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, recipe.displayName(), textX, HEADER_Y + 6, textWidth, 10, titleColor, 1);

        Component metaLine = Component.translatable(
                "jei.jei_irons_jewelry.pattern.meta",
                recipe.slotTypeName(),
                JewelryTextHelper.formatNumber(recipe.qualityMultiplier())
        );
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, metaLine, textX, HEADER_Y + 18, textWidth, 10, sectionColor, 1);

        Component unlockLine = recipe.unlockedByDefault()
                ? Component.translatable("jei.jei_irons_jewelry.pattern.unlocked_default")
                : Component.translatable("jei.jei_irons_jewelry.pattern.requires_scroll");
        int unlockColor = recipe.unlockedByDefault() ? 0xFF2E7D32 : 0xFF9A6700;
        TextWrapUtil.drawWrappedEllipsis(guiGraphics, font, unlockLine, textX, HEADER_Y + 30, textWidth, 10, unlockColor, 1);
    }

    public static void drawScrollableContent(PatternInfoRecipe recipe, LayoutMetrics metrics, GuiGraphics guiGraphics) {
        Font font = Minecraft.getInstance().font;
        HpslibUiTheme.PanelTheme theme = HpslibUiTheme.current();
        int headerColor = theme.resolveHeaderTextColor(0xFF1F1F1F);
        int bodyColor = theme.resolveSectionTextColor(0xFF3A3A3A);

        guiGraphics.drawString(font, Component.translatable("jei.jei_irons_jewelry.pattern.parts_header"), PAD_X, 6, headerColor, false);

        List<PatternInfoRecipe.PartDetail> parts = recipe.parts();
        for (int index = 0; index < parts.size(); index++) {
            PatternInfoRecipe.PartDetail part = parts.get(index);
            int rowY = metrics.partRowY().get(index);
            Component titleLine = formatPartTitle(part);
            int titleLines = TextWrapUtil.drawWrapped(guiGraphics, font, titleLine, PART_TEXT_X, rowY, PART_TEXT_WIDTH, LINE_HEIGHT, headerColor, Integer.MAX_VALUE);
            int detailY = rowY + titleLines * LINE_HEIGHT;
            for (Component bonusLine : buildPartBodyLines(part)) {
                int lines = TextWrapUtil.drawWrapped(guiGraphics, font, bonusLine, PART_TEXT_X, detailY, PART_TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
                detailY += lines * LINE_HEIGHT;
            }
        }

        int sourceY = metrics.sourcesHeaderY();
        guiGraphics.drawString(font, Component.translatable("jei.jei_irons_jewelry.pattern.sources_header"), PAD_X, sourceY, headerColor, false);
        sourceY += 12;

        for (Component source : recipe.acquireSources()) {
            guiGraphics.drawString(font, "•", PAD_X, sourceY, bodyColor, false);
            int lines = TextWrapUtil.drawWrapped(guiGraphics, font, source, SOURCE_TEXT_X, sourceY, SOURCE_TEXT_WIDTH, LINE_HEIGHT, bodyColor, Integer.MAX_VALUE);
            sourceY += lines * LINE_HEIGHT + 2;
        }
    }

    public static LayoutMetrics measureLayout(PatternInfoRecipe recipe) {
        Font font = Minecraft.getInstance().font;
        int cursorY = 6 + 12;
        List<Integer> partRowY = new ArrayList<>(recipe.parts().size());
        for (PatternInfoRecipe.PartDetail part : recipe.parts()) {
            partRowY.add(cursorY);
            int textLines = TextWrapUtil.lineCount(font, formatPartTitle(part), PART_TEXT_WIDTH);
            for (Component line : buildPartBodyLines(part)) {
                textLines += TextWrapUtil.lineCount(font, line, PART_TEXT_WIDTH);
            }
            int rowHeight = Math.max(20, textLines * LINE_HEIGHT);
            cursorY += rowHeight + 4;
        }
        int sourcesHeaderY = cursorY + 2;
        int sourceCursorY = sourcesHeaderY + 12;
        for (Component source : recipe.acquireSources()) {
            sourceCursorY += TextWrapUtil.lineCount(font, source, SOURCE_TEXT_WIDTH) * LINE_HEIGHT + 2;
        }
        return new LayoutMetrics(List.copyOf(partRowY), sourcesHeaderY, sourceCursorY + 4);
    }

    public static Component formatPartTitle(PatternInfoRecipe.PartDetail part) {
        MutableComponent base = Component.translatable("jei.jei_irons_jewelry.pattern.part_title", part.partName(), part.materialCost());
        if (part.primaryQualityPart()) {
            base.append(Component.literal(" "))
                    .append(Component.translatable("jei.jei_irons_jewelry.pattern.primary_badge").withStyle(Style.EMPTY.withColor(0xFF9A6700)));
        }
        return base;
    }

    public static List<Component> buildPartBodyLines(PatternInfoRecipe.PartDetail part) {
        if (!part.bonuses().isEmpty()) {
            return part.bonuses();
        }
        if (part.primaryQualityPart()) {
            return List.of(Component.translatable("jei.jei_irons_jewelry.pattern.part_quality_only"));
        }
        return List.of(Component.translatable("jei.jei_irons_jewelry.pattern.part_no_bonus"));
    }

    public static List<Component> buildPartTooltipLines(PatternInfoRecipe.PartDetail part) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("jei.jei_irons_jewelry.pattern.part_title", part.partName(), part.materialCost()).withStyle(ChatFormatting.GOLD));
        if (part.primaryQualityPart()) {
            lines.add(Component.translatable("jei.jei_irons_jewelry.pattern.primary_tooltip").withStyle(ChatFormatting.YELLOW));
        }
        List<Component> names = part.allowedMaterialNames();
        if (!names.isEmpty()) {
            lines.add(Component.translatable("jei.jei_irons_jewelry.pattern.allowed_materials_header").withStyle(ChatFormatting.AQUA));
            int limit = Math.min(names.size(), MAX_TOOLTIP_MATERIALS);
            for (int index = 0; index < limit; index++) {
                lines.add(Component.literal("  ").append(names.get(index)).withStyle(ChatFormatting.GRAY));
            }
            if (names.size() > limit) {
                lines.add(Component.translatable("jei.jei_irons_jewelry.pattern.more_materials", names.size() - limit).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        return lines;
    }

    public record LayoutMetrics(List<Integer> partRowY, int sourcesHeaderY, int contentHeight) {
    }
}
