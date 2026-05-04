package com.Sad_Jier.player_tracker;

import com.Sad_Jier.player_tracker.data.ModDataComponents;
import com.Sad_Jier.player_tracker.event.ClientCompassEventHandler;
import com.Sad_Jier.player_tracker.event.CompassEventHandler;
import com.Sad_Jier.player_tracker.item.ModItems;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

// 主类
@Mod(PlayerTracker.MODID)
public class PlayerTracker {
    // 在公共位置定义模组ID，方便所有内容引用
    public static final String MODID = "player_tracker";
    // 直接引用slf4j日志器
    public static final Logger LOGGER = LogUtils.getLogger();
    // 创建延迟注册器，用于注册所有以"PlayerTracker"为命名空间的方块
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    // 创建延迟注册器，用于注册所有以"PlayerTracker"为命名空间的物品
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    // 创建延迟注册器，用于注册所有以"PlayerTracker"为命名空间的创造模式物品栏
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // 模组类的构造方法是模组加载时运行的第一段代码
    public PlayerTracker(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("{} init",MODID);
        // 注册commonSetup方法，用于模组加载时的初始化
        modEventBus.addListener(this::commonSetup);
        // 将方块延迟注册器注册到模组事件总线
        BLOCKS.register(modEventBus);
        // 将物品延迟注册器注册到模组事件总线
        ITEMS.register(modEventBus);
        // 将创造模式物品栏延迟注册器注册到模组事件总线
        CREATIVE_MODE_TABS.register(modEventBus);

        //注册自定义物品，数据组件
        ModItems.REGISTRY.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);

        // 注册模组的配置文件，让FML可以创建并加载配置
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        // 注册自身以监听服务器和其他感兴趣的游戏事件
        // 注意：仅当需要当前类直接响应事件时才需要这行代码
        // 如果类中没有类似onServerStarting()的@SubscribeEvent注解方法，则不要添加这行
        NeoForge.EVENT_BUS.register(this);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // 一些通用的初始化代码
    }

    // 可以使用SubscribeEvent让事件总线自动调用方法
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // 服务器启动时执行一些操作
    }
}