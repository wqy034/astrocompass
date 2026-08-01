package com.astrocompass;

import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.LuaFunction;
import net.minecraft.world.entity.Entity;

public class CoordinatePocketComputerAPI implements ILuaAPI {

    private final Entity entity;

    @Override
    public String[] getNames() {
        return new String[] {"astrocompassPocket"};
    }

    public CoordinatePocketComputerAPI(Entity entity) {
        this.entity = entity;
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerPosX() {
        return entity.getBlockX();
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerPosY() {
        return entity.getBlockY();
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerPosZ() {
        return entity.getBlockZ();
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerXRot() {
        return entity.getXRot();
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerYRot() {
        return entity.getYRot();
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerLookAngleX() {
        return entity.getLookAngle().x();
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerLookAngleY() {
        return entity.getLookAngle().y();
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerLookAngleZ() {
        return entity.getLookAngle().z();
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerForwardPosX() {
        return entity.getForward().x;
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerForwardPosY() {
        return entity.getForward().y;
    }

    @LuaFunction
    public final double getThisPocketComputerOwnerForwardPosZ() {
        return entity.getForward().z;
    }
}
