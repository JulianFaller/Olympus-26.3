package dev.xylonity.olympus.test;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.God;
import dev.xylonity.olympus.common.block.LockedChestBlock;
import dev.xylonity.olympus.common.event.DungeonLoot;
import dev.xylonity.olympus.common.event.PersonalChest;
import dev.xylonity.olympus.common.ascent.Pantheon;
import dev.xylonity.olympus.common.tartaros.PortalTravel;
import dev.xylonity.olympus.common.tartaros.TartarosWorld;
import dev.xylonity.olympus.common.tartaros.TartarosCycle;
import dev.xylonity.olympus.common.tartaros.TrialGate;
import net.minecraft.network.chat.Component;
import dev.xylonity.olympus.client.AscentHud;
import dev.xylonity.olympus.client.ClientPreferences;
import dev.xylonity.olympus.client.FlightControl;
import dev.xylonity.olympus.network.payload.DamageNumberPayload;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.world.entity.player.Input;
import dev.xylonity.olympus.client.OlympusClientEvents;
import dev.xylonity.olympus.client.item.model.IcarusWingsModel;
import dev.xylonity.olympus.client.util.IcarusFlight;
import dev.xylonity.olympus.network.payload.*;
import dev.xylonity.olympus.registry.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import dev.xylonity.olympus.registry.OlympusBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.sdl.SDLVideo;
import top.theillusivec4.curios.api.CuriosApi;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Runs inside a real hidden SDL client, with no desktop input or computer-use tools. */
@EventBusSubscriber(modid = OlympusGameTests.MOD_ID, value = Dist.CLIENT)
public final class OlympusClientTests {
    private static final Identifier STUN = Olympus.of("lightning_stun");
    private static final List<String> CHECKS = new ArrayList<>();
    private static int ticks;
    private static volatile int titanId;
    private static volatile BlockPos treasure;
    private static int worldTicks;
    private static volatile int headTargetId;
    private static volatile int nearStormTarget;
    private static volatile int farStormTarget;
    private static int frames;
    private static int readyChimes;
    private static net.minecraft.nbt.CompoundTag savedHud;

    @SubscribeEvent
    public static void sound(net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) {
        if (Boolean.getBoolean("olympus.clientTest") && event.getOriginalSound().getIdentifier()
                .equals(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value().location())) readyChimes++;
    }

