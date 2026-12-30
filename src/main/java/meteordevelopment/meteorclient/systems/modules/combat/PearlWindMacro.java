/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class PearlWindMacro extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Keybind> pearlKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("pearl-key")
        .description("Throws an ender pearl and swaps back.")
        .defaultValue(Keybind.none())
        .build()
    );

    private final Setting<Keybind> windKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("wind-charge-key")
        .description("Throws a wind charge and swaps back.")
        .defaultValue(Keybind.none())
        .build()
    );

    private final Setting<Boolean> swapBack = sgGeneral.add(new BoolSetting.Builder()
        .name("swap-back")
        .description("Return to the previous hotbar slot after throwing.")
        .defaultValue(true)
        .build()
    );

    public PearlWindMacro() {
        super(Categories.Combat, "pearl-wind-macro", "Key macro that throws an ender pearl or wind charge.");
    }

    @EventHandler
    private void onKey(KeyInputEvent event) {
        if (event.action != KeyAction.Press || mc.gui.screen() != null) return;
        if (pearlKey.get().matches(event.input)) throwItem(Items.ENDER_PEARL);
        else if (windKey.get().matches(event.input)) throwItem(Items.WIND_CHARGE);
    }

    @EventHandler
    private void onMouse(MouseClickEvent event) {
        if (event.action != KeyAction.Press || mc.gui.screen() != null) return;
        if (pearlKey.get().matches(event.input)) throwItem(Items.ENDER_PEARL);
        else if (windKey.get().matches(event.input)) throwItem(Items.WIND_CHARGE);
    }

    private void throwItem(Item item) {
        FindItemResult found = InvUtils.findInHotbar(item);
        if (!found.found()) found = InvUtils.find(item);
        if (!found.found()) {
            warning("No %s in inventory.", item);
            return;
        }

        int previous = mc.player.getInventory().getSelectedSlot();
        if (found.isOffhand()) {
            mc.gameMode.useItem(mc.player, InteractionHand.OFF_HAND);
            return;
        }

        int movedFrom = -1;
        if (!found.isHotbar()) {
            movedFrom = found.slot();
            InvUtils.move().from(found.slot()).toHotbar(previous);
        } else {
            InvUtils.swap(found.slot(), false);
        }

        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        if (swapBack.get() && movedFrom >= 0) InvUtils.move().from(previous).to(movedFrom);
        else if (swapBack.get()) InvUtils.swap(previous, false);
    }
}
