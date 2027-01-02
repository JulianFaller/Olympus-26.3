<p><img src="https://i.imgur.com/ibQFISb.png" width="1124" height="258"></p>
<p style="text-align: center;"><a href="https://discord.gg/Pxj3gdhGj8" target="_blank" rel="nofollow noopener"><img src="https://media.forgecdn.net/attachments/description/1018043/description_a255b953-62ec-43d7-b4b3-8a1a94b36bac.png" alt=""></a> &nbsp;<a href="https://www.curseforge.com/minecraft/mc-mods/curios" target="_blank" rel="nofollow noopener"><img src="https://media.forgecdn.net/attachments/description/1667111/description_07ca6e33-5cf2-473a-a519-d95733922700.png" width="190" height="64"></a> &nbsp;<a href="https://www.curseforge.com/minecraft/mc-mods/geckolib" target="_blank" rel="nofollow noopener"><img src="https://media.forgecdn.net/attachments/description/1018043/description_1b32b3dd-8aa3-4fa4-b6f4-d7c186884e91.png" alt=""></a> &nbsp;<a href="https://www.curseforge.com/minecraft/mc-mods/olympus-mythology" target="_blank" rel="nofollow noopener"><img src="https://media.forgecdn.net/attachments/description/1018043/description_d108d080-9787-40f4-9eab-b5a715e7826b.png" alt=""></a> &nbsp;</p>
<p>&nbsp;</p>
<p><strong>Olympus!</strong> is a mod that adds artifacts from the Greek mythological pantheon to the game, each with its own unique abilities and properties. Each artifact you acquire during your adventures, grants you new abilities in combat, quality of life, and farming. The mod also provides new decorative blocks, mobs for battle, and themed structures.<br><br><em>The mod requires <a href="Curios API" target="_blank" rel="nofollow noopener">Curios API</a> and <a href="https://www.curseforge.com/minecraft/mc-mods/geckolib" target="_blank" rel="nofollow noopener">GeckoLib</a> (for Minecraft 26.3) to work.</em><br><br>This mod is <strong>highly configurable</strong> through the config file. For any questions, problems, contributions, new ideas about content/mods, and more, you can join our <a href="https://www.curseforge.com/linkout?remoteUrl=https://discord.com/invite/Pxj3gdhGj8" target="_blank" rel="nofollow noopener">official Discord</a> and comment in the appropriate channels.<br><br></p>

## NeoForge 26.3 port

This port preserves Olympus by **Xylonity and mongoose_artist**, its original gameplay values, and the separate source and asset licenses. It targets Minecraft **26.3** and requires NeoForge **26.3.0.92 or newer**, Java **25**, Curios **17.0.0-beta.3+26.3 or newer for 26.3**, and GeckoLib **5.5.7 or newer for 26.3**. The disabled Fabric scaffold is not part of this port.

The migration adapts Renderpearl pipelines and reversed depth, model submission and enchanted Curios rendering, entity interpolation, damage cooldowns, item attack animations, bone meal APIs, biome sampling, world generation data, recipe unlock criteria, and shader interfaces. Existing textures, models, artifact values, and original attribution are retained.

NeoForge 26.3 uses synced configs in place of the old server config type. The file remains named `olympus-server.toml`. When bringing over customized world settings, copy the old world's `serverconfig/olympus-server.toml` to `syncedconfig/olympus-server.toml` in that world; the global fallback is `config/olympus-server.toml`.

### Ascent to Olympus

Find and rebind all three shortcuts under **Options → Controls → Key Binds → Olympus**. Reset individual entries to restore the defaults if you used an earlier build.

On joining a world for the first time, choose Zeus, Poseidon, Hades or Ares. Each seat belongs to one UUID across all dimensions. The fifth player can play without a god if every seat is occupied. Existing worlds also start with an empty roster. Back up your world before upgrading and install the same jar on the server and all clients.

Select **Gods** during selection or in the journal to see available seats and each player's online status, chapter and completed trials. Reopen the journal to refresh the list. The percentage counts completed trials out of 30. Chapters I–V retain their original rewards. The next page shows the playable Zeus VI chapter and marks future trials as pending. The gate location appears above the roster, including for visitors without a seat. **Open only** hides completed tasks until you select **Show all**. The journal asks you to confirm the item and quantity before an offering.

