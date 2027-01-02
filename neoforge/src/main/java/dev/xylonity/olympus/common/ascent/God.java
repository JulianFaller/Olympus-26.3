package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import static dev.xylonity.olympus.registry.OlympusItems.*;

public enum God {
    ZEUS(List.of(BRACERS_OF_ZEUS, EAGLE_EYE_OF_ZEUS, THUNDERBOLT), List.of(
            new Trial("craft", "bow", 1),
            new Trial("offer", "feather", 8),
            new Trial("height", "120", 1),
            new Trial("craft", "lightning_rod", 1),
            new Trial("kill", "skeleton", 6),
            new Trial("offer", "gold_ingot", 8),
            new Trial("height", "190", 1),
            new Trial("kill", "olympus:harpy", 3),
            new Trial("offer", "amethyst_shard", 12),
            new Trial("kill", "phantom", 2),
            new Trial("offer", "olympus:parthenon_key", 1),
            new Trial("kill", "olympus:elite_harpy", 1),
            new Trial("craft", "firework_rocket", 1),
            new Trial("height", "250", 1),
            new Trial("kill", "ghast", 3))),
    POSEIDON(List.of(POSEIDON_CROWN, POSEIDON_TRIDENT), List.of(
            new Trial("craft", "fishing_rod", 1),
            new Trial("offer", "cod", 4),
            new Trial("water", "deep", 1),
            new Trial("kill", "drowned", 6),
            new Trial("offer", "kelp", 24),
            new Trial("kill", "olympus:siren", 2),
            new Trial("offer", "nautilus_shell", 2),
            new Trial("kill", "guardian", 6),
            new Trial("kill", "elder_guardian", 1),
            new Trial("craft", "sea_lantern", 1),
            new Trial("offer", "sponge", 1),
            new Trial("kill", "olympus:hydra", 1),
            new Trial("explore", "shipwreck", 1),
            new Trial("offer", "heart_of_the_sea", 1),
            new Trial("craft", "conduit", 1))),
    HADES(List.of(AMULET_OF_HADES, HELMET_OF_HADES, HADES_BIDENT), List.of(
            new Trial("kill", "zombie", 8),
            new Trial("offer", "bone", 12),
            new Trial("depth", "-20", 1),
            new Trial("craft", "flint_and_steel", 1),
            new Trial("kill", "skeleton", 10),
            new Trial("offer", "obsidian", 6),
            new Trial("visit", "nether", 1),
            new Trial("craft", "soul_lantern", 1),
            new Trial("kill", "blaze", 6),
            new Trial("offer", "soul_sand", 16),
            new Trial("kill", "wither_skeleton", 12),
            new Trial("kill", "wither", 1),
            new Trial("bident", "monster", 12),
            new Trial("offer", "ghast_tear", 3),
            new Trial("craft", "beacon", 1))),
    ARES(List.of(SPEAR_OF_ARES, ARES_SHIELD, ARES_HELMET), List.of(
            new Trial("craft", "shield", 1),
            new Trial("melee", "monster", 10),
            new Trial("offer", "iron_ingot", 12),
            new Trial("kill", "olympus:cursed_hoplite", 6),
            new Trial("craft", "iron_chestplate", 1),
            new Trial("kill", "olympus:hoplite_captain", 1),
            new Trial("spear", "monster", 12),
            new Trial("offer", "gold_block", 1),
            new Trial("kill", "olympus:minotaur", 1),
            new Trial("block", "hit", 8),
            new Trial("kill", "ravager", 1),
            new Trial("kill", "olympus:medusa", 1),
            new Trial("craft", "anvil", 1),
            new Trial("kill", "olympus:hoplite_captain", 2),
            new Trial("spear", "monster", 30)));

    public record Trial(String kind, String target, int total) {
        public boolean implemented() {
            return !kind.equals("pending");
        }
    }

    public static final int ASCENT = 15;
    public static final int STEPS = 30;

    public String trialId(int step) {
        return AfterHoursTrials.id(this, step);
    }

    public final List<Supplier<? extends Item>> relics;
    public final List<Trial> trials;

    God(List<Supplier<? extends Item>> relics, List<Trial> trials) {
        this.relics = relics;
        this.trials = AfterHoursTrials.extend(this, trials);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int color() {
        return switch (this) {
            case ZEUS -> 0xF1CC7D;
            case POSEIDON -> 0x5CE4DE;
            case HADES -> 0xCC98FF;
            case ARES -> 0xFF5858;
        };
    }

    public Component label() {
        return Component.translatable("ascent." + id());
    }

    public DivineArmor armor(int chapter) {
        return switch (this) {
            case ZEUS -> switch (chapter) {
                case 6 -> ZEUS_BOOTS.get();
                case 7 -> ZEUS_LEGGINGS.get();
                case 8 -> ZEUS_CHESTPLATE.get();
                case 9 -> ZEUS_DIVINE_HELMET.get();
                default -> throw new IllegalArgumentException("Armor chapter " + chapter);
            };
            case POSEIDON -> switch (chapter) {
                case 6 -> POSEIDON_BOOTS.get();
                case 7 -> POSEIDON_LEGGINGS.get();
                case 8 -> POSEIDON_CHESTPLATE.get();
                case 9 -> POSEIDON_DIVINE_HELMET.get();
                default -> throw new IllegalArgumentException("Armor chapter " + chapter);
            };
            case HADES -> switch (chapter) {
                case 6 -> HADES_BOOTS.get();
                case 7 -> HADES_LEGGINGS.get();
                case 8 -> HADES_CHESTPLATE.get();
                case 9 -> HADES_DIVINE_HELMET.get();
                default -> throw new IllegalArgumentException("Armor chapter " + chapter);
            };
            case ARES -> switch (chapter) {
                case 6 -> ARES_BOOTS.get();
                case 7 -> ARES_LEGGINGS.get();
                case 8 -> ARES_CHESTPLATE.get();
                case 9 -> ARES_DIVINE_HELMET.get();
                default -> throw new IllegalArgumentException("Armor chapter " + chapter);
            };
        };
    }

    public ItemStack rewardStack(int chapter) {
        if (chapter >= 5 && chapter <= 8) return armor(chapter + 1).getDefaultInstance();
        if (chapter <= 0 || chapter >= 4) return ItemStack.EMPTY;
        if (this == POSEIDON && chapter == 3) return Items.TRIDENT.getDefaultInstance();
        return relics.get(chapter - 1).get().getDefaultInstance();
    }

    public Component reward(int chapter) {
        if (chapter >= 9) return Component.translatable("ascent.pending");
        if (this == ZEUS && chapter == 4) {
            var config = OlympusConfig.INSTANCE;
            return Component.translatable("ascent.zeus.ultimate", config.zeusStormRadius.get(), config.zeusStormSeconds.get());
        }
        if (chapter == 0 || chapter == 4) return Component.translatable("ascent." + id() + (chapter == 0 ? ".gift" : ".ultimate"));
        return rewardStack(chapter).getHoverName();
    }
}
