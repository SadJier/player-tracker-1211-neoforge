package com.Sad_Jier.player_tracker.item;

import com.Sad_Jier.player_tracker.Config;
import com.Sad_Jier.player_tracker.PlayerTracker;
import com.Sad_Jier.player_tracker.data.ModDataComponents;
import com.Sad_Jier.player_tracker.data.PlayerCompassData;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3d;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@SuppressWarnings("unchecked")
public class PlayerCompassItem extends CompassItem {
    //利用反射的对机械动力航空学导航台的支持
    // 反射缓存是否就绪
    private static boolean simulated_reflection_ready = false;
    // 反射缓存是否失败
    private static boolean simulated_reflection_failed = false;
    // LodestoneTrackingMap类
    private static Class<?> lodestone_tracking_map_class;
    // LodestoneTrackingMap.getOrLoad方法
    private static Method lodestone_get_or_load_method;
    // LodestoneTrackingMap.getInformation方法
    private static Method lodestone_get_information_method;
    // LodestoneTrackingMap.lodestoneInformationSet字段
    private static Field lodestone_information_set_field;
    // LodestoneInformation构造方法
    private static Constructor<?> lodestone_information_ctor;
    // LodestoneInformation.projectedPos字段
    private static Field lodestone_information_projected_pos_field;
    // LodestoneTrackingMap.sendUpdateForPlayer方法
    private static Method lodestone_send_update_method;
    // SubLevelTrackingPointSavedData类
    private static Class<?> tracking_point_saved_data_class;
    // SubLevelTrackingPointSavedData.getOrLoad方法
    private static Method tracking_point_get_or_load_method;
    // SubLevelTrackingPointSavedData.setTrackingPoint方法
    private static Method tracking_point_set_method;
    // TrackingPoint构造方法
    private static Constructor<?> tracking_point_ctor;
    // GlobalSavedSubLevelPointer类
    private static Class<?> global_saved_sublevel_pointer_class;
    //导航卓更新tick计数
    public static int nt_sync_tick_cnt = 0;

    public PlayerCompassItem(Item.Properties properties) {
        super(properties);
    }
    // 显示附魔光泽
    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.PLAYER_COMPASS_DATA.get()) || super.isFoil(stack);
    }
    // 自定义名称
    @Override
    public @NotNull Component getName(ItemStack stack) {
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            return stack.getHoverName();
        }

        Optional<PlayerCompassData> data = Optional.ofNullable(stack.get(ModDataComponents.PLAYER_COMPASS_DATA.get()));
        if (data.isEmpty()) {
            // 基础名称
            return Component.translatable("item.player_tracker.player_compass_base");
        }

        PlayerCompassData data_player_compass = data.get();
        return Component.translatable("item.player_tracker.player_compass", data_player_compass.targetName());
    }
    // 使用时长
    @Override
    public int getUseDuration(ItemStack stack, @NotNull LivingEntity entity) {
        if (stack.has(ModDataComponents.PLAYER_COMPASS_DATA.get())) return 0;
        return Config.getMarkDurationTicks();
    }
    // 使用动画
    @Override
    public @NotNull UseAnim getUseAnimation(ItemStack stack) {
        if (stack.has(ModDataComponents.PLAYER_COMPASS_DATA.get())) return UseAnim.NONE;
        return UseAnim.BOW;
    }
    // 开始长按使用
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        // 当前使用的指南针物品栈
        ItemStack stack = player.getItemInHand(hand);
        if (stack.has(ModDataComponents.PLAYER_COMPASS_DATA.get())) {
//            PlayerTracker.LOGGER.info("已绑定，不播放动画");
            return InteractionResultHolder.pass(stack);
        }
