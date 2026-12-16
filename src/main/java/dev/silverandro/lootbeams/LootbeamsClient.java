package dev.silverandro.lootbeams;

import dev.silverandro.microconfig.MicroConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.WeakHashMap;

public class LootbeamsClient implements ClientModInitializer {
    private final LootbeamsConfig config = MicroConfig.getOrCreate("lootbeams", new LootbeamsConfig());
    private final WeakHashMap<ItemEntity, Integer> itemsToColors = new WeakHashMap<>();

    @Override
    public void onInitializeClient() {
        if (FabricLoader.getInstance().isModLoaded("tiered")) {
            System.err.println("Lootbeams tierify/tiered support not implemented for this version! Please update this mod or open an issue!");
        }

        ClientTickEvents.END_LEVEL_TICK.register(world -> {
            if (Minecraft.getInstance().player == null) {
                return;
            }
            List<ItemEntity> items = world.getEntities(
                EntityTypes.ITEM,
                new AABB(Minecraft.getInstance().player.blockPosition()).inflate(config.beamDistance),
                entity -> !itemsToColors.containsKey(entity)
            );
            
            items.forEach(entity -> {
                try {
                    if (entity != null) {
                        TextColor color = ColorGetter.getColor(entity, config);
                        if (color != null) {
                            itemsToColors.put(entity, color.getValue());
                        }
                    }
                } catch (Throwable possible) {
                    if (config.debug.throwErrors) {
                        throw possible;
                    }
                    if (config.debug.printErrors) {
                        possible.printStackTrace();
                    }
                }
            });

            itemsToColors.forEach((entity, color) -> {
                if (entity.isRemoved() || !entity.isAlive()) {
                    return;
                }

                if (entity.getAge() < config.minimumAge) {
                    return;
                }
                
                if (!config.showWhiteItems && color == 16777215) {
                    return;
                }

                if (Minecraft.getInstance().player == null) {
                    return;
                }

                ParticleGenerator.generateParticles(entity, color, config);
            });
        });
    }
}
