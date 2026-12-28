package dev.xylonity.olympus.common.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

public final class HopliteCaptainEntity extends CursedHopliteEntity {
    public HopliteCaptainEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 11)
                .add(Attributes.ATTACK_KNOCKBACK, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.65);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }
}
