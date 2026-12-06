package com.hp.jei_irons_jewelry;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

// JEI Irons Jewelry 模组主入口，负责定义全局标识与日志器。
@Mod(JeiIronsJewelry.MOD_ID)
public final class JeiIronsJewelry {
    public static final String MOD_ID = "jei_irons_jewelry";
    public static final Logger LOGGER = LogUtils.getLogger();

    public JeiIronsJewelry(IEventBus modEventBus, ModContainer modContainer) {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
