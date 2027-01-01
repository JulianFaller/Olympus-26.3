package dev.xylonity.olympus.client;

import dev.xylonity.olympus.Olympus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

enum HudLayout {
    GIFT("gift", 36, 20),
    ULTIMATE("ultimate", 36, 20),
    RELIC_1("relic_1", 36, 20),
    RELIC_2("relic_2", 36, 20),
    RELIC_3("relic_3", 36, 20),
    SUMMONS("summons", 140, 12),
    CHARGE("charge", 120, 18),
    HEAT("heat", 140, 39),
    QUEST("quest", 174, 28);

    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("olympus-hud.properties");
    private static final Properties settings = new Properties();
    enum Profile {
        DAILY("daily"), PVP("pvp"), EXPLORATION("exploration");

        final String id;

        Profile(String id) {
            this.id = id;
        }

        // Existing unprefixed settings belong to the everyday layout.
        String key(String name) {
            return this == DAILY ? name : id + "." + name;
        }
    }

    static Profile profile = Profile.DAILY;
    final String id;
    final int width;
    final int height;
    private double x = -1;
    private double y = -1;
    int percent = 100;
    int opacity = 75;
    boolean visible = true;
    boolean dynamic;

    boolean shown(boolean active) {
        return visible && (!dynamic || active);
    }
    static boolean snap = true;
    static boolean shake = true;
    static boolean hadesFilter = true;
    static boolean stunFilter = true;
    static boolean showCompleted = true;
    static boolean readySound;

    HudLayout(String id, int width, int height) {
        this.id = id;
        this.width = width;
        this.height = height;
    }

    static {
        if (Files.isRegularFile(FILE)) {
            try (var input = Files.newInputStream(FILE)) {
                settings.load(input);
                ClientPreferences.load(settings);
                shake = enabled(settings, "shake");
                hadesFilter = enabled(settings, "hadesFilter");
                stunFilter = enabled(settings, "stunFilter");
                showCompleted = enabled(settings, "showCompleted");
                for (var candidate : Profile.values()) {
                    if (candidate.id.equals(settings.getProperty("profile"))) profile = candidate;
                }
                loadProfile();
            } catch (IOException | IllegalArgumentException error) {
                Olympus.LOGGER.warn("Could not read Olympus HUD layout", error);
            }
        }
    }

    private static void loadProfile() {
        snap = enabled(settings, profile.key("snap"));
        readySound = Boolean.parseBoolean(settings.getProperty(profile.key("readySound")));
        for (var part : values()) part.load();
    }

    static void switchProfile(Profile next) {
        if (next == profile) return;
        storeProfile();
        profile = next;
        loadProfile();
        AscentHud.clearReadySound();
        save();
    }

    private static boolean enabled(Properties settings, String key) {
        return !"false".equalsIgnoreCase(settings.getProperty(key));
    }

    int background() {
        return (Math.round(255 * opacity / 100f) << 24) | 0x10192b;
    }

    private int abilitySlot() {
        return switch (this) {
            case GIFT -> 0;
            case ULTIMATE -> 1;
            case RELIC_1 -> 2;
            case RELIC_2 -> 3;
            case RELIC_3 -> 4;
            default -> -1;
        };
    }

    private void load() {
        reset();
        String prefix = profile.key(id + ".");
        boolean hasOwn = settings.containsKey(prefix + "x")
                || settings.containsKey(prefix + "visible")
                || settings.containsKey(prefix + "scale");
        String legacy = profile.key("abilities.");
        boolean migrate = !hasOwn && (abilitySlot() >= 0 || this == SUMMONS)
                && (settings.containsKey(legacy + "x")
                || settings.containsKey(legacy + "visible")
                || settings.containsKey(legacy + "scale"));
        String source = migrate ? legacy : prefix;
        try {
            double left = Double.parseDouble(settings.getProperty(source + "x", "-1"));
            double top = Double.parseDouble(settings.getProperty(source + "y", "-1"));
            percent = Math.clamp(Integer.parseInt(settings.getProperty(source + "scale", "100")), 50, 200);
            opacity = Math.clamp(Integer.parseInt(settings.getProperty(source + "opacity", "75")), 0, 100);
            visible = enabled(settings, source + "visible");
            dynamic = Boolean.parseBoolean(settings.getProperty(source + "dynamic"));
            if (left >= 0 && left <= 1 && top >= 0 && top <= 1) {
                if (migrate) {
                    int slot = abilitySlot();
                    x = slot >= 0 ? Math.clamp(left + (2 - slot) * 0.08, 0, 1) : left;
                    y = this == SUMMONS ? Math.clamp(top - 0.05, 0, 1) : top;
                } else {
                    x = left;
                    y = top;
                }
            }
        } catch (NumberFormatException ignored) {
            reset();
        }
    }