For a quieter HUD, press **Right Shift**, select a panel and enable **Options → HUD → Dynamic**. That panel appears during tracked Olympus cooldowns and for five seconds after you deal or take damage in combat. The abilities panel also stays visible while you have active summons. Each panel starts with Dynamic off. Leave it off for wing heat to keep flight warnings visible outside combat.

Use the **Everyday**, **PvP** and **Exploration** tabs to switch HUD profiles. Your existing layout becomes **Everyday**. The other two start with default settings. Switching tabs saves your edits and the game remembers the last profile. Each profile has its own panel positions, sizes, visibility, opacity, dynamic mode, snapping and ready sound. Reset affects only the active profile. Camera shake, filters and the journal task filter apply to all profiles.

Enable **Options → Audio → Ready sound** to hear a short chime when your blessing, ultimate or a tracked relic becomes ready. This local setting starts off and works even with the ability panel hidden. Cooldowns ending on the same tick share one chime.

Under **Options**, the following settings apply to all profiles. Use **Back** to return to the layout editor.

- **Effects** controls the Hades and stun filters and Olympus particle density. Vanilla particles, including boss attack markers, keep their normal settings.
- **Audio** adjusts ability sounds and alerts independently in 25% steps. Alerts include the wing heat bell, Kronos warning cues and the optional ready chime. The ready chime switch still belongs to the active profile.
- **Gameplay** controls completed journal tasks, quest messages, damage numbers and Icarus thrust. Hold jump while gliding by default, or select toggle mode and tap jump to start or stop thrust. Landing clears it. Incoming damage appears to the left of the crosshair and outgoing damage to the right when enabled. Orange stars mark critical hits, blue bolts mark lightning and green plus signs mark healing. Stun duration remains visible with the screen filter off.
- **Accessibility** controls camera shake, HUD colors and gentle lightning. Choose the original colors, blue/orange or yellow/pink. Gentle lightning dims Olympus bolts, removes their flicker and sparks and suppresses the stun filter. Stun still affects gameplay.

Press **J** for the journal, **G** for the blessing after three trials and **V** for the ultimate after fifteen. Remap these keys in Controls. Only the current trial counts. Bring offerings in your main hand and confirm in the journal. Chapters II, III and IV grant sealed relics, except that Poseidon receives a vanilla trident with Unbreaking III, Mending and Riptide III in chapter IV. Old loot and copies without the active seal no longer grant their powers. Right-click with the Eagle Eye of Zeus to highlight hostile mobs and eligible PvP opponents within 100 blocks for ten seconds, even through walls. Adjust `eagleEyeRadius` in `[ascent]`. The thunderbolt strikes like a trident. Hold use for half a second and release to throw a bolt that calls down lightning on impact. The first eligible target takes lightning damage. This includes passive animals and opposing players where PvP is enabled. The relic stays in your hand and can be thrown again after three seconds by default. For a lost relic, hold a lodestone and select Recall in its journal chapter, or run `/olympus recall 1`, `2` or `3` with the corresponding number. Reissuing a relic invalidates its old seal.

Press **Right Shift** to edit the HUD. Drag each preview, use the arrow keys for fine adjustments and scroll or click +/− to resize it. Select a preview and open **Options** to hide it, cycle background opacity in 25% steps or toggle snapping. The arrow keys ignore snapping. Camera shake, the Hades overlay and the lightning stun filter each have their own switch. Close with Esc or Right Shift to save locally in `config/olympus-hud.properties`. Hover over any journal task for locations, recipes and completion requirements. Chapters II–IV show the reward’s inventory icon. The journal toggles the quest tracker in the upper right. Icons above the hotbar show the blessing, ultimate and active relic cooldowns. Each relic keeps its HUD slot when another cooldown ends. Relic tooltips show the owner and any seal warnings. Hold **Shift** to check a valid seal or inspect any Ares, Hades or Hermes flight set piece for its bonus, missing equipment slots and any seal or shield charge requirements. In the server configuration, `[ascent]` → `creativeRelics` lets Creative players use unsealed relics without completing trials. It defaults to false. Zeus PvP damage and stun times are separate from mob values under `thunderboltPlayerDamage`, `bracersPlayerDamage`, `bracersPlayerMinStunSeconds` and `bracersPlayerMaxStunSeconds`.

