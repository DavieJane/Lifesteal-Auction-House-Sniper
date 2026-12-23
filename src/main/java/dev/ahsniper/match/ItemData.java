package dev.ahsniper.match;

import net.minecraft.component.Component;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** What the client can see about a stack. */
public record ItemData(ItemStack stack, String id, String name, List<String> lore, List<String> enchants,
                       List<String> modelData, String itemModel, String customData, int count) {

    public static ItemData of(ItemStack stack) {
        List<String> lore = new ArrayList<>();
        LoreComponent l = stack.get(DataComponentTypes.LORE);
        if (l != null) for (Text t : l.lines()) lore.add(TextUtil.clean(t.getString()));

        List<String> enchants = new ArrayList<>();
        addEnchants(enchants, stack.get(DataComponentTypes.ENCHANTMENTS));
        addEnchants(enchants, stack.get(DataComponentTypes.STORED_ENCHANTMENTS));

        List<String> model = new ArrayList<>();
        CustomModelDataComponent cmd = stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (cmd != null) {
            for (Float f : cmd.floats()) {
                model.add(f == Math.floor(f) ? Long.toString(f.longValue()) : f.toString());
            }
            model.addAll(cmd.strings());
        }

        Identifier im = stack.get(DataComponentTypes.ITEM_MODEL);
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        return new ItemData(stack, Registries.ITEM.getId(stack.getItem()).toString(),
                TextUtil.clean(stack.getName().getString()), lore, enchants, model,
                im == null ? "" : im.toString(), data == null ? "" : data.copyNbt().toString(), stack.getCount());
    }

    private static void addEnchants(List<String> out, ItemEnchantmentsComponent c) {
        if (c == null) return;
        for (var e : c.getEnchantmentEntries()) {
            out.add(e.getKey().getIdAsString() + ":" + e.getIntValue());
        }
    }

    /** Text dump of every component. Built only when needed. */
    public String componentDump() {
        StringBuilder sb = new StringBuilder();
        for (Component<?> c : stack.getComponents()) {
            sb.append(Registries.DATA_COMPONENT_TYPE.getId(c.type())).append('=').append(c.value()).append('\n');
        }
        return sb.toString();
    }

    public String describe() {
        return "id: " + id + "\nname: " + name + "\nlore:\n  " + String.join("\n  ", lore)
                + "\nenchantments: " + enchants + "\ncustom model data: " + modelData
                + "\nitem model: " + itemModel + "\ncustom data: " + customData
                + "\n\nall components:\n" + componentDump();
    }
}
