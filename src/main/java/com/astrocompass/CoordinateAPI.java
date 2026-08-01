package com.astrocompass;

import dan200.computercraft.api.lua.IComputerSystem;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.LuaFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import java.util.*;

/**
 * Entity scanning and coordinate API for CC: Tweaked computers and turtles.
 *
 * Registered through the official {@link dan200.computercraft.api.ComputerCraftAPI#registerAPIFactory}
 * hook, so it works on every computer type without touching CC:T internals.
 *
 * Sable (Create Aeronautics) integration: when the computer sits on a ship,
 * ship blocks physically live in a far-away plot region. Coordinates and
 * entity positions are reported in <b>world space</b> (where the ship appears
 * to be), while raw plot coordinates remain available via
 * {@code getPlotCoordinates()} for use with the block-inspection functions.
 */
public class CoordinateAPI implements ILuaAPI {
    private final IComputerSystem system;

    public CoordinateAPI(IComputerSystem system) {
        // NOTE: position/level must be read lazily — CC:T forbids accessing
        // them while the API is being constructed.
        this.system = system;
    }

    private Level level() {
        return system.getLevel();
    }

    /** Raw position of the computer block (plot space when on a ship). */
    private BlockPos pos() {
        return system.getPosition();
    }

    /** SubLevel (as opaque handle) the computer is on, or null. Kept
     *  untyped so this class loads fine when Sable is absent. */
    private Object subLevel() {
        return SableCompat.getSubLevelAt(level(), pos());
    }