### After Hours · 4.0.0 alpha 2

After rank V, call Kronos from the journal or use `/olympus kronos` on open ground. A solo call starts immediately. In a group, all online non-spectators must gather within 16 blocks of the site and accept the invitation within 120 seconds. The caller is already ready. Cancelling leaves the old gate and cooldown untouched. Late arrivals can help. Each extra participant adds 65% health and 8% damage by default, up to 40% extra damage. Death, departure and disconnection have a 30-second grace period. See `[encounters]` in the synced config.

Leave the blue circles, get behind his sickle, jump the fire ring and sidestep the white lines. His sickle drains health. When the clock appears, reach the gold center or move beyond the hour marks before time slows. At half health Kronos attacks faster, fires three beams and follows the clock with three lightning strikes. Keep moving between strikes. In multiplayer, sneak within 2.5 blocks of a trapped ally for one second to break the soul prison. At 15% health Kronos enters divine form. Step outside the fire ring before each pulse. The aura pauses during rescues. See [the German guide and checklist](2.0.0-Update.md) for all paths and administration. The synced config section `[ascent]` controls cooldowns, range, damage and boss health.

At the thirteenth strike, walk through the glowing gate. Everyone can enter. The return gate stands six blocks south of arrival. Head north through the clock tower to watch the bridge. By default it rises after eight minutes, becomes solid at 8:30 and cracks ten seconds before the next ten-minute cycle. Check the warning before crossing. The east, south and west paths stay open. The descending stairs begin southeast of the arrival point.

A victory sets a worldwide cooldown of seven Overworld days. A successful rematch summon closes the entrance. The exit leads to world spawn until victory relocates the gate or an aborted encounter restores it. If placement fails, clear a 3 × 3 floor with four air blocks above within eight blocks of the announced coordinates. The server retries while the chunk is loaded. A proven legacy victory gets a gate near world spawn. Back up older worlds first.

Admins can run a reward-free rehearsal with `/olympus kronos summon [player]`. The rehearsal leaves the gate, victory and cooldown alone. Use `/olympus quest completeall [players]` to finish through V or `/olympus quest preview 6` through `10` to inspect later chapters after unlocking VI. The other paths beyond V, chapters VII–X and additional ultimate abilities are still in development.

#### Zeus VI · Chains of Heaven

1. After rank V and a world victory over Kronos, cross the northern bridge. Near (0, 96, −184), use Eagle Eye. Right-click the sparkling gilded anchor within 10 seconds.
2. Stand just north of the anchors and face north. Charge the Thunderbolt for half a second and release it at each glowing conductor from left to right. Aim a little high at longer range. You have 18 seconds from the first hit. A wrong conductor resets the sequence.
3. Hit the highest light on the fallen tower within 12 seconds and wait for the lightning to reach it. If the light fades, recharge the right conductor. The synced section `[zeusTrial]` controls the three windows and armor values.

The Boots of Zeus arrive once there is room in your inventory. Only the current owner of the matching Zeus seal receives armor, toughness and knockback resistance. Repair them with a netherite ingot at an anvil. If lost, hold a lodestone and choose Recall in chapter VI. Replacements invalidate old boots and do not retain enchantments. The creative tab shows an unsealed preview.

Hold **Shift** over a relic to compare its stats and set requirements with the equipped relic. Olympus items warn you once when durability drops below 10%. The abilities panel counts Hades’ temporary army and bident minions separately.

The server’s `[friendlyFire]` section controls allied hits separately for each listed ability. All switches default to off. Enabling one still respects server PvP and team restrictions.

### The Minotaur's labyrinth

