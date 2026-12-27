// Based on CrystalOptimizerModule from Anubis (https://github.com/4ldenz/Anubis-client), GPL-3.0-only.
// Modified 2026-12-28: standalone mod, instant removal and crosshair refresh.
package dev.crystalopt;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public final class Optimizer {
    private record Ghost(EndCrystal crystal, int removedAt) {}

    private static final Map<Integer, Ghost> GHOSTS = new HashMap<>();
    // Kristal yang pernah tidak hancur di server: jangan dihapus lagi.
    private static final Set<Integer> STUBBORN = new HashSet<>();
    private static ClientLevel level;
    private static int ticks;

    public static void onAttack(Entity target) {
        Minecraft mc = Minecraft.getInstance();
        if (!(target instanceof EndCrystal crystal) || crystal.isRemoved()) return;
        if (mc.player == null || mc.level == null || mc.player.isSpectator()) return;
        if (STUBBORN.contains(crystal.getId()) || !dealsDamage(mc.player)) return;

        GHOSTS.put(crystal.getId(), new Ghost(crystal, ticks));
        mc.level.removeEntity(crystal.getId(), Entity.RemovalReason.KILLED);
        // Perbarui bidikan sekarang juga, supaya klik berikutnya langsung kena obsidian.
        mc.gameRenderer.pick(1.0F);
    }

    public static void onServerRemove(int id) {
        GHOSTS.remove(id);
        STUBBORN.remove(id);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            GHOSTS.clear();
            STUBBORN.clear();
        }
        ticks++;
        if (level == null || mc.player == null || GHOSTS.isEmpty()) return;

        int window = confirmWindow(mc);
        GHOSTS.values().removeIf(ghost -> {
            if (ticks - ghost.removedAt() <= window) return false;
            revive(ghost.crystal());
            return true;
        });
    }

    // Server tidak mengonfirmasi: munculkan lagi kristalnya.
    private static void revive(EndCrystal old) {
        if (level.getEntity(old.getId()) != null) return;
        EndCrystal copy = new EndCrystal(level, old.getX(), old.getY(), old.getZ());
        copy.setId(old.getId());
        copy.setUUID(old.getUUID());
        copy.setShowBottom(old.showsBottom());
        level.addEntity(copy);
        STUBBORN.add(old.getId());
    }

    private static int confirmWindow(Minecraft mc) {
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        int ping = info == null ? 200 : info.getLatency();
        return Math.max(6, Math.min(20, ping / 50 + 4));
    }

    // Dengan efek Weakness, pukulan bisa bernilai 0 sehingga kristal tidak hancur.
    private static boolean dealsDamage(LocalPlayer player) {
        if (!player.hasEffect(MobEffects.WEAKNESS)) return true;
        AttributeInstance damage = new AttributeInstance(Attributes.ATTACK_DAMAGE, changed -> {});
        damage.setBaseValue(player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
        for (MobEffectInstance effect : player.getActiveEffects()) {
            effect.getEffect().value().createModifiers(effect.getAmplifier(), (a, m) -> include(damage, a, m));
        }
        player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (a, m) -> include(damage, a, m));
        return damage.getValue() > 0;
    }

    private static void include(AttributeInstance damage, Holder<Attribute> attribute, AttributeModifier modifier) {
        if (!Attributes.ATTACK_DAMAGE.equals(attribute)) return;
        damage.removeModifier(modifier.id());
        damage.addTransientModifier(modifier);
    }
}