    private static void storeProfile() {
        settings.setProperty(profile.key("snap"), Boolean.toString(snap));
        settings.setProperty(profile.key("readySound"), Boolean.toString(readySound));
        for (var part : values()) {
            String prefix = profile.key(part.id + ".");
            settings.setProperty(prefix + "visible", Boolean.toString(part.visible));
            settings.setProperty(prefix + "dynamic", Boolean.toString(part.dynamic));
            settings.setProperty(prefix + "opacity", Integer.toString(part.opacity));
            settings.setProperty(prefix + "x", Double.toString(part.x));
            settings.setProperty(prefix + "y", Double.toString(part.y));
            settings.setProperty(prefix + "scale", Integer.toString(part.percent));
        }
    }

    static void save() {
        ClientPreferences.save(settings);
        storeProfile();
        settings.setProperty("profile", profile.id);
        settings.setProperty("shake", Boolean.toString(shake));
        settings.setProperty("hadesFilter", Boolean.toString(hadesFilter));
        settings.setProperty("stunFilter", Boolean.toString(stunFilter));
        settings.setProperty("showCompleted", Boolean.toString(showCompleted));
        try (var output = Files.newOutputStream(FILE)) {
            settings.store(output, "Olympus HUD");
        } catch (IOException error) {
            Olympus.LOGGER.warn("Could not save Olympus HUD layout", error);
        }
    }

    void reset() {
        x = y = -1;
        percent = 100;
        opacity = 75;
        visible = true;
        dynamic = false;
    }

    // Fractions of the free space keep edge-aligned panels visible across GUI scale changes.
    void move(int screenWidth, int screenHeight, double left, double top) {
        var box = preview(screenWidth, screenHeight);
        x = Math.clamp(left / Math.max(1, screenWidth - box.width), 0, 1);
        y = Math.clamp(top / Math.max(1, screenHeight - box.height), 0, 1);
    }

    Box preview(int screenWidth, int screenHeight) {
        return bounds(screenWidth, screenHeight, height, abilitySlot() >= 0 || this == SUMMONS);
    }

    Box bounds(int screenWidth, int screenHeight, int contentHeight, boolean offset) {
        float scale = Math.min(percent / 100f, Math.min((float) screenWidth / width, (float) screenHeight / contentHeight));
        int w = Math.round(width * scale);
        int h = Math.round(contentHeight * scale);
        int slot = abilitySlot();
        int left = switch (this) {
            case QUEST -> screenWidth - w - 5;
            case HEAT, CHARGE -> (screenWidth - w) / 2;
            case SUMMONS -> screenWidth / 2 + 90 - w;
            default -> screenWidth / 2 + 90 - w - slot * Math.round(38 * scale);
        };
        int barBottom = offset && HEAT.x < 0 ? HEAT.preview(screenWidth, screenHeight).y() - 3 : screenHeight - 82;
        int top = switch (this) {
            case QUEST -> offset ? 58 : 37;
            case HEAT -> screenHeight - 87 - h;
            case CHARGE -> screenHeight / 2 + 28;
            case SUMMONS -> barBottom - Math.round(22 * scale) - h;
            default -> barBottom - h;
        };
        if (x >= 0) {
            left = (int) Math.round(x * (screenWidth - w));
            top = (int) Math.round(y * (screenHeight - h));
        }
        return new Box(Math.clamp(left, 0, screenWidth - w), Math.clamp(top, 0, screenHeight - h), w, h, scale);
    }

    record Box(int x, int y, int width, int height, float scale) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + width && my >= y && my < y + height;
        }

        void begin(GuiGraphicsExtractor graphics) {
            graphics.pose().pushMatrix().translate(x, y).scale(scale);
        }

        void end(GuiGraphicsExtractor graphics) {
            graphics.pose().popMatrix();
        }
    }
}
