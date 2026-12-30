package dev.xylonity.olympus.test;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.God;
import dev.xylonity.olympus.common.ascent.Pantheon;
import dev.xylonity.olympus.client.OlympusClientEvents;
import dev.xylonity.olympus.client.item.model.IcarusWingsModel;
import dev.xylonity.olympus.client.util.IcarusFlight;
import dev.xylonity.olympus.network.payload.*;
import dev.xylonity.olympus.registry.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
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
    private static int worldTicks;
    private static volatile int headTargetId;
    private static volatile int nearStormTarget;
    private static volatile int farStormTarget;
    private static int frames;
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
        if (worldTicks > 30 && itemIndex < OlympusItems.ITEMS.getEntries().size() && (worldTicks - 31) % 5 == 0) {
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
            client.player.connection.sendCommand("olympus choose hades");
        }
        if (worldTicks == 110) {
            for (var option : dev.xylonity.olympus.common.ascent.God.values()) {
                for (int chapter = 0; chapter < 5; chapter++) {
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
        if (worldTicks == 170) {
            client.getSingleplayerServer().execute(() -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
                var warning = new net.minecraft.nbt.CompoundTag();
                warning.putInt("kronosWarning", 2);
                PacketDistributor.sendToPlayer(player, new dev.xylonity.olympus.common.ascent.AscentView(warning));
            });
        }
        if (worldTicks == 185) {
            check(client.gui.screen() instanceof net.minecraft.client.gui.screens.ConfirmScreen, "Small party warning");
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
            check(client.player.hasEffect(OlympusMobEffects.INVISIBILITY_OF_HADES), "Hades effect synchronized and rendered");
            check(client.gameRenderer.getAppliedPostEffects().contains(STUN), "Lightning stun post-effect applied while rendering");
            ClientPacketDistributor.sendToServer(HermesJumpPayload.INSTANCE);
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
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(client.player.getUUID());
                player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
                player.removeAllEffects();
                player.level().getEntity(titanId).discard();
            });
        }
        if (worldTicks == 1285) {
            client.gui.hud.toggle();
            CHECKS.add("Entity renderers, custom particle groups, Curios glow/glint and payload handlers exercised");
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
        var defaults = java.util.Map.of("journal", "j", "gift", "g", "ultimate", "v");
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

    private static void pressJournalButton(net.minecraft.client.Minecraft client, String key) {
        var label = net.minecraft.network.chat.Component.translatable(key);
        for (var child : client.gui.screen().children()) {
            if (child instanceof net.minecraft.client.gui.components.Button button && button.active && button.getMessage().equals(label)) {
                button.onPress(null);
                return;
            }
        }
        throw new AssertionError("Missing journal button " + key);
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
