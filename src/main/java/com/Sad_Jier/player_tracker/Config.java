package com.Sad_Jier.player_tracker;

import net.neoforged.neoforge.common.ModConfigSpec;

// 配置类,玩家通过修改配置文件修改模组功能参数
public class Config {
    // 创建配置构建器，定义配置项
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    //玩家标记所需时长
    public static final ModConfigSpec.IntValue MARK_DURATION_SECONDS = BUILDER
            .comment("Seconds required to mark a player (0-10)")
            .translation("config.player_tracker.mark_duration_seconds")
            .defineInRange("markDurationSeconds", 3, 0, 10);
    //机械动力导航台同步间隔
    public static final ModConfigSpec.IntValue NT_SYNC_INTERVAL_TICKS = BUILDER
            .comment("Interval in ticks for refreshing tracking targets on the navigation table (1-30)")
            .translation("config.player_tracker.nt_sync_interval_ticks")
            .defineInRange("ntSyncIntervalTicks", 5, 1, 30);

    static final ModConfigSpec SPEC = BUILDER.build();

    public static int getMarkDurationTicks() {
        return Math.max(1, MARK_DURATION_SECONDS.get() * 20);
    }
    public static int getNtSyncIntervalTicks() {
        return Math.max(1, NT_SYNC_INTERVAL_TICKS.get());
    }
}