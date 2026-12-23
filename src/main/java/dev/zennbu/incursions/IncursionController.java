package dev.zennbu.incursions;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.phys.Vec3;

public final class IncursionController {
    private static boolean active;
    private static int phaseTicks;
    private static int elapsedTicks;
    private static IncursionPhase phase = IncursionPhase.IDLE;
    private static UUID playerId;
    private static long previousClockTicks;
    private static float originalYaw;
    private static float originalPitch;
    private static boolean originalClientInvulnerability;
    private static boolean originalServerInvulnerability;

    private IncursionController() {}

    public static boolean start(Minecraft client) {
        if (active || client.player == null || client.getSingleplayerServer() == null) return false;
        LocalPlayer player = client.player;
        MinecraftServer server = client.getSingleplayerServer();
        var overworld = server.overworld();
        Holder.Reference<WorldClock> clock = overworld.registryAccess().getOrThrow(WorldClocks.OVERWORLD);

        active = true;
        phase = IncursionPhase.AWAKENING;
        phaseTicks = 0;
        elapsedTicks = 0;
        playerId = player.getUUID();
        previousClockTicks = overworld.clockManager().getTotalTicks(clock);
        originalYaw = player.getYRot();
        originalPitch = player.getXRot();
        originalClientInvulnerability = player.getAbilities().invulnerable;
        ServerPlayer serverPlayer = server.getPlayerList().getPlayer(playerId);
        originalServerInvulnerability = serverPlayer != null && serverPlayer.getAbilities().invulnerable;

        // Minecraft 26.2 uses world clocks instead of the legacy day-time field.
        overworld.clockManager().setTotalTicks(clock, previousClockTicks - (previousClockTicks % 24000L) + 18000L);
        player.getAbilities().invulnerable = true;
        IncursionVisuals.reset();
        overlay(client, "§5[INCURSIONS] §dThe sky begins to change...");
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
        player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
        player.getAbilities().invulnerable = true;

        float ease = smoothStep(Math.min(1.0F, elapsedTicks / 100.0F));
        float yaw = originalYaw + 22.0F * ease;
        float pitch = lerp(originalPitch, -48.0F, ease);
        if (phase == IncursionPhase.COLLISION || phase == IncursionPhase.SHOCKWAVE) {
            float impact = smoothStep(Math.min(1.0F, phaseTicks / 35.0F));
            yaw += (float) Math.sin(phaseTicks * 0.035F) * 2.5F * impact;
            pitch += (float) Math.sin(phaseTicks * 0.06F) * 1.2F * impact;
        }
        player.setYRot(yaw);
        player.setXRot(pitch);
        IncursionVisuals.tick(client, phase, elapsedTicks, phaseTicks, originalYaw, originalPitch);

        if (elapsedTicks % 40 == 0) {
            overlay(client, "§5[INCURSIONS] §d" + phase.displayName() + " §8• §7" + elapsedTicks / 20 + "s");
        }
        if (phaseTicks >= phase.durationTicks()) {
            phaseTicks = 0;
            phase = phase.next();
            if (phase == IncursionPhase.IDLE) finish(client);
            else overlay(client, "§5[INCURSIONS] §d" + phase.displayName());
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
            var overworld = server.overworld();
            Holder.Reference<WorldClock> clock = overworld.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
            overworld.clockManager().setTotalTicks(clock, previousClockTicks);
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
            overlay(client, "§5[INCURSIONS] §dReality restored. You are free to move.");
        }
        IncursionVisuals.reset();
        active = false;
        phase = IncursionPhase.IDLE;
        phaseTicks = 0;
        elapsedTicks = 0;
        playerId = null;
    }

    private static void overlay(Minecraft client, String message) {
        if (client.gui != null) client.gui.hud.setOverlayMessage(Component.literal(message), false);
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
