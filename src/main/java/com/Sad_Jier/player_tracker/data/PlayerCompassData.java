package com.Sad_Jier.player_tracker.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

// 指南针标记数据的模型类
public record PlayerCompassData(UUID targetUuid, String targetName) {
    // 序列化Codec
    public static final Codec<PlayerCompassData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    UUIDUtil.CODEC.fieldOf("target_uuid").forGetter(PlayerCompassData::targetUuid),
                    Codec.STRING.fieldOf("target_name").forGetter(PlayerCompassData::targetName)
            ).apply(instance, PlayerCompassData::new)
    );

    // 网络传输StreamCodec
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerCompassData> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, PlayerCompassData::targetUuid,
            ByteBufCodecs.STRING_UTF8, PlayerCompassData::targetName,
            PlayerCompassData::new
    );
}