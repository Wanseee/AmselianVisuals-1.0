package com.amselian.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

public class AmselianVisuals implements ClientModInitializer {
    private static KeyBinding menuKey;

    private static KeyBinding freelookKey;
    private static KeyBinding zoomHold, zoomToggle;
    private static KeyBinding graffitiKey;

    public static KeyBinding zoomHold() { return zoomHold; }

    public static KeyBinding zoomToggle() { return zoomToggle; }
    public static KeyBinding graffitiKey() { return graffitiKey; }

    public static KeyBinding menuKey() { return menuKey; }

    public static KeyBinding freelookKey() { return freelookKey; }

    @Override
    public void onInitializeClient() {
        AmselianConfig.load();
        MarkerStore.load();
        FriendStore.load();
        MacroStore.load();
        HudLayout.load();
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, sw, sh) -> {
            if (screen instanceof net.minecraft.client.gui.screen.ChatScreen && AmselianConfig.hud) HudLayout.attach(screen);
        });
        ItemScroller.init();
        ClientLifecycleEvents.CLIENT_STOPPING.register(Optimizer::restore);
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.amselian_visuals.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.amselian_visuals"));
        freelookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.amselian_visuals.freelook", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "category.amselian_visuals"));
        zoomHold = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.amselian_visuals.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.amselian_visuals"));
        zoomToggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.amselian_visuals.zoom_toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.amselian_visuals"));
        HudRenderCallback.EVENT.register(HudRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(AuroraRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(HitboxRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(JumpCircle::render);
        BlockOutlineRenderer.init();
        WorldRenderEvents.AFTER_ENTITIES.register(Graffiti::render);
        graffitiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.amselian_visuals.graffiti", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.amselian_visuals"));
        HudRenderCallback.EVENT.register(MarkerRenderer::render);
        HudRenderCallback.EVENT.register(FriendRenderer::render);
        HudRenderCallback.EVENT.register(PredictionRenderer::render);
        HudRenderCallback.EVENT.register(TargetEspRenderer::render);
        HudRenderCallback.EVENT.register(DamageNumbers::render);
        HudRenderCallback.EVENT.register(CustomTab::render);
        HudRenderCallback.EVENT.register(Notifications::render);
        HudRenderCallback.EVENT.register(Globals::render);
        AttackEntityCallback.EVENT.register(AmselianVisuals::onAttack);
        ClientTickEvents.END_CLIENT_TICK.register(AmselianVisuals::onTick);
    }

    private static int mix(int c, int to, float t) {
        int r = (int) (((c >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int g = (int) (((c >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int b = (int) ((c & 255) * (1 - t) + (to & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    /** Три оттенка выбранного цвета. */
    private static int[] tones(int c) {
        return new int[]{c, mix(c, 0xFFFFFF, 0.45f), mix(c, 0xFFFFFF, 0.75f)};
    }

    private static ActionResult onAttack(PlayerEntity player, World world, Hand hand, Entity entity, EntityHitResult hit) {
        if (world.isClient) DamageNumbers.onAttack(entity);
        if (!world.isClient || !AmselianConfig.hitEffects || !(entity instanceof LivingEntity)) return ActionResult.PASS;
        Random r = world.getRandom();
        double h = entity.getHeight(), w = entity.getWidth();
        int[] tn = tones(AmselianConfig.hitColor);
        int mode = AmselianConfig.hitMode; // 0 пыль, 1 искры, 2 смешанный
        int dust = mode == 0 ? 18 : mode == 1 ? 4 : 14;
        int sparks = mode == 0 ? 0 : mode == 1 ? 12 : 4;
        for (int i = 0; i < dust; i++) {
            world.addParticle(new DustParticleEffect(tn[i % 3], 1.1f),
                    entity.getX() + (r.nextDouble() - 0.5) * w,
                    entity.getY() + r.nextDouble() * h,
                    entity.getZ() + (r.nextDouble() - 0.5) * w, 0, 0, 0);
        }
        for (int i = 0; i < sparks; i++) {
            world.addParticle(ParticleTypes.END_ROD, entity.getX(), entity.getY() + h * 0.6, entity.getZ(),
                    (r.nextDouble() - 0.5) * 0.2, r.nextDouble() * 0.15, (r.nextDouble() - 0.5) * 0.2);
        }
        return ActionResult.PASS;
    }

    private static void onTick(MinecraftClient mc) {
        // запасной вариант, если подмена экрана через миксин не сработала
        if (AmselianConfig.titleScreen && mc.currentScreen != null && mc.currentScreen.getClass() == TitleScreen.class) {
            mc.setScreen(new AmselianTitleScreen());
        }
        while (menuKey.wasPressed()) mc.setScreen(new ConfigScreen(mc.currentScreen));
        Freelook.tick(mc, freelookKey);
        Optimizer.tick(mc);
        AutoSprint.tick(mc);
        JumpCircle.tick(mc);
        Zoom.tick(mc, zoomHold, zoomToggle);
        DamageNumbers.tick(mc);
        CustomGlint.tick(mc);
        Globals.tick(mc);
        Graffiti.tick(mc, graffitiKey);
        Macros.tick(mc);
        HudLayout.tick(mc);
        ItemScroller.tick(mc);

        if (!AmselianConfig.trails || mc.player == null || mc.world == null || mc.isPaused()) return;
        Vec3d v = mc.player.getVelocity();
        if (v.horizontalLengthSquared() < 0.002 || mc.player.isSpectator()) return;
        Random r = mc.world.getRandom();
        int[] tn = tones(AmselianConfig.trailColor);
        int mode = AmselianConfig.trailMode; // 0 пыль, 1 искры, 2 свечение
        for (int i = 0; i < 2; i++) {
            double x = mc.player.getX() - v.x * 2 + (r.nextDouble() - 0.5) * 0.3;
            double y = mc.player.getY() + 0.1;
            double z = mc.player.getZ() - v.z * 2 + (r.nextDouble() - 0.5) * 0.3;
            switch (mode) {
                case 1 -> mc.world.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0, 0);
                case 2 -> mc.world.addParticle(ParticleTypes.GLOW, x, y, z, 0, 0, 0);
                default -> mc.world.addParticle(new DustParticleEffect(tn[r.nextInt(3)], 0.8f), x, y, z, 0, 0, 0);
            }
        }
    }
}
