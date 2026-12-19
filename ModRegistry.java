package com.watcher;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, WatcherMod.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(WatcherMod.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, WatcherMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<WatcherEntity>> WATCHER = ENTITIES.register("watcher",
        () -> EntityType.Builder.of(WatcherEntity::new, MobCategory.MONSTER)
            .sized(0.8f, 4.0f).eyeHeight(3.7f).clientTrackingRange(10).fireImmune().build("watcher"));

    public static final DeferredHolder<EntityType<?>, EntityType<HandEntity>> HAND = ENTITIES.register("hand",
        () -> EntityType.Builder.of(HandEntity::new, MobCategory.MONSTER)
            .sized(1.0f, 3.2f).clientTrackingRange(8).fireImmune().build("hand"));

    public static final DeferredItem<DeferredSpawnEggItem> EGG = ITEMS.register("watcher_spawn_egg",
        () -> new DeferredSpawnEggItem(WATCHER, 0x000000, 0xFFFFFF, new Item.Properties()));

    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC = sound("music");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCREAM = sound("scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHISPER = sound("whisper");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String n) {
        return SOUNDS.register(n, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(WatcherMod.MODID, n)));
    }
}
