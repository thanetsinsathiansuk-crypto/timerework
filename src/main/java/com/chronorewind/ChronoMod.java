package com.chronorewind;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ChronoMod.ID)
public class ChronoMod {
    public static final String ID = "chronorewind";
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);
    public static final RegistryObject<SoundEvent> TICK = SOUNDS.register("tick",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, "tick")));

    public ChronoMod() {
        SOUNDS.register(FMLJavaModLoadingContext.get().getModEventBus());
        Net.register();
        MinecraftForge.EVENT_BUS.register(new ServerLogic());
    }
}
