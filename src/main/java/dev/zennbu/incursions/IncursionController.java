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
        if (active || client.player == null || client.getSingleplayerServer() == null) return false;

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

        overworld.setDayTime(18000L);
        player.getAbilities().invulnerable = true;
        IncursionVisuals.reset();
        return true;
    }

    public static boolean stop(Minecraft client) {
        if (!active) return false;
        finish(client);
        return true;
    }

    public static void clientTick(Minecraft client) {
        if (!active) return;
        if (client.player == null || client.level == null || client.getSingleplayerServer() == null) {
            finish(client);
            return;
        }

        LocalPlayer player = client.player;
        elapsedTicks++;
        phaseTicks++;

        // Keep movement and combat damage disabled for the entire cinematic.
        player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
        player.getAbilities().invulnerable = true;

        // Ease the camera upward and slightly around the original viewing direction.
        float cameraEase = smoothStep(Math.min(1.0F, elapsedTicks / 100.0F));
        player.setXRot(lerp(originalPitch, -48.0F, cameraEase));
        player.setYRot(originalYaw + 22.0F * cameraEase);

        IncursionVisuals.tick(client, phase, elapsedTicks, phaseTicks, originalYaw, originalPitch);

        if (elapsedTicks % 40 == 0) {
            player.displayClientMessage(Component.literal("§5[INCURSIONS] §d" + phase.displayName()
                + " §8• §7" + elapsedTicks / 20 + "s"), true);
        }

        if (phaseTicks >= phase.durationTicks()) {
            phaseTicks = 0;
            phase = phase.next();
            if (phase == IncursionPhase.IDLE) {
                finish(client);
            } else if (phase == IncursionPhase.RESTORING) {
                player.displayClientMessage(Component.literal("§5[INCURSIONS] §dThe shockwave fades..."), true);
            }
        }
    }

    public static void serverTick(MinecraftServer server) {
        if (!active || playerId == null) return;
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) return;

        player.getAbilities().invulnerable = true;
        player.onUpdateAbilities();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
    }

    private static void finish(Minecraft client) {
        MinecraftServer server = client.getSingleplayerServer();
        if (server != null) {
            server.overworld().setDayTime(previousDayTime);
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
            client.player.displayClientMessage(Component.literal("§5[INCURSIONS] §dReality restored. You are free to move."), true);
        }

        IncursionVisuals.reset();
        active = false;
        phase = IncursionPhase.IDLE;
        phaseTicks = 0;
        elapsedTicks = 0;
        playerId = null;
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    private static float smoothStep(float value) {
        return value * value * (3.0F - 2.0F * value);
    }

    public static String status() {
        if (!active) return "§5[INCURSIONS] §7Idle. Use /in start in a single-player world.";
        return "§5[INCURSIONS] §d" + phase.displayName() + " §7(" + elapsedTicks / 20 + "s)";
    }
}
