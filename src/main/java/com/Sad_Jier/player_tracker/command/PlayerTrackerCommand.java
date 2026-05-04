package com.Sad_Jier.player_tracker.command;

import com.Sad_Jier.player_tracker.PlayerTracker;
import com.Sad_Jier.player_tracker.data.PlayerCompassData;
import com.Sad_Jier.player_tracker.item.ModItems;
import com.Sad_Jier.player_tracker.item.PlayerCompassItem;
import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = PlayerTracker.MODID)
public class PlayerTrackerCommand {
    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("playertracker")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> executeGiveCompass(
                                        context.getSource(),
                                        EntityArgument.getPlayer(context, "player"),
                                        false
                                ))
                                .then(Commands.argument("permanent", BoolArgumentType.bool())
                                        .executes(context -> executeGiveCompass(
                                                context.getSource(),
                                                EntityArgument.getPlayer(context, "player"),
                                                BoolArgumentType.getBool(context, "permanent")
                                        ))))
        );
    }

    private static int executeGiveCompass(CommandSourceStack source, ServerPlayer target, boolean permanent) {
        if(!(source.getEntity() instanceof ServerPlayer player)) return 0;
        ItemStack compass = new ItemStack(
                permanent ? ModItems.PERMANENT_PLAYER_COMPASS.get() : ModItems.PLAYER_COMPASS.get()
        );
        PlayerCompassItem.setData(compass
            , new PlayerCompassData(target.getUUID(), target.getName().getString())
            , target.level()
        );

        if (!player.getInventory().add(compass)) {
            player.drop(compass, false);
        }

        String key = permanent
                ? "message.player_tracker.command_given_permanent"
                : "message.player_tracker.command_given";
        source.sendSuccess(() -> Component.translatable(key, player.getName().getString(), target.getName().getString()), true);
        return 1;
    }
}
