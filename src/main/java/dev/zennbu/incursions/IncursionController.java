package dev.zennbu.incursions;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class IncursionController {
    private static boolean active;
    private static int phaseTicks;
    private static int elapsedTicks;
    private static IncursionPhase phase = IncursionPhase.IDLE;
    private static UUID playerId;
    private static long previousDayTime;
    private static float originalYaw;
    private static float originalPitch;
    private static boolean originalClientInvulnerability;
    private static boolean originalServerInvulnerability;

    private IncursionController() {}

    public static boolean start(Minecraft client) {
        if (active || client.player == null || client.getSingleplayerServer() == null) {
            return false;
        }

        LocalPlayer player = client.player;
        MinecraftServer server = client.getSingleplayerServer();
        ServerLevel overworld = server.overworld();

        active = true;
        phase = IncursionPhase.AWAKENING;
        phaseTicks = 0;
        elapsedTicks = 0;
        playerId = player.getUUID();
        previousDayTime = overworld.getDayTime();
        originalYaw = player.getYRot();
        originalPitch = player.getXRot();
        originalClientInvulnerability = player.getAbilities().invulnerable;

        ServerPlayer serverPlayer = server.getPlayerList().getPlayer(playerId);
        originalServerInvulnerability = serverPlayer != null && serverPlayer.getAbilities().invulnerable;

        // Begin at night; the original world time is restored when the event ends.
        overworld.setDayTime(18000L);
        player.getAbilities().invulnerable = true;
        return true;
    }

    public static boolean stop(Minecraft client) {
        if (!active) {
            return false;
        }
        finish(client);
        return true;
    }

    public static void clientTick(Minecraft client) {
        if (!active) {
            return;
        }
        if (client.player == null || client.level == null || client.getSingleplayerServer() == null) {
            finish(client);
            return;
        }

        LocalPlayer player = client.player;
        elapsedTicks++;
        phaseTicks++;

        // Keep the player stationary while the camera eases toward the sky.
        player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
        player.getAbilities().invulnerable = true;

        float targetPitch = -28.0F;
        float nextPitch = player.getXRot() + (targetPitch - player.getXRot()) * 0.035F;
        player.setXRot(nextPitch);
        player.setYRot(originalYaw);

        if (elapsedTicks % 40 == 0) {
            player.displayClientMessage(Component.literal("§5[INCursions] §d" + phase.displayName() + " §7• " + elapsedTicks / 20 + "s"), true);
        }

        if (phaseTicks >= phase.durationTicks()) {
            phaseTicks = 0;
            phase = phase.next();
            if (phase == IncursionPhase.IDLE) {
                finish(client);
            } else if (phase == IncursionPhase.RESTORING) {
                player.displayClientMessage(Component.literal("§5[Incursions] §dThe shockwave fades. Restoring reality..."), true);
            }
        }
    }

    public static void serverTick(MinecraftServer server) {
        if (!active || playerId == null) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) {
            return;
        }
        // Server-side invulnerability protects against actual world damage during the lock.
        player.getAbilities().invulnerable = true;
        player.onUpdateAbilities();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
    }

    private static void finish(Minecraft client) {
        MinecraftServer server = client.getSingleplayerServer();
        if (server != null) {
            ServerLevel overworld = server.overworld();
            overworld.setDayTime(previousDayTime);
            if (playerId != null) {
                ServerPlayer serverPlayer = server.getPlayerList().getPlayer(playerId);
                if (serverPlayer != null) {
                    serverPlayer.getAbilities().invulnerable = originalServerInvulnerability;
                    serverPlayer.onUpdateAbilities();
                }
            }
        }

        if (client.player != null) {
            client.player.getAbilities().invulnerable = originalClientInvulnerability;
            client.player.setYRot(originalYaw);
            client.player.setXRot(originalPitch);
            client.player.setDeltaMovement(Vec3.ZERO);
            client.player.displayClientMessage(Component.literal("§5[Incursions] §dCinematic complete. Normal gameplay restored."), true);
        }

        active = false;
        phase = IncursionPhase.IDLE;
        phaseTicks = 0;
        elapsedTicks = 0;
        playerId = null;
    }

    public static String status() {
        if (!active) {
            return "§5[Incursions] §7Status: idle. Use /in start in a single-player world.";
        }
        return "§5[Incursions] §dStatus: " + phase.displayName() + " §7(" + elapsedTicks / 20 + "s elapsed)";
    }
}