    /** Computer position in world space (ship-aware). */
    private Vec3 worldPos() {
        BlockPos p = pos();
        return SableCompat.toWorldPos(subLevel(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
    }

    /** Entity position in world space (transformed when the entity rides a ship). */
    private Vec3 entityWorldPos(Entity e) {
        Object sub = SableCompat.getSubLevelAt(level(), e.blockPosition());
        return SableCompat.toWorldPos(sub, e.getX(), e.getY(), e.getZ());
    }

    @Override
    public String[] getNames() {
        return new String[]{"astrocompass"};
    }

    // ------------------------------------------------------------------
    // Coordinates
    // ------------------------------------------------------------------

    @LuaFunction
    public final Map<String, Double> getCoord() {
        Vec3 w = worldPos();
        Map<String, Double> map = new HashMap<>();
        map.put("x", w.x());
        map.put("y", w.y());
        map.put("z", w.z());
        return map;
    }

    /** Raw plot-space coordinates, for use with getBlock() etc. when on a ship. */
    @LuaFunction
    public final Map<String, Integer> getPlotCoordinates() {
        BlockPos p = pos();
        Map<String, Integer> map = new HashMap<>();
        map.put("x", p.getX());
        map.put("y", p.getY());
        map.put("z", p.getZ());
        return map;
    }

    @LuaFunction
    public final boolean isOnSableShip() {
        return subLevel() != null;
    }

    @LuaFunction
    public final String getSableShipName() {
        return SableCompat.getSubLevelName(subLevel());
    }

    /**
     * Exact descriptor (uuid/name/center/quaternion/velocity/omega) of the
     * SubLevel this computer is on, or nil for normal world computers.
     * Preferred over matching getSableShips() by name/distance.
     */
    @LuaFunction
    public final Map<String, Object> getSelfSableShip() {
        Object sub = subLevel();
        if (sub == null) {
            return null;
        }
        return SableCompat.describeSubLevel(sub);
    }

    /**
     * Renames the SubLevel this computer is on (cc-sable setName equivalent).
     * Returns false for normal world computers.
     */
    @LuaFunction
    public final boolean setSableShipName(String name) {
        Object sub = subLevel();
        if (sub == null) {
            return false;
        }
        SableCompat.setName(sub, name);
        return true;
    }

    /**
     * Transforms plot-space (ship-local) coordinates into world space using
     * the SubLevel the computer is on. No-op for normal world computers.
     */
    @LuaFunction
    public final Map<String, Double> sableShipToWorld(double x, double y, double z) {
        Vec3 w = SableCompat.toWorldPos(subLevel(), x, y, z);
        Map<String, Double> map = new HashMap<>();
        map.put("x", w.x());
        map.put("y", w.y());
        map.put("z", w.z());
        return map;
    }

    /**
     * Transforms world-space coordinates into plot space (ship-local) using
     * the SubLevel the computer is on. No-op for normal world computers.
     */
    @LuaFunction
    public final Map<String, Double> worldToSableShip(double x, double y, double z) {
        Vec3 l = SableCompat.toLocalPos(subLevel(), x, y, z);
        Map<String, Double> map = new HashMap<>();
        map.put("x", l.x());
        map.put("y", l.y());
        map.put("z", l.z());
        return map;
    }

    /**
     * Enumerates every Sable SubLevel (ship) in this dimension.
     * Returns a map keyed by UUID with world center, name, velocity,
     * angular velocity (omega) and orientation quaternion.
     */
    @LuaFunction
    public final Map<String, Object> getSableShips() {
        Map<String, Object> result = new HashMap<>();
        for (Object handle : SableCompat.getAllSubLevels(level())) {
            Map<String, Object> desc = SableCompat.describeSubLevel(handle);
            result.put((String) desc.get("uuid"), desc);
        }
        return result;
    }

    @LuaFunction
    public final String getSelfDimensionType() {
        return level().dimension().location().getPath();
    }

    // ------------------------------------------------------------------
    // Dimensional physics (CC-Sable "aero" module equivalent; all read from
    // Sable's own dimension_physics config, nil/0 when Sable is absent)
    // ------------------------------------------------------------------

    /** Dimension gravity vector in m/s^2, e.g. {x=0, y=-11, z=0}. */
    @LuaFunction
    public final Map<String, Double> getGravity() {
        return SableCompat.getGravity(level());
    }

    /** Dimension magnetic north vector (unconfigured dimensions read {0,0,0}). */
    @LuaFunction
    public final Map<String, Double> getMagneticNorth() {
        return SableCompat.getMagneticNorth(level());
    }

    /** Universal drag constant of the dimension. */
    @LuaFunction
    public final double getUniversalDrag() {
        return SableCompat.getUniversalDrag(level());
    }

    /** Air pressure at a world position (y-dependent pressure curve). */
    @LuaFunction
    public final double getAirPressure(double x, double y, double z) {
        return SableCompat.getAirPressure(level(), x, y, z);
    }

    /** Raw + default dimensional physics config dump. */
    @LuaFunction
    public final Map<String, Object> getDimensionPhysics() {
        return SableCompat.getDimensionPhysics(level());
    }

    // ------------------------------------------------------------------
    // Block inspection (always in the level's native coordinates; use
    // getPlotCoordinates() when querying ship blocks from a ship computer)
    // ------------------------------------------------------------------

    @LuaFunction
    public final String getBlock(int x, int y, int z) {
        BlockPos bpos = new BlockPos(x, y, z);
        BlockState bs = level().getBlockState(bpos);
        return bs.getBlock().getDescriptionId().replace("block.", "").replace(".", ":");
    }

    @LuaFunction
    public final boolean canSeeSky(int x, int y, int z) {
        return level().canSeeSky(new BlockPos(x, y, z));
    }

    @LuaFunction
    public final boolean getBlockIsReplaceable(int x, int y, int z) {
        BlockPos bpos = new BlockPos(x, y, z);
        BlockState bs = level().getBlockState(bpos);
        return bs.canBeReplaced();
    }

    @LuaFunction
    public final boolean getBlockIsSolid(int x, int y, int z) {
        BlockPos bpos = new BlockPos(x, y, z);
        BlockState bs = level().getBlockState(bpos);
        return bs.isSolid();
    }

    @LuaFunction
    public final boolean isBlockLoaded(int x, int y, int z) {
        BlockPos bpos = new BlockPos(x, y, z);
        return level().isLoaded(bpos);
    }

    @LuaFunction
    public final boolean isBlockAir(int x, int y, int z) {
        BlockPos bpos = new BlockPos(x, y, z);
        return level().getBlockState(bpos).isAir();
    }

    // ------------------------------------------------------------------
    // Entity scanning (world-space positions, ship-aware)
    // ------------------------------------------------------------------

    public final @NotNull Map<String, Object> getEntitiesRaw(int scope, boolean flag) {
        boolean isAll = scope == -1;

        Level level = level();
        Vec3 center = worldPos();
        double minX = center.x() - scope, maxX = center.x() + scope;
        double minY = center.y() - scope, maxY = center.y() + scope;
        double minZ = center.z() - scope, maxZ = center.z() + scope;

        LevelEntityGetter<Entity> entitiesGetter = level.getServer().getLevel(level.dimension()).getEntities();
        List<Entity> entities = new ArrayList<>();
        entitiesGetter.getAll().iterator().forEachRemaining(e -> {
            try {
                Vec3 w = entityWorldPos(e);
                if (!isAll) {
                    if (w.x() > maxX || w.x() < minX || w.y() > maxY || w.y() < minY || w.z() > maxZ || w.z() < minZ) {
                        return;
                    }
                }
                if (flag) {
                    BlockPos p = BlockPos.containing(w.x(), w.y() + 0.5, w.z());
                    if (!level.canSeeSky(p)) {
                        return;
                    }
                }
                entities.add(e);
            } catch (RuntimeException ex) {
            }
        });

        Map<String, Object> result = new HashMap<>();
        entities.forEach(e -> {
            Vec3 w = entityWorldPos(e);
            Map<Object, Object> map = new HashMap<>();
            map.put("x", w.x());
            map.put("y", w.y());
            map.put("z", w.z());
            String name = e.getDisplayName().getString();
            String uuid = e.getUUID().toString();
            map.put("uuid", uuid);
            map.put("name", name);
            map.put("onSubLevel", SableCompat.isInPlot(level, e.getX(), e.getY(), e.getZ()));
            if (e instanceof Player) {
                map.put("isPlayer", true);
                Map<String, Object> playerMapper = new HashMap<>();
                Player player = ((Player) e);
                playerMapper.put("isCreative", player.isCreative());
                playerMapper.put("isSpectator", player.isSpectator());
                map.put("playerInfo", playerMapper);
            } else {
                map.put("isPlayer", false);
                map.put("playerInfo", new HashMap<>());
            }
            String type = e.getType().getDescriptionId().replace("entity.", "").replace(".", ":");
            map.put("type", type);
            String direc = e.getMotionDirection().getSerializedName();
            map.put("direction", direc);
            Vec3 v3 = e.getDeltaMovement();
            Map<String, Double> vector = new HashMap<>();
            vector.put("x", v3.x());
            vector.put("y", v3.y());
            vector.put("z", v3.z());
            map.put("vector", vector);
            double yaw = Math.atan2(e.getLookAngle().x, e.getLookAngle().z) * 180 / Math.PI;
            if (yaw > 89.9 || yaw < -89.9) {
                yaw = Math.atan2(e.getLookAngle().y, e.getLookAngle().z) * 180 / Math.PI;
            }
            map.put("yaw", yaw);
            map.put("pitch", Math.asin(e.getLookAngle().y) * 180 / Math.PI);
            map.put("raw_euler_x", e.getLookAngle().x);
            map.put("raw_euler_y", e.getLookAngle().y);
            map.put("raw_euler_z", e.getLookAngle().z);
            if (e instanceof LivingEntity) {
                map.put("isLivingEntity", true);
                LivingEntity mob = (LivingEntity) e;
                map.put("maxHealth", mob.getMaxHealth());
                map.put("health", mob.getHealth());
                map.put("armor", mob.getArmorValue());
            } else {
                map.put("isLivingEntity", false);
            }
            result.put(uuid, map);
        });
        return result;
    }

    @LuaFunction
    public final @NotNull Map<String, Object> getEntities(int scope) {
        return getEntitiesRaw(scope, true);
    }

    @LuaFunction
    public final @NotNull Map<String, Object> getEntitiesAll(int scope) {
        return getEntitiesRaw(scope, false);
    }

    @LuaFunction
    public final @NotNull Map<String, Object> getPlayers() {
        Level level = level();
        List<ServerPlayer> players = level.getServer().getLevel(level.dimension()).getPlayers(LivingEntity::isAlive);
        Map<String, Object> result = new HashMap<>();
        players.forEach((e) -> {
            Vec3 w = entityWorldPos(e);
            Map<Object, Object> map = new HashMap<>();
            map.put("x", w.x());
            map.put("y", w.y());
            map.put("z", w.z());
            map.put("name", e.getDisplayName().getString());
            String uuid = e.getUUID().toString();
            map.put("uuid", uuid);
            map.put("eyeHeight", e.getEyeHeight());
            map.put("onSubLevel", SableCompat.isInPlot(level, e.getX(), e.getY(), e.getZ()));
            Map<String, Object> viewVector = new HashMap<>();
            viewVector.put("x", e.getLookAngle().x);
            viewVector.put("y", e.getLookAngle().y);
            viewVector.put("z", e.getLookAngle().z);
            map.put("viewVector", viewVector);
            map.put("pose", e.getPose().toString());
            map.put("isPassenger", e.isPassenger());
            result.put(uuid, map);
        });
        return result;
    }

    @LuaFunction
    public final Map<String, Map<String, Object>> getMonsters(int scope) {
        Level level = level();
        Vec3 center = worldPos();
        double minX = center.x() - scope, maxX = center.x() + scope;
        double minY = center.y() - scope, maxY = center.y() + scope;
        double minZ = center.z() - scope, maxZ = center.z() + scope;

        Map<String, Map<String, Object>> map = new HashMap<>();
        level.getServer().getLevel(level.dimension()).getEntities().getAll().iterator().forEachRemaining(entity -> {
            Vec3 w = entityWorldPos(entity);
            if (entity instanceof Monster && entity.isAlive()
                    && w.x() >= minX && w.x() <= maxX && w.y() >= minY && w.y() <= maxY && w.z() >= minZ && w.z() <= maxZ) {
                Map<String, Object> result = new HashMap<>();
                Monster monster = (Monster) entity;
                result.put("uuid", monster.getUUID().toString());
                result.put("name", monster.getName().getString());
                result.put("displayName", monster.getDisplayName().getString());
                result.put("x", w.x());
                result.put("y", w.y());
                result.put("z", w.z());
                result.put("onSubLevel", SableCompat.isInPlot(level, entity.getX(), entity.getY(), entity.getZ()));
                result.put("health", monster.getHealth());
                result.put("maxHealth", monster.getMaxHealth());
                result.put("armor", monster.getArmorValue());
                map.put(monster.getUUID().toString(), result);
            }
        });
        return map;
    }
}
