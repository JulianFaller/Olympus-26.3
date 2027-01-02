package dev.xylonity.olympus.common.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.Locale;

public final class TimeBridgeBlock extends Block {
    public enum Inlay implements StringRepresentable {
        PLAIN, ZEUS, POSEIDON, HADES, ARES;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Inlay> INLAY = EnumProperty.create("inlay", Inlay.class);

    public TimeBridgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(INLAY, Inlay.PLAIN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(INLAY);
    }
}
