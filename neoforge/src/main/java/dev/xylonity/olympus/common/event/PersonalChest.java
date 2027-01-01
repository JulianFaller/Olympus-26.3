package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jspecify.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class PersonalChest extends ChestMenu {
    private final SimpleContainer rewards;
    private @Nullable CompoundTag dungeonClaim;

    public static boolean matches(ChestBlockEntity chest) {
        var table = chest.getLootTable();
        return table != null && table.identifier().getNamespace().equals(Olympus.MOD_ID)
                && table.identifier().getPath().startsWith("chests/");
    }

    public PersonalChest(int id, ServerPlayer player, ChestBlockEntity chest) {
        // ChestMenu builds its slots in super(). Keep the physical chest for vanilla lid and range checks.
        this.rewards = contents(player, chest.getBlockPos(), chest.getLootTable(), chest.getLootTableSeed(),
                chest.getPersistentData(), "olympus:loot/" + player.getStringUUID(), chest::setChanged);
        super(MenuType.GENERIC_9x3, id, player.getInventory(), chest, 3);
    }

    public static @Nullable AbstractContainerMenu open(int id, ServerPlayer player, BlockPos pos, DungeonLoot.Site site) {
        var claim = DungeonLoot.claim(player, site, pos);
        if (claim == null) return null;
        var level = player.level();
        String key = Long.toString(pos.asLong());
        var rewards = contents(player, pos, site.table(), level.getRandom().nextLong(), claim, key, () -> DungeonLoot.changed(level));
        var menu = new PersonalChest(id, player, rewards);
        menu.dungeonClaim = claim;
        return menu;
    }

    public static @Nullable AbstractContainerMenu open(int id, ServerPlayer player, ChestBlockEntity chest, DungeonLoot.Site site) {
        var pos = chest.getBlockPos();
        var claim = DungeonLoot.claim(player, site, pos);
        if (claim == null) return null;
        var level = player.level();
        var rewards = contents(player, pos, site.table(), chest.getLootTableSeed(),
                claim, Long.toString(pos.asLong()), () -> DungeonLoot.changed(level));
        var menu = new PersonalChest(id, player, chest, rewards);
        menu.dungeonClaim = claim;
        return menu;
    }

    private PersonalChest(int id, ServerPlayer player, ChestBlockEntity chest, SimpleContainer rewards) {
        this.rewards = rewards;
        super(MenuType.GENERIC_9x3, id, player.getInventory(), chest, 3);
    }

    private PersonalChest(int id, ServerPlayer player, SimpleContainer rewards) {
        this.rewards = rewards;
        super(MenuType.GENERIC_9x3, id, player.getInventory(), rewards, 3);
    }

    private static SimpleContainer contents(ServerPlayer player, BlockPos pos, ResourceKey<LootTable> table,
                                            long tableSeed, CompoundTag data, String key, Runnable changed) {
        ServerLevel level = player.level();
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var inventory = new SimpleContainer(27) {
            private final net.minecraft.world.level.block.Block block = level.getBlockState(pos).getBlock();

            @Override
            public boolean stillValid(Player viewer) {
                return viewer.level() == level && level.getBlockState(pos).is(block)
                        && viewer.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
            }

            boolean ready;

            @Override
            public void setChanged() {
                super.setChanged();
                if (!ready) return;
                // Keep the empty list as a completed claim.
                data.store(key, ItemContainerContents.CODEC, ops, ItemContainerContents.fromItems(getItems()));
                changed.run();
            }
        };
        boolean fresh = !data.contains(key);
        if (fresh) {
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withParameter(LootContextParams.THIS_ENTITY, player)
                    .withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
            long seed = tableSeed ^ player.getUUID().getMostSignificantBits()
                    ^ player.getUUID().getLeastSignificantBits() ^ pos.asLong();
            level.getServer().reloadableRegistries().getLootTable(table).fill(inventory, params, seed);
        } else {
            data.read(key, ItemContainerContents.CODEC, ops).ifPresent(items -> items.copyInto(inventory.getItems()));
        }
        inventory.ready = true;
        if (fresh) {
            inventory.setChanged();
            CriteriaTriggers.GENERATE_LOOT.trigger(player, table);
        }
        return inventory;
    }

    @Override
    public boolean stillValid(Player player) {
        return (dungeonClaim == null || dungeonClaim.contains("open")) && super.stillValid(player);
    }

    @Override
    protected Slot addSlot(Slot slot) {
        if (slot.container instanceof ChestBlockEntity || slot.container == rewards) {
            slot = new Slot(rewards, slot.getContainerSlot(), slot.x, slot.y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            };
        }
        return super.addSlot(slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return index < rewards.getContainerSize() ? super.quickMoveStack(player, index) : ItemStack.EMPTY;
    }
}
