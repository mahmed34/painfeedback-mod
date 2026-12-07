package com.painfeedback.block;

import com.painfeedback.ModRegistry;
import com.painfeedback.common.Deprivation;
import com.painfeedback.common.PainApi;
import com.painfeedback.common.Rituals;
import com.painfeedback.menu.AltarMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

public class HealingAltarBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public HealingAltarBlock(Properties props) { super(props); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new HealingAltarBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModRegistry.ALTAR_BE.get(), HealingAltarBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof HealingAltarBlockEntity altar) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);

        // Inventory-independent workaround #1: hand an offering straight from the hotbar to the altar.
        if (!held.isEmpty() && Rituals.isAnyMaterial(held)) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(altar.getItems(), held.copy(), false);
            if (rest.getCount() != held.getCount()) {
                if (!player.getAbilities().instabuild) player.setItemInHand(hand, rest);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
                sp.displayClientMessage(Component.translatable("painfeedback.altar.offered"), true);
            } else {
                sp.displayClientMessage(Component.translatable("painfeedback.altar.full"), true);
            }
            return InteractionResult.CONSUME;
        }

        // Inventory-independent workaround #2: sneak + empty hands starts the first ritual that is possible.
        if (player.isShiftKeyDown() && held.isEmpty()) {
            for (Deprivation d : Deprivation.values()) {
                if (PainApi.has(sp, d) && Rituals.has(altar.getItems(), d)) {
                    altar.tryStartRitual(sp, d);
                    return InteractionResult.CONSUME;
                }
            }
            sp.displayClientMessage(Component.translatable("painfeedback.altar.nothing"), true);
            return InteractionResult.CONSUME;
        }

        NetworkHooks.openScreen(sp, new SimpleMenuProvider((id, inv, p) -> new AltarMenu(id, inv, altar),
                Component.translatable("block.painfeedback.healing_altar")), pos);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HealingAltarBlockEntity altar) {
            for (int i = 0; i < altar.getItems().getSlots(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), altar.getItems().getStackInSlot(i));
            }
            altar.refundRitual();
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.8, pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                    0.0, 0.02, 0.0);
        }
    }
}
