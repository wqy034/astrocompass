package com.astrocompass.mixin;

import dan200.computercraft.core.computer.Computer;
import dan200.computercraft.shared.computer.core.ServerComputer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the private core {@link Computer} field of {@link ServerComputer},
 * which is where Lua APIs are registered in CC:T 1.21.1
 * ({@code Computer.addApi(ILuaAPI)}).
 */
@Mixin(ServerComputer.class)
public interface ServerComputerAccessor {

    @Accessor("computer")
    Computer astrocompass$getCoreComputer();
}
