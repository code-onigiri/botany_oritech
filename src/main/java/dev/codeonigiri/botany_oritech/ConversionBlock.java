package dev.codeonigiri.botany_oritech;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class ConversionBlock extends BaseEntityBlock {
    private static final MapCodec<ConversionBlock> CODEC = simpleCodec(ConversionBlock::new);

    ConversionBlock() {
        this(Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion());
    }

    private ConversionBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ConversionBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConversionBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, BotanyOritech.CONVERSION_ENTITY.get(), ConversionBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ConversionBlockEntity machine) {
            if (state.is(BotanyOritech.INFUSER.get())) {
                player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new InfuserMenu(id, machine),
                        Component.translatable("menu.botany_oritech.mana_infuser")));
            } else {
                player.displayClientMessage(Component.translatable("gui.botany_oritech.stored", machine.mana(), machine.energy()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
