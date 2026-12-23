package dev.zennbu.incursions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Lightweight, world-space particle cinematics. No shaders, assets, entities,
 * or dedicated-server hooks are required.
 */
public final class IncursionVisuals {
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    private IncursionVisuals() {}

    public static void reset() {}

    public static void tick(Minecraft client, IncursionPhase phase, int elapsed,
                            int phaseTicks, float originalYaw, float originalPitch) {
        if (client.level == null || client.player == null) return;
        LocalPlayer player = client.player;
        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = look.cross(UP).normalize();
        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
        Vec3 up = right.cross(look).normalize();
        Vec3 origin = player.position().add(0, player.getEyeHeight(), 0);

        // 1-2: A distant starfield and drifting cosmic dust establish the sky.
        if (elapsed % 5 == 0) {
            for (int i = 0; i < 14; i++) {
                double a = Math.sin(elapsed * 0.071 + i * 17.13);
                double b = Math.cos(elapsed * 0.053 + i * 9.71);
                Vec3 p = origin.add(look.scale(62 + i * 1.7))
                    .add(right.scale(a * 34)).add(up.scale(b * 22));
                client.level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0, 0);
            }
        }
        if (elapsed % 3 == 0) {
            for (int i = 0; i < 7; i++) {
                double a = elapsed * 0.018 + i * 0.897;
                Vec3 p = origin.add(look.scale(24 + i * 3))
                    .add(right.scale(Math.cos(a) * (5 + i)))
                    .add(up.scale(Math.sin(a) * (4 + i)));
                client.level.addParticle(ParticleTypes.PORTAL, p.x, p.y, p.z, 0, 0.015, 0);
            }
        }

        // 3-5: Two spherical planets approach one another with orbiting rings.
        if (phase == IncursionPhase.PLANETS || phase == IncursionPhase.DISTORTION
                || phase == IncursionPhase.COLLISION) {
            float convergence = phase == IncursionPhase.COLLISION
                ? clamp((phaseTicks / 160.0F), 0, 1) : 0;
            double separation = 17.0 * (1.0 - smooth(convergence)) + 0.8;
            Vec3 centerA = origin.add(look.scale(58)).add(right.scale(-separation)).add(up.scale(5));
            Vec3 centerB = origin.add(look.scale(60)).add(right.scale(separation)).add(up.scale(5));
            if (elapsed % 2 == 0) {
                spawnPlanet(client, centerA, 5.2, elapsed, false);
                spawnPlanet(client, centerB, 4.4, elapsed, true);
            }
            if (elapsed % 3 == 0) {
                spawnRing(client, centerA, 6.4, right, up, ParticleTypes.END_ROD, 28);
                spawnRing(client, centerB, 5.5, right, up, ParticleTypes.SOUL_FIRE_FLAME, 28);
            }
        }

        // 6: A rotating distortion spiral forms between the planets.
        if (phase == IncursionPhase.DISTORTION || phase == IncursionPhase.COLLISION) {
            Vec3 midpoint = origin.add(look.scale(58)).add(up.scale(5));
            double spin = elapsed * 0.12;
            for (int i = 0; i < 12; i++) {
                double angle = spin + i * Math.PI / 6.0;
                double radius = 2.0 + (i % 4) * 0.65;
                Vec3 p = midpoint.add(right.scale(Math.cos(angle) * radius))
                    .add(up.scale(Math.sin(angle) * radius));
                client.level.addParticle(ParticleTypes.PORTAL, p.x, p.y, p.z, 0, 0, 0);
            }
        }

        // 7-8: Collision flash and expanding multi-ring shockwave.
        if (phase == IncursionPhase.COLLISION && phaseTicks < 24 && phaseTicks % 2 == 0) {
            Vec3 flash = origin.add(look.scale(57)).add(up.scale(5));
            for (int i = 0; i < 34; i++) {
                double angle = i * Math.PI * 2.0 / 34.0;
                Vec3 p = flash.add(right.scale(Math.cos(angle) * 2.2))
                    .add(up.scale(Math.sin(angle) * 2.2));
                client.level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0, 0);
            }
        }
        if (phase == IncursionPhase.SHOCKWAVE && phaseTicks % 2 == 0) {
            Vec3 center = origin.add(look.scale(56)).add(up.scale(5));
            double radius = 1.5 + phaseTicks * 0.23;
            spawnRing(client, center, radius, right, up, ParticleTypes.END_ROD, 52);
            spawnRing(client, center, radius * 0.72, right, up, ParticleTypes.PORTAL, 44);
            // 9: Small outward-moving aftershock fragments.
            for (int i = 0; i < 10; i++) {
                double angle = i * Math.PI * 0.628 + phaseTicks * 0.035;
                Vec3 p = center.add(right.scale(Math.cos(angle) * radius * 0.8))
                    .add(up.scale(Math.sin(angle) * radius * 0.8));
                client.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z,
                    Math.cos(angle) * 0.025, Math.sin(angle) * 0.025, 0);
            }
        }

        // 10-12: During the final fade, a few residual sparks drift away.
        if (phase == IncursionPhase.RESTORING && phaseTicks % 4 == 0) {
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4.0 + elapsed * 0.03;
                Vec3 p = origin.add(look.scale(30 + i * 2))
                    .add(right.scale(Math.cos(angle) * (8 + phaseTicks * 0.12)))
                    .add(up.scale(Math.sin(angle) * (6 + phaseTicks * 0.1)));
                client.level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0.01, 0);
            }
        }
    }

    private static void spawnPlanet(Minecraft client, Vec3 center, double radius,
                                    int tick, boolean alternate) {
        int count = 34;
        for (int i = 0; i < count; i++) {
            double y = 1.0 - 2.0 * (i + 0.5) / count;
            double ring = Math.sqrt(1.0 - y * y);
            double angle = i * 2.399963229728653 + tick * 0.008;
            double x = Math.cos(angle) * ring;
            double z = Math.sin(angle) * ring;
            Vec3 p = center.add(x * radius, y * radius, z * radius);
            client.level.addParticle(alternate ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
                p.x, p.y, p.z, 0, 0, 0);
        }
    }

    private static void spawnRing(Minecraft client, Vec3 center, double radius,
                                  Vec3 right, Vec3 up,
                                  net.minecraft.core.particles.ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2.0 / count;
            Vec3 p = center.add(right.scale(Math.cos(angle) * radius))
                .add(up.scale(Math.sin(angle) * radius));
            client.level.addParticle(particle, p.x, p.y, p.z, 0, 0, 0);
        }
    }

    private static double smooth(double x) {
        return x * x * (3.0 - 2.0 * x);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
