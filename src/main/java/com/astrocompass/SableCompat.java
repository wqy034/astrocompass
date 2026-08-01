package com.astrocompass;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Soft dependency on Sable (Create Aeronautics physics).
 *
 * Ships ("SubLevels") physically store their blocks in a far-away plot region
 * of the dimension (~x 20,000,000+) and are rendered/interacted with at their
 * logical world position. This class converts between the two coordinate
 * spaces. All Sable classes are touched only after the mod check, so the mod
 * still loads when Sable is absent.
 */
public final class SableCompat {
    private static final boolean LOADED = ModList.get().isLoaded("sable");

    private SableCompat() {
    }

    public static boolean isLoaded() {
        return LOADED;
    }

    /**
     * Returns the SubLevel whose plot contains {@code pos} (as an opaque
     * handle), or {@code null} when Sable is absent or the position is a
     * normal world position.
     */
    public static Object getSubLevelAt(Level level, BlockPos pos) {
        if (!LOADED || !(level instanceof ServerLevel)) {
            return null;
        }
        SubLevelContainer container = SubLevelContainer.getContainer((ServerLevel) level);
        if (container == null || !container.inBounds(pos)) {
            return null;
        }
        LevelPlot plot = container.getPlot(new ChunkPos(pos));
        return plot == null ? null : plot.getSubLevel();
    }

    /**
     * Transforms a plot-space position into world space for the given
     * SubLevel. If {@code subLevel} is null the position is returned as-is.
     */
    public static Vec3 toWorldPos(Object subLevel, double x, double y, double z) {
        if (subLevel == null) {
            return new Vec3(x, y, z);
        }
        return ((SubLevel) subLevel).logicalPose().transformPosition(new Vec3(x, y, z));
    }

    /** Name of the SubLevel behind an opaque handle from {@link #getSubLevelAt}. */
    public static String getSubLevelName(Object subLevel) {
        return subLevel == null ? null : ((SubLevel) subLevel).getName();
    }

    /** Rename the SubLevel behind an opaque handle. */
    public static void setName(Object subLevel, String name) {
        if (subLevel != null) {
            ((SubLevel) subLevel).setName(name);
        }
    }

    /**
     * Transforms a world-space position into plot space for the given
     * SubLevel. If {@code subLevel} is null the position is returned as-is.
     */
    public static Vec3 toLocalPos(Object subLevel, double x, double y, double z) {
        if (subLevel == null) {
            return new Vec3(x, y, z);
        }
        return ((SubLevel) subLevel).logicalPose().transformPositionInverse(new Vec3(x, y, z));
    }

    /**
     * Lists every SubLevel in the dimension as opaque handles, or an empty
     * list when Sable is absent.
     */
    public static java.util.List<?> getAllSubLevels(Level level) {
        if (!LOADED || !(level instanceof ServerLevel)) {
            return java.util.Collections.emptyList();
        }
        SubLevelContainer container = SubLevelContainer.getContainer((ServerLevel) level);
        if (container == null) {
            return java.util.Collections.emptyList();
        }
        return container.getAllSubLevels();
    }

    private static java.util.Map<String, Double> vec3(org.joml.Vector3dc v) {
        java.util.Map<String, Double> m = new java.util.HashMap<>();
        m.put("x", v.x());
        m.put("y", v.y());
        m.put("z", v.z());
        return m;
    }

    private static java.util.Map<String, Double> quat4(org.joml.Quaterniondc q) {
        java.util.Map<String, Double> m = new java.util.HashMap<>();
        m.put("x", q.x());
        m.put("y", q.y());
        m.put("z", q.z());
        m.put("w", q.w());
        return m;
    }

    private static java.util.Map<String, Double> mat3(org.joml.Matrix3dc t) {
        java.util.Map<String, Double> m = new java.util.HashMap<>();
        m.put("m00", t.m00()); m.put("m01", t.m01()); m.put("m02", t.m02());
        m.put("m10", t.m10()); m.put("m11", t.m11()); m.put("m12", t.m12());
        m.put("m20", t.m20()); m.put("m21", t.m21()); m.put("m22", t.m22());
        return m;
    }

    private static java.util.Map<String, Object> pose(dev.ryanhcode.sable.companion.math.Pose3dc p) {
        java.util.Map<String, Object> m = new java.util.HashMap<>();
        m.put("position", vec3(p.position()));
        m.put("quaternion", quat4(p.orientation()));
        m.put("rotationPoint", vec3(p.rotationPoint()));
        m.put("scale", vec3(p.scale()));
        return m;
    }

