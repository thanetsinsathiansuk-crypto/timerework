package com.chronorewind;

import java.util.*;
import net.minecraft.world.phys.Vec3;

public class ClientState {
    static final Set<UUID> AURAS = new HashSet<>();
    static final Map<Integer, ArrayDeque<Vec3>> TRAILS = new HashMap<>();

    static void aura(UUID id, boolean on) {
        if (on) AURAS.add(id); else AURAS.remove(id);
    }

    static void rewinding(int id, boolean on) {
        if (on) TRAILS.put(id, new ArrayDeque<>()); else TRAILS.remove(id);
    }
}
