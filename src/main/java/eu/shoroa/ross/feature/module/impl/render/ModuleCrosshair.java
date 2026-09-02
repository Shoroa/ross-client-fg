package eu.shoroa.ross.feature.module.impl.render;

import eu.shoroa.ross.Client;
import eu.shoroa.ross.event.Hud;
import eu.shoroa.ross.event.api.Subscribe;
import eu.shoroa.ross.feature.module.Category;
import eu.shoroa.ross.feature.module.Module;
import eu.shoroa.ross.feature.setting.BooleanSetting;
import eu.shoroa.ross.feature.setting.NumberSetting;
import eu.shoroa.ross.feature.setting.SettingCategory;
import eu.shoroa.ross.render.animate.Animate;
import eu.shoroa.ross.render.ui.UI;
import eu.shoroa.ross.type.DampFloat;
import eu.shoroa.ross.utils.math.Mth;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.opengl.Display;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import static eu.shoroa.ross.Client.mc;

public class ModuleCrosshair extends Module {

    private final SettingCategory settings = addCategory("Settings", "settings", "settings");
    private final BooleanSetting showHitMarks = register(new BooleanSetting("Hit Marks", "hit_marks", true), settings);
    private final BooleanSetting showDot = register(new BooleanSetting("Dot", "dot", false), settings);
    private final NumberSetting length = register(new NumberSetting("length", "gap", 1, 0, 10, 1), settings);
    private final NumberSetting gap = register(new NumberSetting("Gap", "gap", 1, 0, 10, 1), settings);
    private final BooleanSetting dynamicGap = register(new BooleanSetting("Dynamic Gap", "dynamic_gap", true), settings);

    private final DampFloat smoothedHitmark = new DampFloat();
    private final DampFloat smoothedGap = new DampFloat();

    private final Map<Integer, PendingHit> pendingHits = new HashMap<>();

    public ModuleCrosshair() {
        super("Crosshair", "", Category.RENDER, "\uf70c");
    }

    @Override
    public void onEnable() {
        super.onEnable();
        pendingHits.clear();
        smoothedHitmark.value = 0f;
        smoothedHitmark.velocity = 0f;

        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    public void onDisable() {
        MinecraftForge.EVENT_BUS.unregister(this);

        pendingHits.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void fmOnHud(RenderGameOverlayEvent.Pre event) {
        if (event.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;

        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent event) {
        if (!showHitMarks.get()) return;

        if (mc.thePlayer == null || mc.theWorld == null) return;
        Entity target = event.target;

        if (!(target instanceof EntityLivingBase)) return;
        EntityLivingBase living = (EntityLivingBase) target;

        if (living == mc.thePlayer) return;
        PendingHit pending = new PendingHit(living, living.hurtTime);

        pendingHits.put(living.getEntityId(), pending);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        if (mc.thePlayer == null || mc.theWorld == null) {
            pendingHits.clear();
            return;
        }

        Iterator<Map.Entry<Integer, PendingHit>> iterator = pendingHits.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, PendingHit> entry = iterator.next();
            PendingHit pending = entry.getValue();

            pending.age++;

            EntityLivingBase entity = pending.entity;

            if (entity == null || entity.isDead) {
                iterator.remove();
                continue;
            }

            if (entity.hurtTime > pending.initialHurtTime) {
                triggerHitmark();

                iterator.remove();
                continue;
            }

            if (pending.initialHurtTime == 0 && entity.hurtTime > 0) {
                triggerHitmark();

                iterator.remove();
                continue;
            }

            if (pending.age >= 10) {
                iterator.remove();
            }
        }
    }

    private void triggerHitmark() {
        smoothedHitmark.value = 1f;
        smoothedHitmark.velocity = 0f;
    }

    @Subscribe
    @ApiStatus.Internal
    public void onHud(Hud.Layer layer) {
        if (!layer.is(Hud.Layer.NAME_SKIA_TOP)) return;
        if (mc.thePlayer == null) return;

        Canvas canvas = Client.INSTANCE.getSkia().getCanvas();

        Mth.smoothDamp(smoothedHitmark, 0f, 0.15f, (float) Animate.getDelta());
        Mth.smoothDamp(smoothedGap, mc.thePlayer.isSprinting() ? 1f : 0f, 0.05f, (float) Animate.getDelta());

        float cx = Display.getWidth() / 2f;
        float cy = Display.getHeight() / 2f;

        float length = this.length.get() * 2;
        float gap = this.gap.get() * 2;

        final float weight = 2f;

        if (dynamicGap.get()) {
            gap += smoothedGap.value * 3;
        }

        try (Paint p = new Paint()) {
            p.setAntiAlias(false);
            p.setStroke(true);
            p.setStrokeWidth(2.5f);
            p.setColor(0xFF000000);

            UI.drawRect(cx - length - gap, cy - weight / 2, length, weight, p);
            UI.drawRect(cx + gap, cy - weight / 2, length, weight, p);
            UI.drawRect(cx - weight / 2, cy - length - gap, weight, length, p);
            UI.drawRect(cx - weight / 2, cy + gap, weight, length, p);

            if (showDot.get()) {
                UI.drawRect(cx - weight / 2, cy - weight / 2, weight, weight, p);
            }
        }

        try (Paint p = new Paint()) {
            p.setColor(-1);
            p.setAntiAlias(false);

            UI.drawRect(cx - length - gap, cy - weight / 2, length, weight, p);
            UI.drawRect(cx + gap, cy - weight / 2, length, weight, p);
            UI.drawRect(cx - weight / 2, cy - length - gap, weight, length, p);
            UI.drawRect(cx - weight / 2, cy + gap, weight, length, p);

            if (showDot.get()) {
                UI.drawRect(cx - weight / 2, cy - weight / 2, weight, weight, p);
            }
        }

        if (showHitMarks.get() && smoothedHitmark.value > 0.001f) {
            final float hitmarkLength = 8f;
            final float hitmarkGap = 8f;
            final float hitmarkWeight = 2f;

            UI.rotateAround(cx, cy, 45);

            try (Paint p = new Paint()) {
                p.setColor(0xFFFFFFFF);
                p.setAntiAlias(true);
                p.setAlphaf(smoothedHitmark.value);

                UI.drawRect(cx - hitmarkLength - hitmarkGap, cy - hitmarkWeight / 2f, hitmarkLength, hitmarkWeight, p);
                UI.drawRect(cx + hitmarkGap, cy - hitmarkWeight / 2f, hitmarkLength, hitmarkWeight, p);
                UI.drawRect(cx - hitmarkWeight / 2f, cy - hitmarkLength - hitmarkGap, hitmarkWeight, hitmarkLength, p);
                UI.drawRect(cx - hitmarkWeight / 2f, cy + hitmarkGap, hitmarkWeight, hitmarkLength, p);
            }

            UI.rotateAround(cx, cy, -45);
        }
    }

    private static class PendingHit {
        private final EntityLivingBase entity;
        private final int initialHurtTime;
        private int age;

        private PendingHit(EntityLivingBase entity, int initialHurtTime) {
            this.entity = entity;
            this.initialHurtTime = initialHurtTime;
            this.age = 0;
        }
    }
}