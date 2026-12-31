/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.item.Items;

public class AutoDoubleHand extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> health = sgGeneral.add(new IntSetting.Builder()
        .name("health")
        .description("Hold a totem in the main hand at or below this health.")
        .defaultValue(8)
        .range(1, 36)
        .sliderMax(20)
        .build()
    );

    private final Setting<Boolean> restore = sgGeneral.add(new BoolSetting.Builder()
        .name("restore")
        .description("Put the previous item back when health recovers.")
        .defaultValue(true)
        .build()
    );

    private int previousSlot = -1;
    private int movedFrom = -1;
    private int movedTo = -1;
    private boolean holding;

    public AutoDoubleHand() {
        super(Categories.Combat, "auto-double-hand", "Moves a totem into the main hand at low health, in addition to the offhand.");
    }

    @Override
    public void onDeactivate() {
        restoreSlot();
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onTick(TickEvent.Pre event) {
        float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
        boolean low = hp <= health.get();

        if (low) {
            equipMainHand();
        } else if (holding && restore.get() && hp > health.get() + 2) {
            restoreSlot();
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onPacket(PacketEvent.Receive event) {
        if (!(event.packet instanceof ClientboundEntityEventPacket packet)) return;
        if (packet.getEventId() != EntityEvent.PROTECTED_FROM_DEATH) return;
        Entity entity = packet.getEntity(mc.level);
        if (entity != mc.player) return;
        mc.execute(() -> {
            if (!isActive() || mc.player == null) return;
            equipMainHand();
        });
    }

    private void equipMainHand() {
        if (mc.player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) {
            holding = true;
            return;
        }

        FindItemResult totem = InvUtils.find(Items.TOTEM_OF_UNDYING);
        if (!totem.found()) return;

        if (totem.isOffhand()) {
            FindItemResult other = InvUtils.find(stack -> stack.is(Items.TOTEM_OF_UNDYING), 0, 35);
            if (!other.found() || other.isOffhand()) return;
            totem = other;
        }

        if (previousSlot < 0) previousSlot = mc.player.getInventory().getSelectedSlot();

        if (totem.isHotbar()) InvUtils.swap(totem.slot(), false);
        else {
            int dest = movedTo >= 0 ? movedTo : mc.player.getInventory().getSelectedSlot();
            if (meteordevelopment.meteorclient.utils.player.SlotUtils.indexToId(totem.slot()) == -1
                || meteordevelopment.meteorclient.utils.player.SlotUtils.indexToId(dest) == -1) {
                return;
            }
            if (movedFrom < 0) {
                movedFrom = totem.slot();
                movedTo = dest;
            }
            InvUtils.move().from(totem.slot()).toHotbar(dest);
        }
        holding = true;
    }

    private void restoreSlot() {
        if (restore.get() && movedFrom >= 0) {
            InvUtils.move().from(movedTo >= 0 ? movedTo : mc.player.getInventory().getSelectedSlot()).to(movedFrom);
        }
        if (previousSlot >= 0 && restore.get()) {
            InvUtils.swap(previousSlot, false);
        }
        previousSlot = -1;
        movedFrom = -1;
        movedTo = -1;
        holding = false;
    }
}
