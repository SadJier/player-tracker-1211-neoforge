package com.Sad_Jier.player_tracker.data;

import com.Sad_Jier.player_tracker.PlayerTracker;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

// 自定义数据组件注册类，用于给物品存储自定义数据
public class ModDataComponents {
    // 注册器
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, PlayerTracker.MODID);

    // 注册PlayerCompass的专属数据
    public static final Supplier<DataComponentType<PlayerCompassData>> PLAYER_COMPASS_DATA =
            DATA_COMPONENTS.register("player_compass_data", () ->
                    DataComponentType.<PlayerCompassData>builder()
                            .persistent(PlayerCompassData.CODEC)
                            .networkSynchronized(PlayerCompassData.STREAM_CODEC)
                            .build()
            );
    //注册指南针正在标记玩家的tag数据
    public static final Supplier<DataComponentType<Boolean>> COMPASS_TRACKING_PLAYER_TAG = DATA_COMPONENTS.register("tracking_player",
            () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build()
    );
}