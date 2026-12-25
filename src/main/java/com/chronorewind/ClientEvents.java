package com.chronorewind;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ChronoMod.ID, value = Dist.CLIENT)
public class ClientEvents {
    static final KeyMapping KEY = new KeyMapping("key.chronorewind.toggle", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B, "key.categories.chronorewind");

    @Mod.EventBusSubscriber(modid = ChronoMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Setup {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) { e.register(KEY); }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null) return;
        while (KEY.consumeClick()) Net.CH.sendToServer(new Net.Toggle());
        ClientState.TRAILS.forEach((id, trail) -> {
            Entity m = mc.level.getEntity(id);
            if (m == null) return;
            trail.addLast(m.position().add(0, m.getBbHeight() * 0.5, 0));
            if (trail.size() > 15) trail.removeFirst();
        });
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientState.AURAS.clear();
        ClientState.TRAILS.clear();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick();
        float time = (mc.level.getGameTime() % 24000) + pt;
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        PoseStack ps = e.getPoseStack();

        for (Player p : mc.level.players()) {
            if (!ClientState.AURAS.contains(p.getUUID()) || p.isSpectator()) continue;
            Vec3 pos = p.getPosition(pt);
            ps.pushPose();
            ps.translate(pos.x - cam.x, pos.y - cam.y + 0.03, pos.z - cam.z);
            ClockModel.draw(ps.last().pose(), vc, time);
            ps.popPose();
        }

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f mat = ps.last().pose();
        for (var trail : ClientState.TRAILS.values()) {
            Vec3 last = null;
            int i = 0;
            for (Vec3 v : trail) {
                if (last != null) {
                    int a = 10 + 9 * i;
                    ClockModel.quad(mat, vc, a, 90, 220, 255, last.add(0, -0.15, 0), v.add(0, -0.15, 0),
                            v.add(0, 0.15, 0), last.add(0, 0.15, 0));
                }
                last = v;
                i++;
            }
        }
        ps.popPose();
        buf.endBatch(RenderType.lightning());
    }
}
