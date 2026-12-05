package dev.coolclient.v26_3;

import com.mojang.blaze3d.platform.InputConstants;
import dev.coolclient.core.api.BlockInfo;
import dev.coolclient.core.api.EffectInfo;
import dev.coolclient.core.api.GameState;
import dev.coolclient.core.api.ItemRef;
import dev.coolclient.core.api.LivingInfo;
import dev.coolclient.core.api.WorldEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import dev.coolclient.core.util.Keys;
import net.minecraft.server.packs.repository.Pack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class GameState26 implements GameState {
    private final Map<String, ItemRef> icons = new HashMap<String, ItemRef>();
    private static Minecraft mc() { return Minecraft.getInstance(); }
    private static LocalPlayer player() { return mc().player; }

    @Override public boolean inWorld() { return mc().level != null && mc().player != null; }
    @Override public int fps() { return mc().getFps(); }

    @Override public int ping() {
        if (player() == null || mc().getConnection() == null) return -1;
        PlayerInfo info = mc().getConnection().getPlayerInfo(player().getUUID());
        return info == null ? -1 : info.getLatency();
    }

    @Override public String serverAddress() {
        return mc().getCurrentServer() == null ? null : mc().getCurrentServer().ip;
    }

    @Override public String selfName() { return mc().getUser().getName(); }
    @Override public UUID selfUuid() { return player() != null ? player().getUUID() : mc().getUser().getProfileId(); }
    @Override public double x() { return player().getX(); }
    @Override public double y() { return player().getY(); }
    @Override public double z() { return player().getZ(); }
    @Override public float yaw() { return player().getYRot(); }
    @Override public float pitch() { return player().getXRot(); }

    @Override public String biome() {
        String path = player().level().getBiome(player().blockPosition()).unwrapKey()
                .map(k -> k.identifier().getPath()).orElse("unknown");
        StringBuilder sb = new StringBuilder();
        for (String part : path.split("_")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    @Override public String dimension() {
        return player() == null ? "overworld" : player().level().dimension().identifier().getPath();
    }

    @Override public long worldTime() { return mc().level == null ? 0 : mc().level.getDefaultClockTime(); }
    @Override public float health() { return player() == null ? 0 : player().getHealth(); }
    @Override public float maxHealth() { return player() == null ? 0 : player().getMaxHealth(); }
    @Override public int food() { return player() == null ? 0 : player().getFoodData().getFoodLevel(); }
    @Override public float saturation() { return player() == null ? 0 : player().getFoodData().getSaturationLevel(); }

    @Override public ItemRef armor(int slot) {
        return player() == null ? ItemRef.EMPTY : ItemRef26.of(player().getItemBySlot(new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}[Math.max(0, Math.min(3, slot))]));
    }
    @Override public ItemRef mainHand() { return player() == null ? ItemRef.EMPTY : ItemRef26.of(player().getMainHandItem()); }
    @Override public ItemRef offHand() { return player() == null ? ItemRef.EMPTY : ItemRef26.of(player().getOffhandItem()); }

    @Override public int countItems(String... ids) {
        if (player() == null) return 0;
        List<Item> items = new ArrayList<Item>();
        for (String id : ids) {
            Item it = ItemRef26.item(id);
            if (it != null) items.add(it);
        }
        int total = 0;
        for (ItemStack s : player().getInventory().getNonEquipmentItems()) if (!s.isEmpty() && items.contains(s.getItem())) total += s.getCount();
        for (ItemStack s : java.util.List.of(player().getOffhandItem())) if (!s.isEmpty() && items.contains(s.getItem())) total += s.getCount();
        return total;
    }

    @Override public ItemRef itemOf(String id) {
        ItemRef r = icons.get(id);
        if (r == null) {
            Item it = ItemRef26.item(id);
            r = it == null ? ItemRef.EMPTY : ItemRef26.of(new ItemStack(it));
            icons.put(id, r);
        }
        return r;
    }

    @Override public List<EffectInfo> effects() {
        if (player() == null) return Collections.emptyList();
        List<EffectInfo> out = new ArrayList<EffectInfo>();
        for (MobEffectInstance inst : player().getActiveEffects()) {
            if (!inst.isVisible()) continue;
            String id = inst.getEffect().unwrapKey().map(k -> k.identifier().toString()).orElse("unknown");
            out.add(new EffectInfo(id, inst.getEffect().value().getDisplayName().getString(), inst.getAmplifier(),
                    inst.isInfiniteDuration() ? -1 : inst.getDuration(), inst.getEffect().value().isBeneficial(), inst.getEffect()));
        }
        return out;
    }

    @Override public String resourcePack() {
        String name = null;
        for (Pack p : mc().getResourcePackRepository().getSelectedPacks()) {
            if (p.getId().startsWith("file/")) name = p.getTitle().getString();
        }
        if (name != null && name.endsWith(".zip")) name = name.substring(0, name.length() - 4);
        return name;
    }

    @Override public float cooldown(String itemId) {
        if (player() == null) return 0f;
        ItemRef ref = itemOf(itemId);
        return ref.isEmpty() ? 0f : player().getCooldowns().getCooldownPercent((ItemStack) ref.handle(), 0f);
    }

    @Override public boolean sprinting() { return player() != null && player().isSprinting(); }
    @Override public boolean sneaking() { return player() != null && player().isShiftKeyDown(); }
    @Override public boolean thirdPerson() { return !mc().options.getCameraType().isFirstPerson(); }
    @Override public boolean hudHidden() { return mc().gui.hud.isHidden(); }
    @Override public void setHudHidden(boolean hidden) { if (mc().gui.hud.isHidden() != hidden) mc().gui.hud.toggle(); }
    @Override public boolean debugOpen() { return mc().getDebugOverlay().showDebugScreen(); }

    private static KeyMapping binding(String name) {
        return switch (name) {
            case "forward" -> mc().options.keyUp;
            case "left" -> mc().options.keyLeft;
            case "back" -> mc().options.keyDown;
            case "right" -> mc().options.keyRight;
            case "jump" -> mc().options.keyJump;
            case "sprint" -> mc().options.keySprint;
            case "sneak" -> mc().options.keyShift;
            case "attack" -> mc().options.keyAttack;
            case "use" -> mc().options.keyUse;
            default -> null;
        };
    }

    private static InputConstants.Key keyOf(KeyMapping mapping) {
        try {
            java.lang.reflect.Field f = KeyMapping.class.getDeclaredField("key");
            f.setAccessible(true);
            return (InputConstants.Key) f.get(mapping);
        } catch (ReflectiveOperationException e) {
            return InputConstants.UNKNOWN;
        }
    }

    @Override public int bindingKey(String name) {
        KeyMapping k = binding(name);
        if (k == null || k.isUnbound()) return Keys.NONE;
        InputConstants.Key key = keyOf(k);
        if (key.getType() == InputConstants.Type.MOUSE) return Keys.mouse(key.getValue());
        return key.getValue();
    }

    @Override public int perspective() { return mc().options.getCameraType().ordinal(); }

    @Override public void setPerspective(int p) {
        CameraType[] types = CameraType.values();
        mc().options.setCameraType(types[Math.max(0, Math.min(types.length - 1, p))]);
    }

    @Override public void setSprintHeld(boolean held) { mc().options.keySprint.setDown(held); }
    @Override public void setSneakHeld(boolean held) { mc().options.keyShift.setDown(held); }

    @Override public List<UUID> loadedPlayers() {
        if (mc().level == null) return Collections.emptyList();
        List<UUID> out = new ArrayList<UUID>();
        for (AbstractClientPlayer p : mc().level.players()) out.add(p.getUUID());
        return out;
    }

    @Override public float absorption() { return player() == null ? 0f : player().getAbsorptionAmount(); }
    @Override public float attackCharge() { return player() == null ? 1f : player().getAttackStrengthScale(0f); }
    @Override public boolean gliding() { return player() != null && player().isFallFlying(); }
    @Override public boolean riding() { return player() != null && player().isPassenger(); }

    @Override public double[] mountStats() {
        if (player() == null || !(player().getVehicle() instanceof AbstractHorse h)) return null;
        double speed = h.getAttributeValue(Attributes.MOVEMENT_SPEED) * 42.16;
        double j = h.getAttributeValue(Attributes.JUMP_STRENGTH);
        double jump = -0.1817584952 * j * j * j + 3.689713992 * j * j + 2.128599134 * j - 0.343930367;
        return new double[] {speed, Math.max(0, jump), h.getHealth(), h.getMaxHealth()};
    }

    @Override public LivingInfo living(int entityId) {
        if (mc().level == null || player() == null) return null;
        Entity e = mc().level.getEntity(entityId);
        if (!(e instanceof LivingEntity l)) return null;
        return new LivingInfo(l.getName().getString(), l.getHealth(), l.getMaxHealth(), l.getAbsorptionAmount(),
                Math.sqrt(l.distanceToSqr(player())), l instanceof Player, l.getArmorValue());
    }

    @Override public BlockInfo targetBlock() {
        HitResult hit = mc().hitResult;
        if (mc().level == null || !(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = blockHit.getBlockPos();
        BlockState s = mc().level.getBlockState(pos);
        if (s.isAir()) return null;
        Block b = s.getBlock();
        return new BlockInfo(BuiltInRegistries.BLOCK.getKey(b).toString(), b.getName().getString(),
                ItemRef26.of(new ItemStack(b.asItem())), pos.getX(), pos.getY(), pos.getZ());
    }

    @Override public double[] targetEntityBox(float pt) {
        HitResult hit = mc().hitResult;
        if (!(hit instanceof EntityHitResult entityHit)) return null;
        Entity e = entityHit.getEntity();
        double dx = Mth.lerp(pt, e.xo, e.getX()) - e.getX();
        double dy = Mth.lerp(pt, e.yo, e.getY()) - e.getY();
        double dz = Mth.lerp(pt, e.zo, e.getZ()) - e.getZ();
        AABB b = e.getBoundingBox().move(dx, dy, dz);
        return new double[] {b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ};
    }

    @Override public List<ItemRef> inventory() {
        if (player() == null) return Collections.emptyList();
        List<ItemRef> out = new ArrayList<ItemRef>();
        for (ItemStack s : player().getInventory().getNonEquipmentItems()) if (!s.isEmpty()) out.add(ItemRef26.of(s));
        for (ItemStack s : player().getInventory().offhand) if (!s.isEmpty()) out.add(ItemRef26.of(s));
        return out;
    }

    @Override public List<WorldEntity> primedTnt(float pt) {
        if (mc().level == null) return Collections.emptyList();
        List<WorldEntity> out = new ArrayList<WorldEntity>();
        for (Entity e : mc().level.entitiesForRendering()) {
            if (!(e instanceof PrimedTnt t)) continue;
            out.add(new WorldEntity(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()),
                    e.getBbHeight(), ItemRef.EMPTY, t.getFuse()));
        }
        return out;
    }

    @Override public List<WorldEntity> droppedItems(float pt, double range) {
        if (mc().level == null || player() == null) return Collections.emptyList();
        List<WorldEntity> out = new ArrayList<WorldEntity>();
        double r2 = range * range;
        for (Entity e : mc().level.entitiesForRendering()) {
            if (!(e instanceof ItemEntity) || e.distanceToSqr(player()) > r2) continue;
            out.add(new WorldEntity(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()),
                    e.getBbHeight(), ItemRef26.of(((ItemEntity) e).getItem()), 0));
        }
        return out;
    }

    @Override public int[] spawnSpots(int radius, int height) {
        // Vanilla's client-side spawn validation API changed in 26.3. Keep the
        // contract safe until the dedicated spawn-query port is added.
        return new int[0];
    }
}
