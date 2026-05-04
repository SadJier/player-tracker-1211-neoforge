package com.Sad_Jier.player_tracker.item;

import com.Sad_Jier.player_tracker.PlayerTracker;
import com.Sad_Jier.player_tracker.data.ModDataComponents;
import com.Sad_Jier.player_tracker.data.PlayerCompassData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

// 永久指南针物品类
public class PermanentPlayerCompassItem extends PlayerCompassItem {
    // 构造永久指南针物品
    public PermanentPlayerCompassItem(Item.Properties properties) {
        super(properties);
    }
    // 自定义名称
    @Override
    public @NotNull Component getName(ItemStack stack) {
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            return stack.getHoverName();
        }
        // 追踪数据
        Optional<PlayerCompassData> data = Optional.ofNullable(stack.get(ModDataComponents.PLAYER_COMPASS_DATA.get()));
        if (data.isEmpty()) {
            return Component.translatable("item.player_tracker.permanent_player_compass_base");
        }
        PlayerCompassData data_player_compass = data.get();
        return Component.translatable("item.player_tracker.permanent_player_compass", data_player_compass.targetName());
    }
    // 显示附魔光泽
    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
    // 开始长按使用
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand){
        return InteractionResultHolder.pass(player.getMainHandItem());
    }
    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        if (level.isClientSide || !(player instanceof ServerPlayer server_player)) return;
        if (player.containerMenu instanceof CraftingMenu menu) {
            for (int i = 0; i < menu.slots.size(); i++) {
                ItemStack ingredient = menu.slots.get(i).getItem();
                if (ingredient.getItem() instanceof PlayerCompassItem) {
                    var data = ingredient.get(ModDataComponents.PLAYER_COMPASS_DATA.get());
                    if (data != null) {
                        PlayerCompassItem.setData(stack,data,level);
//                        PlayerTracker.LOGGER.info("合成永久指南针，转移数据,{},{}",data.targetUuid(), data.targetName());
                        break;
                    }
                }
            }
        }
    }
}
