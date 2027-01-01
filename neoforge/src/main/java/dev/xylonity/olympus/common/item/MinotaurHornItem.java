package dev.xylonity.olympus.common.item;

import dev.xylonity.olympus.registry.OlympusEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class MinotaurHornItem extends Item {
    public MinotaurHornItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!player.getOffhandItem().is(Items.GOLDEN_APPLE)) {
            player.sendOverlayMessage(Component.translatable("olympus.horn.apple"));
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            var pos = player.blockPosition().relative(player.getDirection(), 3);
            var type = OlympusEntities.PEGASUS.get();
            if (!level.getWorldBorder().isWithinBounds(pos) || !level.isEmptyBlock(pos)
                    || !level.noCollision(type.getDimensions().makeBoundingBox(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos)))
                    || !level.getBlockState(pos.below()).isSolid()
                    || type.spawn(server, pos, EntitySpawnReason.MOB_SUMMONED) == null) {
                player.sendOverlayMessage(Component.translatable("olympus.horn.space"));
                return InteractionResult.FAIL;
            }
            player.getItemInHand(hand).consume(1, player);
            player.getOffhandItem().consume(1, player);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), OlympusSounds.HORN.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