    private static int itemIndex;
    private static boolean finished;
    private static volatile boolean sceneReady;

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post event) {
        if (Boolean.getBoolean("olympus.clientTest") && Minecraft.getInstance().level != null) frames++;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("olympus.clientTest") || finished) return;
        Minecraft client = Minecraft.getInstance();
        client.options.pauseOnLostFocus = false;
        SDLVideo.SDL_HideWindow(client.getWindow().handle());
        if (++ticks > 6000) fail("Client did not finish within 6000 ticks");
        if (ticks % 200 == 0 && client.level == null) {
            Olympus.LOGGER.info("Client regression loading: screen={}", client.gui.screen() == null ? "none" : client.gui.screen().getClass().getSimpleName());
        }
        if (client.level == null || client.player == null || client.getSingleplayerServer() == null) return;
        worldTicks++;
        if (worldTicks == 10) {
            var rising = dev.xylonity.olympus.common.tartaros.TartarosCycle.phaseAt(0, 9900, 12000, 200);
            check(!dev.xylonity.olympus.client.TimeEffects.accepts(rising, client.level.dimension().identifier(), 9900)
                    && dev.xylonity.olympus.client.TimeEffects.accepts(rising, rising.dimension(), 9900)
                    && !dev.xylonity.olympus.client.TimeEffects.accepts(rising, rising.dimension(), 10200),
                    "Bridge rejects wrong dimension and expired phases");
            check(dev.xylonity.olympus.client.TimeEffects.drop(rising, 0, 0) > 0.99
                    && dev.xylonity.olympus.client.TimeEffects.drop(rising, 600, 0) == 0,
                    "Floating rubble aligns with the collision plane at the bell");

            checkOlympusKeys(client);
            check(client.getShaderManager().isPostEffectValid(STUN, LevelTargetBundle.MAIN_TARGETS), "Lightning post-effect definition loaded");
            check(client.getShaderManager().getPostChain(STUN, LevelTargetBundle.MAIN_TARGETS) != null, "Lightning post-effect compiled");
            var tab = OlympusCreativeModeTabs.OLYMPUS.get();
            tab.buildContents(new CreativeModeTab.ItemDisplayParameters(client.level.enabledFeatures(), false, client.level.registryAccess()));
            for (var entry : OlympusItems.ITEMS.getEntries()) {
                check(tab.getDisplayItems().stream().filter(stack -> stack.is(entry.get())).count() == 1,
                        "Creative tab must contain exactly one " + entry.getId());
                check(tab.contains(entry.get().getDefaultInstance()), "Creative search missing " + entry.getId());
                for (var context : List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
                    var state = new ItemStackRenderState();
                    client.getItemModelResolver().updateForLiving(state, new ItemStack(entry.get()), context, client.player);
                    check(!state.isEmpty(), "Item model " + entry.getId() + " / " + context);
                }
            }
            client.getSingleplayerServer().execute(() -> setupScene(client));
        }
        if (worldTicks > 30 && itemIndex < OlympusItems.ITEMS.getEntries().size() && (worldTicks - 31) % 3 == 0) {
            var entries = new ArrayList<>(OlympusItems.ITEMS.getEntries());
            var item = entries.get(itemIndex++).get();
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            });
        }
        if (worldTicks == 85) {
            check(client.gui.screen() instanceof dev.xylonity.olympus.client.AscentScreen
                    && !client.gui.screen().shouldCloseOnEsc(), "Mandatory god choice");
            var curios = CuriosApi.getCuriosInventory(client.player).orElseThrow();
            check(!curios.isEquipped(OlympusItems.HELMET_OF_HADES.get())
                    && !curios.isEquipped(OlympusItems.BRACERS_OF_ZEUS.get()), "Unbound curios safely unequipped");
            pressJournalButton(client, "ascent.guide");
            client.gui.screen().onClose();
            check(!client.gui.screen().shouldCloseOnEsc(), "Ability preview preserves mandatory choice");
            pressJournalButton(client, "ascent.roster");
            check(client.gui.screen().shouldCloseOnEsc(), "Roster can be closed before choosing");
            pressJournalButton(client, "olympus.arena.title");
            client.gui.screen().onClose();
            client.gui.screen().onClose();
            check(!client.gui.screen().shouldCloseOnEsc(), "Roster preserves mandatory choice");
            client.player.connection.sendCommand("olympus choose hades");
        }
        if (worldTicks == 110) {
            for (var option : dev.xylonity.olympus.common.ascent.God.values()) {
                for (var relic : option.relics) {
                    var stats = dev.xylonity.olympus.client.SetTooltip.stats(relic.get().getDefaultInstance());
                    check(stats != null && !stats.getString().contains("olympus.set.") && !stats.getString().contains("%s"),
                            "Relic comparison " + relic.get());
                }
                check(option.trials.size() == 30 && option.rewardStack(9).isEmpty(), "Locked chapters");
                for (var trial : option.trials) {
                    var hint = dev.xylonity.olympus.client.AscentScreen.trialHint(trial).getString();
                    check(!hint.isBlank() && !hint.contains("ascent.hint."), "Quest hint " + option + " " + trial.target());
                }
                for (int chapter = 0; chapter < 5; chapter++) {
                    var reward = option.rewardStack(chapter);
                    check(reward.isEmpty() == (chapter == 0 || chapter == 4)
                            && (reward.isEmpty() || reward.getHoverName().equals(option.reward(chapter))),
                            "Quest preview " + option + " " + chapter);
                    var text = dev.xylonity.olympus.client.AscentScreen.guideDescription(option, chapter);
                    int lines = client.font.split(text, 254).size();
                    check(!text.getString().contains("ascent.guide.") && !text.getString().contains("%s")
                            && lines > 0 && lines <= (chapter == 0 || chapter == 4 ? 4 : 5),
                            "Ability description fits " + option + " chapter " + (chapter + 1));
                }
            }
            pressJournalButton(client, "ascent.guide");
            pressJournalButton(client, "ascent.zeus");
            pressJournalButton(client, "ascent.guide.ultimate");
        }
        if (worldTicks == 117) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "journal.png",
                    client.gameRenderer.mainRenderTarget(), 1, ignored -> {});
            client.gui.screen().onClose();
        }
        if (worldTicks == 120) {
            check(client.gui.screen() instanceof dev.xylonity.olympus.client.AscentScreen
                    && client.gui.screen().shouldCloseOnEsc(), "Quest journal after choosing Hades");
            client.gui.screen().onClose();
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                player.getPersistentData().putInt("olympus:icarus_heat", 210);
                for (int i = 0; i < 9; i++) dev.xylonity.olympus.common.ascent.Trials.advance(player, true);
                for (var stack : player.getInventory().getNonEquipmentItems()) {
                    if (stack.is(OlympusItems.HELMET_OF_HADES.get()) && dev.xylonity.olympus.common.ascent.Relics.allowed(player, stack)) {
                        var helmet = stack.split(1);
                        helmet.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                        CuriosApi.getCuriosInventory(player).orElseThrow().setEquippedCurio("head", 0, helmet);
                        break;
                    }
                }
            });
        }
        if (worldTicks == 145) {
            var setTips = new java.util.ArrayList<net.minecraft.network.chat.Component>();
            dev.xylonity.olympus.client.SetTooltip.append(client.player, new ItemStack(OlympusItems.HADES_BIDENT.get()), setTips);
            check(setTips.isEmpty(), "Hide set details without Shift");
            dev.xylonity.olympus.client.SetTooltip.appendDetails(client.player, new ItemStack(OlympusItems.ICARUS_WINGS.get()), setTips);
            check(setTips.size() == 2 && setTips.getFirst().equals(net.minecraft.network.chat.Component
                    .translatable("olympus.set.active").withStyle(net.minecraft.ChatFormatting.GREEN)), "Hermes flight set active");
            setTips.clear();
            dev.xylonity.olympus.client.SetTooltip.appendDetails(client.player, new ItemStack(OlympusItems.ARES_HELMET.get()), setTips);
            check(setTips.stream().anyMatch(line -> line.getString().contains(OlympusItems.ARES_SHIELD.get()
                    .getDefaultInstance().getHoverName().getString())), "Incomplete Ares set names missing shield");
            var hud = client.player.getData(OlympusAttachments.ASCENT_STATUS);
            check(hud.getIntOr("step", 0) == 9 && hud.getBooleanOr("tracker", false), "HUD received Hades progress");
            check(hud.getStringOr("id_hades", "").equals(client.player.getStringUUID()), "Hades name color synced");
            check(dev.xylonity.olympus.common.event.ArtifactSets.heat(client.player.getItemBySlot(
                    net.minecraft.world.entity.EquipmentSlot.CHEST)) > 0, "Heat reached the client on the wing stack");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "quest-hud.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            client.player.connection.sendCommand("olympus");
        }
        if (worldTicks == 153) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "quest-bident.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            pressJournalButton(client, "ascent.offer");
            check(client.gui.screen() instanceof net.minecraft.client.gui.screens.ConfirmScreen, "Offering requires confirmation");
        }
        if (worldTicks == 156) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "offering.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            pressJournalButton(client, net.minecraft.network.chat.CommonComponents.GUI_NO);
            pressJournalButton(client, net.minecraft.network.chat.Component.literal("III"));
            pressJournalButton(client, "ascent.roster");
        }
        if (worldTicks == 159) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "gods.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            pressJournalButton(client, "gui.back");
            pressJournalButton(client, "ascent.open_only");
        }
        if (worldTicks == 162) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "quest-filter.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            pressJournalButton(client, "ascent.show_all");
        }
        if (worldTicks == 165) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "quest-journal.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            pressJournalButton(client, "ascent.recall");
            check(client.gui.screen() instanceof net.minecraft.client.gui.screens.ConfirmScreen, "Recall asks for confirmation");
            client.player.connection.sendCommand("olympus tracker");
        }
        if (worldTicks == 172) {
            pressJournalButton(client, "ascent.tracker.off");
        }
        if (worldTicks == 150) {
            var area = client.player.getBoundingBox().inflate(16);
            for (var type : List.of(OlympusEntities.CURSED_HOPLITE.get(), OlympusEntities.HOPLITE_CAPTAIN.get(),
                    OlympusEntities.HYDRA.get(), OlympusEntities.SIREN.get())) {
                check(!client.level.getEntities(client.player, area, e -> e.getType() == type).isEmpty(),
                        "Client received " + type);
            }
            check(!client.level.getEntitiesOfClass(dev.xylonity.olympus.common.entity.MedusaEntity.class, area).isEmpty(),
                    "Medusa reached the client");
            check(!client.level.getEntitiesOfClass(dev.xylonity.olympus.common.entity.GorgonSnakeEntity.class, area).isEmpty(),
                    "Gorgon snake reached the client");
        }
        if (worldTicks == 178) {
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                var warning = new net.minecraft.nbt.CompoundTag();
                warning.putString("god", "ZEUS");
                warning.putBoolean("unlocked", true);
                warning.putInt("step", 30);
                PacketDistributor.sendToPlayer(player, new dev.xylonity.olympus.common.ascent.AscentView(warning));
            });
        }
        if (worldTicks == 185) {
            check(client.gui.screen() instanceof dev.xylonity.olympus.client.AscentScreen, "Chapter X journal");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "after-hours-journal.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            client.gui.setScreen(null);
        }
        if (worldTicks == 195 || worldTicks == 235) {
            boolean sideView = worldTicks == 235;
            if (!sideView) {
                client.gui.hud.toggle();
                client.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
            }
            client.player.setYRot(180);
            client.player.setXRot(0);
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                PacketDistributor.sendToPlayer(player, new dev.xylonity.olympus.network.payload.TsunamiPayload(
                        sideView ? player.position().add(6, 0, -3.5) : player.position(),
                        sideView ? new Vec3(-0.8, 0, -0.6) : new Vec3(0, 0, -1), 14));
            });
        }
        if (worldTicks == 211 || worldTicks == 251) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, worldTicks == 211 ? "tsunami.png" : "tsunami-side.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 275) {
            client.gui.hud.toggle();
            client.options.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY);
            client.player.setYRot(0);
        }
        if (worldTicks == 280) {
            checkIcarusPoses();
            check(client.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(OlympusItems.ICARUS_WINGS.get()),
                    "Icarus wings synchronized for third-person rendering");
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (worldTicks == 285) {
            var key = java.util.Arrays.stream(client.options.keyMappings)
                    .filter(k -> k.getName().equals("key.olympus.hud_editor")).findFirst().orElseThrow();
            net.minecraft.client.KeyMapping.click(key.getKey());
        }
        if (worldTicks == 290) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "flight-preview.png",
                    client.gameRenderer.mainRenderTarget(), 1, ignored -> {});
            var editor = client.gui.screen();
            check(editor instanceof dev.xylonity.olympus.client.HudEditorScreen, "Right Shift opens the HUD editor");
            var daily = net.minecraft.network.chat.Component.translatable("olympus.hud.profile.daily");
            if (editor.children().stream().anyMatch(child -> child instanceof net.minecraft.client.gui.components.Button b
                    && b.active && b.getMessage().equals(daily))) {
                pressJournalButton(client, daily);
            }
            pressJournalButton(client, "olympus.hud.reset");
            var left = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
            double x = editor.width / 2.0, y = editor.height - 96;
            check(editor.mouseClicked(new MouseButtonEvent(x, y, left), false), "Select heat preview");
            check(editor.mouseDragged(new MouseButtonEvent(72, 92, left), 72 - x, 92 - y), "Drag heat preview");
            editor.mouseReleased(new MouseButtonEvent(72, 92, left));
            check(editor.mouseScrolled(100, 92, 0, 1), "Resize heat preview");
        }
        if (worldTicks == 293) {
            var state = new net.minecraft.nbt.CompoundTag();
            state.putInt("step", 15);
            check(!AscentHud.active(state, 100, false), "Dynamic HUD hidden at rest");
            state.putBoolean("combat", true);
            check(AscentHud.active(state, 100, false), "Combat activates dynamic HUD");
            state.remove("combat");
            check(AscentHud.active(state, 100, true), "Relic cooldown activates dynamic HUD");
            for (String power : List.of("gift", "ultimate")) {
                state.putLong(power, 101);
                check(AscentHud.active(state, 100, false) && !AscentHud.active(state, 101, false),
                        "Dynamic HUD follows " + power + " cooldown expiry");
                state.remove(power);
            }
            pressJournalButton(client, "olympus.hud.options");
            pressJournalButton(client, "olympus.hud.dynamic.off");
            pressJournalButton(client, "olympus.hud.category.gameplay");
            pressJournalButton(client, "olympus.hud.completed.on");
            pressJournalButton(client, "olympus.hud.completed.off");
            pressJournalButton(client, "olympus.hud.category.audio");
            readyChimes = 0;
            pressJournalButton(client, "olympus.hud.ready.off");
        }
        if (worldTicks == 295) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hud-audio.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            pressJournalButton(client, "olympus.hud.category.hud");
            pressJournalButton(client, "olympus.hud.visible.on");
            pressJournalButton(client, net.minecraft.network.chat.Component.translatable("olympus.hud.opacity", 75));
            pressJournalButton(client, "olympus.hud.snap.on");
        }
        if (worldTicks == 297) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hud-options.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            pressJournalButton(client, "gui.back");
            pressJournalButton(client, "olympus.hud.profile.pvp");
            pressJournalButton(client, "olympus.hud.reset");
            pressJournalButton(client, net.minecraft.network.chat.Component.literal("+"));
            pressJournalButton(client, "olympus.hud.profile.exploration");
            pressJournalButton(client, "olympus.hud.reset");
            pressJournalButton(client, net.minecraft.network.chat.Component.literal("−"));
            pressJournalButton(client, "olympus.hud.profile.pvp");
            pressJournalButton(client, net.minecraft.network.chat.Component.literal("+"));
            pressJournalButton(client, "olympus.hud.profile.daily");
        }
        if (worldTicks == 299) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hud-editor.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            client.gui.screen().keyPressed(new KeyEvent(InputConstants.KEY_RSHIFT, 0, 0));
            check(client.gui.screen() == null, "Right Shift closes the HUD editor");
            var layout = new java.util.Properties();
            try (var input = Files.newInputStream(client.gameDirectory.toPath().resolve("config/olympus-hud.properties"))) {
                layout.load(input);
                check("true".equals(layout.getProperty("showCompleted")), "Gameplay category retains journal task filter");
                check("daily".equals(layout.getProperty("profile")) && "120".equals(layout.getProperty("pvp.heat.scale"))
                        && "90".equals(layout.getProperty("exploration.heat.scale"))
                        && "-1.0".equals(layout.getProperty("pvp.heat.x"))
                        && "false".equals(layout.getProperty("exploration.readySound")),
                        "Switching profiles restores independent scale, default positions and sound");
                check("true".equals(layout.getProperty("readySound")), "Ready sound preference saved");
                check("true".equals(layout.getProperty("heat.dynamic")) && "false".equals(layout.getProperty("quest.dynamic"))
                        && "false".equals(layout.getProperty("gift.dynamic")) && "false".equals(layout.getProperty("ultimate.dynamic"))
                        && "false".equals(layout.getProperty("relic_1.dynamic")) && "false".equals(layout.getProperty("relic_2.dynamic"))
                        && "false".equals(layout.getProperty("relic_3.dynamic")) && "false".equals(layout.getProperty("summons.dynamic"))
                        && "false".equals(layout.getProperty("charge.dynamic")),
                        "Dynamic HUD stored independently per split panel");
                check("110".equals(layout.getProperty("heat.scale")) && "100".equals(layout.getProperty("quest.scale"))
                        && Double.parseDouble(layout.getProperty("heat.x")) == 0, "HUD snapped to left edge before scaling");
                check("false".equals(layout.getProperty("heat.visible")) && "true".equals(layout.getProperty("quest.visible"))
                        && "100".equals(layout.getProperty("heat.opacity")) && "false".equals(layout.getProperty("snap")),
                        "Independent HUD visibility, opacity and snapping persisted");
            } catch (java.io.IOException error) {
                throw new AssertionError(error);
            }
            check(readyChimes == 0, "Enabling ready sound does not announce idle abilities");
            savedHud = client.player.getData(OlympusAttachments.ASCENT_STATUS);
            var cooling = savedHud.copy();
            cooling.putInt("step", 15);
            cooling.putLong("gift", client.level.getGameTime() + 3);
            cooling.putLong("ultimate", client.level.getGameTime() + 3);
            client.player.setData(OlympusAttachments.ASCENT_STATUS, cooling);
            client.player.getCooldowns().addCooldown(OlympusItems.HELMET_OF_HADES.get().getDefaultInstance(), 6);
            long now = client.level.getGameTime();
            var helmet = AscentHud.cooldowns(client.player, God.HADES, false, now);
            check(helmet.size() == 1 && helmet.getFirst().slot() == 1, "Helmet keeps second slot when alone");
            client.player.getCooldowns().addCooldown(OlympusItems.AMULET_OF_HADES.get().getDefaultInstance(), 6);
            var pair = AscentHud.cooldowns(client.player, God.HADES, false, now);
            check(pair.size() == 2 && pair.getFirst().slot() == 0 && pair.getLast().slot() == 1,
                    "Amulet and helmet use separate slots");
            for (var relic : God.ZEUS.relics) client.player.getCooldowns().addCooldown(relic.get().getDefaultInstance(), 6);
            var all = AscentHud.cooldowns(client.player, God.HADES, true, now);
            check(all.size() >= 5 && all.stream().map(cd -> cd.row() * 3 + cd.slot()).distinct().count() == all.size(),
                    "Creative cooldowns keep separate slots across gods");
        }
        if (worldTicks == 309) {
            client.player.setData(OlympusAttachments.ASCENT_STATUS, savedHud);
            check(readyChimes == 2, "One chime for simultaneous powers and one for the later relic");
            client.gui.setScreen(new dev.xylonity.olympus.client.HudEditorScreen());
            // Default selected element is GIFT; resizing it must not affect RELIC_1.
            pressJournalButton(client, net.minecraft.network.chat.Component.literal("+"));
            client.gui.screen().onClose();
            var splitLayout = new java.util.Properties();
            try (var input = Files.newInputStream(client.gameDirectory.toPath().resolve("config/olympus-hud.properties"))) {
                splitLayout.load(input);
                check("110".equals(splitLayout.getProperty("gift.scale")) && "100".equals(splitLayout.getProperty("relic_1.scale")),
                        "Individual ability counters scale independently");
            } catch (java.io.IOException error) {
                throw new AssertionError(error);
            }
            // Verify legacy abilities.* migration in HudLayout.load().
            try {
                Class<?> hudLayoutClass = Class.forName("dev.xylonity.olympus.client.HudLayout");
                var settingsField = hudLayoutClass.getDeclaredField("settings");
                settingsField.setAccessible(true);
                var settings = (java.util.Properties) settingsField.get(null);
                var giftEnum = Enum.valueOf(hudLayoutClass.asSubclass(Enum.class), "GIFT");
                var summonsEnum = Enum.valueOf(hudLayoutClass.asSubclass(Enum.class), "SUMMONS");
                var loadMethod = hudLayoutClass.getDeclaredMethod("load");
                loadMethod.setAccessible(true);
                var visibleField = hudLayoutClass.getDeclaredField("visible");
                var percentField = hudLayoutClass.getDeclaredField("percent");
                var dynamicField = hudLayoutClass.getDeclaredField("dynamic");
                visibleField.setAccessible(true);
                percentField.setAccessible(true);
                dynamicField.setAccessible(true);
                for (String key : List.of("gift.x", "gift.y", "gift.visible", "gift.scale", "gift.opacity", "gift.dynamic",
                        "summons.x", "summons.y", "summons.visible", "summons.scale", "summons.opacity", "summons.dynamic")) {
                    settings.remove(key);
                }
                settings.setProperty("abilities.visible", "false");
                settings.setProperty("abilities.scale", "125");
                settings.setProperty("abilities.dynamic", "true");
                settings.setProperty("abilities.x", "0.5");
                settings.setProperty("abilities.y", "0.6");
                try {
                    loadMethod.invoke(giftEnum);
                    loadMethod.invoke(summonsEnum);
                    check(!visibleField.getBoolean(giftEnum) && percentField.getInt(giftEnum) == 125 && dynamicField.getBoolean(giftEnum)
                            && !visibleField.getBoolean(summonsEnum) && percentField.getInt(summonsEnum) == 125,
                            "Legacy abilities.* migrates to split HUD elements");
                } finally {
                    for (String key : List.of("abilities.visible", "abilities.scale", "abilities.dynamic", "abilities.x", "abilities.y")) {
                        settings.remove(key);
                    }
                }
            } catch (ReflectiveOperationException error) {
                throw new AssertionError(error);
            }
            client.gui.setScreen(new dev.xylonity.olympus.client.HudEditorScreen());
            pressJournalButton(client, "olympus.hud.reset");
            client.gui.screen().onClose();
            client.player.getCooldowns().addCooldown(OlympusItems.HELMET_OF_HADES.get().getDefaultInstance(), 4);
        }
        if (worldTicks == 310) {
            check(frames > 40, "World rendered frames");
            check(sceneReady, "Spawned entities and particles");
            check(itemIndex == OlympusItems.ITEMS.getEntries().size(), "Cycled all held item models");
            check(CuriosApi.getCuriosInventory(client.player).orElseThrow().isEquipped(OlympusItems.HELMET_OF_HADES.get()), "Curios equipment synchronized");
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                player.addEffect(new MobEffectInstance(OlympusMobEffects.INVISIBILITY_OF_HADES, 80));
                player.addEffect(new MobEffectInstance(OlympusMobEffects.LIGHTNING_STUN, 80));
                PacketDistributor.sendToPlayer(player, new CameraShakePayload(player.position(), 36, 1, 35));
                PacketDistributor.sendToPlayer(player, new LightningBoltPayload(player.position().add(0, 10, 0), player.position().add(0, 0, 3), true));
                PacketDistributor.sendToPlayer(player, new SoulSalvationPayload(player.getId(), 16, true));
                PacketDistributor.sendToPlayer(player, new LyreMusicPayload(player.getId(), true));
            });
        }
        if (worldTicks == 335) {
            check(readyChimes == 2, "Reset mutes the next cooldown");
            check(client.player.hasEffect(OlympusMobEffects.INVISIBILITY_OF_HADES), "Hades effect synchronized and rendered");
            check(client.gameRenderer.getAppliedPostEffects().contains(STUN), "Lightning stun post-effect applied while rendering");
            ClientPacketDistributor.sendToServer(HermesJumpPayload.INSTANCE);
        }
        if (worldTicks == 338) {
            client.gui.setScreen(new dev.xylonity.olympus.client.HudEditorScreen());
            pressJournalButton(client, "olympus.hud.options");
            pressJournalButton(client, "olympus.hud.category.accessibility");
            pressJournalButton(client, "olympus.hud.shake.on");
            pressJournalButton(client, "olympus.hud.category.effects");
            pressJournalButton(client, "olympus.hud.hades.on");
            pressJournalButton(client, "olympus.hud.stun.on");
            check(dev.xylonity.olympus.client.util.CameraShake.getOffsets(0).equals(Vec3.ZERO), "Disabled shake clears offsets");
            client.gui.screen().onClose();
        }
        if (worldTicks == 345) {
            check(!client.gameRenderer.getAppliedPostEffects().contains(STUN)
                    && client.player.hasEffect(OlympusMobEffects.LIGHTNING_STUN), "Disabling filters preserves gameplay stun");
            client.gui.setScreen(new dev.xylonity.olympus.client.HudEditorScreen());
            pressJournalButton(client, "olympus.hud.options");
            pressJournalButton(client, "olympus.hud.category.accessibility");
            pressJournalButton(client, "olympus.hud.shake.off");
            pressJournalButton(client, "olympus.hud.category.effects");
            pressJournalButton(client, "olympus.hud.hades.off");
            pressJournalButton(client, "olympus.hud.stun.off");
            pressJournalButton(client, "gui.back");
            pressJournalButton(client, "olympus.hud.profile.pvp");
            client.gui.screen().onClose();
        }
        if (worldTicks == 350) {
            client.gui.setScreen(new dev.xylonity.olympus.client.HudEditorScreen());
            pressJournalButton(client, "olympus.hud.options");
            pressJournalButton(client, "olympus.hud.category.effects");
            adjust(client, "particles", 100, 0);
            check(!ClientPreferences.allowParticle(OlympusParticles.LIGHTNING_SPARKS.get())
                    && ClientPreferences.allowParticle(net.minecraft.core.particles.ParticleTypes.FLAME),
                    "Particle setting only suppresses Olympus particles");
            check(client.particleEngine.createParticle(OlympusParticles.LIGHTNING_SPARKS.get(), 0, 0, 0, 0, 0, 0) == null
                    && client.particleEngine.createParticle(net.minecraft.core.particles.ParticleTypes.FLAME, 0, 0, 0, 0, 0, 0) != null,
                    "Particle engine filters Olympus particles at zero percent");
        }
        if (worldTicks == 353) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "effects-options.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            adjust(client, "particles", 0, 100);
            check(client.particleEngine.createParticle(OlympusParticles.LIGHTNING_SPARKS.get(), 0, 0, 0, 0, 0, 0) != null,
                    "Restoring full density recreates sparks");
            pressJournalButton(client, "olympus.hud.category.audio");
            adjust(client, "abilities_volume", 100, 50);
            adjust(client, "warnings", 100, 25);
            check(ClientPreferences.volume(OlympusSounds.THROW.get().location(), 1) == 0.5f
                    && ClientPreferences.volume(OlympusSounds.WARNING_HEAT.get().location(), 1) == 0.25f
                    && ClientPreferences.volume(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value().location(), 1) == 1,
                    "Independent Olympus volumes leave vanilla sounds alone");
            var bell = net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(OlympusSounds.WARNING_HEAT.get(), 1f, 1f);
            check(bell.getOrResolve(client.getSoundManager()) != null && Math.abs(bell.getVolume() - 0.25f) < 0.001f,
                    "Warning sound resolves and scales in the sound engine");
        }
        if (worldTicks == 356) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "volume-options.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            adjust(client, "abilities_volume", 50, 100);
            adjust(client, "warnings", 25, 100);
            pressJournalButton(client, "olympus.hud.category.gameplay");
            pressJournalButton(client, "olympus.hud.flight.off");
            pressJournalButton(client, "olympus.hud.bank.off");
            pressJournalButton(client, "olympus.hud.messages.on");
            pressJournalButton(client, "olympus.hud.damage.off");
            var control = new FlightControl();
            check(control.updateRoll(179, true) == 0 && control.updateRoll(-179, true) == 1
                    && control.updateRoll(-179, true) < 1 && control.updateRoll(30, false) == 0,
                    "Bank across north, settle and reset");
            var jump = new Input(true, false, false, false, true, false, true);
            control.update(jump, false);
            check(!control.update(jump, true).jump(), "Holding jump to start gliding must not latch thrust");
            control.update(Input.EMPTY, true);
            check(control.update(jump, true).jump() && control.update(jump, true).jump()
                    && control.update(Input.EMPTY, true).jump() && !control.update(jump, true).jump(),
                    "Icarus toggle reacts only to rising edges");
            control.update(Input.EMPTY, true);
            control.update(jump, true);
            check(!control.update(Input.EMPTY, false).jump() && !control.update(Input.EMPTY, true).jump(),
                    "Landing clears latched thrust");
            var notice = new net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System(
                    net.minecraft.network.chat.Component.translatable("ascent.next"), false);
            var warning = new net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System(
                    net.minecraft.network.chat.Component.translatable("olympus.icarus.heat", 80), true);
            OlympusClientEvents.questMessage(notice);
            OlympusClientEvents.questMessage(warning);
            check(notice.isCanceled() && !warning.isCanceled(), "Quest filter preserves heat warnings");
        }
        if (worldTicks == 359) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "gameplay-options.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            pressJournalButton(client, "olympus.hud.category.accessibility");
            pressJournalButton(client, "olympus.hud.palette.0");
            pressJournalButton(client, "olympus.hud.reduced.off");
        }
        if (worldTicks == 362) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "accessibility-options.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            var bolt = new dev.xylonity.olympus.client.particle.LightningBoltParticle(client.level, Vec3.ZERO, Vec3.Z_AXIS, false);
            bolt.tick();
            var snapshot = bolt.extractSnapshot(client.gameRenderer.mainCamera(), 0);
            check(snapshot != null && snapshot.alpha() <= 0.3f && !ClientPreferences.allowParticle(OlympusParticles.LIGHTNING_SPARKS.get())
                    && !client.gameRenderer.getAppliedPostEffects().contains(STUN), "Gentle lightning avoids flicker, sparks and filter");
            client.gui.screen().onClose();
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                PacketDistributor.sendToPlayer(player, new DamageNumberPayload(4.5f, false));
                PacketDistributor.sendToPlayer(player, new DamageNumberPayload(2, true));
                PacketDistributor.sendToPlayer(player, new DamageNumberPayload(7, false, DamageNumberPayload.Kind.CRITICAL));
                PacketDistributor.sendToPlayer(player, new DamageNumberPayload(6, false, DamageNumberPayload.Kind.LIGHTNING));
                PacketDistributor.sendToPlayer(player, new DamageNumberPayload(3, true, DamageNumberPayload.Kind.HEAL));
            });
        }
        if (worldTicks == 371) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "damage-numbers.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            client.gui.setScreen(new dev.xylonity.olympus.client.HudEditorScreen());
            pressJournalButton(client, "olympus.hud.options");
            pressJournalButton(client, "olympus.hud.category.gameplay");
            pressJournalButton(client, "olympus.hud.flight.on");
            pressJournalButton(client, "olympus.hud.bank.on");
            pressJournalButton(client, "olympus.hud.messages.off");
            pressJournalButton(client, "olympus.hud.damage.on");
            pressJournalButton(client, "olympus.hud.category.accessibility");
            pressJournalButton(client, "olympus.hud.palette.1");
            pressJournalButton(client, "olympus.hud.palette.2");
            pressJournalButton(client, "olympus.hud.reduced.on");
            client.gui.screen().onClose();
        }
        if (worldTicks == 380) {
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                dev.xylonity.olympus.config.OlympusConfig.INSTANCE.creativeRelics.set(true);
                CuriosApi.getCuriosInventory(player).orElseThrow()
                        .setEquippedCurio("head", 0, new ItemStack(OlympusItems.ARES_HELMET.get()));
            });
        }
        if (worldTicks == 386) {
            boolean prevFlying = client.player.getAbilities().flying;
            boolean prevOnGround = client.player.onGround();
            boolean prevShift = client.player.isShiftKeyDown();
            var prevInput = client.player.input.keyPresses;
            try {
                client.player.getAbilities().flying = false;
                client.player.setOnGround(true);
                client.player.setShiftKeyDown(true);
                client.player.input.keyPresses = new Input(false, false, false, false, false, true, false);
                var tickMethod = dev.xylonity.olympus.client.AbilityCharge.class.getDeclaredMethod("tick", Minecraft.class);
                var launchMethod = dev.xylonity.olympus.client.AbilityCharge.class.getDeclaredMethod("onLaunchTriggered",
                        net.minecraft.world.entity.player.Player.class);
                var clearMethod = dev.xylonity.olympus.client.AbilityCharge.class.getDeclaredMethod("clear");
                tickMethod.setAccessible(true);
                launchMethod.setAccessible(true);
                clearMethod.setAccessible(true);
                clearMethod.invoke(null);
                for (int i = 0; i < 12; i++) tickMethod.invoke(null, client);
                var sneakState = dev.xylonity.olympus.client.AbilityCharge.current(client.player, 0.5f);
                check(sneakState != null && sneakState.icon().is(OlympusItems.ARES_HELMET.get())
                        && sneakState.ready() && sneakState.progress() > 0f && sneakState.minThreshold() > 0f,
                        "Charge HUD tracks Ares Helmet sneak-charge with threshold");
                launchMethod.invoke(null, client.player);
                check(dev.xylonity.olympus.client.AbilityCharge.current(client.player, 0f) == null,
                        "Charge HUD clears after Ares Helmet launch");
                clearMethod.invoke(null);
            } catch (ReflectiveOperationException error) {
                throw new AssertionError(error);
            } finally {
                client.player.getAbilities().flying = prevFlying;
                client.player.setOnGround(prevOnGround);
                client.player.setShiftKeyDown(prevShift);
                client.player.input.keyPresses = prevInput;
                client.getSingleplayerServer().execute(() -> {
                    var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                    CuriosApi.getCuriosInventory(player).orElseThrow().setEquippedCurio("head", 0, ItemStack.EMPTY);
                    dev.xylonity.olympus.config.OlympusConfig.INSTANCE.creativeRelics.set(false);
                });
            }
        }
        if (worldTicks == 400) {
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                PacketDistributor.sendToPlayer(player, new LyreMusicPayload(player.getId(), false));
            });
            client.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (worldTicks == 405) {
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                var level = player.level();
                var pos = new BlockPos(player.getBlockX(), player.getY() < 175 ? 240 : 96, player.getBlockZ());
                for (int x = -6; x <= 6; x++) {
                    for (int z = -3; z <= 9; z++) level.setBlockAndUpdate(pos.offset(x, -1, z), Blocks.STONE.defaultBlockState());
                }
                player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                player.setGameMode(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OlympusItems.MEDUSA_HEAD.get()));
                var husk = net.minecraft.world.entity.EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
                husk.setPos(player.position().add(0, 0, 3));
                husk.setYRot(180);
                husk.setYBodyRot(180);
                husk.setYHeadRot(180);
                husk.setNoAi(true);
                level.addFreshEntity(husk);
                headTargetId = husk.getId();
            });
        }
        if (worldTicks == 420) {
            client.player.setYRot(0);
            client.player.setXRot(10);
        }
        if (worldTicks == 440) {
            check(!client.gameRenderer.getAppliedPostEffects().contains(STUN), "Lightning post-effect removed after expiration");
            check(client.player.getMainHandItem().is(OlympusItems.MEDUSA_HEAD.get()), "Medusa head equipped in survival");
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        }
        if (worldTicks == 465 || worldTicks == 530) {
            var target = client.level.getEntity(headTargetId);
            check(target != null && target.hasData(OlympusAttachments.PETRIFIED) == (worldTicks == 465),
                    worldTicks == 465 ? "Medusa head petrified a monster via the client" : "Stone appearance cleared on the client");
            var state = client.getEntityRenderDispatcher().extractEntity(target, 1);
            check(Boolean.TRUE.equals(state.getRenderData(OlympusClientEvents.PETRIFIED)) == (worldTicks == 465),
                    "Stone render state at tick " + worldTicks);
        }
        if (worldTicks == 530) {
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(OlympusItems.AEGIS_SHIELD.get()));
            });
        }
        if (worldTicks == 545) {
            client.options.keyUse.setDown(true);
            client.gameMode.useItem(client.player, InteractionHand.OFF_HAND);
        }
        if (worldTicks == 562) {
            check(client.player.isBlocking(), "Aegis raised in off hand");
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                var husk = (net.minecraft.world.entity.Mob) player.level().getEntity(headTargetId);
                player.hurtServer(player.level(), husk.damageSources().mobAttack(husk), 6);
            });
        }
        if (worldTicks == 580) {
            client.options.keyUse.setDown(false);
            check(client.level.getEntity(headTargetId).hasData(OlympusAttachments.PETRIFIED), "Aegis petrified the attacker");
            client.player.setYRot(0);
            client.player.setXRot(-5);
            client.gui.hud.toggle();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                player.level().getEntity(headTargetId).discard();
                var data = Pantheon.of(player);
                data.release(God.HADES);
                data.claim(God.ZEUS, player.getUUID(), player.getPlainTextName());
                data.seat(God.ZEUS).putInt("step", 15);
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                player.setGameMode(GameType.CREATIVE);
            });
        }
        if (worldTicks == 590) {
            client.player.connection.sendCommand("olympus gift");
            client.player.connection.sendCommand("olympus ultimate");
        }
        if (worldTicks == 592 || worldTicks == 604 || worldTicks == 612) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "zeus-" + worldTicks + ".png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 620) {
            var hud = client.player.getData(OlympusAttachments.ASCENT_STATUS);
            check(hud.getLongOr("gift", 0) > client.level.getGameTime() && hud.getLongOr("ultimate", 0) > client.level.getGameTime(),
                    "HUD received both cooldowns");
            check(client.player.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "Zeus blessing slows falls");
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                // Repeated runs can leave identical husks at the same coordinates in the copied world.
                var lane = player.getBoundingBox().expandTowards(0, 0, 12).inflate(1);
                for (var old : player.level().getEntities(player, lane)) {
                    if (old.getType() == OlympusEntities.KRONOS.get() || old.getType() == net.minecraft.world.entity.EntityTypes.HUSK
                            || old instanceof net.minecraft.world.entity.item.ItemEntity) old.discard();
                }
                nearStormTarget = stormTarget(player, 5);
                farStormTarget = stormTarget(player, 10.5);
            });
        }
        if (worldTicks == 710) {
            client.gui.hud.toggle();
            var near = (net.minecraft.world.entity.Mob) client.level.getEntity(nearStormTarget);
            var far = (net.minecraft.world.entity.Mob) client.level.getEntity(farStormTarget);
            check(near != null && near.getHealth() == 64, "Three remaining Zeus strikes after entering the storm");
            check(far != null && far.getHealth() == 100, "Zeus storm respects ten-block radius");
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                player.getInventory().clearContent();
                player.getInventory().setSelectedSlot(0);
                dev.xylonity.olympus.common.ascent.Relics.issue(player, God.ZEUS, 1);
                dev.xylonity.olympus.common.ascent.Powers.relic(
                        new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(player, net.minecraft.world.InteractionHand.MAIN_HAND));
            });
        }
        if (worldTicks == 720) {
            var marked = client.level.getEntity(farStormTarget);
            check(marked != null && marked.isCurrentlyGlowing() && marked.shouldRenderAtSqrDistance(100 * 100),
                    "Eagle Eye keeps marked enemies visible at 100 blocks");
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                player.getInventory().clearContent();
                dev.xylonity.olympus.common.ascent.Relics.issue(player, God.ZEUS, 2);
            });
        }
        if (worldTicks == 730 || worldTicks == 746) {
            check(client.player.getMainHandItem().is(OlympusItems.THUNDERBOLT.get()), "Zeus holds thunderbolt");
            if (worldTicks == 730) {
                try {
                    var cmp = dev.xylonity.olympus.client.SetTooltip.class.getDeclaredMethod("comparison",
                            net.minecraft.world.entity.player.Player.class, ItemStack.class);
                    cmp.setAccessible(true);
                    var compared = (ItemStack) cmp.invoke(null, client.player, new ItemStack(OlympusItems.BRACERS_OF_ZEUS.get()));
                    check(!compared.is(OlympusItems.THUNDERBOLT.get()), "Bracers of Zeus must not compare against main-hand weapon");
                } catch (ReflectiveOperationException error) {
                    throw new AssertionError(error);
                }
            }
            var tips = new ArrayList<net.minecraft.network.chat.Component>();
            dev.xylonity.olympus.client.AscentHud.relicTooltip(client.player, client.player.getMainHandItem(), tips);
            check(tips.getFirst().getString().contains(client.player.getPlainTextName()), "Owner visible");
            // The new seal can arrive one ten-tick status update after the inventory packet.
            if (worldTicks == 746) {
                check(client.hasShiftDown() ? tips.get(1).getString().equals(net.minecraft.network.chat.Component
                        .translatable("ascent.seal.valid").getString()) : tips.size() == 1,
                        "Valid seal shown only with Shift: " + tips);
            }
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "thunderbolt-" + worldTicks + ".png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 732) client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        if (worldTicks == 750) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                player.level().getEntity(nearStormTarget).discard();
            });
        }
        if (worldTicks == 755) {
            client.player.setYRot(0);
            client.player.setXRot(2);
            client.options.keyUse.setDown(true);
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        }
        if (worldTicks == 767 || worldTicks == 776 || worldTicks == 784) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "thunderbolt-charge-" + worldTicks + ".png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 769) client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        if (worldTicks == 778) client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (worldTicks == 786) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            check(client.player.isUsingItem(), "Charging the thunderbolt");
            var charge = dev.xylonity.olympus.client.AbilityCharge.current(client.player, 0.5f);
            check(charge != null && charge.icon().is(OlympusItems.THUNDERBOLT.get()) && charge.ready() && charge.progress() >= 1f,
                    "Charge HUD tracks right-click thunderbolt charge");
            client.options.keyUse.setDown(false);
        }
        if (worldTicks == 795) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "thunderbolt-impact.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 810) {
            var target = (net.minecraft.world.entity.Mob) client.level.getEntity(farStormTarget);
            check(client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()), "Thunderbolt throw cooldown");
            check(target != null && target.getHealth() == 100 - dev.xylonity.olympus.config.OlympusConfig.INSTANCE.thunderboltDamage.get(),
                    "Thrown thunderbolt struck the distant monster");
            client.player.setYRot(0);
            client.player.setXRot(-6);
            client.gui.hud.toggle();
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                var level = player.level();
                level.getEntity(farStormTarget).discard();
                player.removeAllEffects();
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                var titan = OlympusEntities.KRONOS.get().create(level, EntitySpawnReason.COMMAND);
                titan.setPos(player.position().add(1.7, 0, 8));
                titan.setNoGravity(true);
                titan.setNoAi(true);
                titan.setYRot(180);
                titan.setYBodyRot(180);
                titan.setYHeadRot(180);
                level.addFreshEntity(titan);
                titanId = titan.getId();
            });
        }
        if (worldTicks == 855) {
            var titan = client.level.getEntity(titanId);
            check(titan != null && titan.getBbHeight() > 5, "Kronos appears at titan scale");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "kronos.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 860) {
            client.getSingleplayerServer().execute(() -> {
                var titan = (net.minecraft.world.entity.Mob) client.getSingleplayerServer().overworld().getEntity(titanId);
                titan.setPos(titan.position().add(-3.5, 0, 0));
                titan.setYRot(-90);
                titan.setYBodyRot(-90);
                titan.setYHeadRot(-90);
            });
        }
        if (worldTicks == 880) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "kronos-side.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 890) {
            client.gui.hud.toggle();
            var server = client.getSingleplayerServer();
            client.player.setXRot(4);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                var titan = (net.minecraft.world.entity.Mob) player.level().getEntity(titanId);
                titan.setPos(player.position().add(0, 0, 10));
                titan.setHealth(titan.getMaxHealth() / 2);
                titan.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                player.setGameMode(GameType.SURVIVAL);
                // Keep the stationary test player on the platform through the wave and ray.
                player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 400, 4, false, false));
                titan.setNoAi(false);
            });
        }
        // Fracture, two rays, wave and stasis, each preceded by recovery.
        int pause = dev.xylonity.olympus.config.OlympusConfig.INSTANCE.kronosEnragedRecoveryTicks.get();
        int clockHit = 890 + 5 * pause + 36 + 24 + 37 + 24 + 30;
        int stormEnd = clockHit + pause + 18 + 2 * 15;
        if (worldTicks == clockHit - 12 || worldTicks == clockHit + pause + 12) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, worldTicks == clockHit - 12 ? "kronos-clock.png" : "kronos-storm.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == clockHit + 12) {
            var slow = client.player.getEffect(MobEffects.SLOWNESS);
            check(slow != null && slow.getAmplifier() == 3, "Kronos time field reaches the client");
        }
        if (worldTicks == stormEnd) {
            var server = client.getSingleplayerServer();
            client.player.setXRot(-6);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                var titan = (dev.xylonity.olympus.common.ascent.Kronos) player.level().getEntity(titanId);
                titan.setHealth(titan.getMaxHealth() * 0.15F);
            });
        }
        if (worldTicks == stormEnd + pause + 22) {
            var titan = (dev.xylonity.olympus.common.ascent.Kronos) client.level.getEntity(titanId);
            check(titan.isDivine(), "Divine armor is synchronized to the client");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "kronos-divine.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 1275) {
            client.player.setYRot(-9);
            client.player.setXRot(21);
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
                player.removeAllEffects();
                player.level().getEntity(titanId).discard();
                player.removeData(OlympusAttachments.DISCOVERIES);
                OlympusGameTests.discoveryFixture(player.level(), player.blockPosition());
                // The copied test world may already contain a completed round at this chunk.
                DungeonLoot.startWaves(player.level(), player.blockPosition(), "gorgon_temple");
                player.getInventory().clearContent();
                player.getInventory().setSelectedSlot(0);
                treasure = player.blockPosition().south(3);
                player.level().setBlockAndUpdate(treasure.west(), OlympusBlocks.DIVINE_ANVIL.get().defaultBlockState());
                for (var pos : List.of(treasure, treasure.east())) {
                    player.level().setBlockAndUpdate(pos, OlympusBlocks.LOCKED_CHEST.get().defaultBlockState());
                }
            });
        }
        if (worldTicks == 1305) {
            check(client.level.getBlockState(treasure.west()).is(OlympusBlocks.DIVINE_ANVIL), "Divine anvil reaches client");
            var pick = new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
            pick.enchant(client.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                    .getOrThrow(dev.xylonity.olympus.common.event.DivineExcavation.KEY), 1);
            check(dev.xylonity.olympus.common.event.DivineExcavation.enchanted(pick)
                    && net.minecraft.network.chat.Component.translatable("olympus.forge.tip").getString().contains("3×3"),
                    "Client recognizes divine pickaxe enchantment and translated mining hint");
            check(!client.level.getBlockState(treasure).getValue(LockedChestBlock.UNLOCKED), "Lock before key use");
            check(dev.xylonity.olympus.client.DiscoveryTitle.visible(), "Discovered structure shows a title");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "discovery.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 1310) {
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                var level = player.level();
                var boss = OlympusEntities.MEDUSA.get().create(level, null, player.blockPosition(), EntitySpawnReason.STRUCTURE, false, false);
                level.addFreshEntity(boss);
                boss.hurtServer(level, player.damageSources().playerAttack(player), 10000);
                boss.discard();
                for (int i = 0; i < 9; i++) {
                    if (player.getInventory().getItem(i).is(OlympusItems.DUNGEON_KEY)) player.getInventory().setSelectedSlot(i);
                }
                var menu = PersonalChest.open(1, player, treasure, DungeonLoot.at(level, treasure));
                check(menu != null, "Player key opens first chest");
                menu.removed(player);
                check(!level.getBlockState(treasure).getValue(LockedChestBlock.UNLOCKED), "Shared block stays locked");
                var temple = player.blockPosition().east(3);
                OlympusGameTests.discoveryFixture(level, player.blockPosition().north(9), "celestial_parthenon");
                dev.xylonity.olympus.common.event.StructureDiscoveries.discover(player);
                dev.xylonity.olympus.common.event.BossReturns.wavesCleared(level, temple, "celestial_parthenon", 72000L);
                var seen = player.getData(OlympusAttachments.DISCOVERIES);
                String prefix = level.dimension().identifier() + "/olympus:";
                seen.putLong(prefix + "hydra_lair/42", player.blockPosition().east(672).asLong());
                seen.putLong(prefix + "artemis_spring/43", player.blockPosition().west(688).asLong());
                seen.putLong(prefix + "hephaestus_forge/46", player.blockPosition().west(736).asLong());
                var rewards = player.getData(OlympusAttachments.LANDMARK_REWARDS);
                rewards.putBoolean("artemis_spring", true);
                rewards.putLong(prefix + "hephaestus_forge/46", level.getOverworldClockTime() + 120000);
                seen.putLong(prefix + "spartan_barracks/44", player.blockPosition().north(704).asLong());
                seen.putLong(prefix + "sunken_temple/45", player.blockPosition().south(720).asLong());
            });
        }
        if (worldTicks == 1320) client.player.connection.sendCommand("olympus");
        if (worldTicks == 1340) {
            pressJournalButton(client, "ascent.roster");
            pressJournalButton(client, "olympus.arena.title");
        }
        if (worldTicks == 1345) {
            var journal = client.gui.screen();
            var list = journal.children().stream().filter(net.minecraft.client.gui.components.AbstractScrollArea.class::isInstance)
                    .map(net.minecraft.client.gui.components.AbstractScrollArea.class::cast).findFirst().orElseThrow();
            int x = journal.width / 2, y = journal.height / 2;
            check(list.maxScrollAmount() > 0 && list.scrollAmount() == 0, "Locations start at the top");
            check(journal.mouseScrolled(x, y, 0, -0.5) && list.scrollAmount() > 0
                    && list.scrollAmount() < list.maxScrollAmount(), "Partial wheel scroll in locations");
            journal.mouseScrolled(x, y, 0, 100);
            var left = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
            int bar = list.getRight() - 2;
            journal.mouseClicked(new MouseButtonEvent(bar, list.getY() + 3, left), false);
            var bottom = new MouseButtonEvent(bar, list.getBottom() + 1, left);
            check(journal.mouseDragged(bottom, 0, list.getHeight()) && list.scrollAmount() == list.maxScrollAmount(),
                    "Drag location scrollbar to last entry");
            journal.mouseReleased(bottom);
            journal.mouseScrolled(x, y, 0, 100);
            check(list.scrollAmount() == 0, "Locations clamp at the top");
            int beforeForget = list.maxScrollAmount();
            check(journal.mouseClicked(new MouseButtonEvent(list.getRight() - 19, list.getY() + 37, left), false)
                    && list.maxScrollAmount() < beforeForget, "Clicking remove hides a location from the list");
        }
        if (worldTicks == 1350) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "boss-returns.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            for (int i = 0; i < 3; i++) client.gui.screen().onClose();
        }
        if (worldTicks == 1360) {
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(player.level(), treasure));
            });
        }
        if (worldTicks == 1370) {
            for (var pos : List.of(treasure, treasure.east())) {
                check(client.level.getBlockState(pos).getValue(LockedChestBlock.UNLOCKED),
                        "One key removes both locks after a vanilla block update");
            }
            check(dev.xylonity.olympus.client.DiscoveryTitle.visible(), "Parthenon title follows the arena title");
        }
        if (worldTicks == 1375) {
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                long now = player.level().getGameTime();
                var center = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(12));
                PacketDistributor.sendToPlayer(player, new dev.xylonity.olympus.network.payload.TimeEffectPayload(
                        now, Olympus.of("victory"), player.level().dimension().identifier(), center, new Vec3(0, 0, -1),
                        now, now + 80, TartarosCycle.Phase.OPEN));
            });
        }
        if (worldTicks == 1440) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "after-hours-victory.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 1450) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "unlocked-chests.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                DungeonLoot.startWaves(player.level(), treasure, "gorgon_temple");
            });
        }
        if (worldTicks == 1470) {
            for (var pos : List.of(treasure, treasure.east())) {
                check(!client.level.getBlockState(pos).getValue(LockedChestBlock.UNLOCKED), "Reset restores both locks");
            }
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "locked-chests.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            check(!dev.xylonity.olympus.client.DiscoveryTitle.visible(), "Both titles fade without repeating");
            CHECKS.add("Entity renderers, custom particle groups, Curios glow/glint and payload handlers exercised");
        }
        if (worldTicks == 1480) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.setGameMode(GameType.CREATIVE);
                var site = player.blockPosition().above(15);
                for (var pos : BlockPos.betweenClosed(site.offset(-19, -1, -19), site.offset(19, -1, 19))) {
                    player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
                }
                // The copied test world can retain old blocks. Force an obstruction and use
                // the server-selected alternative, just as a player would via the journal.
                for (var pos : BlockPos.betweenClosed(site.offset(-8, 0, -8), site.offset(8, 12, 8))) {
                    player.level().setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }
                for (var grass : BlockPos.betweenClosed(site.offset(-8, 0, -8), site.offset(8, 0, 8))) {
                    player.level().setBlockAndUpdate(grass, net.minecraft.world.level.block.Blocks.SHORT_GRASS.defaultBlockState());
                }
                player.level().setBlockAndUpdate(site.offset(1, 0, 1), net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
                PortalTravel.started(player.level());
                PortalTravel.won(player.level(), site);
                var data = Pantheon.get(server);
                data.afterHours().putLong("cycleStart", player.level().getGameTime() - 9950);
                // Recreate two alpha.12 causeway piers in the disposable world. Keep the one supporting a chest.
                var tartaros = server.getLevel(TartarosWorld.KEY);
                for (int side : new int[]{0, 1}) {
                    var floor = TrialGate.POSEIDON.at(side, 95, 52);
                    for (int dy = 1; dy <= 2; dy++) tartaros.setBlockAndUpdate(floor.below(dy),
                            Blocks.POLISHED_BASALT.defaultBlockState());
                    tartaros.setBlockAndUpdate(floor, OlympusBlocks.PRISON_STONE.get().defaultBlockState());
                    if (side == 1) tartaros.setBlockAndUpdate(floor.above(), Blocks.CHEST.defaultBlockState());
                }
                player.setPortalCooldown(0);
                var gate = BlockPos.of(data.afterHours().getCompoundOrEmpty("portal").getLongOr("pos", 0));
                if (gate.equals(site) || !player.level().getBlockState(gate).is(OlympusBlocks.TIME_GATE.get())) {
                    throw new IllegalStateException("Blocked clock did not relocate");
                }
                player.teleportTo(gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5);
            });
        }
        if (worldTicks == 1540) {
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).teleportTo(.5, 96, -6.5));
            client.player.setYRot(0);
            client.player.setXRot(-16);
        }
        if (worldTicks == 1570) {
            check(client.level.getBlockState(PortalTravel.EXIT.above(10)).is(OlympusBlocks.TIME_GATE.get()),
                    "Large Tartaros gate crown");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "tartaros-gate.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 1580) {
            check(client.level.dimension() == TartarosWorld.KEY, "Client arrived in Tartaros");
            client.player.setYRot(180);
            client.player.setXRot(-20);
        }
        if (worldTicks == 1610) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "tartaros-arrival.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.teleportTo(0.5, 96, -46.5);
            });
        }
        if (worldTicks == 1630) {
            client.player.setYRot(180);
            client.player.setXRot(28);
        }
        if (worldTicks == 1650 || worldTicks == 1810) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "tartaros-bridge-" + worldTicks + ".png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks >= 1652 && worldTicks < 1792) {
            var gate = TrialGate.ALL.get((worldTicks - 1652) / 35);
            int frame = (worldTicks - 1652) % 35;
            if (frame == 0) {
                var server = client.getSingleplayerServer();
                var id = client.player.getUUID();
                client.options.fov().set(82);
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(id);
                    var point = gate.at(0, 96, gate == TrialGate.HADES ? 11 : 2);
                    p.teleportTo(p.level(), point.getX() + 0.5, 96, point.getZ() + 0.5, java.util.Set.of(),
                            gate.ordinal() * 90 - 180, gate == TrialGate.HADES ? -27 : -22, true);
                });
            }
            if (frame == 32) {
                check(!client.level.isEmptyBlock(gate.at(0, 126, 35)), "Visible crest " + gate);
                if (gate == TrialGate.POSEIDON) {
                    var old = gate.at(0, 95, 52);
                    check(!client.level.getBlockState(old).is(OlympusBlocks.PRISON_STONE.get())
                            && client.level.isEmptyBlock(old.below()), "Old east causeway converted");
                    check(client.level.getBlockState(old.south()).is(OlympusBlocks.PRISON_STONE.get())
                            && client.level.getBlockState(old.south().above()).is(Blocks.CHEST), "Chest pier preserved");
                }
                check(!Component.translatable("ascent.direction." + gate.id).getString().contains("ascent."), "Direction " + gate);
                net.minecraft.client.Screenshot.grab(client.gameDirectory, "tartaros-" + gate.id + ".png",
                        client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            }
        }
        if (worldTicks == 1792) {
            client.options.fov().set(70);
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.teleportTo(player.level(), 0.5, 96, -46.5, java.util.Set.of(), 180, 28, true);
            });
        }
        if (worldTicks == 1815) {
            check(client.level.getBlockState(TartarosCycle.EDGE).is(OlympusBlocks.TIME_BRIDGE.get()),
                    "Client received bridge collision");
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.teleportTo(2.5, 96, 6.5);
            });
        }
        if (worldTicks == 1900) {
            check(client.level.dimension() == net.minecraft.world.level.Level.OVERWORLD, "Client returned through gate");
            var gate = Pantheon.get(client.getSingleplayerServer()).afterHours().getCompoundOrEmpty("portal");
            check(BlockPos.of(gate.getLongOr("pos", 0)).closerToCenterThan(client.player.position(), 3),
                    "Client landed beside the active portal");
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(OlympusItems.ZEUS_BOOTS.get()));
                player.teleportTo(server.getLevel(TartarosWorld.KEY), 0.5, 96, -178.5, java.util.Set.of(), 180, -10, true);
            });
        }
        if (worldTicks == 1940) client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        if (worldTicks == 1960) {
            check(client.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(OlympusItems.ZEUS_BOOTS.get()),
                    "Zeus boots in feet slot");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "zeus-boots.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            client.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (worldTicks == 1980) {
            check(client.level.getBlockState(dev.xylonity.olympus.common.ascent.ZeusTrial.TIP)
                    .is(net.minecraft.world.level.block.Blocks.SEA_LANTERN), "Visible spire");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "zeus-chains.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 1985) {
            var state = new net.minecraft.nbt.CompoundTag();
            state.putString("god", "ZEUS");
            state.putBoolean("unlocked", true);
            state.putInt("step", 16);
            state.putInt("progress", 1);
            client.gui.setScreen(new dev.xylonity.olympus.client.AscentScreen(state));
        }
        if (worldTicks == 1995) {
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "zeus-vi.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            client.gui.screen().onClose();
        }
        if (worldTicks == 2000) {
            if (!client.gui.hud.isHidden()) client.gui.hud.toggle();
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                var site = Pantheon.get(server).afterHours().getCompoundOrEmpty("portal");
                var pos = BlockPos.of(site.getLongOr("pos", 0));
                player.teleportTo(server.overworld(), pos.getX() - 3.5, pos.getY() + 1.5, pos.getZ() + 12.5,
                        java.util.Set.of(), -162, -14, true);
            });
        }
        if (worldTicks == 2050) {
            var site = client.player.getData(dev.xylonity.olympus.registry.OlympusAttachments.ASCENT_STATUS)
                    .getCompoundOrEmpty("portal");
            check(site.getBooleanOr("large", false), "Large Kronos portal synchronized");
            var pos = BlockPos.of(site.getLongOr("pos", 0));
            check(client.level.getBlockState(pos.above(10)).is(OlympusBlocks.TIME_GATE.get()), "Crown visible");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "kronos-gate.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 2052) client.getWindow().setWindowed(864, 864);
        if (worldTicks >= 2060 && worldTicks < 2220) {
            var god = God.values()[(worldTicks - 2060) / 40];
            int frame = (worldTicks - 2060) % 40;
            if (frame == 0) {
                var server = client.getSingleplayerServer();
                var id = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(id);
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    for (int chapter = 6; chapter <= 9; chapter++) {
                        player.setItemSlot(god.armor(chapter).type.getSlot(), god.rewardStack(chapter - 1));
                    }
                });
                client.options.fov().set(51);
                client.player.setXRot(0);
                client.player.setYRot(90);
                client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            client.player.yBodyRot = client.player.yBodyRotO = 103;
            if (frame == 20) client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            if (frame == 17 || frame == 37) {
                for (int chapter = 6; chapter <= 9; chapter++) {
                    var item = god.armor(chapter);
                    var stack = client.player.getItemBySlot(item.type.getSlot());
                    var lines = stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(client.level), client.player,
                            net.minecraft.world.item.TooltipFlag.NORMAL);
                    check(lines.stream().anyMatch(line -> line.getString().contains("[Shift]"))
                            && lines.stream().noneMatch(line -> line.getString().contains("tooltip.olympus.")), "Armor tooltip " + item);
                    check(stack.is(item) && stack.getHoverName().equals(god.reward(chapter - 1))
                            && !stack.getHoverName().getString().contains("item.olympus"), "Armor " + item);
                }
                net.minecraft.client.Screenshot.grab(client.gameDirectory,
                        god.id() + (frame == 17 ? "-armor.png" : "-cape.png"),
                        client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            }
        }
        if (worldTicks >= 2220 && worldTicks < 2400) {
            var god = java.util.List.of(God.POSEIDON, God.HADES, God.ARES).get((worldTicks - 2220) / 60);
            int frame = (worldTicks - 2220) % 60;
            if (frame == 0) {
                client.options.setCameraType(CameraType.FIRST_PERSON);
                client.options.fov().set(80);
                for (int i = 15; i < 18; i++) {
                    var hint = dev.xylonity.olympus.client.AscentScreen.trialHint(god.trials.get(i)).getString();
                    check(!hint.contains("ascent.") && !hint.contains("%s") && god.trials.get(i).implemented(), hint);
                }
                var server = client.getSingleplayerServer();
                var id = client.player.getUUID();
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(id);
                    p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                    var level = server.getLevel(TartarosWorld.KEY);
                    if (god == God.POSEIDON) p.teleportTo(level, 185, 106, 1, java.util.Set.of(), -92, 12, true);
                    if (god == God.HADES) {
                        var data = Pantheon.of(p);
                        data.release(God.ZEUS);
                        data.claim(God.HADES, id, p.getPlainTextName());
                        data.seat(God.HADES).putInt("step", 15);
                        data.afterHours().putBoolean("kronosDefeated", true);
                        p.setGameMode(GameType.CREATIVE);
                        p.teleportTo(level, 0.5, 96, 182.5, java.util.Set.of(), 0, -8, true);
                    }
                    if (god == God.ARES) p.teleportTo(level, -171, 102, -6, java.util.Set.of(), 70, 18, true);
                });
            }
            if (frame == 55) {
                var start = dev.xylonity.olympus.common.ascent.RegionTrials.start(god);
                check(!client.level.isEmptyBlock(start), "Missing trial " + god);
                if (god == God.HADES) {
                    var cells = new net.minecraft.world.phys.AABB(-9, 95, 193, 10, 100, 198);
                    var prisoners = client.level.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class, cells);
                    check(prisoners.size() == 3 && prisoners.stream().allMatch(v -> v.hasCustomName()
                            && !v.getName().getString().contains("ascent.")), "Three named prisoners visible in cells");
                }
                net.minecraft.client.Screenshot.grab(client.gameDirectory, god.id() + "-vi.png",
                        client.gameRenderer.mainRenderTarget(), 1, _ -> {});
            }
        }
        if (worldTicks == 2400 || worldTicks == 2430) {
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            boolean unlock = worldTicks == 2430;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = server.getLevel(TartarosWorld.KEY);
                p.setGameMode(GameType.CREATIVE);
                if (unlock) {
                    dev.xylonity.olympus.common.ascent.RegionTrials.touch(p,
                            dev.xylonity.olympus.common.ascent.RegionTrials.CELLS.getFirst());
                    p.teleportTo(level, -2.5, 96, 209.5, java.util.Set.of(), -20, 4, true);
                } else {
                    p.teleportTo(level, -5.5, 96, 190, java.util.Set.of(), 0, 0, true);
                }
            });
        }
        if (worldTicks == 2590) {
            var route = new net.minecraft.world.phys.AABB(-10, 95, 202, 10, 102, 221);
            check(!client.level.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class, route).isEmpty(),
                    "Bound soul walks south under real client/server ticks");
            check(!client.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, route).isEmpty()
                    && !client.level.getEntitiesOfClass(net.minecraft.world.entity.monster.skeleton.Skeleton.class, route).isEmpty(),
                    "First escort ambush rendered");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hades-escort.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 2490 || worldTicks == 2610 || worldTicks == 2680) {
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            int frame = worldTicks;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = server.getLevel(TartarosWorld.KEY);
                if (frame == 2490) {
                    p.teleportTo(level, -1.5, 96, 212.5, java.util.Set.of(), 0, 3, true);
                } else {
                    p.setGameMode(GameType.SPECTATOR);
                    if (frame == 2610) p.teleportTo(level, 0.5, 102, 237, java.util.Set.of(), -9, 23, true);
                    else p.teleportTo(level, 0.5, 77, 318, java.util.Set.of(), 0, -9, true);
                }
            });
        }
        if (worldTicks == 2665 || worldTicks == 2740) {
            boolean gate = worldTicks == 2740;
            if (gate) check(client.level.getBlockState(new BlockPos(0, 71, 332)).is(Blocks.LODESTONE), "Gate return lodestone");
            else check(!client.level.isEmptyBlock(new BlockPos(0, 95, 238)), "Southern causeway");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, gate ? "hades-gate.png" : "hades-road.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 2741) {
            // FakePlayer's network handler deliberately ignores teleports.
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(server.getLevel(TartarosWorld.KEY), 0.5, 72, 330, java.util.Set.of(), 0, 0, true);
                dev.xylonity.olympus.common.ascent.RegionTrials.touch(p, new BlockPos(0, 71, 332));
            });
        }
        if (worldTicks == 2758) check(client.player.getBlockZ() == 190, "Return from Hell to the cells");
        if (worldTicks == 2760 || worldTicks == 2790) {
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            boolean collect = worldTicks == 2790;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = server.getLevel(TartarosWorld.KEY);
                if (!collect) {
                    var seat = Pantheon.of(p).seat(God.HADES);
                    seat.putInt("step", 17);
                    seat.putInt("rescued", 7);
                    p.teleportTo(level, 0.5, 72, 327.5, java.util.Set.of(), -32, 0, true);
                } else {
                    dev.xylonity.olympus.common.ascent.RegionTrials.touch(p, new BlockPos(2, 73, 330));
                    dev.xylonity.olympus.common.ascent.RegionTrials.touch(p, new BlockPos(0, 71, 332));
                    if (p.getBlockZ() == 327) p.teleportTo(level, 0.5, 72, 323.5, java.util.Set.of(), 180, 0, true);
                }
            });
        }
        if (worldTicks == 2788) {
            check(client.level.getBlockState(new BlockPos(2, 73, 330)).is(Blocks.SOUL_LANTERN), "Soul collection lantern");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hades-lantern.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 2840) {
            check(client.player.getBlockZ() == 323, "Lodestone cannot skip the return");
            var road = new net.minecraft.world.phys.AABB(-10, 70, 309, 10, 78, 325);
            check(!client.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, road).isEmpty(),
                    "Uphill pursuit visible");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hades-return.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 2860 || worldTicks == 2890) {
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            boolean build = worldTicks == 2890;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = server.getLevel(TartarosWorld.KEY);
                if (!build) {
                    var data = Pantheon.of(p);
                    p.setGameMode(GameType.CREATIVE);
                    data.release(God.HADES);
                    data.claim(God.ARES, id, p.getPlainTextName());
                    data.seat(God.ARES).putInt("step", 15);
                    p.teleportTo(level, -177.5, 96, 1.5, java.util.Set.of(), 45, 0, true);
                } else {
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    dev.xylonity.olympus.common.ascent.RegionTrials.touch(p,
                            dev.xylonity.olympus.common.ascent.RegionTrials.start(God.ARES));
                    p.teleportTo(level, -182, 96, 5, java.util.Set.of(), 45, 0, true);
                    var jamb = new BlockPos(-184, 96, 7);
                    dev.xylonity.olympus.common.ascent.RegionTrials.touch(p, jamb);
                    dev.xylonity.olympus.common.ascent.RegionTrials.touch(p, jamb);
                    p.teleportTo(level, -179.5, 96, 1.5, java.util.Set.of(), 33, -10, true);
                }
            });
        }
        if (worldTicks == 2950) {
            var area = new net.minecraft.world.phys.AABB(-188, 95, 7, -181, 100, 14);
            check(client.level.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class, area).size() == 3,
                    "Three villagers inside the outpost");
            for (int y = 96; y < 98; y++) check(client.level.getBlockState(new BlockPos(-185, y, 7))
                    .is(dev.xylonity.olympus.registry.OlympusBlocks.BARRICADE.get()), "Built barricade " + y);
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "ares-outpost.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 3450) {
            var area = new net.minecraft.world.phys.AABB(-191, 95, -5, -179, 100, 7);
            var first = client.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, area);
            check(first.size() == 4 && first.stream().anyMatch(m -> m.getZ() > 3), "First wave approaches the north wall");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "ares-raid.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 3460 || worldTicks == 3510) {
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            boolean dive = worldTicks == 3510;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = server.getLevel(TartarosWorld.KEY);
                var data = Pantheon.of(p);
                if (!dive) {
                    data.release(God.ARES);
                    data.claim(God.POSEIDON, id, p.getPlainTextName());
                    data.seat(God.POSEIDON).putInt("step", 16);
                    p.teleportTo(level, 269.5, 115, 10.5, java.util.Set.of(), -118, 26, true);
                } else {
                    data.seat(God.POSEIDON).putInt("progress", 7);
                    data.seat(God.POSEIDON).putLong("attempt", level.getGameTime() + 400);
                    p.teleportTo(level, 263.5, 102, 0.5, java.util.Set.of(), -110, 14, true);
                }
            });
        }
        if (worldTicks == 3505 || worldTicks == 3545) {
            boolean dive = worldTicks == 3545;
            check(client.level.getBlockState(new BlockPos(270, 101, -3)).is(Blocks.WATER), "Submerged port hatch");
            check(client.level.getBlockState(new BlockPos(294, 106, 0)).is(Blocks.BELL), "Flagship bell");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, dive ? "poseidon-dive.png" : "poseidon-course.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 3546) {
            var server = client.getSingleplayerServer();
            var id = client.player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).teleportTo(server.getLevel(TartarosWorld.KEY),
                    268.5, 102, 0.5, java.util.Set.of(), 70, 0, true));
        }
        if (worldTicks == 3562) {
            var area = new net.minecraft.world.phys.AABB(260, 100, -5, 268, 107, 6);
            check(client.level.getEntitiesOfClass(net.minecraft.world.entity.monster.ElderGuardian.class, area).size() == 1,
                    "One guardian pursues the swimmer");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "poseidon-hunter.png",
                    client.gameRenderer.mainRenderTarget(), 1, _ -> {});
        }
        if (worldTicks == 3580) {
            client.options.fov().set(70);
            writeReport(true, "");
            finished = true;
            client.stop();
        }
    }

    private static int stormTarget(net.minecraft.server.level.ServerPlayer player, double distance) {
        var mob = net.minecraft.world.entity.EntityTypes.HUSK.create(player.level(), EntitySpawnReason.COMMAND);
        mob.setPos(player.position().add(0, 0, distance));
        mob.setNoGravity(true);
        mob.setNoAi(true);
        mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        mob.setHealth(100);
        player.level().addFreshEntity(mob);
        return mob.getId();
    }

    private static void checkOlympusKeys(Minecraft client) {
        var defaults = java.util.Map.of("journal", "j", "gift", "g", "ultimate", "v", "hud_editor", "right.shift");
        for (String action : defaults.keySet()) {
            var matches = java.util.Arrays.stream(client.options.keyMappings)
                    .filter(key -> key.getName().equals("key.olympus." + action)).toList();
            check(matches.size() == 1, "Registered one key for " + action);
            var key = matches.getFirst();
            check(key.getCategory().id().equals(Olympus.of("ascent"))
                    && key.getCategory().label().getString().equals("Olympus"), "Olympus category for " + action);
            var original = key.getKey();
            check(key.saveString().equals("key.keyboard." + defaults.get(action)), "Default key for " + action);
            var replacement = client.options.keyJump.getDefaultKey();
            try {
                key.setKey(replacement);
                net.minecraft.client.KeyMapping.resetMapping();
                check(key.getTranslatedKeyMessage().getString().equals(replacement.getDisplayName().getString()),
                        "Remapped key label for " + action);
            } finally {
                key.setKey(original);
                net.minecraft.client.KeyMapping.resetMapping();
            }
        }
    }

    private static void checkIcarusPoses() {
        var model = IcarusWingsModel.create(false);
        var state = new AvatarRenderState();
        var left = model.root().getChild("left_wing");
        var right = model.root().getChild("right_wing");
        var tip = left.getChild("primary_6");
        model.setupAnim(state);
        float folded = tip.zRot;
        float restingAngle = left.zRot;
        state.isFallFlying = true;
        state.setRenderData(IcarusFlight.POSE, new IcarusFlight.Pose(1, 0));
        model.setupAnim(state);
        float pivot = left.y;
        check(pivot > 4 && pivot < 10 && pivot == right.y && left.zRot == -right.zRot,
                "Both flight pivots stay on the torso");
        check(Math.abs(tip.zRot) > Math.abs(folded), "Primary feathers open when gliding");
        state.setRenderData(IcarusFlight.POSE, new IcarusFlight.Pose(1, 1));
        state.ageInTicks = 3.5F;
        model.setupAnim(state);
        float upstroke = left.xRot;
        state.ageInTicks = 10.5F;
        model.setupAnim(state);
        check(Math.abs(left.xRot - upstroke) > 0.6F && left.xRot == right.xRot && left.y == pivot,
                "Powered strokes move both wings around fixed pivots");
        // The head is above Y = 0 in model space. Check the feather geometry as well as the joints.
        float[] front = {Float.POSITIVE_INFINITY};
        for (int power = 0; power <= 1; power++) {
            state.setRenderData(IcarusFlight.POSE, new IcarusFlight.Pose(1, power));
            for (int frame = 0; frame < (power == 0 ? 1 : 28); frame++) {
                state.ageInTicks = frame * 0.5F;
                model.setupAnim(state);
                model.root().getExtentsForGui(new PoseStack(), point -> front[0] = Math.min(front[0], point.y()));
            }
        }
        check(front[0] >= 0, "Feathers stay behind the head during gliding and powered flight");
        state.isFallFlying = false;
        state.setRenderData(IcarusFlight.POSE, new IcarusFlight.Pose(0, 0));
        model.setupAnim(state);
        check(tip.zRot == folded && left.zRot == restingAngle, "Landing restores folded feathers");
    }

    private static void setupScene(Minecraft client) {
        var server = client.getSingleplayerServer();
        var player = server.getPlayerList().getPlayer(client.player.getUUID());
        var level = player.level();
        var fixture = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(OlympusGameTests.LOOT_FIXTURE);
        check(fixture != null, "Personal chest survived restart");
        var owner = new net.neoforged.neoforge.common.util.FakePlayer(level, OlympusGameTests.LOOT_OWNER);
        var oldClaim = fixture.createMenu(1, owner.getInventory(), owner);
        check(oldClaim instanceof dev.xylonity.olympus.common.event.PersonalChest
                && oldClaim.getSlot(0).container.isEmpty(), "Personal claim survived restart");
        oldClaim.removed(owner);
        var partial = new net.neoforged.neoforge.common.util.FakePlayer(level, OlympusGameTests.LOOT_PARTIAL);
        var remaining = fixture.createMenu(3, partial.getInventory(), partial);
        var leftovers = remaining.getSlot(0).container;
        check(!leftovers.isEmpty() && leftovers.countItem(net.minecraft.world.item.Items.FLINT_AND_STEEL) == 0,
                "Partial personal claim survived restart without restoring the guaranteed tool");
        remaining.removed(partial);
        var freshClaim = fixture.createMenu(2, player.getInventory(), player);
        check(!freshClaim.getSlot(0).container.isEmpty(), "New player gets loot after restart");
        freshClaim.removed(player);
        player.setGameMode(GameType.CREATIVE);
        // The disposable world copy may still contain this test player's previous rewards.
        player.getInventory().clearContent();
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(OlympusItems.ICARUS_WINGS.get()));
        // Keep the rendering fixtures clear of terrain and previously generated test structures.
        BlockPos origin = new BlockPos(player.getBlockX(), 160, player.getBlockZ());
        player.teleportTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        // A persistent titan from a previous run can intercept the thunderbolt.
        for (var old : level.getEntitiesOfClass(dev.xylonity.olympus.common.ascent.Kronos.class,
                player.getBoundingBox().inflate(32))) old.discard();
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                level.setBlockAndUpdate(origin.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            }
        }
        player.setYRot(0);
        player.setXRot(0);
        var inventory = CuriosApi.getCuriosInventory(player).orElseThrow();
        for (var slot : List.of("head", "bracelet", "feet")) {
            var item = switch (slot) {
                case "head" -> OlympusItems.HELMET_OF_HADES.get();
                case "bracelet" -> OlympusItems.BRACERS_OF_ZEUS.get();
                default -> OlympusItems.HERMES_SANDALS.get();
            };
            var stack = new ItemStack(item);
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            inventory.setEquippedCurio(slot, 0, stack);
        }
        int index = 0;
        for (var entry : OlympusEntities.ENTITIES.getEntries()) {
            var entity = entry.get().create(level, EntitySpawnReason.COMMAND);
            entity.setPos(player.position().add((index % 5 - 2) * 3, 1, 4 + 3 * (index / 5)));
            index++;
            entity.setNoGravity(true);
            if (entity instanceof net.minecraft.world.entity.Mob mob) {
                // Keep the renderer fixtures in view and safe from the spear projectiles.
                mob.setNoAi(true);
                mob.setPermanentlyInvulnerable(true);
            }
            level.addFreshEntity(entity);
        }
        for (var entry : OlympusParticles.PARTICLES.getEntries()) {
            ParticleOptions options;
            if (entry.get() == OlympusParticles.POSEIDON_GEYSER.get()) {
                options = new net.minecraft.core.particles.GeyserParticleOptions(OlympusParticles.POSEIDON_GEYSER.get(), 3);
            } else if (entry.get() == OlympusParticles.POSEIDON_GEYSER_PLUME.get()) {
                options = new net.minecraft.core.particles.GeyserParticleOptions(OlympusParticles.POSEIDON_GEYSER_PLUME.get(), 3);
            } else if (entry.get() == OlympusParticles.POSEIDON_GEYSER_BASE.get()) {
                options = new net.minecraft.core.particles.GeyserBaseParticleOptions(OlympusParticles.POSEIDON_GEYSER_BASE.get(), 3, 1);
            } else if (entry.get() == OlympusParticles.POSEIDON_GEYSER_POOF.get()) {
                options = new net.minecraft.core.particles.GeyserBaseParticleOptions(OlympusParticles.POSEIDON_GEYSER_POOF.get(), 3, 1);
            } else {
                options = (ParticleOptions) entry.get();
            }
            level.sendParticles(options, player.getX(), player.getY() + 1, player.getZ() + 3, 3, 0.2, 0.2, 0.2, 0.01);
        }
        sceneReady = true;
    }

    private static void adjust(Minecraft client, String key, int from, int to) {
        for (int value = from; value != to; value = (value + 100) % 125) {
            pressJournalButton(client, net.minecraft.network.chat.Component.translatable("olympus.hud." + key, value));
        }
    }

    private static void pressJournalButton(net.minecraft.client.Minecraft client, String key) {
        pressJournalButton(client, net.minecraft.network.chat.Component.translatable(key));
    }

    private static void pressJournalButton(Minecraft client, net.minecraft.network.chat.Component label) {
        for (var child : client.gui.screen().children()) {
            if (child instanceof net.minecraft.client.gui.components.Button button && button.active && button.getMessage().equals(label)) {
                button.onPress(null);
                return;
            }
        }
        throw new AssertionError("Missing journal button " + label);
    }

    private static void check(boolean condition, String message) {
        if (!condition) fail(message);
        CHECKS.add(message);
    }

    private static void fail(String message) {
        writeReport(false, message);
        finished = true;
        throw new IllegalStateException("Olympus client regression failed: " + message);
    }

    private static void writeReport(boolean passed, String failure) {
        try {
            var report = new LinkedHashMap<String, Object>();
            report.put("passed", passed);
            report.put("minecraft", "26.3");
            report.put("neoforge", System.getProperty("olympus.testNeoForgeVersion", "26.3.0.92"));
            report.put("renderedFrames", frames);
            report.put("worldTicks", worldTicks);
            report.put("checks", CHECKS);
            report.put("failure", failure);
            Path path = Path.of(System.getProperty("olympus.clientTestReport"));
            Files.createDirectories(path.getParent());
            Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(report));
            Olympus.LOGGER.info("Olympus client regression passed={}, frames={}, checks={}", passed, frames, CHECKS.size());
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Could not write client regression report", exception);
        }
    }
}
