/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class HitSelect extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> crits = sgGeneral.add(new BoolSetting.Builder()
        .name("prefer-crits")
        .description("Wait until you are falling before hitting, so the hit can critical.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> knockback = sgGeneral.add(new BoolSetting.Builder()
        .name("prefer-knockback")
        .description("Wait until you are sprinting before hitting, so the hit deals sprint knockback.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> cooldown = sgGeneral.add(new DoubleSetting.Builder()
        .name("cooldown")
        .description("Minimum attack cooldown before a hit is allowed.")
        .defaultValue(0.92)
        .range(0, 1)
        .sliderRange(0.5, 1)
        .build()
    );

    private final Setting<Integer> maxWait = sgGeneral.add(new IntSetting.Builder()
        .name("max-wait")
        .description("Ticks to wait for a better hit before allowing the attack anyway.")
        .defaultValue(8)
        .min(0)
        .sliderMax(20)
        .build()
    );

    private Entity pending;
    private int waited;
    private boolean releasing;

    public HitSelect() {
        super(Categories.Combat, "hit-select", "Times hits for criticals and sprint knockback.");
    }

    public static boolean allowAttack() {
        HitSelect module = Modules.get().get(HitSelect.class);
        if (module == null || !module.isActive()) return true;
        if (module.ready()) {
            module.waited = 0;
            return true;
        }
        module.waited++;
        return module.waited >= module.maxWait.get();
    }

    @Override
    public void onActivate() {
        pending = null;
        waited = 0;
        releasing = false;
    }

    @EventHandler(priority = EventPriority.HIGH)
    private void onAttack(AttackEntityEvent event) {
        if (!(event.entity instanceof LivingEntity)) return;
        if (releasing || ready()) {
            waited = 0;
            pending = null;
            return;
        }

        event.cancel();
        if (pending != event.entity) waited = 0;
        pending = event.entity;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (pending == null) return;

        waited++;
        if (!pending.isAlive() || PlayerUtils.distanceTo(pending) > 6) {
            pending = null;
            return;
        }

        if (!ready() && waited < maxWait.get()) return;

        Entity target = pending;
        pending = null;
        waited = 0;
        releasing = true;
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
        releasing = false;
    }

    private boolean ready() {
        if (mc.player == null) return true;
        if (mc.player.getAttackStrengthScale(0.5f) < cooldown.get()) return waited >= maxWait.get();

        boolean critReady = !crits.get() || canCrit();
        boolean knockReady = !knockback.get() || mc.player.isSprinting();
        if (critReady && knockReady) return true;
        return waited >= maxWait.get();
    }

    private boolean canCrit() {
        if (mc.player.onGround() || mc.player.isInWater() || mc.player.onClimbable() || mc.player.isPassenger()) return false;
        if (mc.player.getDeltaMovement().y >= 0) return false;
        return mc.player.fallDistance > 0 || mc.player.getDeltaMovement().y < -0.08;
    }

    @Override
    public String getInfoString() {
        if (mc.player == null) return null;
        if (mc.player.fallDistance > 0 && !mc.player.onGround()) return "Crit";
        if (mc.player.isSprinting()) return "Sprint";
        return "Wait";
    }
}