Look for a small marble pavilion with a gold crest in new plains, sunflower plains, savanna, desert or meadow chunks. The ladder leads to one of four underground mazes. Watch for webs over magma. In the arena, the Minotaur roars and lowers its horns before charging in a straight line. Dodge sideways. When mob griefing is enabled it can smash cracked Pentelic marble bricks.

Use `/locate structure olympus:minotaur_labyrinth` to find a dungeon with commands. Each participant receives a horn after defeating the boss. The horn, wings and Pegasus are available to every player.

- **Wings of Icarus** — Craft with feathers on either side of the horn in the top row, feathers around honeycomb in the middle, and air cloud blocks in the bottom corners. An anvil accepts Unbreaking and Mending books for these wings. Neither enchantment prevents overheating. Equip in the chest slot, begin gliding as with an elytra, then hold Jump and look where you want to fly. After 12 seconds at or above Y 200, heat reaches 100%, the wings are destroyed and you fall immediately. While gliding, the HUD shows speed in blocks per second, current altitude and critical altitude. Enable camera banking under **Right Shift → Options → Gameplay**. A countdown appears while the wax heats up and disappears as soon as it cools. The heat bar changes from blue to orange to red and a bell sounds at 80%. Heat stays with each pair when removed. Wear the wings below Y 200 to cool them.
- **Pegasus** — Use the horn in your main hand with a golden apple in your off hand on open, flat ground. Both are consumed on success. Tame the horse by riding it, equip a saddle, then jump and hold Forward. Look up to climb or down to dive. Release Forward to descend gently.

### Medusa's temple

Look for a green-roofed marble temple on dry, gently sloping ground in newly generated plains, sunflower plains, savannas, forests, birch forests or flower forests. Use `/locate structure olympus:gorgon_temple` to find one. Two treasure rooms flank the eye mosaic.

When Medusa's eyes flare, look away or move behind a column before the two-second warning ends. Dodge the venom spat by her snakes, leave the green circle before the tail sweep and watch for venomous snakes. At half health her mask breaks and she attacks faster with five venom shots per volley.

Medusa drops her head and three to six scales. Right-click with the head to petrify visible monsters within 14 blocks in front of you for three seconds. The 25-second cooldown starts only on a hit. Use the scales to craft or repair the Aegis of Athena. Adjust the encounter and rewards in the `[medusa]` section of `olympus-server.toml`.

### Aegis of Athena

Craft the Aegis with a Gorgon scale between two gold ingots in the top row, Medusa's head between two more scales in the middle and a shield in the bottom center. The recipe consumes the head. Blocking a hostile mob's melee attack petrifies it for 2.5 seconds. The effect recharges for 10 seconds while ordinary blocking remains available. Repair the shield with Gorgon scales at an anvil.

### Encounters in the Overworld

- **Cursed hoplites** spawn on dark, open ground in groups of two or three. When nearby soldiers focus on the same enemy, their phalanx reduces frontal damage by 65%. Flank them, strike during a spear thrust or petrify a soldier to break the formation. Approach the courtyard spawner in the Spartan barracks to face two hoplites, then a captain with two guards. Look for level ground in plains, savannas, meadows and deserts. Find one with `/locate structure olympus:spartan_barracks`.
- **The Hydra** lives in swamps and mangrove swamps. Find its arena with `/locate structure olympus:hydra_lair`. Dodge the marked venom pools and tail sweep. At 75%, 50% and 25% health it can lose a head. Burn the Hydra within five seconds to seal the wound or two heads grow back and the boss heals. Its last head stays attached. Hold the Hydra key inside the lair to see the coordinates of both side chests. Missing chests return at their original spots if the space is clear and the floor is intact. Both contain flint and steel. Surround a Hydra fang with eight arrows to craft eight Poison II arrows.
- **Sirens** hunt in oceans and lure players into the water. Break line of sight or petrify the singer to escape. Poseidon’s crown protects against the song. Sneaking alone does not. Swim near the spawner in the sunken temple on the deep ocean floor to face two sirens, then three. Use `/locate structure olympus:sunken_temple` to find one.

Structures generate in new chunks. Tune these encounters and the shield in the `[hoplites]`, `[hydra]`, `[siren]` and `[aegis]` sections of `olympus-server.toml`.

