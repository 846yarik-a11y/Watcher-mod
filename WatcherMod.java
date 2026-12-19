package com.watcher;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod(WatcherMod.MODID)
public class WatcherMod {
    public static final String MODID = "watcher";
    /** Natural spawn: checked once per second per player at night / in the dark. 1-in-N. 420 ~ every 7 min. */
    public static final int SPAWN_CHANCE = 420;

    public WatcherMod(IEventBus bus) {
        ModRegistry.ENTITIES.register(bus);
        ModRegistry.ITEMS.register(bus);
        ModRegistry.SOUNDS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::tab);
        NeoForge.EVENT_BUS.addListener(this::playerTick);
        NeoForge.EVENT_BUS.addListener(this::commands);
    }

    private void attributes(EntityAttributeCreationEvent e) {
        e.put(ModRegistry.WATCHER.get(), WatcherEntity.attrs().build());
        e.put(ModRegistry.HAND.get(), HandEntity.attrs().build());
    }

    private void tab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(ModRegistry.EGG.get());
    }

    private void playerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0 || p.isSpectator()) return;
        ServerLevel l = p.serverLevel();
        if (l.dimension() != Level.OVERWORLD) return;
        if (!(l.isNight() || l.getMaxLocalRawBrightness(p.blockPosition()) < 7)) return;
        if (p.getRandom().nextInt(SPAWN_CHANCE) != 0) return;
        if (!l.getEntitiesOfClass(WatcherEntity.class, p.getBoundingBox().inflate(150)).isEmpty()) return;
        WatcherEntity.spawnFor(p, 0);
    }

    /** /watcher        -> random encounter on yourself
     *  /watcher <1-3>  -> 1 = behind your back, 2 = black hands, 3 = stalker */
    private void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("watcher").requires(s -> s.hasPermission(2))
            .executes(c -> { WatcherEntity.spawnFor(c.getSource().getPlayerOrException(), 0); return 1; })
            .then(Commands.argument("mode", IntegerArgumentType.integer(1, 3)).executes(c -> {
                WatcherEntity.spawnFor(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "mode"));
                return 1;
            })));
    }
}
