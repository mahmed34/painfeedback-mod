package com.painfeedback;

import com.painfeedback.block.HealingAltarBlock;
import com.painfeedback.block.HealingAltarBlockEntity;
import com.painfeedback.menu.AltarMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, PainFeedbackMod.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, PainFeedbackMod.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, PainFeedbackMod.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, PainFeedbackMod.MODID);

    public static final RegistryObject<Block> ALTAR = BLOCKS.register("healing_altar", () ->
            new HealingAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.5F, 1200.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> 7)
                    .noOcclusion()));

    public static final RegistryObject<Item> ALTAR_ITEM = ITEMS.register("healing_altar", () ->
            new BlockItem(ALTAR.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<HealingAltarBlockEntity>> ALTAR_BE = BLOCK_ENTITIES.register("healing_altar", () ->
            BlockEntityType.Builder.of(HealingAltarBlockEntity::new, ALTAR.get()).build(null));

    public static final RegistryObject<MenuType<AltarMenu>> ALTAR_MENU = MENUS.register("healing_altar", () ->
            IForgeMenuType.create(AltarMenu::new));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private ModRegistry() {}
}