### Arena rematches

Medusa, the Hydra, the Minotaur and the Hoplite Captain give a three-second warning before engaging. Boss bars show health and mark phase changes. Each defeated structure boss returns after ten Overworld days when its original spawn is loaded and clear. The sunken temple and Spartan barracks spawners recharge after ten Overworld days. Existing structures keep their original guards until an admin resets the dungeons. The Parthenon harpy waves reset after three Overworld days. Open **J → Gods → Locations** to see discovered sites in your dimension, including ready dungeons and landmarks. Timers use Minecraft days and hours. Undiscovered cooldowns appear without coordinates. Approximate coordinates (≈) from older saves update on your next visit. Reopen the journal to refresh the list.

### Discoveries

The first time you enter an Olympus structure, its name appears for 3.5 seconds. Each location counts separately, even for the same type of structure. Discoveries stay with your character through death and rejoining. Spectator visits do not count.

### Reset generated dungeons (admins)

Back up the world first. Run `/olympus dungeon reset` to save and scan all dimensions, including unloaded regions. Wait for the count, leave the dungeons, then use `/olympus dungeon reset confirm` from the same account or console within five minutes. Use `/olympus dungeon reset cancel` to stop the scan or remaining resets. Completed changes remain.

This restores the six combat dungeons in place, keeping their rotation and layout. Template blocks overwrite player builds and containers. Loose items and XP at those blocks, remaining personal chest loot, old key access and respawn timers are cleared. Bosses, guards and the Parthenon spawner are restored. Player inventories and the three supply landmarks are unaffected. Occupied, incomplete or incompatible sites are skipped. Large saves may take time to scan.

### Personal chest loot

Deal damage to a dungeon boss or its guards to earn a personal key and your own share of the boss drops. The key goes directly into your inventory. If your inventory is full or you disconnect, pending rewards wait for you in that dimension. Complete both waves in the sunken temple, Spartan barracks or Parthenon for the reward. Damage during either wave counts.

Hold your key and use a locked chest. One key unlocks all chests at that site for you for this victory. Each chest rolls separately for each player. Every combat dungeon chest includes one random artifact from the Parthenon pool, such as the sandals of Hermes. You can reopen it for leftovers after a restart. Collect your loot before the next respawn, when the locks reset and old keys expire. The Parthenon key can also be spent on Zeus’ offering. The three unguarded supply landmarks keep their one-time personal loot. Hoppers and deposits remain disabled.

A chest has a 10% chance to roll an explorer map at each of four sites. Hermes’ waystation points to the labyrinth, the spring of Artemis to the Gorgon temple, the forge of Hephaestus to the Spartan barracks and the sunken temple to the Hydra lair. A map drops only if the search finds its destination.

### Overworld landmarks

- **Forge of Hephaestus** — Right-click the golden anvil with a pickaxe in your main hand. Strike of Hephaestus mines a 3×3 plane parallel to the face you hit. Sneak to mine one block. Each extra block uses the normal harvest and durability rules. The forge recharges separately for each player after five Minecraft days. Existing forges upgrade the original damaged anvil on your next visit.
- **Spring of Artemis** — Sneak in the central pool to gain two permanent hearts and 5% movement speed. The blessing survives death and can only be claimed once across all springs.
- Check **J → Gods → Locations** for the forge cooldown or blessing status. Change the defaults in `[landmarks]` with `forgeCooldownDays`, `springHearts` and `springSpeedPercent`.

These structures appear in newly generated chunks. Each has one supply chest with a separate loot table. Boss relics still require their encounters.

| Landmark | Biomes | Possible finds | Locate command |
| --- | --- | --- | --- |
| Hermes' waystation | Plains, sunflower plains, savanna, savanna plateau, meadow | Food, honeycomb, saddle, lead, compass | `/locate structure olympus:hermes_waystation` |
| Spring of Artemis | Forest, flower forest, birch forest, old growth birch forest, dark forest, cherry grove | Feathers, arrows, bow, name tag | `/locate structure olympus:artemis_spring` |
| Forge of Hephaestus | Windswept hills, windswept gravelly hills, stony peaks, savanna plateau, badlands, wooded badlands, desert | Raw metals, coal, iron tools, diamond | `/locate structure olympus:hephaestus_forge` |

