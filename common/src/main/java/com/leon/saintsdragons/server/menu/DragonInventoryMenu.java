package com.leon.saintsdragons.server.menu;

import com.leon.saintsdragons.common.registry.ModMenus;
import com.leon.saintsdragons.server.entity.base.DragonEntity;
import com.leon.saintsdragons.server.entity.dragons.util.DragonAdvancements;
import com.leon.saintsdragons.server.entity.interfaces.DragonArmorCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonBannerCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonChestCarrier;
import com.leon.saintsdragons.server.entity.interfaces.DragonSaddleCarrier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Items;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;

public class DragonInventoryMenu extends AbstractContainerMenu {
    private static final int SADDLE_SLOT_INDEX = 0;
    private static final int CHEST_SLOT_INDEX = 1;
    private static final int ARMOR_SLOT_INDEX = 2;
    private static final int ATTACHMENT_CONTAINER_SLOT = 0;
    private static final int SADDLE_DATA_INDEX = 0;
    private static final int CHEST_DATA_INDEX = 1;
    private static final int CARGO_SIZE_DATA_INDEX = 2;
    private static final int CAPABILITIES_DATA_INDEX = 3;
    private static final int ENTITY_ID_LOW_DATA_INDEX = 4;
    private static final int ENTITY_ID_HIGH_DATA_INDEX = 5;
    private static final int DATA_COUNT = 6;
    private static final int SADDLE_CAPABILITY = 1;
    private static final int CHEST_CAPABILITY = 2;
    private static final int ARMOR_CAPABILITY = 4;
    private static final int BANNER_CAPABILITY = 8;
    private static final int BANNER_SLOT_INDEX = 3;
    private static final int CARGO_SLOT_START = BANNER_SLOT_INDEX + 1;
    public static final int OPEN_BANNER = 0;
    public static final int CLOSE_BANNER = 1;
    private boolean bannerOpen;
    public static final int SADDLE_SLOT_Y = 18;
    public static final int CHEST_SLOT_Y = 36;
    private static final int ARMOR_SLOT_Y = 54;
    private static final int CARGO_COLUMNS = 5;
    private static final int CARGO_ROWS = 3;
    private static final int CARGO_SLOT_COUNT = CARGO_COLUMNS * CARGO_ROWS;
    private static final int CARGO_SLOT_END = CARGO_SLOT_START + CARGO_SLOT_COUNT;
    private static final int PLAYER_INV_START = CARGO_SLOT_END;
    private static final int PLAYER_INV_END = PLAYER_INV_START + 27;
    private static final int HOTBAR_START = PLAYER_INV_END;
    private static final int HOTBAR_END = HOTBAR_START + 9;

    private final Container cargoInventory;
    private final Container saddleSlotInventory;
    private final Container chestSlotInventory;
    private final ContainerData data;
    private final Player viewer;
    @Nullable
    private final DragonSaddleCarrier saddleCarrier;
    @Nullable
    private final DragonChestCarrier chestCarrier;
    @Nullable
    private final DragonEntity carrierEntity;

