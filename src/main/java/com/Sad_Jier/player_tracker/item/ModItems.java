package com.Sad_Jier.player_tracker.item;

import com.Sad_Jier.player_tracker.PlayerTracker;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// 自定义物品注册类
public class ModItems {
    // 物品注册器
    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(PlayerTracker.MODID);

    // 自定义玩家指南针（继承原版指南针）
    public static final DeferredItem<PlayerCompassItem> PLAYER_COMPASS = REGISTRY.registerItem(
            "player_compass",
            props -> new PlayerCompassItem(props.stacksTo(1))
    );

    // 永久玩家指南针
    public static final DeferredItem<PermanentPlayerCompassItem> PERMANENT_PLAYER_COMPASS = REGISTRY.registerItem(
            "permanent_player_compass",
            props -> new PermanentPlayerCompassItem(props.stacksTo(1))
    );
}