These landmarks and the Gorgon temple check for dry ground across the rotated site. The maximum height difference from the center is two blocks for the waystation, three for the spring, four for the temple and five for the forge. The barracks also require dry approaches within two blocks of the courtyard elevation.

### Artifact sets

| Equipment | Activation and effect |
| --- | --- |
| Ares helmet, spear in main hand, charged shield in off hand | Kill a monster for healing, Speed II and Haste II. |
| Hades helmet, bident in main hand, amulet in off hand | Record kills with the bident, then sneak and use it to summon a formation of up to three servants within the existing minion cap. |
| Hermes sandals and Wings of Icarus | Hold Jump while gliding for 45% more thrust. |

Zeus grants 12 seconds of Slow Falling after chapter I. The bracers can strike and chain to opposing players when PvP is enabled. After chapter V, Wrath of the Sky strikes the ground around Zeus every half second, even without targets. Visible enemies within ten blocks take damage every second for five seconds. Adjust `zeusStormRadius` and `zeusStormSeconds` in `[ascent]`.

Poseidon’s ultimate sends a breaking wave forward up to 14 blocks, damaging and pushing enemies as it reaches them. It leaves no water blocks.

Adjust flight, heat, boss health, charge damage and set effects under `[mythology]` in `olympus-server.toml`.

### Build and automated verification

Run from this repository with Java 25:

```powershell
.\gradlew.bat build
.\gradlew.bat :neoforge:runGameTestServer
.\gradlew.bat :neoforge:runClientTest
.\gradlew.bat :neoforge:verifyMigration
```

`build` and `check` include the dedicated GameTest suite. `runClientTest` first runs those tests, copies their generated world, opens it through Quick Play, hides its SDL window from the render thread, performs the client checks, and exits. `verifyMigration` combines the build and both suites. No computer-use tools, desktop input, existing saves, or real player accounts are needed. Client verification requires a graphics device and a desktop session.

The test mod lives in `neoforge/src/gameTest/` and is excluded from release JARs. Disposable worlds and logs live under `neoforge/runs/gametest/` and `neoforge/runs/client-test/`; do not store personal worlds there. GameTest replaces its own generated world on each run. The client test mirrors that world into `runs/client-test/saves/OlympusRegressionGenerated` and removes stale files there before starting.

Reports:

- `neoforge/build/reports/gametest/results.xml`: 71 server behavior regression cases.
- `neoforge/build/reports/gametest/client-results.json`: model, render, effect, and network checks from the real client.
- `neoforge/runs/client-test/logs/latest.log`: client resource loading and runtime diagnostics.
- `neoforge/build/libs/olympus-neoforge-26.3-2.2.0.jar`: release artifact.

Server cases cover registered content, normal and elite harpy attributes and AI, Curios slot rules, cup charges and persistence, lethal damage protection and priority, Hades targeting, stun movement, Hermes jump limits, repairs and cooldowns, animal breeding, lightning chains, Ares charging/landing/throwing, Poseidon impact/splash/throwing, Artemis arrows and pet healing, crop growth, climbing roses, clouds, chest unlocking, trial waves and rewards, structure resources, Overworld landmark generation and chest access, Medusa’s temple, gaze and relics, the Aegis, phalanx, Hydra regrowth, siren song, dungeon guardians, and all payload codecs. The client resolves every item in GUI, first person, and third person contexts, cycles held items, and exercises entity renderers, Curios equipment, custom particles, post effects, and network handlers.

These checks validate the listed behavior and runtime paths. They do not prove exhaustive equivalence for every possible world, random AI decision, shader pack, multiplayer setup, or future NeoForge version, and do not replace a visual comparison against the original release.

## GitHub Actions

The saved personal CI template is adapted for this Java/NeoForge project. It uses Java 25 and the checked-in Gradle wrapper, with no Android SDK, APK signing, watch packages, or app update indexes.

