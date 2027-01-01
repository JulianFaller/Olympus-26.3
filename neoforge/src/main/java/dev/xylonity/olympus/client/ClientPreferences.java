package dev.xylonity.olympus.client;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.registry.OlympusParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;

/** Local preferences shared by all three HUD layouts. */
public final class ClientPreferences {
    static int particles = 100;
    static int abilities = 100;
    static int warnings = 100;
    static boolean toggleFlight;
    static boolean questMessages = true;
    static boolean bank;
    static boolean damageNumbers;
    static boolean reducedLightning;
    static int palette;

    static void load(Properties settings) {
        particles = percent(settings, "particles");
        abilities = percent(settings, "abilityVolume");
        warnings = percent(settings, "warningVolume");
        toggleFlight = Boolean.parseBoolean(settings.getProperty("toggleFlight"));
        questMessages = Boolean.parseBoolean(settings.getProperty("questMessages", "true"));
        bank = Boolean.parseBoolean(settings.getProperty("bank"));
        damageNumbers = Boolean.parseBoolean(settings.getProperty("damageNumbers"));
        reducedLightning = Boolean.parseBoolean(settings.getProperty("reducedLightning"));
        palette = switch (settings.getProperty("palette", "0")) {
            case "1" -> 1;
            case "2" -> 2;
            default -> 0;
        };
    }

    private static int percent(Properties settings, String key) {
        return switch (settings.getProperty(key, "100")) {
            case "0" -> 0;
            case "25" -> 25;
            case "50" -> 50;
            case "75" -> 75;
            default -> 100;
        };
    }

    static void save(Properties settings) {
        settings.setProperty("particles", Integer.toString(particles));
        settings.setProperty("abilityVolume", Integer.toString(abilities));
        settings.setProperty("warningVolume", Integer.toString(warnings));
        settings.setProperty("toggleFlight", Boolean.toString(toggleFlight));
        settings.setProperty("questMessages", Boolean.toString(questMessages));
        settings.setProperty("bank", Boolean.toString(bank));
        settings.setProperty("damageNumbers", Boolean.toString(damageNumbers));
        settings.setProperty("reducedLightning", Boolean.toString(reducedLightning));
        settings.setProperty("palette", Integer.toString(palette));
    }

    public static boolean reducedLightning() {
        return reducedLightning;
    }

    static boolean emit() {
        return particles == 100 || particles > 0 && ThreadLocalRandom.current().nextInt(100) < particles;
    }

    public static boolean allowParticle(ParticleOptions options) {
        if (particles == 100 && !reducedLightning) return true;
        var type = options.getType();
        if (reducedLightning && type == OlympusParticles.LIGHTNING_SPARKS.get()) return false;
        var id = BuiltInRegistries.PARTICLE_TYPE.getKey(type);
        return id == null || !Olympus.MOD_ID.equals(id.getNamespace()) || emit();
    }

    public static float volume(Identifier id, float original) {
        if (!Olympus.MOD_ID.equals(id.getNamespace())) return original;
        String path = id.getPath();
        if (path.startsWith("warning_")) return original * (warnings / 100f);
        if (path.startsWith("harpy")) return original;
        return original * (abilities / 100f);
    }

    static int accent(int normal) {
        return switch (palette) {
            case 1 -> 0xff63ddff;
            case 2 -> 0xffffdf54;
            default -> 0xff000000 | normal;
        };
    }

    static int safe() {
        return palette == 0 ? 0xff98f3b7 : 0xff60dfff;
    }

    static int danger() {
        return switch (palette) {
            case 1 -> 0xffff9145;
            case 2 -> 0xffff76c9;
            default -> 0xffff5555;
        };
    }
}
