package com.arcana;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Arcana.ID)
public final class ArcanaEvents {

    @SubscribeEvent
    public static void onStart(ServerStartedEvent e) {
        if (ArcanaConfig.KEEP_INVENTORY.get()) {
            e.getServer().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, e.getServer());
        }
    }

    private static boolean isOwner(ServerPlayer p) {
        String configured = ArcanaConfig.OWNER_UUID.get().trim();
        if (!configured.isEmpty()) return configured.equalsIgnoreCase(p.getStringUUID());
        return p.server.isSingleplayerOwner(p.getGameProfile());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ArcanaData data = ArcanaData.get(p.server);
        if (data.find(p.getUUID()) == null && isOwner(p)) {
            data.assign(p.getUUID(), Grimoire.DEMONIO);
            give(p);
            p.sendSystemMessage(Component.literal("El Grimorio del Demonio te ha reconocido."));
        }
        markDemon(p);
    }

    /** Actualiza también los grimorios creados con la versión 0.1.0. */
    private static void markDemon(ServerPlayer p) {
        ArcanaData.Profile profile = ArcanaData.get(p.server).find(p.getUUID());
        if (profile == null || profile.grimoire != Grimoire.DEMONIO) return;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Arcana.GRIMOIRE.get())) s.getOrCreateTag().putBoolean("demon", true);
        }
    }

    private static int select(ServerPlayer p, int spell) {
        ArcanaData.Profile profile = ArcanaData.get(p.server).find(p.getUUID());
        ItemStack stack = p.getMainHandItem().is(Arcana.GRIMOIRE.get()) ? p.getMainHandItem() : p.getOffhandItem();
        if (profile == null || !stack.is(Arcana.GRIMOIRE.get())) return 0;
        if (profile.level < DemonSpells.LEVELS[spell]) {
            p.sendSystemMessage(Component.literal("Necesitas nivel " + DemonSpells.LEVELS[spell] + "."));
            return 0;
        }
        stack.getOrCreateTag().putInt("spell", spell);
        p.sendSystemMessage(Component.literal("Hechizo elegido: " + DemonSpells.NAMES[spell]));
        return 1;
    }

    private static int setLevel(ServerPlayer p, int level) {
        ArcanaData data = ArcanaData.get(p.server);
        ArcanaData.Profile profile = data.find(p.getUUID());
        if (profile == null) return 0;
        profile.level = level;
        profile.xp = 0;
        data.setDirty();
        showStatus(p);
        return 1;
    }

    private static void give(ServerPlayer p) {
        ItemStack stack = GrimoireItem.boundTo(p);
        ArcanaData.Profile profile = ArcanaData.get(p.server).find(p.getUUID());
        if (profile != null && profile.grimoire == Grimoire.DEMONIO) stack.getOrCreateTag().putBoolean("demon", true);
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    public static void showStatus(ServerPlayer p) {
        ArcanaData.Profile profile = ArcanaData.get(p.server).find(p.getUUID());
        if (profile == null) {
            p.sendSystemMessage(Component.literal("Aún no tienes grimorio. Usa /arcana ceremonia"));
            return;
        }
        String xp = profile.level == ArcanaData.MAX_LEVEL ? "máximo" : profile.xp + "/" + profile.xpToNext();
        p.sendSystemMessage(Component.literal("Grimorio: " + profile.grimoire.displayName()
                + " | Nivel " + profile.level + " | XP " + xp
                + " | Espacios de hechizo " + profile.unlockedSpells() + "/5"));
    }

    private static int ceremony(ServerPlayer p) {
        ArcanaData data = ArcanaData.get(p.server);
        if (data.find(p.getUUID()) != null) {
            p.sendSystemMessage(Component.literal(
                    "Ya tienes grimorio, así que no se repite la ceremonia. Para verla usa /arcana ceremonia prueba"));
            showStatus(p);
            return 0;
        }
        Grimoire g = draw(p);
        data.assign(p.getUUID(), g);
        give(p);
        celebrate(p, g);
        p.sendSystemMessage(Component.literal("Has recibido el grimorio de " + g.displayName() + "."));
        return 1;
    }

    /** DEMONIO es el último valor y queda fuera del sorteo. */
    private static Grimoire draw(ServerPlayer p) {
        return Grimoire.values()[p.getRandom().nextInt(Grimoire.values().length - 1)];
    }

    private static void celebrate(ServerPlayer p, Grimoire g) {
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Ceremonia del Grimorio")));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(g.displayName())));
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 80; i++) {
            double angle = i * Math.PI / 10;
            level.sendParticles(ParticleTypes.END_ROD, p.getX() + Math.cos(angle) * 1.5,
                    p.getY() + i * 0.03, p.getZ() + Math.sin(angle) * 1.5, 2, 0.05, 0.05, 0.05, 0.01);
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
    }

    /** Muestra la ceremonia sin cambiar el grimorio ni el progreso. */
    private static int preview(ServerPlayer p) {
        Grimoire g = draw(p);
        celebrate(p, g);
        p.sendSystemMessage(Component.literal("Prueba: habría salido " + g.displayName() + ". No cambia tu grimorio."));
        return 1;
    }

    private static int recover(ServerPlayer p) {
        if (ArcanaData.get(p.server).find(p.getUUID()) == null
                || p.getInventory().hasAnyOf(java.util.Set.of(Arcana.GRIMOIRE.get()))) return 0;
        give(p);
        return 1;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("arcana")
                .then(Commands.literal("ceremonia")
                        .executes(c -> ceremony(c.getSource().getPlayerOrException()))
                        .then(Commands.literal("prueba")
                                .executes(c -> preview(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("recuperar").executes(c -> recover(c.getSource().getPlayerOrException())))
                .then(Commands.literal("seleccionar")
                        .then(Commands.argument("hechizo", IntegerArgumentType.integer(0, 4))
                                .executes(c -> select(c.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(c, "hechizo")))))
                .then(Commands.literal("nivel")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("valor", IntegerArgumentType.integer(1, ArcanaData.MAX_LEVEL))
                                .executes(c -> setLevel(c.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(c, "valor")))))
                .then(Commands.literal("info").executes(c -> {
                    showStatus(c.getSource().getPlayerOrException());
                    return 1;
                })));
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !(e.getEntity() instanceof Enemy)) return;
        ArcanaData data = ArcanaData.get(p.server);
        ArcanaData.Profile profile = data.find(p.getUUID());
        if (profile == null || profile.level >= ArcanaData.MAX_LEVEL) return;
        if (data.addXp(profile, Math.max(5, (int) e.getEntity().getMaxHealth())) > 0) {
            p.sendSystemMessage(Component.literal("Tu grimorio subió al nivel " + profile.level + "."));
        }
    }
}