- [CI](.github/workflows/ci.yml) runs on branch pushes, pull requests, and manual dispatch. Dependabot branch pushes are excluded because its PR receives the checks. Every ordinary push keeps its run; only an older run of the same PR is cancelled.
- The [shared build action](.github/actions/build-neoforge/action.yml) runs the offline distribution tests and `build :neoforge:verifyMigration`. Linux clients use Xvfb, Mesa software graphics, and a dummy audio driver. Gradle uses its official cache action with the basic GitHub cache provider and a cache directory outside the checkout. Only this repository's trusted `main` builds can write that cache.
- Build artifacts contain the production JAR, available source/Javadoc JARs, `SHA256SUMS`, and `build-info.json`. The primary JAR's embedded mod, Minecraft, NeoForge, and version metadata are verified; the test mod cannot enter the distribution. Artifacts and runtime diagnostics are retained for 14 days. Worlds are excluded.
- [Tag releases](.github/workflows/release.yml) require a `v*` tag matching `v{version}` in `gradle.properties` and a commit in `main` history. For the current version, that is `v2.2.0`. The same shared build produces the exact artifact downloaded by the publication job; only that job receives repository write permission. Assets are uploaded to a draft and downloaded again to verify their SHA-256 before publication. Published tags and conflicting draft assets are never overwritten. A failed publication job can resume identical partial draft assets. GitHub selects the latest stable release using its legacy version ordering.

The trusted repository is explicitly `badnng/Olympus-26.3`, which is itself a fork of the original Olympus project. Its identifier, rather than GitHub's general fork flag, controls distribution. Other forks and PR jobs receive no Telegram credentials. GitHub may require enabling Actions when first using these workflows in a fork. Commit and push the configuration before expecting remote runs; local checks do not mean a hosted workflow has run successfully.

### Optional Telegram delivery

Set these in the target repository's **Settings → Secrets and variables → Actions**:

| Type | Name | Purpose |
| --- | --- | --- |
| Variable | `TELEGRAM_ENABLED` | Set to `true` to enable delivery; otherwise it is skipped. |
| Secret | `TELEGRAM_BOT_TOKEN` | Required when delivery is enabled. |
| Secret | `TELEGRAM_CHAT_ID` | Required: numeric chat ID, `@public_channel`, or an ordinary public `t.me/channel` link. Invite links and display names are rejected. |
| Secret | `TELEGRAM_API_ID` | Optional application API ID. |
| Secret | `TELEGRAM_API_HASH` | Optional application API hash. |

Only non-PR `main` builds of the trusted repository notify Telegram. The notification job downloads the build job's original artifact; it never builds another copy. It sends the primary JAR with the saved HTML message layout and the two buttons **下载 Actions 产物** and **构建详情**.

If either application API credential is missing or blank, the job uses the ordinary Bot API and skips local server cache, compilation, startup, and logout. JARs up to **50,000,000 bytes** are attached; larger files produce a clear explanation and the Actions download link, which requires GitHub login. If both credentials are present and valid, the runner temporarily builds or restores the official pinned Local Bot API executable and can attach up to **2,000,000,000 bytes**. Only the executable is cached; sessions are temporary, logged out, and removed. Invalid complete credentials or failed sends remain errors; sends are not automatically retried after a timeout.

Notifications queue serially within this repository. GitHub concurrency groups do not coordinate different repositories: use a separate bot or arrange cross-repository coordination when sharing a bot. Switching from local back to the ordinary API may require Telegram's documented ten-minute cooldown.

### CI maintenance and offline checks

Action references use full commit SHAs. Dependabot checks weekly and groups their updates. The Gradle distribution has its official SHA-256 pinned. The optional Bot API server source is pinned separately in the CI workflow.

```powershell
python -B -m unittest discover -s .github/scripts -p 'test_*.py'
python -B .github/scripts/build_metadata.py check-tag --project-root . --tag v2.2.0
```

These Python tests use temporary files and mocked HTTP/GitHub responses; they do not send notifications or publish releases. The current actionlint 1.7.12 schema does not yet know `concurrency.queue`; if using that version, ignore only its unknown `queue` key diagnostic after checking that the value remains `max`. Other syntax and expression diagnostics must still fail validation.
