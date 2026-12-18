package dev.codeonigiri.botany_oritech;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import rearth.oritech.block.entity.addons.AddonBlockEntity;

@Mod(BotanyOritech.ID)
public final class BotanyOritech {
    public static final String ID = "botany_oritech";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);

    static final Supplier<Block> CONVERTER = BLOCKS.register("mana_converter", ConversionBlock::new);
    static final Supplier<Block> INFUSER = BLOCKS.register("mana_infuser", ConversionBlock::new);
    static final Supplier<BlockEntityType<AddonBlockEntity>> ADDON_ENTITY = ENTITIES.register("addon",
            () -> BlockEntityType.Builder.of(BotanyAddonBlock::createEntity, BLOCKS.getEntries().stream()
                    .map(Supplier::get).filter(BotanyAddonBlock.class::isInstance).toArray(Block[]::new)).build(null));
    static final Supplier<BlockEntityType<ConversionBlockEntity>> CONVERSION_ENTITY = ENTITIES.register("conversion",
            () -> BlockEntityType.Builder.of(ConversionBlockEntity::new, CONVERTER.get(), INFUSER.get()).build(null));
    static final Supplier<MenuType<InfuserMenu>> INFUSER_MENU = MENUS.register("mana_infuser",
            () -> new MenuType<>((id, inventory) -> new InfuserMenu(id, null), FeatureFlags.DEFAULT_FLAGS));

    public BotanyOritech(IEventBus bus, ModContainer context) {
        for (int tier = 1; tier <= 4; tier++) {
            int level = tier;
            BLOCKS.register("botany_addon_" + tier, () -> new BotanyAddonBlock(level));
        }
        ITEMS.register("uninfused_botany_addon", () -> new Item(new Item.Properties()));
        for (var block : BLOCKS.getEntries()) {
            ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
        }
        bus.addListener(ConversionBlockEntity::registerCapabilities);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(this::creativeTab);
        context.registerConfig(ModConfig.Type.SERVER, ConversionConfig.SPEC);
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ITEMS.getEntries().forEach(item -> event.accept(item.get()));
    }
}
