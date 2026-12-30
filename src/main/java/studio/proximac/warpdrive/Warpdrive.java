package studio.proximac.warpdrive;

import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import studio.proximac.warpdrive.content.ArmillaryBlock;
import studio.proximac.warpdrive.content.ArmillaryBlockEntity;
import studio.proximac.warpdrive.content.NavigationConsoleBlock;

@Mod(Warpdrive.ID)
public final class Warpdrive {
    public static final String ID = "warpdrive";
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);

    public static final DeferredHolder<Block, ArmillaryBlock> ARMILLARY =
            BLOCKS.register("armillary", () -> new ArmillaryBlock(
                    Block.Properties.ofFullCopy(Blocks.POLISHED_ANDESITE).noOcclusion()));
    public static final DeferredHolder<Item, BlockItem> ARMILLARY_ITEM =
            ITEMS.register("armillary", () -> new BlockItem(ARMILLARY.get(), new Item.Properties()));
    public static final DeferredHolder<Block, NavigationConsoleBlock> NAVIGATION_CONSOLE =
            BLOCKS.register("navigation_console", () -> new NavigationConsoleBlock(
                    Block.Properties.ofFullCopy(Blocks.POLISHED_DEEPSLATE).noOcclusion()));
    public static final DeferredHolder<Item, BlockItem> NAVIGATION_CONSOLE_ITEM =
            ITEMS.register("navigation_console", () -> new BlockItem(NAVIGATION_CONSOLE.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArmillaryBlockEntity>> ARMILLARY_ENTITY =
            ENTITIES.register("armillary", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ArmillaryBlockEntity(Warpdrive.ARMILLARY_ENTITY.get(), pos, state), ARMILLARY.get()).build(null));

    public Warpdrive(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(this::setup);
        modBus.addListener(this::creativeTab);
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ARMILLARY_ITEM.get());
            event.accept(NAVIGATION_CONSOLE_ITEM.get());
        }
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> BlockStressValues.IMPACTS.register(ARMILLARY.get(), () -> 8));
    }
}
