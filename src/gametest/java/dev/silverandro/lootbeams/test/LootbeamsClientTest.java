package dev.silverandro.lootbeams.test;

import dev.silverandro.lootbeams.ColorGetter;
import dev.silverandro.lootbeams.LootbeamsClient;
import dev.silverandro.lootbeams.LootbeamsConfig;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class LootbeamsClientTest implements FabricClientGameTest {
    private record Submission(ParticleOptions particle, double x, double y, double z) {}
    private static final List<Submission> submissions = new ArrayList<>();
    private static boolean recording;

    public static void capture(ParticleOptions particle, double x, double y, double z) {
        if (recording) submissions.add(new Submission(particle, x, y, z));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static int rgb(DustParticleOptions dust) {
        Vector3f c = dust.getColor();
        return Math.round(c.x * 255) << 16 | Math.round(c.y * 255) << 8 | Math.round(c.z * 255);
    }

    private static ItemEntity drop(net.minecraft.client.Minecraft client, ItemStack stack, double x) {
        ItemEntity entity = new ItemEntity(client.level, x, -60, 4, stack);
        entity.setId((int) (10000 + x * 10));
        entity.setNoGravity(true);
        entity.setDeltaMovement(0, 0, 0);
        entity.setNeverPickUp();
        client.level.addEntity(entity);
        return entity;
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext sp = context.worldBuilder().create()) {
            sp.getServer().runCommand("tp @a 0 -60 0 0 8");
            sp.getServer().runCommand("time set noon");
            context.waitTicks(10);
            LootbeamsConfig config = context.computeOnClient(client -> {
                LootbeamsClient mod = (LootbeamsClient) FabricLoader.getInstance().getEntrypoints("client", net.fabricmc.api.ClientModInitializer.class)
                        .stream().filter(e -> e instanceof LootbeamsClient).findFirst().orElseThrow();
                try {
                    Field field = LootbeamsClient.class.getDeclaredField("config");
                    field.setAccessible(true);
                    return (LootbeamsConfig) field.get(mod);
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError(e);
                }
            });
            context.runOnClient(client -> {
                check(!config.showWhiteItems && config.minimumAge == 12 && config.particleCount == 1,
                        "Test requires the shipped default config");

                ItemStack rare = new ItemStack(Items.GOLDEN_APPLE);
                rare.set(DataComponents.RARITY, Rarity.RARE);
                drop(client, rare, -2);
                ItemStack uncommon = new ItemStack(Items.ENDER_PEARL);
                uncommon.set(DataComponents.RARITY, Rarity.UNCOMMON);
                drop(client, uncommon, -1);
                ItemStack epic = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
                epic.set(DataComponents.RARITY, Rarity.EPIC);
                drop(client, epic, 0);
                ItemStack custom = new ItemStack(Items.STICK);
                custom.set(DataComponents.CUSTOM_NAME, Component.literal("Green loot").withStyle(ChatFormatting.GREEN));
                ItemEntity named = drop(client, custom, 1);
                drop(client, new ItemStack(Items.COBBLESTONE), 2);
                check(ColorGetter.getColor(named, config).getValue() == 0x55ff55, "Custom tooltip color");
                LootbeamsConfig base = new LootbeamsConfig();
                base.useBaseColor = true;
                check(ColorGetter.getColor(named, base).getValue() == 0xffffff, "Base item color ignores custom name");
                submissions.clear();
                recording = true;
            });
            context.waitTicks(6);
            context.runOnClient(client -> check(submissions.isEmpty(), "Minimum age suppresses particles"));
            context.waitTicks(60);
            context.runOnClient(client -> {
                int[] expected = {0x55ffff, 0xffff55, 0xff55ff, 0x55ff55};
                for (int i = 0; i < expected.length; i++) {
                    final double x = i - 2;
                    final int color = expected[i];
                    check(submissions.stream().anyMatch(s -> s.x == x && s.particle instanceof DustParticleOptions dust && rgb(dust) == color),
                            "Missing beam submission at x=" + x + " color=" + Integer.toHexString(color));
                }
                check(submissions.stream().noneMatch(s -> s.x == 2), "White common item must have no beam");
                check(submissions.stream().anyMatch(s -> s.x == 0 && s.particle.getType() == ParticleTypes.PORTAL), "Enchanted item emits portal particles");
                check(submissions.stream().allMatch(s -> s.y >= -59.8 && s.y <= -59), "Beam offset and height");
                System.out.println("Lootbeams: four beam colors, white filter, age, height, enchantment and base color passed");
            });
            context.takeScreenshot("lootbeams-default-colors");
            context.runOnClient(client -> {
                config.showWhiteItems = true;
                config.enchantedParticles = false;
                submissions.clear();
            });
            context.waitTicks(30);
            context.runOnClient(client -> {
                check(submissions.stream().anyMatch(s -> s.x == 2 && s.particle instanceof DustParticleOptions dust && rgb(dust) == 0xffffff), "White item option emits white beam");
                check(submissions.stream().noneMatch(s -> s.particle.getType() == ParticleTypes.PORTAL), "Enchantment particles option disables portal particles");
                recording = false;
                config.showWhiteItems = false;
                config.enchantedParticles = true;
                System.out.println("Lootbeams: white item and enchantment config toggles passed");
            });
            context.takeScreenshot("lootbeams-white-enabled");
        } finally {
            recording = false;
            submissions.clear();
        }
    }
}
