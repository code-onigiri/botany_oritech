package dev.codeonigiri.botany_oritech;

import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import rearth.oritech.block.entity.addons.AddonBlockEntity;

@Mod(BotanyOritech.ID)
public final class BotanyOritech {
    public static final String ID = "botany_oritech";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);

    static final RegistryObject<Block> CONVERTER = BLOCKS.register("mana_converter", ConversionBlock::new);
    static final RegistryObject<Block> INFUSER = BLOCKS.register("mana_infuser", ConversionBlock::new);
    // Oritech's ADDON_ENTITY accepts only its own fixed list of blocks.
    static final RegistryObject<BlockEntityType<AddonBlockEntity>> ADDON_ENTITY = ENTITIES.register("addon",
            () -> BlockEntityType.Builder.of(BotanyAddonBlock::createEntity, BLOCKS.getEntries().stream()
                    .map(RegistryObject::get).filter(BotanyAddonBlock.class::isInstance).toArray(Block[]::new)).build(null));
    static final RegistryObject<BlockEntityType<ConversionBlockEntity>> CONVERSION_ENTITY = ENTITIES.register("conversion",
            () -> BlockEntityType.Builder.of(ConversionBlockEntity::new, CONVERTER.get(), INFUSER.get()).build(null));
    static final RegistryObject<MenuType<InfuserMenu>> INFUSER_MENU = MENUS.register("mana_infuser",
            () -> new MenuType<>((id, inventory) -> new InfuserMenu(id, null), FeatureFlags.DEFAULT_FLAGS));

    public BotanyOritech(FMLJavaModLoadingContext context) {
        for (int tier = 1; tier <= 4; tier++) {
            int level = tier;
            BLOCKS.register("botany_addon_" + tier, () -> new BotanyAddonBlock(level));
        }
        ITEMS.register("uninfused_botany_addon", () -> new Item(new Item.Properties()));
        for (var block : BLOCKS.getEntries()) {
            ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
        }
        var bus = context.getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(this::creativeTab);
        context.registerConfig(ModConfig.Type.SERVER, ConversionConfig.SPEC);
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ITEMS.getEntries().forEach(event::accept);
    }
}
