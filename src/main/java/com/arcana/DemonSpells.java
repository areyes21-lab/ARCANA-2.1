package com.arcana;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class DemonSpells {
    public static final String[] NAMES =
            {"Llama Abisal", "Paso Sombrío", "Onda Demoníaca", "Drenaje de Almas", "Juicio Demoníaco"};
    public static final int[] LEVELS = {1, 10, 20, 30, 40};
    private static final int[] COOLDOWN_TICKS = {30, 80, 160, 200, 600};

    /** Se ejecuta solo en el servidor. */
    public static void cast(ServerPlayer p, int spell) {
        ArcanaData.Profile profile = ArcanaData.get(p.server).find(p.getUUID());
        if (profile == null || profile.grimoire != Grimoire.DEMONIO) {
            say(p, "Los hechizos de este grimorio todavía no están disponibles.");
            return;
        }
        if (spell < 0 || spell >= NAMES.length || profile.level < LEVELS[spell]) {
            say(p, "Ese hechizo aún está bloqueado.");
            return;
        }
        if (p.getCooldowns().isOnCooldown(Arcana.GRIMOIRE.get())) return;
        p.getCooldowns().addCooldown(Arcana.GRIMOIRE.get(), COOLDOWN_TICKS[spell]);

        switch (spell) {
            case 0 -> {
                LivingEntity target = aim(p, 20);
                if (target != null) {
                    hit(p, target, 8);
                    target.setSecondsOnFire(4);
                }
                sound(p, SoundEvents.BLAZE_SHOOT);
            }
            case 1 -> {
                burst(p, p.position(), ParticleTypes.PORTAL, 60);
                p.setDeltaMovement(p.getLookAngle().scale(1.8).add(0, 0.2, 0));
                p.hurtMarked = true;
                p.fallDistance = 0;
                sound(p, SoundEvents.ENDERMAN_TELEPORT);
            }
            case 2 -> {
                area(p, 6, 10);
                sound(p, SoundEvents.WITHER_SHOOT);
            }
            case 3 -> {
                LivingEntity target = aim(p, 16);
                if (target != null && hit(p, target, 10)) p.heal(6);
                sound(p, SoundEvents.WITHER_SHOOT);
            }
            default -> {
                area(p, 10, 24);
                sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER);
            }
        }
    }

    private static boolean canHit(ServerPlayer p, Entity e) {
        if (e == p || !(e instanceof LivingEntity living) || !living.isAlive()) return false;
        if (e instanceof Player other) return p.canHarmPlayer(other);
        return e instanceof Enemy;
    }

    private static LivingEntity aim(ServerPlayer p, double range) {
        Vec3 start = p.getEyePosition();
        Vec3 end = start.add(p.getLookAngle().scale(range));
        HitResult wall = p.level().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

        for (int i = 1; i <= 20; i++) {
            burst(p, start.lerp(end, i / 20.0), ParticleTypes.SOUL_FIRE_FLAME, 2);
        }
        EntityHitResult result = ProjectileUtil.getEntityHitResult(p.level(), p, start, end,
                p.getBoundingBox().expandTowards(end.subtract(start)).inflate(1), e -> canHit(p, e));
        return result == null ? null : (LivingEntity) result.getEntity();
    }

    private static void area(ServerPlayer p, double radius, float damage) {
        for (int i = 0; i < 40; i++) {
            double angle = Math.PI * 2 * i / 40;
            burst(p, p.position().add(Math.cos(angle) * radius, 0.3, Math.sin(angle) * radius),
                    ParticleTypes.SOUL_FIRE_FLAME, 4);
        }
        for (LivingEntity victim : p.level().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(radius), e -> canHit(p, e) && p.hasLineOfSight(e))) {
            hit(p, victim, damage);
        }
    }

    private static boolean hit(ServerPlayer p, LivingEntity target, float damage) {
        return target.hurt(p.damageSources().indirectMagic(p, p), damage);
    }

    private static void burst(ServerPlayer p, Vec3 at, ParticleOptions particle, int count) {
        ((ServerLevel) p.level()).sendParticles(particle, at.x, at.y, at.z, count, 0.15, 0.15, 0.15, 0.02);
    }

    private static void sound(ServerPlayer p, SoundEvent sound) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, 1f, 1f);
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
