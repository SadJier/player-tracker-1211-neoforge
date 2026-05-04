package com.Sad_Jier.player_tracker.event;

import com.Sad_Jier.player_tracker.PlayerTracker;
import com.Sad_Jier.player_tracker.data.ModDataComponents;
import com.Sad_Jier.player_tracker.data.PlayerCompassData;
import com.Sad_Jier.player_tracker.item.ModItems;
import com.Sad_Jier.player_tracker.item.PlayerCompassItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Optional;
import java.util.UUID;

// 仅客户端订阅事件
@EventBusSubscriber(modid = PlayerTracker.MODID,value = Dist.CLIENT)
public class ClientCompassEventHandler {
    // 客户端Minecraft实例
    private static final Minecraft MC = Minecraft.getInstance();
    // 标记进度条默认长度
    private static final int MARKING_BAR_COUNT = 5;
    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event){
//        PlayerTracker.LOGGER.info("客户端右键点击处理");
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof CompassItem)) return;
    }
    // 使用时的每帧检查和进度条更新
    @SubscribeEvent
    public static void onUsingTick(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        ItemStack stack = event.getItem();
        if (stack.getItem().getClass() != PlayerCompassItem.class) return;
        if (!PlayerCompassItem.isMarking(player)) return;
        //更新提示动画
        ////--会在提示标记完成之后仍然显示一次
        updateMarkingProgress(player);
    }
    // 长按完成时标记玩家
    @SubscribeEvent
    public static void onUseFinish(LivingEntityUseItemEvent.Finish event) {
//        PlayerTracker.LOGGER.info("客户端右键完成处理");
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        ItemStack stack = event.getItem();
        if (stack.getItem().getClass() != PlayerCompassItem.class) return;
        if (!PlayerCompassItem.isMarking(player) || !CompassEventHandler.isLookingAtOtherPlayer(player)) return;
        // 命中的玩家实体
        Player target_player = CompassEventHandler.getLookingPlayer(player);
        if (target_player == null) return;

        player.displayClientMessage(Component.translatable("message.player_tracker.mark_success", target_player.getName().getString()), true);
        player.stopUsingItem();
    }
    //停止使用
    @SubscribeEvent
    public static void onUseStop(LivingEntityUseItemEvent.Stop event) {
//        PlayerTracker.LOGGER.info("客户端右键停止处理");
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        if (event.getItem().getItem() instanceof PlayerCompassItem) {
            player.stopUsingItem();
        }
    }
    //工具方法
    // 更新标记进度动作条
    private static void updateMarkingProgress(LocalPlayer player) {
        if (!player.isUsingItem()) return;

        ItemStack using_stack = player.getUseItem();
        if(using_stack.getItem().getClass() != PlayerCompassItem.class) return;
        if (using_stack.has(ModDataComponents.PLAYER_COMPASS_DATA.get())) return;
        // 使用总时长
        int use_duration = using_stack.getUseDuration(player);
        if (use_duration <= 0) return;
        // 剩余使用时长
        int remaining_ticks = player.getUseItemRemainingTicks();
        if(remaining_ticks <= 5) return;//提前结束，避免覆盖标记完成的提示
        // 已使用时长
        int used_ticks = Math.max(0, use_duration - remaining_ticks);

        // 当前进度条数量
        int bar_count = (int) Math.ceil((1D - used_ticks / (double) use_duration) * MARKING_BAR_COUNT);
        if (bar_count < 0) bar_count = 0;
        if (bar_count > MARKING_BAR_COUNT) bar_count = MARKING_BAR_COUNT;

        // 进度条文本
        String bar_text = "-".repeat(bar_count);
        // 动作条显示文本
        Component bar_message = Component.translatable("message.player_tracker.marking", bar_text, bar_text);
        player.displayClientMessage(bar_message, true);
    }
}