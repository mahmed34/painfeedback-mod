package com.painfeedback.menu;

import com.painfeedback.ModRegistry;
import com.painfeedback.block.HealingAltarBlockEntity;
import com.painfeedback.common.Deprivation;
import com.painfeedback.common.PainApi;
import com.painfeedback.common.Rituals;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

public class AltarMenu extends AbstractContainerMenu {
    public static final int IMG_W = 348;
    public static final int IMG_H = 228;
    public static final int ALTAR_X = 10, ALTAR_Y = 186;
    public static final int INV_X = 176, INV_Y = 148, HOTBAR_Y = 206;
    private static final int ALTAR_SLOTS = HealingAltarBlockEntity.SLOTS;

    private final IItemHandler handler;
    private final ContainerData data;
    private final ContainerLevelAccess access;
    @Nullable private final HealingAltarBlockEntity altar;

    /** Client constructor. */
    public AltarMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, new ItemStackHandler(ALTAR_SLOTS) {
            @Override public boolean isItemValid(int slot, ItemStack stack) { return Rituals.isAnyMaterial(stack); }
        }, new SimpleContainerData(3), null, ContainerLevelAccess.NULL);
        buf.readBlockPos();
    }

    /** Server constructor. */
    public AltarMenu(int id, Inventory inv, HealingAltarBlockEntity be) {
        this(id, inv, be.getItems(), be.data, be, ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()));
    }

    private AltarMenu(int id, Inventory inv, IItemHandler handler, ContainerData data,
                      @Nullable HealingAltarBlockEntity altar, ContainerLevelAccess access) {
        super(ModRegistry.ALTAR_MENU.get(), id);
        this.handler = handler;
        this.data = data;
        this.altar = altar;
        this.access = access;

        for (int i = 0; i < ALTAR_SLOTS; i++) addSlot(new SlotItemHandler(handler, i, ALTAR_X + i * 18, ALTAR_Y));
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new PlayerSlot(inv, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new PlayerSlot(inv, col, INV_X + col * 18, HOTBAR_Y));
        addDataSlots(data);
    }

    public IItemHandler getHandler() { return handler; }
    public int getRitual() { return data.get(0); }
    public int getProgress() { return data.get(1); }
    public int getTotal() { return Math.max(1, data.get(2)); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= Deprivation.values().length) return false;
        if (altar != null && player instanceof ServerPlayer sp) {
            altar.tryStartRitual(sp, Deprivation.values()[id]);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < ALTAR_SLOTS) {
            if (PainApi.has(player, Deprivation.INVENTORY)) {
                // Sealed inventory: shift-click throws the offering back into the world instead.
                if (!player.level().isClientSide) player.drop(stack.copy(), false);
                slot.set(ItemStack.EMPTY);
                return ItemStack.EMPTY;
            }
            if (!moveItemStackTo(stack, ALTAR_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, ALTAR_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModRegistry.ALTAR.get());
    }

    /** Player inventory slot that disappears and refuses interaction while the inventory is lost. */
    private static class PlayerSlot extends Slot {
        PlayerSlot(Inventory inv, int index, int x, int y) { super(inv, index, x, y); }

        private boolean sealed() { return PainApi.has(((Inventory) container).player, Deprivation.INVENTORY); }

        @Override public boolean mayPickup(Player player) { return !sealed(); }
        @Override public boolean mayPlace(ItemStack stack) { return !sealed(); }
        @Override public boolean isActive() { return !sealed(); }
    }
}
