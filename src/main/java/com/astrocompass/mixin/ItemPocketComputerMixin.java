package com.astrocompass.mixin;

import com.astrocompass.CoordinatePocketComputerAPI;
import com.mojang.logging.LogUtils;
import dan200.computercraft.shared.pocket.core.PocketBrain;
import dan200.computercraft.shared.pocket.core.PocketServerComputer;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In CC:T 1.21.1 pocket computers are created inside {@link PocketBrain}'s
 * constructor (the old {@code PocketComputerItem.createServerComputer} hook
 * no longer exists). At constructor time the holder is usually not an
 * EntityHolder yet (or fails isValid), so {@code getEntity()} returns null.
 * The holder is attached later through {@code updateHolder(PocketHolder)},
 * so we retry there and attach the API exactly once per computer.
 */
@Mixin(PocketBrain.class)
public abstract class ItemPocketComputerMixin {

    @Unique
    private static final Logger ASTROCOMPASS_LOGGER = LogUtils.getLogger();

    /** Computer IDs that already received the pocket API (attach once). */
    @Unique
    private static final Set<Integer> ASTROCOMPASS_ATTACHED = ConcurrentHashMap.newKeySet();

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void astrocompass$attachPocketApiOnInit(CallbackInfo ci) {
        astrocompass$tryAttach("init");
    }

    @Inject(method = "updateHolder", at = @At("RETURN"), remap = false)
    private void astrocompass$attachPocketApiOnHolder(CallbackInfo ci) {
        astrocompass$tryAttach("updateHolder");
    }

    @Unique
    private void astrocompass$tryAttach(String phase) {
        PocketBrain brain = (PocketBrain) (Object) this;
        PocketServerComputer computer = brain.computer();
        if (computer == null) {
            ASTROCOMPASS_LOGGER.warn("[astrocompass] pocket brain ({}): computer() is null - API NOT attached", phase);
            return;
        }
        int id = computer.getID();
        if (ASTROCOMPASS_ATTACHED.contains(id)) return;
        Entity entity = brain.getEntity();
        if (entity == null) {
            // Normal during init: holder not an EntityHolder yet. updateHolder will retry.
            ASTROCOMPASS_LOGGER.info("[astrocompass] pocket computer #{} ({}): getEntity() is null, will retry on updateHolder", id, phase);
            return;
        }
        ((ServerComputerAccessor) (Object) computer).astrocompass$getCoreComputer()
                .addApi(new CoordinatePocketComputerAPI(entity));
        ASTROCOMPASS_ATTACHED.add(id);
        ASTROCOMPASS_LOGGER.info("[astrocompass] astrocompassPocket API attached to pocket computer #{} ({}, entity={})",
                id, phase, entity.getName().getString());
    }
}
