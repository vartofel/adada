package com.teamping.client;

import com.teamping.net.Payloads;
import net.minecraft.util.math.Vec3d;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client-side marker list. Positions are only used for players the client cannot see as entities. */
public final class Markers {
    private static final Map<UUID, Tracked> MARKERS = new HashMap<>();

    private Markers() {}

    public static final class Tracked {
        public Payloads.Marker data;
        public Vec3d previous;
        public Vec3d current;
        private Vec3d target;
        private int age;

        private Tracked(Payloads.Marker data) {
            this.data = data;
            this.target = new Vec3d(data.x(), data.y(), data.z());
            this.current = target;
            this.previous = target;
        }
    }

    static void update(Payloads.Marker data) {
        if (data.state().channel() != Config.get().channel) return;
        Tracked tracked = MARKERS.get(data.owner());
        if (tracked == null || !tracked.data.dimension().equals(data.dimension())) {
            MARKERS.put(data.owner(), new Tracked(data));
            return;
        }
        tracked.data = data;
        tracked.target = new Vec3d(data.x(), data.y(), data.z());
        tracked.age = 0;
    }

    static void tick() {
        MARKERS.values().removeIf(t -> ++t.age > 40);
        for (Tracked t : MARKERS.values()) {
            t.previous = t.current;
            if (t.current.squaredDistanceTo(t.target) > 1024) {
                // Teleport (e.g. ender pearl over 32 blocks): jump instead of sliding.
                t.previous = t.target;
                t.current = t.target;
            } else {
                t.current = t.current.lerp(t.target, 0.5);
            }
        }
    }

    static void remove(UUID owner) {
        MARKERS.remove(owner);
    }

    static void clear() {
        MARKERS.clear();
    }

    static Collection<Tracked> all() {
        return MARKERS.values();
    }
}
