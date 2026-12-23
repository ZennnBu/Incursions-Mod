package dev.zennbu.incursions;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.Minecraft;

public final class IncursionsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
            dispatcher.register(ClientCommands.literal("in")
                .then(ClientCommands.literal("start").executes(command -> {
                    Minecraft client = command.getSource().getClient();
                    if (client.getSingleplayerServer() == null || client.player == null) {
                        command.getSource().sendError(Component.literal("Incursions can only run in a single-player world."));
                        return 0;
                    }
                    if (IncursionController.start(client)) {
                        command.getSource().sendFeedback(Component.literal("§5[INCursions] §dThe incursion cinematic has begun."));
                        return Command.SINGLE_SUCCESS;
                    }
                    command.getSource().sendError(Component.literal("An incursion is already running."));
                    return 0;
                }))
                .then(ClientCommands.literal("stop").executes(command -> {
                    boolean stopped = IncursionController.stop(command.getSource().getClient());
                    command.getSource().sendFeedback(Component.literal(stopped
                        ? "§5[Incursions] §dCinematic cancelled and player state restored."
                        : "§7No incursion is currently running."));
                    return stopped ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(ClientCommands.literal("status").executes(command -> {
                    command.getSource().sendFeedback(Component.literal(IncursionController.status()));
                    return Command.SINGLE_SUCCESS;
                }))
            )
        );

        ClientTickEvents.END_CLIENT_TICK.register(IncursionController::clientTick);
        ServerTickEvents.END_SERVER_TICK.register(IncursionController::serverTick);
    }
}
