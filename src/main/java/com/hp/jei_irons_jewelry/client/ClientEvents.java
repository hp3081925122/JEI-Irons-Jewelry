package com.hp.jei_irons_jewelry.client;

import com.hp.jei_irons_jewelry.JeiIronsJewelry;
import com.hp.jei_irons_jewelry.data.JewelryDataCache;
import com.hp.jei_irons_jewelry.jei.JeiIronsJewelryPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

// 监听客户端配方、标签、语言资源重载与登出事件，保证热重载后缓存与 JEI 页面在主线程安全刷新。
@EventBusSubscriber(modid = JeiIronsJewelry.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onAddClientReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(JeiIronsJewelry.id("language_refresh"), (ResourceManagerReloadListener) resourceManager -> {
            if (Minecraft.getInstance().level != null) {
                scheduleRebuildAndRefresh();
            }
        });
    }

    @SubscribeEvent
    public static void onRecipesReceived(RecipesReceivedEvent event) {
        scheduleRebuildAndRefresh();
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent.ClientPacketReceived event) {
        // 仅响应客户端同步到的标签更新，避免在单人集成服务端线程直接调用 JEI 运行时接口。
        scheduleRebuildAndRefresh();
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        JewelryDataCache.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        JewelryDataCache.clear();
    }

    private static void scheduleRebuildAndRefresh() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }
        if (minecraft.isSameThread()) {
            rebuildAndRefresh();
        } else {
            minecraft.execute(ClientEvents::rebuildAndRefresh);
        }
    }

    private static void rebuildAndRefresh() {
        JewelryDataCache.rebuild();
        if (ModList.get().isLoaded("jei")) {
            JeiIronsJewelryPlugin.refreshRuntimeRecipes();
        }
    }
}
