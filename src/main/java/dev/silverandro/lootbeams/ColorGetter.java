package dev.silverandro.lootbeams;

import dev.silverandro.lootbeams.compat.TierifyColorGetter;
import it.unimi.dsi.fastutil.objects.ObjectArrayFIFOQueue;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;

public class ColorGetter {
    public static TextColor getColor(ItemEntity entity, LootbeamsConfig config) {
        if (FabricLoader.getInstance().isModLoaded("tiered")) {
            return TierifyColorGetter.getColor(entity, config);
        }

        TextColor color;
        if (!config.useBaseColor) {
            color = getFromStack(entity.getItem(), config);
        } else {
            color = getFromStack(new ItemStack(entity.getItem().getItem()), config);
        }

        return color;
    }

    public static TextColor getFromStack(ItemStack stack, LootbeamsConfig config) {
        List<Component> text = stack.getTooltipLines(Item.TooltipContext.of(Minecraft.getInstance().level), Minecraft.getInstance().player, TooltipFlag.NORMAL);

        if (text.isEmpty()) {
            return null;
        }

        TextColor color = getColorRepeatedly(text.get(0), config);

        if (color == null || color.serialize().equals("white")) {
            if (!text.get(0).getSiblings().isEmpty()) {
                TextColor tmp = text.get(0).getSiblings().get(0).getStyle().getColor();
                if (tmp != null && !tmp.serialize().equals("white")) {
                    color = tmp;
                }
            }
        }

        return color;
    }

    private static TextColor getColorRepeatedly(Component baseText, LootbeamsConfig config) {
        ObjectArrayFIFOQueue<Component> queue = new ObjectArrayFIFOQueue<>();
        queue.enqueue(baseText);

        while (!queue.isEmpty()) {
            Component current = queue.dequeue();
            if (current.getString().isBlank() && config.workarounds.skipEmptyTextUnits) {
                for (Component text : current.getSiblings()) {
                    queue.enqueue(text);
                }
            } else if (wouldBeWhite(current.getStyle().getColor()) && config.workarounds.skipWhiteAndUncoloredTextUnits) {
                for (Component text : current.getSiblings()) {
                    queue.enqueue(text);
                }
            } else {
                return current.getStyle().getColor();
            }
        }

        return null;
    }

    private static boolean wouldBeWhite(TextColor color) {
        return color == null || color.serialize().equals("white");
    }
}
