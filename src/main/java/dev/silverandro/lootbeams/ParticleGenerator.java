package dev.silverandro.lootbeams;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.client.multiplayer.ClientLevel;

public class ParticleGenerator {
    public static void generateParticles(ItemEntity entity, int color, LootbeamsConfig config) {
        ClientLevel level = (ClientLevel) entity.level();
        for (int i = 0; i < config.particleCount; i++) {
            level.addParticle(
                    new DustParticleOptions(color, 1.0f),
                    true,
                    false,
                    entity.getX(),
                    entity.getY() + config.beamOffset + (level.getRandom().nextDouble() * config.beamHeight),
                    entity.getZ(),
                    0.0,
                    0.0,
                    0.0
            );
        }

        if (config.enchantedParticles && entity.getItem().hasFoil()) {
            for (int i = 0; i < Math.max(config.particleCount / 2, 1); i++) {
                level.addParticle(
                        ParticleTypes.PORTAL,
                        true,
                        false,
                        entity.getX(),
                        entity.getY() + config.beamOffset + (level.getRandom().nextDouble() * config.beamHeight),
                        entity.getZ(),
                        0.0,
                        -0.3,
                        0.0
                );
            }
        }
    }
}
