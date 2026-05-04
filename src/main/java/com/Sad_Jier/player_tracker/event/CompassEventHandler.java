package com.Sad_Jier.player_tracker.event;

import com.Sad_Jier.player_tracker.PlayerTracker;
import com.Sad_Jier.player_tracker.data.ModDataComponents;
import com.Sad_Jier.player_tracker.data.PlayerCompassData;
import com.Sad_Jier.player_tracker.item.ModItems;
import com.Sad_Jier.player_tracker.item.PlayerCompassItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.world.entity.projectile.ProjectileUtil;

import java.util.*;

//服务器事件
@EventBusSubscriber(modid = PlayerTracker.MODID)
public class CompassEventHandler {
    // 右键点击
    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
//        PlayerTracker.LOGGER.debug("服务端右键点击处理");
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof CompassItem) || stack.getItem() == ModItems.PLAYER_COMPASS.get()) return;
        if(!isLookingAtOtherPlayer(player)) return;

        if(!player.level().isClientSide) {
            if (player instanceof ServerPlayer) {
//                PlayerTracker.LOGGER.debug("替换手持指南针");
                // 临时玩家指南针
                ItemStack player_compass = new ItemStack(ModItems.PLAYER_COMPASS.get(), 1);
                // 临时保持原名
                player_compass.set(DataComponents.CUSTOM_NAME, stack.getHoverName());

                if (!player.hasInfiniteMaterials()) {
                    player.setItemInHand(event.getHand(), player_compass);
                    stack.shrink(1);
                    if (!stack.isEmpty()) {
//                        PlayerTracker.LOGGER.debug("添加剩余普通指南针，数量: " + stack.getCount());
                        // 把剩余原版指南针放入背包
                        if (!player.getInventory().add(stack)) {
                            player.drop(stack, false);
                        }
                    }
                } else {
                    player_compass.setCount(stack.getCount());
                    player.setItemInHand(event.getHand(), player_compass);
                }
                player.getInventory().setChanged();
                player.startUsingItem(event.getHand());
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }
    //每帧检查玩家是否离开视线
    @SubscribeEvent
    public static void onUsingTick(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getItem();
        if (!(stack.getItem() instanceof PlayerCompassItem)) return;
        if (!player.level().isClientSide) {
            // 视线离开目标玩家停止标记
            if (!PlayerCompassItem.isMarking(player) || !isLookingAtOtherPlayer(player)) {
//                PlayerTracker.LOGGER.debug("视线离开，停止标记");
                player.stopUsingItem();
                // 替换回普通指南针
                PlayerCompassItem.replaceBackToVanillaCompassInHand(player, player.getUsedItemHand(), event.getItem());
            }
        }
    }
    // 长按完成时标记玩家
    @SubscribeEvent
    public static void onUseFinish(LivingEntityUseItemEvent.Finish event) {
//        PlayerTracker.LOGGER.debug("服务器右键完成处理");
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide) return;
        ItemStack stack = event.getItem();
        if (stack.getItem().getClass() != PlayerCompassItem.class) return;

        if (!PlayerCompassItem.isMarking(player) || !isLookingAtOtherPlayer(player)) {
            // 非标记行为，还原为普通指南针
//            PlayerTracker.LOGGER.debug("非标记行为，替换回原本指南针");
            PlayerCompassItem.replaceBackToVanillaCompassInHand(player, event.getHand(), stack);
            return;
        }

        // 命中的玩家实体
        Player target_player = getLookingPlayer(player);
        if (target_player == null) {
            // 手持还原
            PlayerCompassItem.replaceBackToVanillaCompassInHand(player, event.getHand(), stack);
            return;
        }
        if (!(target_player instanceof ServerPlayer)) return;

        // 当前手持玩家指南针
        ItemStack player_compass = player.getItemInHand(event.getHand());
        // 标记数据
        PlayerCompassData data = new PlayerCompassData(
                target_player.getUUID(),
                target_player.getName().getString()
        );
        PlayerCompassItem.setData(player_compass, data,player.level());
        // 标记完成后移除临时名称，交给物品名称逻辑展示
        player_compass.remove(DataComponents.CUSTOM_NAME);
        player.stopUsingItem();
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
//        PlayerTracker.LOGGER.debug("完成标记玩家: " + target_player.getName().getString());
    }
    //停止使用
    @SubscribeEvent
    public static void onUseStop(LivingEntityUseItemEvent.Stop event) {
//        PlayerTracker.LOGGER.debug("服务器右键停止处理");
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide) return;
        if (event.getItem().getItem().getClass() != PlayerCompassItem.class) return;
        if(PlayerCompassItem.isMarking(player)) return;
        //停止使用替换为普通指南针
