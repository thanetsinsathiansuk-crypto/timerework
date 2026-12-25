package com.chronorewind;

import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Net {
    static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ChronoMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Toggle() {}
    public record Aura(UUID player, boolean on) {}
    public record Rewinding(int entityId, boolean on) {}

    static void register() {
        CH.messageBuilder(Toggle.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> {})
                .decoder(b -> new Toggle())
                .consumerMainThread((m, c) -> {
                    ServerPlayer p = c.get().getSender();
                    if (p == null) return;
                    boolean on = !ServerLogic.ACTIVE.remove(p.getUUID());
                    if (on) ServerLogic.ACTIVE.add(p.getUUID());
                    CH.send(PacketDistributor.ALL.noArg(), new Aura(p.getUUID(), on));
                }).add();
        CH.messageBuilder(Aura.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> { b.writeUUID(m.player()); b.writeBoolean(m.on()); })
                .decoder(b -> new Aura(b.readUUID(), b.readBoolean()))
                .consumerMainThread((m, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ClientState.aura(m.player(), m.on())))
                .add();
        CH.messageBuilder(Rewinding.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> { b.writeVarInt(m.entityId()); b.writeBoolean(m.on()); })
                .decoder(b -> new Rewinding(b.readVarInt(), b.readBoolean()))
                .consumerMainThread((m, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ClientState.rewinding(m.entityId(), m.on())))
                .add();
    }
}