//        PlayerTracker.LOGGER.info("播放右键动画");
        player.startUsingItem(hand);
        //未绑定,播放动画
        return InteractionResultHolder.consume(stack);
    }
    // 悬浮提示
    @Override
    public void appendHoverText(@NotNull ItemStack stack, Item.@NotNull TooltipContext context, @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        super.appendHoverText(stack, context, tooltipComponents, isAdvanced);
    }
    //磁石检查逻辑覆写
    @Override
    public void inventoryTick(@NotNull ItemStack stack, Level level, @NotNull Entity entity, int itemSlot, boolean isSelected){
        //没有玩家数据也不是在标记，还原指南针
//        PlayerTracker.LOGGER.debug("inventoryTick");
        if (!level.isClientSide()) {
            if(entity instanceof ServerPlayer server_player){
                if(!stack.has(ModDataComponents.PLAYER_COMPASS_DATA.get())
                && !(stack.getItem() instanceof PermanentPlayerCompassItem)
                && !isMarking(server_player)) {
//                    PlayerTracker.LOGGER.debug("没有玩家数据也不是在标记，还原指南针");
                    replaceBackToOriginalCompass(server_player, stack);
                }
            }
        }
        super.inventoryTick(stack, level, entity, itemSlot, isSelected);
    }
    //磁石绑定行为覆写
    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context){
        return InteractionResult.PASS;
    }
    // 工具方法
    //获取数据
    public static Optional<PlayerCompassData> getPlayerCompassData(ItemStack stack) {
        return Optional.ofNullable(stack.get(ModDataComponents.PLAYER_COMPASS_DATA.get()));
    }
    //设置数据
    public static void setData(ItemStack stack, PlayerCompassData data,Level level) {
        stack.set(ModDataComponents.PLAYER_COMPASS_DATA.get(), data);
        setNavigationTablePlayerTarget(stack,level,data.targetUuid());
    }
    //清理数据
    public static void clearData(ItemStack stack) {
        stack.remove(ModDataComponents.PLAYER_COMPASS_DATA.get());
        stack.remove(DataComponents.CUSTOM_NAME);
        stack.remove(DataComponents.LODESTONE_TRACKER);
    }
    //判断是否正在标记
    public static boolean isMarking(Player player){
        return player.isUsingItem()
                && Minecraft.getInstance().options.keyUse.isDown()
                && !player.getUseItem().isEmpty()
                && player.getUseItem().getItem() instanceof PlayerCompassItem
                && player.getUseItem().getItem() != ModItems.PERMANENT_PLAYER_COMPASS.get();
    }
    // 手持替换为普通指南针
    public static void replaceBackToVanillaCompassInHand(ServerPlayer player, InteractionHand hand, ItemStack stack) {
//        PlayerTracker.LOGGER.debug("替换手持为普通指南针");
        // 普通指南针物品
        ItemStack vanilla_compass = new ItemStack(Items.COMPASS, stack.getCount());
        if (!stack.getDisplayName().getString().equals(vanilla_compass.getDisplayName().getString())) {
//            PlayerTracker.LOGGER.info("名称不同，使用custom name");
            vanilla_compass.set(DataComponents.CUSTOM_NAME, stack.get(DataComponents.CUSTOM_NAME));
        }
        player.setItemInHand(hand, vanilla_compass);
    }
    // 替换为普通指南针并标记失效名称
    public static void replaceBackToOriginalCompass(ServerPlayer player, ItemStack stack) {
//        PlayerTracker.LOGGER.info("替换为普通指南针并标记失效名称");
        Optional<PlayerCompassData> compass_data_opt = getPlayerCompassData(stack);
        String target_name = compass_data_opt.map(PlayerCompassData::targetName).orElse("");
        Component invalid_name = Component.translatable("item.player_tracker.invalid_player_compass", target_name);
        ItemStack vanilla_compass = new ItemStack(Items.COMPASS, stack.getCount());
        vanilla_compass.set(DataComponents.CUSTOM_NAME, invalid_name);
        // 替换到玩家背包或手中
        replacePlayerStack(player, stack, vanilla_compass);
    }
    /// 将玩家背包中指定槽位完全替换
    private static void replacePlayerStack(ServerPlayer player, ItemStack old_stack, ItemStack new_stack) {
        if (player == null || old_stack == null || new_stack == null || old_stack.isEmpty()) {
            return;
        }
//        PlayerTracker.LOGGER.info("进行完全替换");
        //背包索引
        int slot = player.getInventory().findSlotMatchingItem(old_stack);
        if(slot >= 0){
            player.getInventory().items.set(slot, new_stack);
            player.getInventory().setChanged();
            return;
        }
        // 副手索引
        for (int i = 0; i < player.getInventory().offhand.size(); i++) {
            if (ItemStack.isSameItemSameComponents(player.getInventory().offhand.get(i),old_stack)) {
                player.getInventory().offhand.set(i, new_stack);
                player.getInventory().setChanged();
                return;
            }
        }
    }
    // 导航台支持
    /// 更新导航台追踪点
    public static void updateNavigationTableTrack(ServerLevel level, ServerPlayer target_player) {
        if (level == null || target_player == null) return;
        // 导航台追踪组件ID
        ResourceLocation tracker_component_id = ResourceLocation.fromNamespaceAndPath("simulated", "lodestone_compass_tracker");
        if (!BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(tracker_component_id)) return;
        if (!ensureSimulatedReflectionReady()) return;
        // 追踪玩家UUID
        UUID target_uuid = target_player.getUUID();
        // 获取全局导航台追踪图
        Object lodestone_map = getLodestoneTrackingMap(level);
        if (lodestone_map == null) return;
        // 追踪信息
        Object lodestone_information = getOrCreateLodestoneInformation(lodestone_map, target_uuid);
        if (lodestone_information == null) return;
        // 追踪点位置
        Vector3d target_pos = new Vector3d(
                target_player.getX(),
                target_player.getY(),
                target_player.getZ()
        );
//        PlayerTracker.LOGGER.info("更新导航台追踪,{},{},{}",target_player.getX(),target_player.getY(),target_player.getZ());
        ensureTrackingPoint(level, target_uuid, target_pos);
        updateLodestoneInformationPos(lodestone_map, target_uuid, target_pos);
        sendLodestoneUpdates(lodestone_map,level, target_uuid);
    }
    /// 获取更新间隔
    public static int getNTSyncIntervalTicks(){
        return Config.getNtSyncIntervalTicks();
    }
    //工具方法
    /// 为导航台设置玩家追踪组件
    @SuppressWarnings("unchecked")
    private static void setNavigationTablePlayerTarget(ItemStack stack ,Level level,  UUID target_uuid) {
        if (level == null || level.isClientSide()) return;
        if (target_uuid == null) return;
        applyNavigationTableCompat(stack,level);
        // 导航台追踪组件ID
        ResourceLocation tracker_component_id = ResourceLocation.fromNamespaceAndPath("simulated", "lodestone_compass_tracker");
        if (!BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(tracker_component_id)) return;
        // 导航台追踪组件类型
        DataComponentType<?> tracker_component = BuiltInRegistries.DATA_COMPONENT_TYPE.get(tracker_component_id);
        // 设置导航台追踪组件
        stack.set((DataComponentType) tracker_component, target_uuid);
    }
    /// 为导航台添加兼容目标组件
    @SuppressWarnings("unchecked")
    private static void applyNavigationTableCompat(ItemStack stack,Level level) {
        if (level == null || level.isClientSide()) return;
        // 导航台目标组件ID
        ResourceLocation target_component_id = ResourceLocation.fromNamespaceAndPath("simulated", "target");
        if (!BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(target_component_id)) return;
        // 导航台目标组件类型
        DataComponentType<?> target_component = BuiltInRegistries.DATA_COMPONENT_TYPE.get(target_component_id);
        // 导航台目标注册表ID
        ResourceLocation target_registry_id = ResourceLocation.fromNamespaceAndPath("simulated", "navigation_target");
        // 导航台目标注册表Key
        ResourceKey<Registry<Object>> target_registry_key = ResourceKey.createRegistryKey(target_registry_id);
        // 访问注册表
        RegistryAccess registry_access = level.registryAccess();
        // 导航台目标注册表
        Registry<Object> target_registry = registry_access.registry(target_registry_key).orElse(null);
        if (target_registry == null) return;
        // 目标类型ID
        ResourceLocation target_id = ResourceLocation.fromNamespaceAndPath("simulated", "compass");
        // 目标类型实例
        Object target_value = target_registry.get(target_id);
        if (target_value == null) return;
        // 设置导航台目标组件
        stack.set((DataComponentType) target_component, target_value);
    }
    /// 确保初始化反射缓存
    private static boolean ensureSimulatedReflectionReady() {
        if (simulated_reflection_ready) return true;
        if (simulated_reflection_failed) return false;
        try {
            lodestone_tracking_map_class = Class.forName("dev.simulated_team.simulated.content.navigation_targets.lodestone_compass_compatability.LodestoneTrackingMap");
            lodestone_get_or_load_method = lodestone_tracking_map_class.getMethod("getOrLoad", Level.class);
            lodestone_get_information_method = lodestone_tracking_map_class.getMethod("getInformation", UUID.class);
            lodestone_information_set_field = lodestone_tracking_map_class.getDeclaredField("lodestoneInformationSet");
            lodestone_information_set_field.setAccessible(true);
            // LodestoneInformation类
            Class<?> lodestone_information_class = Class.forName("dev.simulated_team.simulated.content.navigation_targets.lodestone_compass_compatability.LodestoneInformation");
            lodestone_information_ctor = lodestone_information_class.getConstructor(UUID.class, Vector3d.class);
            lodestone_send_update_method = lodestone_tracking_map_class.getMethod("sendUpdateForPlayer", UUID.class, ServerPlayer.class);
            // TrackingPoint存储类
            tracking_point_saved_data_class = Class.forName("dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData");
            tracking_point_get_or_load_method = tracking_point_saved_data_class.getMethod("getOrLoad", ServerLevel.class);
            // TrackingPoint类
            Class<?> tracking_point_class = Class.forName("dev.ryanhcode.sable.sublevel.tracking_points.TrackingPoint");
            tracking_point_set_method = tracking_point_saved_data_class.getMethod("setTrackingPoint", UUID.class, tracking_point_class);
            global_saved_sublevel_pointer_class = Class.forName("dev.ryanhcode.sable.sublevel.storage.holding.GlobalSavedSubLevelPointer");
            tracking_point_ctor = tracking_point_class.getConstructor(boolean.class, UUID.class, global_saved_sublevel_pointer_class, Vector3d.class, Vector3d.class);
            simulated_reflection_ready = true;
            return true;
        // 反射异常
        } catch (ReflectiveOperationException reflection_exception) {
            simulated_reflection_failed = true;
            return false;
        }
    }
    /// 获取导航台追踪图
    private static Object getLodestoneTrackingMap(ServerLevel level) {
        if (!ensureSimulatedReflectionReady()) return null;
        try {
            return lodestone_get_or_load_method.invoke(null, level);
        // 反射异常
        } catch (ReflectiveOperationException reflection_exception) {
            return null;
        }
    }
    /// 获取或创建追踪信息
    private static Object getOrCreateLodestoneInformation(Object lodestone_map, UUID target_uuid) {
        if (!ensureSimulatedReflectionReady()) return null;
        try {
            // 已存在的追踪信息
            Object exist_info = lodestone_get_information_method.invoke(lodestone_map, target_uuid);
            if (exist_info != null) return exist_info;
            // 追踪信息集合
            Object info_set = lodestone_information_set_field.get(lodestone_map);
            if (!(info_set instanceof java.util.Set<?>)) return null;
            // 追踪信息集合
            java.util.Set<Object> info_set_cast = (java.util.Set<Object>) info_set;
            // 新追踪信息
            Object new_info = lodestone_information_ctor.newInstance(target_uuid, new Vector3d());
            info_set_cast.add(new_info);
            return new_info;
        // 反射异常
        } catch (ReflectiveOperationException reflection_exception) {
            return null;
        }
    }
    /// 更新追踪信息的投影位置
    private static void updateLodestoneInformationPos(Object lodestone_map, UUID target_uuid, Vector3d target_pos) {
        if (!ensureSimulatedReflectionReady()) return;
        try {
            // 追踪信息集合
            Object info_set = lodestone_information_set_field.get(lodestone_map);
            if (!(info_set instanceof java.util.Set<?>)) return;
            // 追踪信息集合
            java.util.Set<Object> info_set_cast = (java.util.Set<Object>) info_set;
            // 已存在的追踪信息
            Object exist_info = lodestone_get_information_method.invoke(lodestone_map, target_uuid);
            if (exist_info != null) {
                info_set_cast.remove(exist_info);
            }
            // 新追踪信息
            Object new_info = lodestone_information_ctor.newInstance(target_uuid, target_pos);
            info_set_cast.add(new_info);
        // 反射异常
        } catch (ReflectiveOperationException reflection_exception) {
            // 反射失败时静默处理
        }
    }
    /// 向客户端同步导航台追踪更新
    private static void sendLodestoneUpdates(Object lodestone_map, ServerLevel level, UUID target_uuid) {
        if (lodestone_map == null || level == null || target_uuid == null) return;
        if (!ensureSimulatedReflectionReady()) return;
        try {
            lodestone_send_update_method.invoke(lodestone_map, target_uuid, level.getPlayerByUUID(target_uuid));
            // 反射异常
        } catch (ReflectiveOperationException reflection_exception) {
            // 反射失败时静默处理
        }
    }
    /// 创建或刷新导航台追踪点，避免被清理
    private static void ensureTrackingPoint(ServerLevel level, UUID target_uuid, Vector3d target_pos) {
        if (!ensureSimulatedReflectionReady()) return;
        try {
            // 追踪点存储
            Object tracking_saved_data = tracking_point_get_or_load_method.invoke(null, level);
            if (tracking_saved_data == null) return;
            // 追踪点实例
            Object tracking_point = tracking_point_ctor.newInstance(true, null, null, target_pos, null);
            tracking_point_set_method.invoke(tracking_saved_data, target_uuid, tracking_point);
        // 反射异常
        } catch (ReflectiveOperationException reflection_exception) {
            // 反射失败时静默处理
        }
    }
}
