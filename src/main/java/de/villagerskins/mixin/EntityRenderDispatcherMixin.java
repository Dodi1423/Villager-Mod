package de.villagerskins.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    // ===== HIER NAMEN UND SKINS EINTRAGEN =====
    // Name auf dem Namensschild -> Armbreite (SLIM = schmal, WIDE = breit)
    // Die Bilddatei heisst wie der Name, aber klein geschrieben (Nina -> nina.png)
    private static final Map<String, PlayerModelType> SKINS = Map.of(
            "Nina", PlayerModelType.SLIM,
            "Mia", PlayerModelType.SLIM,
            "Lena", PlayerModelType.SLIM,
            "Sina", PlayerModelType.SLIM,
            "Maria", PlayerModelType.SLIM,
            "Laura", PlayerModelType.SLIM,
            "Amber", PlayerModelType.WIDE
    );

    @Inject(method = "extractEntity", at = @At("RETURN"), cancellable = true)
    private void villagerskins$alsSpielerZeichnen(Entity entity, float partialTicks,
                                                  CallbackInfoReturnable<EntityRenderState> cir) {
        if (!(entity instanceof Villager villager) || villager.getCustomName() == null) return;

        String name = villager.getCustomName().getString();
        PlayerModelType arme = SKINS.get(name);
        if (arme == null) return; // andere Namen bleiben normale Villager
        if (!(cir.getReturnValue() instanceof LivingEntityRenderState alt)) return;

        AvatarRenderState neu = new AvatarRenderState();
        kopiere(alt, neu);

        String datei = name.toLowerCase(Locale.ROOT);
        neu.skin = PlayerSkin.insecure(
                new ClientAsset.ResourceTexture(
                        Identifier.fromNamespaceAndPath("villagerskins", "skins/" + datei)),
                null, null, arme);

        if (neu.isBaby) {
            neu.isBaby = false;
            neu.scale *= 0.5F;
        }
        cir.setReturnValue(neu);
    }

    // Uebernimmt Position, Drehung, Laufanimation, Licht, Namensschild usw.
    private static void kopiere(LivingEntityRenderState von, LivingEntityRenderState nach) {
        for (Class<?> c = LivingEntityRenderState.class; c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || Modifier.isFinal(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    f.set(nach, f.get(von));
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
    }
}