    /** Snapshot of one SubLevel's public state, for Lua serialization. */
    public static java.util.Map<String, Object> describeSubLevel(Object handle) {
        SubLevel sub = (SubLevel) handle;
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        map.put("uuid", sub.getUniqueId().toString());
        map.put("name", sub.getName());

        org.joml.Vector3dc center = sub.logicalPose().position();
        map.put("x", center.x());
        map.put("y", center.y());
        map.put("z", center.z());

        map.put("quaternion", quat4(sub.logicalPose().orientation()));

        // 完整位姿（等价 cc-sable 的 getLogicalPose）+ 上一帧位姿（getLastPose）
        map.put("pose", pose(sub.logicalPose()));
        map.put("lastPose", pose(sub.lastPose()));

        if (sub instanceof dev.ryanhcode.sable.sublevel.ServerSubLevel server) {
            map.put("velocity", vec3(server.latestLinearVelocity));
            map.put("omega", vec3(server.latestAngularVelocity));

            // 质量数据（等价 cc-sable 的 getMass/getCenterOfMass/getInertiaTensor 等）
            try {
                dev.ryanhcode.sable.api.physics.mass.MassData mass = server.getMassTracker();
                if (mass != null && !mass.isInvalid()) {
                    java.util.Map<String, Object> md = new java.util.HashMap<>();
                    md.put("mass", mass.getMass());
                    md.put("inverseMass", mass.getInverseMass());
                    md.put("centerOfMass", vec3(mass.getCenterOfMass()));
                    md.put("inertiaTensor", mat3(mass.getInertiaTensor()));
                    md.put("inverseInertiaTensor", mat3(mass.getInverseInertiaTensor()));
                    map.put("massData", md);
                }
            } catch (RuntimeException ignored) {
                // 质量追踪器未构建（船刚组装等）时静默省略 massData 字段
            }
        }
        return map;
    }

    /**
     * Returns true when the given position physically lies inside a Sable
     * plot region (i.e. the position is on a ship, in ship-local space).
     */
    public static boolean isInPlot(Level level, double x, double y, double z) {
        if (!LOADED || !(level instanceof ServerLevel)) {
            return false;
        }
        SubLevelContainer container = SubLevelContainer.getContainer((ServerLevel) level);
        if (container == null) {
            return false;
        }
        return container.inBounds(BlockPos.containing(x, y, z));
    }

    // ------------------------------------------------------------------
    // Dimensional physics (CC-Sable "aero" module equivalent).
    // Data source: dev.ryanhcode.sable.physics.config.dimension_physics —
    // lives inside Sable itself, NOT in Create Aeronautics.
    // ------------------------------------------------------------------

    /** Dimension gravity vector (m/s^2), or null when Sable is absent. */
    public static java.util.Map<String, Double> getGravity(Level level) {
        if (!LOADED) {
            return null;
        }
        org.joml.Vector3d g = dev.ryanhcode.sable.physics.config.dimension_physics
                .DimensionPhysicsData.getGravity(level);
        java.util.Map<String, Double> m = new java.util.HashMap<>();
        m.put("x", g.x());
        m.put("y", g.y());
        m.put("z", g.z());
        return m;
    }

    /** Dimension magnetic north vector, or null when Sable is absent. */
    public static java.util.Map<String, Double> getMagneticNorth(Level level) {
        if (!LOADED) {
            return null;
        }
        org.joml.Vector3fc v = dev.ryanhcode.sable.physics.config.dimension_physics
                .DimensionPhysicsData.getMagneticNorth(level);
        java.util.Map<String, Double> m = new java.util.HashMap<>();
        m.put("x", (double) v.x());
        m.put("y", (double) v.y());
        m.put("z", (double) v.z());
        return m;
    }

    /** Universal drag constant, or 0 when Sable is absent / not a server level. */
    public static double getUniversalDrag(Level level) {
        if (!LOADED || !(level instanceof ServerLevel)) {
            return 0;
        }
        return dev.ryanhcode.sable.physics.config.dimension_physics
                .DimensionPhysicsData.getUniversalDrag((ServerLevel) level);
    }

    /** Air pressure at a world position, or 0 when Sable is absent. */
    public static double getAirPressure(Level level, double x, double y, double z) {
        if (!LOADED) {
            return 0;
        }
        return dev.ryanhcode.sable.physics.config.dimension_physics
                .DimensionPhysicsData.getAirPressure(level, new org.joml.Vector3d(x, y, z));
    }

    /**
     * Raw dimensional physics config (the JSON-assigned values, like CC-Sable
     * aero.getRaw) plus the resolved defaults (like aero.getDefault).
     * Functions (pressure curve) are not serializable; we report whether the
     * curve exists instead.
     */
    public static java.util.Map<String, Object> getDimensionPhysics(Level level) {
        if (!LOADED) {
            return null;
        }
        java.util.Map<String, Object> out = new java.util.HashMap<>();
        dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysics raw =
                dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData.of(level);
        dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysics def =
                dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData.getDefault(level);
        out.put("raw", describePhysics(raw));
        out.put("default", describePhysics(def));
        return out;
    }

    private static java.util.Map<String, Object> describePhysics(
            dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysics p) {
        java.util.Map<String, Object> m = new java.util.HashMap<>();
        if (p == null) {
            return m;
        }
        m.put("dimension", p.dimension() == null ? null : p.dimension().toString());
        m.put("priority", p.priority());
        m.put("ignoreChunks", p.ignoreChunks());
        p.universalDrag().ifPresent(v -> m.put("universalDrag", (double) v));
        p.basePressure().ifPresent(v -> m.put("basePressure", v));
        p.baseGravity().ifPresent(v -> {
            java.util.Map<String, Double> g = new java.util.HashMap<>();
            g.put("x", (double) v.x());
            g.put("y", (double) v.y());
            g.put("z", (double) v.z());
            m.put("baseGravity", g);
        });
        p.magneticNorth().ifPresent(v -> {
            java.util.Map<String, Double> n = new java.util.HashMap<>();
            n.put("x", (double) v.x());
            n.put("y", (double) v.y());
            n.put("z", (double) v.z());
            m.put("magneticNorth", n);
        });
        m.put("hasPressureFunction", p.pressureFunction().isPresent());
        return m;
    }
}
