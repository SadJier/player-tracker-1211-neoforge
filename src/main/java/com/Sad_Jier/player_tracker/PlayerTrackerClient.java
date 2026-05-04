package com.Sad_Jier.player_tracker;

import com.Sad_Jier.player_tracker.data.PlayerCompassData;
import com.Sad_Jier.player_tracker.item.ModItems;
import com.Sad_Jier.player_tracker.item.PlayerCompassItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

import java.util.UUID;

// 客户端专属初始化类，仅客户端加载
@Mod(value = PlayerTracker.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = PlayerTracker.MODID, value = Dist.CLIENT)
public class PlayerTrackerClient {
    private static double rotation = Math.random();
    private static double rota = Math.random();

    // 注册客户端事件与配置
    public PlayerTrackerClient(IEventBus mod_event_bus, ModContainer mod_container) {
        // 让 NeoForge 为该模组的配置创建配置界面
        // 配置界面可以通过：模组界面 → 点击你的模组 → 点击配置 打开
        // 不要忘记为你的配置选项在 en_us.json 文件中添加翻译
        mod_container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
    @SubscribeEvent
    // 注册客户端物品属性
    private static void onClientSetup(FMLClientSetupEvent event) {
//        PlayerTracker.LOGGER.debug("注册指南针angle属性");
        event.enqueueWork(() -> {
            // 注册临时指南针angle
            ItemProperties.register(
                    ModItems.PLAYER_COMPASS.get(),
                    ResourceLocation.withDefaultNamespace("angle"),
                    PlayerTrackerClient::getCompassAngle
            );
            // 注册永久指南针angle
            ItemProperties.register(
                    ModItems.PERMANENT_PLAYER_COMPASS.get(),
                    ResourceLocation.withDefaultNamespace("angle"),
                    PlayerTrackerClient::getCompassAngle
            );
        });
    }

    private static float getCompassAngle(ItemStack stack, Level level, Entity entity,int seed) {
        if(entity == null || level == null) return 0;
        var opt_data = PlayerCompassItem.getPlayerCompassData(stack);
        if(opt_data.isEmpty()) return getRandomRotation(seed);
        PlayerCompassData data = opt_data.get();
        UUID uuid = data.targetUuid();
        if(uuid == null) return getRandomRotation(seed);
        Player player = level.getPlayerByUUID(uuid);
        if(player == null) return getRandomRotation(seed);
        return getRotationToPlayer(entity, player);
    }
    //获取指针错乱时候的随机角度
    private static float getRandomRotation(int seed){
        long t = 0;
        if (Minecraft.getInstance().level != null) {
            t = Minecraft.getInstance().level.getGameTime() + seed;
        }
        double a = Math.sin(t * 0.07 + seed * 0.1) * 0.5
                + Math.cos(t * 0.11 + seed * 0.3) * 0.3
                + Math.sin(t * 0.03) * 0.2;
        double normalized = Math.floorMod((long)(a * 256.0), 256) / 256.0;
        return (float) normalized;
    }
    //获取朝向玩家的角度
    private static float getRotationToPlayer(Entity entity,Player target_player) {
//        PlayerTracker.LOGGER.debug("获取指南针角度");
        double d_x = target_player.getX() - entity.getX();
        double d_z = target_player.getZ() - entity.getZ();
        double angle_world = Math.atan2(d_z, d_x)/Math.PI;
        double rotation = (angle_world + (double)1.0F) * (double)0.5F + 0.25;
        double yaw = Mth.positiveModulo((double)entity.getYRot() / (double)360.0F, (double)1.0F);
        return (float) Mth.positiveModulo(rotation - yaw, 1.0F);
    }
}