    public DragonInventoryMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, null);
    }

    public DragonInventoryMenu(int containerId, Inventory playerInventory, @Nullable DragonEntity carrierEntity) {
        super(ModMenus.DRAGON_INVENTORY.get(), containerId);
        this.viewer = playerInventory.player;
        this.carrierEntity = carrierEntity;
        this.saddleCarrier = carrierEntity instanceof DragonSaddleCarrier saddle ? saddle : null;
        this.chestCarrier = carrierEntity instanceof DragonChestCarrier chest ? chest : null;
        DragonArmorCarrier armorCarrier = carrierEntity instanceof DragonArmorCarrier armor ? armor : null;
        DragonBannerCarrier bannerCarrier = carrierEntity instanceof DragonBannerCarrier banner ? banner : null;
        this.cargoInventory = chestCarrier != null ? chestCarrier.getAttachedChestInventory()
                : new SimpleContainer(carrierEntity == null ? CARGO_SLOT_COUNT : 0);
        this.data = new SimpleContainerData(DATA_COUNT);
        if (carrierEntity != null) {
            int capabilities = (saddleCarrier != null ? SADDLE_CAPABILITY : 0)
                    | (chestCarrier != null ? CHEST_CAPABILITY : 0) | (armorCarrier != null ? ARMOR_CAPABILITY : 0)
                    | (bannerCarrier != null ? BANNER_CAPABILITY : 0);
            this.data.set(CAPABILITIES_DATA_INDEX, capabilities);
            this.data.set(CARGO_SIZE_DATA_INDEX, cargoInventory.getContainerSize());
            this.data.set(ENTITY_ID_LOW_DATA_INDEX, carrierEntity.getId() & 0xffff);
            this.data.set(ENTITY_ID_HIGH_DATA_INDEX, carrierEntity.getId() >>> 16);
        }
        this.saddleSlotInventory = new SimpleContainer(1);
        this.chestSlotInventory = new SimpleContainer(1);
        this.cargoInventory.startOpen(playerInventory.player);
        addDataSlots(data);
        readAttachments();

        this.addSlot(new DragonEquipmentAttachmentSlot(
                this.saddleSlotInventory,
                ATTACHMENT_CONTAINER_SLOT,
                8,
                SADDLE_SLOT_Y,
                this::hasSaddleSlot,
                this::hasSaddleInstalled,
                () -> !hasSaddleInstalled(),
                this::canRemoveSaddle,
                stack -> stack.is(Items.SADDLE),
                this::installSaddle,
                (player, stack) -> removeSaddle(),
                this::syncEquipmentIndicators
        ));

        this.addSlot(new DragonEquipmentAttachmentSlot(
                this.chestSlotInventory,
                ATTACHMENT_CONTAINER_SLOT,
                8,
                CHEST_SLOT_Y,
                this::hasChestSlot,
                this::hasChestInstalled,
                this::canInstallChest,
                player -> true,
                stack -> stack.is(Items.CHEST),
                this::installChest,
                (player, stack) -> removeChest(),
                this::syncEquipmentIndicators
        ));

        Container armorInventory = armorCarrier != null ? armorCarrier.getDragonArmorInventory() : new SimpleContainer(1);
        this.addSlot(new ArmorSlot(armorInventory, armorSlotY()));
        this.addSlot(new BannerSlot(bannerCarrier == null ? new SimpleContainer(1) : bannerCarrier.getDragonBannerInventory()));

        // Keep network slot IDs stable; smaller inventories get inaccessible empty placeholders.
        Container unusedSlots = new SimpleContainer(CARGO_SLOT_COUNT);
        for (int row = 0; row < CARGO_ROWS; row++) {
            for (int col = 0; col < CARGO_COLUMNS; col++) {
                int slotIndex = col + row * CARGO_COLUMNS;
                int x = 80 + col * 18;
                int y = 18 + row * 18;
                Container slots = slotIndex < cargoInventory.getContainerSize() ? this.cargoInventory : unusedSlots;
                this.addSlot(new CargoSlot(slots, slotIndex, x, y));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    @Nullable
    public DragonEntity getDragon() {
        if (carrierEntity != null) return carrierEntity;
        int id = (data.get(ENTITY_ID_HIGH_DATA_INDEX) << 16) | (data.get(ENTITY_ID_LOW_DATA_INDEX) & 0xffff);
        Entity entity = viewer.level().getEntity(id);
        return entity instanceof DragonEntity dragon ? dragon : null;
    }

    public boolean hasSaddleSlot() {
        return (data.get(CAPABILITIES_DATA_INDEX) & SADDLE_CAPABILITY) != 0;
    }

    public boolean hasChestSlot() {
        return (data.get(CAPABILITIES_DATA_INDEX) & CHEST_CAPABILITY) != 0;
    }

    public boolean hasArmorSlot() {
        return (data.get(CAPABILITIES_DATA_INDEX) & ARMOR_CAPABILITY) != 0;
    }

    public boolean hasBannerSlot() {
        return (data.get(CAPABILITIES_DATA_INDEX) & BANNER_CAPABILITY) != 0;
    }

    public boolean isBannerOpen() {
        return hasBannerSlot() && bannerOpen;
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int button) {
        if (!hasBannerSlot() || (button != OPEN_BANNER && button != CLOSE_BANNER)) return false;
        bannerOpen = button == OPEN_BANNER;
        return true;
    }

    private int armorSlotY() {
        return hasChestSlot() ? ARMOR_SLOT_Y : CHEST_SLOT_Y;
    }

    public int getArmorSlotY() {
        return slots.get(ARMOR_SLOT_INDEX).y;
    }

    public boolean hasSaddleInstalled() {
        return this.data.get(SADDLE_DATA_INDEX) != 0;
    }

    public boolean hasChestInstalled() {
        return this.data.get(CHEST_DATA_INDEX) != 0;
    }

    public int getChestColumns() {
        return CARGO_COLUMNS;
    }

    public int getChestRows() {
        return (this.data.get(CARGO_SIZE_DATA_INDEX) + CARGO_COLUMNS - 1) / CARGO_COLUMNS;
    }

    @Override
    public void setData(int id, int data) {
        super.setData(id, data);
        if (id == CAPABILITIES_DATA_INDEX && getArmorSlotY() != armorSlotY()) {
            Slot previous = slots.get(ARMOR_SLOT_INDEX);
            Slot armorSlot = new ArmorSlot(previous.container, armorSlotY());
            armorSlot.index = previous.index;
            slots.set(ARMOR_SLOT_INDEX, armorSlot);
        }
        if (id == SADDLE_DATA_INDEX || id == CHEST_DATA_INDEX) {
            syncEquipmentIndicators();
        }
    }

    @Override
    public void broadcastChanges() {
        if (carrierEntity != null) readAttachments();
        super.broadcastChanges();
    }

    private void readAttachments() {
        data.set(SADDLE_DATA_INDEX, saddleCarrier != null && saddleCarrier.hasSaddle() ? 1 : 0);
        data.set(CHEST_DATA_INDEX, chestCarrier != null && chestCarrier.hasAttachedChest() ? 1 : 0);
        syncEquipmentIndicators();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (this.carrierEntity == null) {
            return true;
        }
        return carrierEntity.isAlive() && carrierEntity.distanceToSqr(player) < 64.0D
                && (carrierEntity.isOwnedBy(player) || !carrierEntity.isTame() && player.isCreative()
                && player.getVehicle() == carrierEntity);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            original = stack.copy();

            if (index == SADDLE_SLOT_INDEX) {
                if (!quickMoveAttachedSaddleToPlayer(player)) {
                    return ItemStack.EMPTY;
                }
            } else if (index == CHEST_SLOT_INDEX) {
                if (!quickMoveAttachedChestToPlayer()) {
                    return ItemStack.EMPTY;
                }
            } else if (index < CARGO_SLOT_END) {
                if (!slot.mayPickup(player) || !this.moveItemStackTo(stack, PLAYER_INV_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (hasSaddleSlot() && !hasSaddleInstalled() && stack.is(Items.SADDLE)) {
                    if (!quickMovePlayerSaddleIntoAttachment(stack)) {
                        return ItemStack.EMPTY;
                    }
                } else if (canInstallChest() && stack.is(Items.CHEST)) {
                    if (!quickMovePlayerChestIntoAttachment(stack)) {
                        return ItemStack.EMPTY;
                    }
                } else if (slots.get(ARMOR_SLOT_INDEX).mayPlace(stack) && !slots.get(ARMOR_SLOT_INDEX).hasItem()) {
                    if (!this.moveItemStackTo(stack, ARMOR_SLOT_INDEX, ARMOR_SLOT_INDEX + 1, false)) return ItemStack.EMPTY;
                } else if (slots.get(BANNER_SLOT_INDEX).mayPlace(stack) && !slots.get(BANNER_SLOT_INDEX).hasItem()) {
                    slots.get(BANNER_SLOT_INDEX).set(stack.split(1));
                } else if (hasChestInstalled()) {
                    if (!this.moveItemStackTo(stack, CARGO_SLOT_START,
                            CARGO_SLOT_START + this.data.get(CARGO_SIZE_DATA_INDEX), false)) {
                        if (index < PLAYER_INV_END) {
                            if (!this.moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                                return ItemStack.EMPTY;
                            }
                        } else if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, false)) {
                            return ItemStack.EMPTY;
                        }
                    }
                } else if (index < PLAYER_INV_END) {
                    if (!this.moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(stack, PLAYER_INV_START, PLAYER_INV_END, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return original;
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        this.cargoInventory.stopOpen(player);
    }

    private void syncEquipmentIndicators() {
        if (hasSaddleInstalled()) {
            this.saddleSlotInventory.setItem(ATTACHMENT_CONTAINER_SLOT, new ItemStack(Items.SADDLE));
        } else {
            this.saddleSlotInventory.setItem(ATTACHMENT_CONTAINER_SLOT, ItemStack.EMPTY);
        }
        if (hasChestInstalled()) {
            this.chestSlotInventory.setItem(ATTACHMENT_CONTAINER_SLOT, new ItemStack(Items.CHEST));
        } else {
            this.chestSlotInventory.setItem(ATTACHMENT_CONTAINER_SLOT, ItemStack.EMPTY);
        }
    }

    private boolean canInstallChest() {
        return hasChestSlot() && (!hasSaddleSlot() || hasSaddleInstalled()) && !hasChestInstalled();
    }

    private boolean canRemoveSaddle(Player player) {
        if (!hasChestInstalled()) {
            return !(getDragon() instanceof DragonSaddleCarrier carrier) || carrier.canRemoveSaddle();
        }
        if (player instanceof ServerPlayer serverPlayer && this.carrierEntity != null) {
            serverPlayer.displayClientMessage(
                    Component.translatable("entity.saintsdragons.all.remove_chest_before_saddle", this.carrierEntity.getName()),
                    true
            );
        }
        return false;
    }

    private void installSaddle() {
        if (this.saddleCarrier == null || this.saddleCarrier.hasSaddle()) {
            return;
        }
        this.saddleCarrier.setSaddle(true);
        DragonAdvancements.SADDLE_UP.award(viewer);
        this.data.set(SADDLE_DATA_INDEX, 1);
        if (this.carrierEntity != null) {
            this.carrierEntity.playSound(SoundEvents.HORSE_SADDLE, 1.0F, 1.0F);
        }
        syncEquipmentIndicators();
    }

    private void removeSaddle() {
        if (this.saddleCarrier == null || !this.saddleCarrier.canRemoveSaddle()) {
            return;
        }
        this.saddleCarrier.setSaddle(false);
        this.data.set(SADDLE_DATA_INDEX, 0);
        syncEquipmentIndicators();
    }

    private void installChest() {
        if (this.chestCarrier == null || !this.chestCarrier.canAttachChest()) {
            return;
        }
        this.chestCarrier.setAttachedChest(true);
        DragonAdvancements.PACK_ANIMAL.award(viewer);
        this.data.set(CHEST_DATA_INDEX, 1);
        if (this.carrierEntity != null) {
            this.carrierEntity.playSound(SoundEvents.DONKEY_CHEST, 1.0F, 1.0F);
        }
        syncEquipmentIndicators();
    }

    private void removeChest() {
        if (this.chestCarrier == null || !this.chestCarrier.hasAttachedChest()) {
            return;
        }
        this.chestCarrier.removeAttachedChestAndDropContents();
        this.data.set(CHEST_DATA_INDEX, 0);
        syncEquipmentIndicators();
    }

    private boolean quickMovePlayerChestIntoAttachment(ItemStack stack) {
        if (this.chestCarrier == null || !canInstallChest() || !stack.is(Items.CHEST)) {
            return false;
        }
        installChest();
        if (!hasChestInstalled()) {
            return false;
        }
        stack.shrink(1);
        return true;
    }

    private boolean quickMovePlayerSaddleIntoAttachment(ItemStack stack) {
        if (this.saddleCarrier == null || hasSaddleInstalled() || !stack.is(Items.SADDLE)) {
            return false;
        }
        installSaddle();
        if (!hasSaddleInstalled()) {
            return false;
        }
        stack.shrink(1);
        return true;
    }

    private boolean quickMoveAttachedSaddleToPlayer(Player player) {
        if (this.saddleCarrier == null || !hasSaddleInstalled() || !canRemoveSaddle(player)) {
            return false;
        }
        ItemStack saddle = new ItemStack(Items.SADDLE);
        if (!this.moveItemStackTo(saddle, PLAYER_INV_START, HOTBAR_END, true)) {
            return false;
        }
        removeSaddle();
        return true;
    }

    private boolean quickMoveAttachedChestToPlayer() {
        if (this.chestCarrier == null || !hasChestInstalled()) {
            return false;
        }
        ItemStack chest = new ItemStack(Items.CHEST);
        if (!this.moveItemStackTo(chest, PLAYER_INV_START, HOTBAR_END, true)) {
            return false;
        }
        removeChest();
        return true;
    }

    private final class ArmorSlot extends Slot {
        private ArmorSlot(Container inventory, int y) {
            super(inventory, 0, 8, y);
        }

        @Override
        public boolean isActive() {
            return hasArmorSlot();
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return isActive() && getDragon() instanceof DragonArmorCarrier carrier && carrier.canEquipDragonArmor(stack);
        }

        @Override
        public void set(@NotNull ItemStack stack) {
            super.set(stack);
            if (viewer instanceof ServerPlayer && !stack.isEmpty() && mayPlace(stack)) {
                DragonAdvancements.BARDING_UP.award(viewer);
            }
        }

        @Override
        public boolean mayPickup(Player player) {
            return isActive();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private final class BannerSlot extends Slot {
        private BannerSlot(Container inventory) {
            super(inventory, 0, 184, 8);
        }

        @Override
        public boolean isActive() {
            return isBannerOpen();
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return isActive() && stack.getItem() instanceof BannerItem;
        }

        @Override
        public void set(@NotNull ItemStack stack) {
            boolean equipped = viewer instanceof ServerPlayer && carrierEntity != null
                    && mayPlace(stack) && !ItemStack.matches(getItem(), stack);
            super.set(stack);
            if (equipped) {
                carrierEntity.playSound(SoundEvents.UI_LOOM_TAKE_RESULT, 1.0F, 1.0F);
            }
        }

        @Override
        public boolean mayPickup(@NotNull Player player) {
            return isActive();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private final class CargoSlot extends Slot {
        private final int cargoIndex;

        private CargoSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.cargoIndex = index;
        }

        @Override
        public boolean isActive() {
            return hasChestInstalled() && cargoIndex < data.get(CARGO_SIZE_DATA_INDEX);
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return isActive();
        }

        @Override
        public boolean mayPickup(Player player) {
            return isActive();
        }
    }

}
