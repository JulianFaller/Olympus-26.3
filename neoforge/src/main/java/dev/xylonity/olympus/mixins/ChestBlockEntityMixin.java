package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.common.event.PersonalChest;
import dev.xylonity.olympus.common.event.DungeonLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestBlockEntity.class)
public abstract class ChestBlockEntityMixin extends RandomizableContainerBlockEntity {
    protected ChestBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void unpackLootTable(Player player) {
        // Hoppers, comparators and block removal must not create a shared roll.
        if (!PersonalChest.matches((ChestBlockEntity) (Object) this)) super.unpackLootTable(player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !PersonalChest.matches((ChestBlockEntity) (Object) this) && super.canPlaceItem(slot, stack);
    }

    @Inject(method = "getDefaultName", at = @At("HEAD"), cancellable = true)
    private void olympus$lootTitle(CallbackInfoReturnable<Component> result) {
        if (PersonalChest.matches((ChestBlockEntity) (Object) this)) {
            result.setReturnValue(Component.translatable("container.olympus.personal_loot"));
        }
    }

    @Inject(method = "createMenu", at = @At("HEAD"), cancellable = true)
    private void olympus$personalLoot(int id, Inventory inventory, CallbackInfoReturnable<AbstractContainerMenu> result) {
        var chest = (ChestBlockEntity) (Object) this;
        if (PersonalChest.matches(chest)) {
            if (!(inventory.player instanceof ServerPlayer player) || player.isSpectator()) {
                result.setReturnValue(null);
                return;
            }
            // Generated before dungeon locks were added.
            var site = DungeonLoot.at(player.level(), chest.getBlockPos());
            result.setReturnValue(site == null ? new PersonalChest(id, player, chest)
                    : PersonalChest.open(id, player, chest, site));
        }
    }
}
