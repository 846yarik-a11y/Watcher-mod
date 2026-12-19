package com.watcher;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Watcher. One entity, three "encounters" (mode):
 *  1 = music, appears behind you, jumpscare once you look at it, vanishes
 *  2 = invisible; opens black holes in the ground and sends grabbing hands
 *  3 = stalker: far away, only moves when you don't look, hides behind cover to get closer, then strikes
 */
public class WatcherEntity extends Monster {
    public int mode, phase, timer, delay, seenTicks, life;
    private ServerPlayer target;

    public WatcherEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setInvulnerable(true);
        setPersistenceRequired();
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attrs() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100)
            .add(Attributes.MOVEMENT_SPEED, 0.30).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.ATTACK_DAMAGE, 10);
    }

    public static WatcherEntity spawnFor(ServerPlayer p, int mode) {
        WatcherEntity w = ModRegistry.WATCHER.get().create(p.serverLevel());
        w.moveTo(p.getX(), p.getY(), p.getZ());
        w.mode = mode == 0 ? 1 + p.getRandom().nextInt(3) : mode;
        w.target = p;
        w.start();
        p.serverLevel().addFreshEntity(w);
        return w;
    }

    // ---------- plumbing ----------
    @Override protected void registerGoals() {}
    @Override public boolean isPickable() { return !isInvisible() && super.isPickable(); }
    @Override public boolean isPushable() { return !isInvisible() && super.isPushable(); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }

    private void start() {
        phase = 0; timer = 0; seenTicks = 0; life = 0;
        if (mode == 1) { delay = 200 + getRandom().nextInt(240); hide(); }
        else if (mode == 2) hide();
        else { setInvisible(false); }
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (target == null) {
            if (level().getNearestPlayer(this, 128) instanceof ServerPlayer sp) target = sp;
            else { discard(); return; }
            if (mode == 0) mode = 1 + getRandom().nextInt(3);
            start();
        } else if (!target.isAlive() || target.isRemoved() || target.level() != level()) {
            discard(); return;
        }
        switch (mode) {
            case 1 -> mode1();
            case 2 -> mode2();
            default -> mode3();
        }
    }

    // ---------- MODE 1: behind your back ----------
    private void mode1() {
        timer++;
        if (phase == 0) {
            if (timer == 1) play(ModRegistry.MUSIC, 1f, 1f);
            if (timer >= delay && appearBehind()) { phase = 1; timer = 0; }
            else if (timer > delay + 200) end();
        } else if (phase == 1) {
            faceTarget();
            if (seenBy(target)) {
                if (++seenTicks >= 10) { jumpscare(); phase = 2; timer = 0; }
            } else if (timer > 900) end();
        } else if (timer >= 30) end();
    }

    private boolean appearBehind() {
        Vec3 look = target.getLookAngle();
        Vec3 back = new Vec3(-look.x, 0, -look.z).normalize();
        for (int d : new int[]{3, 4, 5, 6}) {
            BlockPos b = findSpot(target.position().add(back.scale(d)), 4);
            if (b != null) {
                reveal(b);
                play(ModRegistry.WHISPER, 1f, 0.5f);
                return true;
            }
        }
        return false;
    }

    private void jumpscare() {
        Vec3 look = target.getLookAngle();
        Vec3 f = new Vec3(look.x, 0, look.z).normalize();
        noPhysics = true;
        moveTo(target.getX() + f.x * 1.3, target.getY(), target.getZ() + f.z * 1.3);
        faceTarget();
        // snap the player's camera onto its eye
        Vec3 d = getEyePosition().subtract(target.getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * 57.29578) - 90f;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 57.29578);
        target.connection.teleport(target.getX(), target.getY(), target.getZ(), yaw, pitch);
        play(ModRegistry.SCREAM, 2f, 0.5f);
        target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 15, 0, false, false));
    }

    // ---------- MODE 2: holes + hands ----------
    private void mode2() {
        timer++;
        if (timer == 1) { moveTo(target.getX(), target.getY(), target.getZ()); play(ModRegistry.WHISPER, 1f, 0.5f); }
        if (timer >= 40 && timer % 25 == 0 && timer <= 40 + 25 * 7) spawnHands();
        if (timer > 40 + 25 * 7 + 240) end();
    }

    private void spawnHands() {
        ServerLevel sl = (ServerLevel) level();
        int n = 2 + getRandom().nextInt(3);
        for (int i = 0; i < n; i++) {
            double a = getRandom().nextDouble() * Math.PI * 2;
            double r = i == 0 ? 0.9 : 1.5 + getRandom().nextDouble() * 3.5;
            BlockPos b = findSpot(target.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 3);
            if (b == null) continue;
            HandEntity h = ModRegistry.HAND.get().create(level());
            if (h == null) continue;
            h.moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, getRandom().nextFloat() * 360f, 0);
            level().addFreshEntity(h);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, b.getX() + .5, b.getY() + .2, b.getZ() + .5, 10, .4, .1, .4, .02);
            level().playSound(null, b, SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 0.8f, 0.7f);
        }
    }

    // ---------- MODE 3: stalker ----------
    private void mode3() {
        life++;
        if (life > 2400) { end(); return; }
        if (phase == 0) {
            if (placeFar()) { phase = 1; play(ModRegistry.WHISPER, 1f, 0.4f); }
            else if (++timer > 40) end();
            return;
        }
        if (phase == 2) { if (++timer > 20) end(); return; }
        double d = distanceTo(target);
        faceTarget();
        if (d < 3.0) {
            play(ModRegistry.SCREAM, 2f, 0.5f);
            target.hurt(damageSources().mobAttack(this), 10f);
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false));
            phase = 2; timer = 0;
            return;
        }
        if (seenBy(target)) {
            seenTicks++;
            freeze();
            if (d < 24 && tickCount % 50 == 0)
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            if (seenTicks > 70 && d > 6) { hideCloser(); seenTicks = 0; }
        } else {
            seenTicks = 0;
            if (tickCount % 8 == 0) getNavigation().moveTo(target, 1.35);
        }
    }

    private boolean placeFar() {
        Vec3 look = target.getLookAngle();
        double base = Math.atan2(look.z, look.x);
        for (int i = 0; i < 12; i++) {
            double a = base + (getRandom().nextDouble() - 0.5) * 1.2;
            double dist = 32 + getRandom().nextInt(14);
            BlockPos b = findSpot(target.position().add(Math.cos(a) * dist, 0, Math.sin(a) * dist), 4);
            if (b != null) { reveal(b); return true; }
        }
        return false;
    }

    /** Teleport closer to a spot the player has no line of sight to (behind trees, hills, walls). */
    private void hideCloser() {
        double d = distanceTo(target);
        double base = Math.atan2(getZ() - target.getZ(), getX() - target.getX());
        for (int i = 0; i < 20; i++) {
            double a = base + (getRandom().nextDouble() - 0.5) * 1.6;
            double nd = Mth.clamp(d - 4 - getRandom().nextDouble() * 8, 4, d);
            BlockPos b = findSpot(target.position().add(Math.cos(a) * nd, 0, Math.sin(a) * nd), 4);
            if (b != null && hiddenFrom(Vec3.atBottomCenterOf(b))) {
                moveTo(b.getX() + .5, b.getY(), b.getZ() + .5);
                getNavigation().stop();
                return;
            }
        }
    }

    private void freeze() {
        getNavigation().stop();
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        setZza(0);
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    // ---------- helpers ----------
    private void hide() {
        setInvisible(true); noPhysics = true; setNoGravity(true);
    }

    private void reveal(BlockPos b) {
        setInvisible(false); noPhysics = false; setNoGravity(false);
        moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
        faceTarget();
    }

    private void end() {
        if (target != null && target.connection != null)
            target.connection.send(new ClientboundStopSoundPacket(ModRegistry.MUSIC.getId(), null));
        ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2, getZ(), 30, .4, 1.5, .4, .02);
        discard();
    }

    private void play(Holder<SoundEvent> s, float vol, float pitch) {
        target.connection.send(new ClientboundSoundEntityPacket(s, SoundSource.MASTER, target, vol, pitch, target.getRandom().nextLong()));
    }

    private void faceTarget() {
        float yaw = (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * 57.29578) - 90f;
        setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
    }

    private boolean seenBy(Player p) {
        Vec3 to = position().add(0, 2, 0).subtract(p.getEyePosition());
        double dist = to.length();
        if (dist < 0.01) return true;
        return p.getViewVector(1f).dot(to.scale(1 / dist)) > 0.5 && p.hasLineOfSight(this);
    }

    private boolean hiddenFrom(Vec3 feet) {
        return blocked(feet.add(0, 3.7, 0)) && blocked(feet.add(0, 1.5, 0));
    }

    private boolean blocked(Vec3 pt) {
        return level().clip(new ClipContext(target.getEyePosition(), pt, ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, target)).getType() != HitResult.Type.MISS;
    }

    /** Finds standable ground near v with h blocks of air above. */
    private BlockPos findSpot(Vec3 v, int h) {
        BlockPos base = BlockPos.containing(v);
        for (int dy = 3; dy >= -4; dy--) {
            BlockPos p = base.offset(0, dy, 0);
            if (!level().hasChunkAt(p)) return null;
            if (!level().getBlockState(p.below()).isFaceSturdy(level(), p.below(), Direction.UP)) continue;
            boolean ok = true;
            for (int k = 0; k < h; k++) if (level().getBlockState(p.above(k)).blocksMotion()) { ok = false; break; }
            if (ok) return p;
        }
        return null;
    }
}
