package com.chronorewind;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public class ServerLogic {
    static final int HISTORY = 100;          // 5 วินาที
    static final double RADIUS = 10.0;
    static final double RECORD_RANGE = 48.0;
    static final boolean RESTORE_HEALTH = true;
    static final String TAG = "chrono_prev_noai";
    static final Set<UUID> ACTIVE = new HashSet<>();

    record Snap(Vec3 pos, Vec3 motion, float yRot, float xRot, float head, float body, float health, float fall) {}

    static class Track {
        final ArrayDeque<Snap> history = new ArrayDeque<>();
        boolean rewinding;
        int age;
    }

    private final Map<Mob, Track> tracks = new HashMap<>();

    static boolean hostile(Mob m) {
        return m instanceof Enemy || m.getType().getCategory() == MobCategory.MONSTER;
    }

    @SubscribeEvent
    public void onTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) return;

        Set<Mob> near = new HashSet<>();
        for (ServerPlayer p : level.players()) {
            near.addAll(level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(RECORD_RANGE),
                    m -> m.isAlive() && hostile(m)));
        }
        for (Mob m : near) tracks.computeIfAbsent(m, k -> new Track());

        Iterator<Map.Entry<Mob, Track>> it = tracks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Mob, Track> entry = it.next();
            Mob m = entry.getKey();
            Track t = entry.getValue();
            if (m.level() != level) continue;
            if (!m.isAlive() || m.isRemoved() || (!t.rewinding && !near.contains(m))) {
                if (t.rewinding) stop(m, t);
                it.remove();
                continue;
            }
            if (!t.rewinding && !t.history.isEmpty() && inAura(level, m)) start(m, t);
            if (t.rewinding) {
                step(level, m, t);
            } else {
                t.history.addLast(new Snap(m.position(), m.getDeltaMovement(), m.getYRot(), m.getXRot(),
                        m.getYHeadRot(), m.yBodyRot, m.getHealth(), m.fallDistance));
                if (t.history.size() > HISTORY) t.history.removeFirst();
            }
        }
    }

    private boolean inAura(ServerLevel level, Mob m) {
        for (ServerPlayer p : level.players()) {
            if (ACTIVE.contains(p.getUUID()) && p.isAlive() && !p.isSpectator()
                    && p.distanceToSqr(m) <= RADIUS * RADIUS) return true;
        }
        return false;
    }

    private void start(Mob m, Track t) {
        t.rewinding = true;
        t.age = 0;
        m.getPersistentData().putBoolean(TAG, m.isNoAi());
        m.setNoAi(true);
        m.getNavigation().stop();
        m.stopRiding();
        Net.CH.send(PacketDistributor.TRACKING_ENTITY.with(() -> m), new Net.Rewinding(m.getId(), true));
    }

    private void step(ServerLevel level, Mob m, Track t) {
        Snap s = t.history.pollLast();
        if (s == null) { stop(m, t); return; }
        m.moveTo(s.pos().x, s.pos().y, s.pos().z, s.yRot(), s.xRot());
        m.setYHeadRot(s.head());
        m.setYBodyRot(s.body());
        m.setDeltaMovement(s.motion());
        m.fallDistance = s.fall();
        if (RESTORE_HEALTH) m.setHealth(s.health());
        if (m instanceof Creeper c) c.setSwellDir(-1);
        if (t.age++ % 4 == 0) {
            level.playSound(null, m.getX(), m.getY(), m.getZ(), ChronoMod.TICK.get(), SoundSource.HOSTILE, 0.6f, 1.0f);
        }
        if (t.history.isEmpty()) stop(m, t);
    }

    private static void restore(Mob m) {
        if (!m.getPersistentData().contains(TAG)) return;
        m.setNoAi(m.getPersistentData().getBoolean(TAG));
        m.getPersistentData().remove(TAG);
    }

    private void stop(Mob m, Track t) {
        t.rewinding = false;
        restore(m);
        m.setTarget(null);
        Net.CH.send(PacketDistributor.TRACKING_ENTITY.with(() -> m), new Net.Rewinding(m.getId(), false));
    }

    @SubscribeEvent
    public void onAttack(LivingAttackEvent e) {
        if (e.getSource().getEntity() instanceof Mob m && !m.level().isClientSide) {
            Track t = tracks.get(m);
            if (t != null && t.rewinding) e.setCanceled(true);
        }
    }

    // กันม็อบค้าง NoAI ถ้าเซฟ/ปิดเกมระหว่างย้อนเวลา
    @SubscribeEvent
    public void onJoin(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity() instanceof Mob m) restore(m);
    }

    @SubscribeEvent
    public void onStop(ServerStoppingEvent e) {
        tracks.keySet().forEach(ServerLogic::restore);
        tracks.clear();
        ACTIVE.clear();
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            for (UUID id : ACTIVE) Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new Net.Aura(id, true));
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.getEntity().getUUID();
        if (ACTIVE.remove(id)) Net.CH.send(PacketDistributor.ALL.noArg(), new Net.Aura(id, false));
    }
}
