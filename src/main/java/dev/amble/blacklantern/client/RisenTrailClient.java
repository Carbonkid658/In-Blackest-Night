package dev.amble.blacklantern.client;

import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.black.RisenBearers;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Contrails behind flying risen ring bearers: a ribbon of dust in their corps colour, left where they just were. */
public final class RisenTrailClient {
    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(RisenTrailClient::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.isPaused() || !BlackLanternConfig.get().risenContrails) return;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            Integer color = RisenBearers.flyingColor(entity);
            if (color == null) continue;
            Vec3 now = entity.position();
            Vec3 before = new Vec3(entity.xo, entity.yo, entity.zo);
            if (now.distanceToSqr(before) < 0.0025) continue;
            DustParticleOptions dust = new DustParticleOptions(color, 1.4F);
            // Fill the gap since last tick so the trail stays unbroken at speed.
            for (int i = 0; i < 4; i++) {
                Vec3 at = before.lerp(now, i / 4.0).add(0.0, entity.getBbHeight() * 0.45, 0.0);
                minecraft.level.addParticle(dust, at.x, at.y, at.z, 0.0, 0.0, 0.0);
            }
        }
    }

    private RisenTrailClient() {}
}
