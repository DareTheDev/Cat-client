/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public class FastCrystal extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> onlyOwnHits = sgGeneral.add(new BoolSetting.Builder()
        .name("predict-break")
        .description("Removes the crystal on the client as soon as you hit it, so the next crystal can be placed sooner.")
        .defaultValue(true)
        .build()
    );

    public FastCrystal() {
        super(Categories.Combat, "fast-crystal", "Client-side removes an end crystal as soon as you hit it.");
    }

    @EventHandler
    private void onSend(PacketEvent.Send event) {
        if (!onlyOwnHits.get()) return;
        if (!(event.packet instanceof ServerboundAttackPacket(int entityId))) return;
        if (mc.level == null) return;

        Entity entity = mc.level.getEntity(entityId);
        if (!(entity instanceof EndCrystal crystal) || crystal.isRemoved()) return;

        mc.level.removeEntity(crystal.getId(), Entity.RemovalReason.DISCARDED);
    }
}
