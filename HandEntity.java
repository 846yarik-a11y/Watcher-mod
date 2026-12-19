package com.watcher;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A long black hand rising out of a hole. Crawls to the nearest player, grabs, squeezes, drags. Hit it to make it let go. */
public class HandEntity extends Monster {
    private Player grabbed;
    private int grabTicks;

    public HandEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attrs() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 10)
            .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 14);
    }

    @Override protected void registerGoals() {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }

    @Override public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide) return false;
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
        if (src.getEntity() != null) { release(); poof(); discard(); return true; }
        return false;
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (grabbed == null) {
            if (tickCount > 240) { poof(); discard(); return; }
            if (tickCount < 12) return; // still rising
            Player p = level().getNearestPlayer(this, 10);
            if (p == null) return;
            getMoveControl().setWantedPosition(p.getX(), p.getY(), p.getZ(), 1.0);
            double dx = p.getX() - getX(), dz = p.getZ() - getZ();
            if (dx * dx + dz * dz < 1.2 && Math.abs(p.getY() - getY()) < 2.5) {
                grabbed = p; grabTicks = 0;
                level().playSound(null, blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 1f, 0.6f);
            }
        } else {
            if (!grabbed.isAlive() || grabbed.isRemoved()) { discard(); return; }
            grabTicks++;
            moveTo(grabbed.getX(), getY(), grabbed.getZ());
            if (grabTicks % 5 == 1) {
                grabbed.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 6, false, false));
                grabbed.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false));
            }
            if (grabTicks % 12 == 0) grabbed.hurt(damageSources().mobAttack(this), 1f);
            if (grabTicks >= 50) { // dragged under
                grabbed.hurt(damageSources().mobAttack(this), 8f);
                grabbed.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false));
                grabbed.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
                release();
                poof(); discard();
            }
        }
    }

    private void release() {
        if (grabbed != null) grabbed.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        grabbed = null;
    }

    private void poof() {
        ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + .3, getZ(), 12, .4, .2, .4, .02);
    }
}