//        PlayerTracker.LOGGER.debug("停止右键，返回原本指南针");
        PlayerCompassItem.replaceBackToVanillaCompassInHand(player, player.getUsedItemHand(), event.getItem());
    }
    // 玩家死亡重置指南针
    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead_player)) return;
//        PlayerTracker.LOGGER.debug("玩家死亡，尝试重置指针");
        Objects.requireNonNull(dead_player.getServer()).getPlayerList().getPlayers().forEach(player -> {
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                ItemStack stack = player.getInventory().items.get(i);
                //判断该物品为玩家非永久标记指南针
                if (stack.getItem().getClass() != PlayerCompassItem.class) continue;

                // 获取标记数据
                Optional<PlayerCompassData> compass_data_opt = PlayerCompassItem.getPlayerCompassData(stack);
                if (compass_data_opt.isEmpty()) continue;
                PlayerCompassData compass_data = compass_data_opt.get();
                if (!compass_data.targetUuid().equals(dead_player.getUUID())) continue;
//                PlayerTracker.LOGGER.debug("替换一栏失效的指针");
                // 普通指南针物品栈
                PlayerCompassItem.replaceBackToOriginalCompass(player, stack);
            }
        });
    }
    //工具方法
    /// 判断是否正在看玩家
    static boolean isLookingAtOtherPlayer(Player player) {
        // 命中的玩家实体
        Player target_player = getLookingPlayer(player);
//        PlayerTracker.LOGGER.debug("正在看" + (target_player == null ? "无" : target_player.getName().getString()));
        return target_player != null && target_player != player;
    }
    /// 获取玩家视线中正在看的玩家实体，返回null表示没有
    static Player getLookingPlayer(Player player) {
        // 视线起点
        Vec3 eye_pos = player.getEyePosition(1.0F);
        // 视线方向
        Vec3 view_vec = player.getViewVector(1.0F);
        // 交互距离
        double reach_distance = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        // 视线终点
        Vec3 end_pos = eye_pos.add(view_vec.x * reach_distance, view_vec.y * reach_distance, view_vec.z * reach_distance);
        // 搜索包围盒
        AABB search_box = player.getBoundingBox().expandTowards(view_vec.scale(reach_distance)).inflate(1.0D);
        // 命中检测
        EntityHitResult entity_hit = ProjectileUtil.getEntityHitResult(
                player,
                eye_pos,
                end_pos,
                search_box,
                target -> target instanceof Player && target != player,
                reach_distance * reach_distance
        );
        if (entity_hit == null) return null;
        // 命中的玩家
        Entity target_entity = entity_hit.getEntity();
        return target_entity instanceof Player target_player ? target_player : null;
    }
    // 服务器tick更新导航台追踪点
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 服务器玩家列表
        List<ServerPlayer> server_players = event.getServer().getPlayerList().getPlayers();
        if(server_players.isEmpty()) return;

        PlayerCompassItem.nt_sync_tick_cnt++;
        if(PlayerCompassItem.nt_sync_tick_cnt % PlayerCompassItem.getNTSyncIntervalTicks() != 0) return;
        //进行更新
        for (ServerPlayer server_player : server_players) {
            if (server_player.level().isClientSide) continue;
            PlayerCompassItem.updateNavigationTableTrack((ServerLevel) server_player.level(), server_player);
        }
    }
}