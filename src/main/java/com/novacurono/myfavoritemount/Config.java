package com.novacurono.myfavoritemount;

import com.novacurono.myfavoritemount.rarity.MountRarity;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Split into one file per mount (plus one shared file) instead of a single monolithic TOML, both
 * because it was getting too long to navigate and because summonDelaySeconds/invulnerable are no
 * longer per-mount settings - they apply to every mount at once, so they only make sense living
 * in their own shared file. All files land under config/MyFavoriteMount/ (see the registerConfig
 * calls in MyFavoriteMount's constructor).
 */
public class Config {
    private static final ModConfigSpec.Builder COMMON_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder HORSE_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder WOLF_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder PANDA_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder FROG_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder AXOLOTL_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder RAVAGER_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder POLAR_BEAR_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder SNIFFER_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CAT_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder FOX_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder RABBIT_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder LLAMA_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CAMEL_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder GOAT_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder PIG_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder COW_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder SHEEP_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder HOGLIN_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder STRIDER_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder BEE_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder GHAST_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder SPIDER_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder SILVERFISH_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder ARMADILLO_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder TURTLE_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder DOLPHIN_BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder PUFFERFISH_BUILDER = new ModConfigSpec.Builder();

    // "+10% per tier from Common" as requested: Uncommon/Rare/Epic default to 1.1/1.2/1.3.
    private static final double RARITY_UNCOMMON_DEFAULT = 1.1;
    private static final double RARITY_RARE_DEFAULT = 1.2;
    private static final double RARITY_EPIC_DEFAULT = 1.3;
    // Rarity is size-neutral by default - scale multipliers start at 1.0 (no change) but are
    // still exposed as a regular per-rarity setting, same as every other stat.
    private static final double RARITY_SCALE_DEFAULT = 1.0;

    /**
     * Per-rarity multipliers for a single stat (e.g. health, speed). Common is always 1.0 (the
     * baseline the other three tiers multiply from) and isn't configurable - only Uncommon/Rare/
     * Epic have their own TOML entries.
     */
    public static final class RarityMultipliers {
        public final ModConfigSpec.DoubleValue uncommon;
        public final ModConfigSpec.DoubleValue rare;
        public final ModConfigSpec.DoubleValue epic;

        private RarityMultipliers(ModConfigSpec.DoubleValue uncommon, ModConfigSpec.DoubleValue rare,
                                   ModConfigSpec.DoubleValue epic) {
            this.uncommon = uncommon;
            this.rare = rare;
            this.epic = epic;
        }

        public double multiplierFor(MountRarity rarity) {
            return switch (rarity) {
                case COMMON -> 1.0;
                case UNCOMMON -> this.uncommon.get();
                case RARE -> this.rare.get();
                case EPIC -> this.epic.get();
            };
        }
    }

    /**
     * summonDelaySeconds/invulnerable apply to every mount at once - one shared file/section
     * instead of a duplicated per-mount setting.
     */
    public static final class SharedSettings {
        public final ModConfigSpec.DoubleValue summonDelaySeconds;
        public final ModConfigSpec.BooleanValue invulnerable;
        public final ModConfigSpec.BooleanValue showWelcomeMessage;
        public final ModConfigSpec.BooleanValue enableInventories;

        private SharedSettings(ModConfigSpec.DoubleValue summonDelaySeconds, ModConfigSpec.BooleanValue invulnerable,
                                ModConfigSpec.BooleanValue showWelcomeMessage, ModConfigSpec.BooleanValue enableInventories) {
            this.summonDelaySeconds = summonDelaySeconds;
            this.invulnerable = invulnerable;
            this.showWelcomeMessage = showWelcomeMessage;
            this.enableInventories = enableInventories;
        }

        public int getSummonDelayTicks() {
            return (int) Math.round(this.summonDelaySeconds.get() * 20.0);
        }
    }

    /**
     * Fields every mount kind has regardless of how it actually moves.
     */
    public interface CommonMountSettings {
        ModConfigSpec.DoubleValue health();

        ModConfigSpec.DoubleValue scale();

        RarityMultipliers healthRarity();

        RarityMultipliers scaleRarity();
    }

    /**
     * One full set of tunables for a ground-walking mount kind (horse/wolf/panda).
     */
    public static final class MountSettings implements CommonMountSettings {
        public final ModConfigSpec.DoubleValue health;
        public final ModConfigSpec.DoubleValue speed;
        public final ModConfigSpec.DoubleValue jumpStrength;
        public final ModConfigSpec.DoubleValue scale;
        public final RarityMultipliers healthRarity;
        public final RarityMultipliers speedRarity;
        public final RarityMultipliers jumpStrengthRarity;
        public final RarityMultipliers scaleRarity;

        private MountSettings(ModConfigSpec.DoubleValue health, ModConfigSpec.DoubleValue speed,
                               ModConfigSpec.DoubleValue jumpStrength, ModConfigSpec.DoubleValue scale,
                               RarityMultipliers healthRarity, RarityMultipliers speedRarity,
                               RarityMultipliers jumpStrengthRarity, RarityMultipliers scaleRarity) {
            this.health = health;
            this.speed = speed;
            this.jumpStrength = jumpStrength;
            this.scale = scale;
            this.healthRarity = healthRarity;
            this.speedRarity = speedRarity;
            this.jumpStrengthRarity = jumpStrengthRarity;
            this.scaleRarity = scaleRarity;
        }

        @Override
        public ModConfigSpec.DoubleValue health() {
            return this.health;
        }

        @Override
        public ModConfigSpec.DoubleValue scale() {
            return this.scale;
        }

        @Override
        public RarityMultipliers healthRarity() {
            return this.healthRarity;
        }

        @Override
        public RarityMultipliers scaleRarity() {
            return this.scaleRarity;
        }
    }

    /**
     * The axolotl moves completely differently from the other mounts (friction-based walking on
     * land, impulse-based swimming with a vertical component in water), so a single "speed" value
     * can't represent it well - it gets its own land/water speeds instead of speed+jumpStrength.
     */
    public static final class AxolotlSettings implements CommonMountSettings {
        public final ModConfigSpec.DoubleValue health;
        public final ModConfigSpec.DoubleValue landSpeed;
        public final ModConfigSpec.DoubleValue waterSpeed;
        public final ModConfigSpec.DoubleValue verticalSpeed;
        public final ModConfigSpec.DoubleValue scale;
        public final RarityMultipliers healthRarity;
        public final RarityMultipliers landSpeedRarity;
        public final RarityMultipliers waterSpeedRarity;
        public final RarityMultipliers verticalSpeedRarity;
        public final RarityMultipliers scaleRarity;

        private AxolotlSettings(ModConfigSpec.DoubleValue health, ModConfigSpec.DoubleValue landSpeed,
                                 ModConfigSpec.DoubleValue waterSpeed, ModConfigSpec.DoubleValue verticalSpeed,
                                 ModConfigSpec.DoubleValue scale, RarityMultipliers healthRarity,
                                 RarityMultipliers landSpeedRarity, RarityMultipliers waterSpeedRarity,
                                 RarityMultipliers verticalSpeedRarity, RarityMultipliers scaleRarity) {
            this.health = health;
            this.landSpeed = landSpeed;
            this.waterSpeed = waterSpeed;
            this.verticalSpeed = verticalSpeed;
            this.scale = scale;
            this.healthRarity = healthRarity;
            this.landSpeedRarity = landSpeedRarity;
            this.waterSpeedRarity = waterSpeedRarity;
            this.verticalSpeedRarity = verticalSpeedRarity;
            this.scaleRarity = scaleRarity;
        }

        @Override
        public ModConfigSpec.DoubleValue health() {
            return this.health;
        }

        @Override
        public ModConfigSpec.DoubleValue scale() {
            return this.scale;
        }

        @Override
        public RarityMultipliers healthRarity() {
            return this.healthRarity;
        }

        @Override
        public RarityMultipliers scaleRarity() {
            return this.scaleRarity;
        }
    }

    /**
     * The frog keeps the horse-style land jump every other ground mount has, but also gets an
     * axolotl-style swim control while submerged - so on top of speed/jumpStrength it needs its
     * own waterSpeed/verticalSpeed. Unlike the axolotl, the frog does not override {@code travel()}
     * with custom physics; it relies on vanilla {@code LivingEntity.travel()}'s generic
     * water-swimming branch. That branch only blends in the MOVEMENT_SPEED attribute when the
     * entity has WATER_MOVEMENT_EFFICIENCY > 0 (frogs don't), so the "speed" field has zero effect
     * on swim speed - waterSpeed/verticalSpeed instead directly scale the rider's steering input
     * vector while submerged (see MountFrog#getRiddenInput).
     */
    public static final class FrogSettings implements CommonMountSettings {
        public final ModConfigSpec.DoubleValue health;
        public final ModConfigSpec.DoubleValue speed;
        public final ModConfigSpec.DoubleValue jumpStrength;
        public final ModConfigSpec.DoubleValue waterSpeed;
        public final ModConfigSpec.DoubleValue verticalSpeed;
        public final ModConfigSpec.DoubleValue scale;
        public final RarityMultipliers healthRarity;
        public final RarityMultipliers speedRarity;
        public final RarityMultipliers jumpStrengthRarity;
        public final RarityMultipliers waterSpeedRarity;
        public final RarityMultipliers verticalSpeedRarity;
        public final RarityMultipliers scaleRarity;

        private FrogSettings(ModConfigSpec.DoubleValue health, ModConfigSpec.DoubleValue speed,
                              ModConfigSpec.DoubleValue jumpStrength, ModConfigSpec.DoubleValue waterSpeed,
                              ModConfigSpec.DoubleValue verticalSpeed, ModConfigSpec.DoubleValue scale,
                              RarityMultipliers healthRarity, RarityMultipliers speedRarity,
                              RarityMultipliers jumpStrengthRarity, RarityMultipliers waterSpeedRarity,
                              RarityMultipliers verticalSpeedRarity, RarityMultipliers scaleRarity) {
            this.health = health;
            this.speed = speed;
            this.jumpStrength = jumpStrength;
            this.waterSpeed = waterSpeed;
            this.verticalSpeed = verticalSpeed;
            this.scale = scale;
            this.healthRarity = healthRarity;
            this.speedRarity = speedRarity;
            this.jumpStrengthRarity = jumpStrengthRarity;
            this.waterSpeedRarity = waterSpeedRarity;
            this.verticalSpeedRarity = verticalSpeedRarity;
            this.scaleRarity = scaleRarity;
        }

        @Override
        public ModConfigSpec.DoubleValue health() {
            return this.health;
        }

        @Override
        public ModConfigSpec.DoubleValue scale() {
            return this.scale;
        }

        @Override
        public RarityMultipliers healthRarity() {
            return this.healthRarity;
        }

        @Override
        public RarityMultipliers scaleRarity() {
            return this.scaleRarity;
        }
    }

    /**
     * Per-rarity item-slot counts for the ravager's storage inventory. Unlike RarityMultipliers,
     * these are absolute slot counts (not multipliers of the Common value) since slot counts need
     * to land on a multiple of 9 to map cleanly onto a chest-style GUI - a multiplier would produce
     * awkward fractional/rounded values instead. All four tiers (including Common) are exposed so
     * every one of them defaults independently to 27, but can be tuned separately later.
     */
    public static final class RaritySlotCounts {
        public final ModConfigSpec.IntValue common;
        public final ModConfigSpec.IntValue uncommon;
        public final ModConfigSpec.IntValue rare;
        public final ModConfigSpec.IntValue epic;

        private RaritySlotCounts(ModConfigSpec.IntValue common, ModConfigSpec.IntValue uncommon,
                                  ModConfigSpec.IntValue rare, ModConfigSpec.IntValue epic) {
            this.common = common;
            this.uncommon = uncommon;
            this.rare = rare;
            this.epic = epic;
        }

        public int slotsFor(MountRarity rarity) {
            return switch (rarity) {
                case COMMON -> this.common.get();
                case UNCOMMON -> this.uncommon.get();
                case RARE -> this.rare.get();
                case EPIC -> this.epic.get();
            };
        }
    }

    /**
     * Shared by every mount kind that carries a storage inventory (Ravager/PolarBear/Sniffer - see
     * MountManager's StorageMount handling) - items live in the equipped whistle's CONTAINER data
     * component and stay there across summons, even if the whistle is unequipped.
     */
    public static final class InventoryMountSettings implements CommonMountSettings {
        public final ModConfigSpec.DoubleValue health;
        public final ModConfigSpec.DoubleValue speed;
        public final ModConfigSpec.DoubleValue jumpStrength;
        public final ModConfigSpec.DoubleValue scale;
        public final RaritySlotCounts inventorySlots;
        public final RarityMultipliers healthRarity;
        public final RarityMultipliers speedRarity;
        public final RarityMultipliers jumpStrengthRarity;
        public final RarityMultipliers scaleRarity;

        private InventoryMountSettings(ModConfigSpec.DoubleValue health, ModConfigSpec.DoubleValue speed,
                                 ModConfigSpec.DoubleValue jumpStrength, ModConfigSpec.DoubleValue scale,
                                 RaritySlotCounts inventorySlots, RarityMultipliers healthRarity,
                                 RarityMultipliers speedRarity, RarityMultipliers jumpStrengthRarity,
                                 RarityMultipliers scaleRarity) {
            this.health = health;
            this.speed = speed;
            this.jumpStrength = jumpStrength;
            this.scale = scale;
            this.inventorySlots = inventorySlots;
            this.healthRarity = healthRarity;
            this.speedRarity = speedRarity;
            this.jumpStrengthRarity = jumpStrengthRarity;
            this.scaleRarity = scaleRarity;
        }

        @Override
        public ModConfigSpec.DoubleValue health() {
            return this.health;
        }

        @Override
        public ModConfigSpec.DoubleValue scale() {
            return this.scale;
        }

        @Override
        public RarityMultipliers healthRarity() {
            return this.healthRarity;
        }

        @Override
        public RarityMultipliers scaleRarity() {
            return this.scaleRarity;
        }
    }

    private static ModConfigSpec.DoubleValue defineHealth(ModConfigSpec.Builder builder, double defaultHealth) {
        return builder
                .comment("Maximum health of this mount at Common rarity.")
                .defineInRange("health", defaultHealth, 1.0, 2048.0);
    }

    private static ModConfigSpec.DoubleValue defineScale(ModConfigSpec.Builder builder, double defaultScale) {
        return builder
                .comment("Size multiplier for this mount at Common rarity. 1.0 is normal size,",
                        "3.0 is triple size.")
                .defineInRange("scale", defaultScale, 0.1, 10.0);
    }

    // key identifies the stat in the TOML comment/section name (e.g. "health", "speed"); scale
    // uses a neutral (1.0/1.0/1.0) default, every other stat uses the standard +10%-per-tier one.
    private static RarityMultipliers defineRarityMultipliers(ModConfigSpec.Builder builder, String key,
                                                               boolean isScale) {
        builder.push(key + "RarityMultiplier");

        double uncommonDefault = isScale ? RARITY_SCALE_DEFAULT : RARITY_UNCOMMON_DEFAULT;
        double rareDefault = isScale ? RARITY_SCALE_DEFAULT : RARITY_RARE_DEFAULT;
        double epicDefault = isScale ? RARITY_SCALE_DEFAULT : RARITY_EPIC_DEFAULT;

        ModConfigSpec.DoubleValue uncommon = builder
                .comment("Multiplier applied to " + key + " for Uncommon-rarity whistles.")
                .defineInRange("uncommon", uncommonDefault, 0.1, 10.0);
        ModConfigSpec.DoubleValue rare = builder
                .comment("Multiplier applied to " + key + " for Rare-rarity whistles.")
                .defineInRange("rare", rareDefault, 0.1, 10.0);
        ModConfigSpec.DoubleValue epic = builder
                .comment("Multiplier applied to " + key + " for Epic-rarity whistles.")
                .defineInRange("epic", epicDefault, 0.1, 10.0);

        builder.pop();
        return new RarityMultipliers(uncommon, rare, epic);
    }

    private static SharedSettings defineShared() {
        ModConfigSpec.DoubleValue summonDelaySeconds = COMMON_BUILDER
                .comment(
                        "Delay in seconds between pressing the summon key and a mount appearing.",
                        "Applies to every mount. Set to 0 for an instant summon. Mounting it once",
                        "it appears is always instant.")
                .defineInRange("summonDelaySeconds", 0.0, 0.0, 30.0);

        ModConfigSpec.BooleanValue invulnerable = COMMON_BUILDER
                .comment("Whether mounts are immune to all damage. Applies to every mount.")
                .define("invulnerable", true);

        ModConfigSpec.BooleanValue showWelcomeMessage = COMMON_BUILDER
                .comment("Whether to show a one-time thank-you message in chat to each player when",
                        "they join the world. Only shown to the player who just logged in, not",
                        "broadcast to players already online.")
                .define("showWelcomeMessage", true);

        ModConfigSpec.BooleanValue enableInventories = COMMON_BUILDER
                .comment("Whether mounts that normally carry a storage inventory (ravager, polar",
                        "bear, sniffer, panda, hoglin) are allowed to open one. Set to false to",
                        "disable storage access on every mount at once - their contents are kept",
                        "(not deleted) and become accessible again if this is re-enabled later.")
                .define("enableInventories", true);

        return new SharedSettings(summonDelaySeconds, invulnerable, showWelcomeMessage, enableInventories);
    }

    private static MountSettings defineMount(ModConfigSpec.Builder builder, double defaultHealth,
                                              double defaultSpeed, double defaultJumpStrength, double defaultScale) {
        ModConfigSpec.DoubleValue health = defineHealth(builder, defaultHealth);
        RarityMultipliers healthRarity = defineRarityMultipliers(builder, "health", false);

        ModConfigSpec.DoubleValue speed = builder
                .comment("Movement speed attribute of this mount at Common rarity.")
                .defineInRange("speed", defaultSpeed, 0.01, 5.0);
        RarityMultipliers speedRarity = defineRarityMultipliers(builder, "speed", false);

        ModConfigSpec.DoubleValue jumpStrength = builder
                .comment("Jump strength attribute of this mount at Common rarity.")
                .defineInRange("jumpStrength", defaultJumpStrength, 0.1, 5.0);
        RarityMultipliers jumpStrengthRarity = defineRarityMultipliers(builder, "jumpStrength", false);

        ModConfigSpec.DoubleValue scale = defineScale(builder, defaultScale);
        RarityMultipliers scaleRarity = defineRarityMultipliers(builder, "scale", true);

        return new MountSettings(health, speed, jumpStrength, scale,
                healthRarity, speedRarity, jumpStrengthRarity, scaleRarity);
    }

    private static RaritySlotCounts defineInventorySlots(ModConfigSpec.Builder builder, int defaultCommon,
                                                           int defaultUncommon, int defaultRare, int defaultEpic) {
        ModConfigSpec.IntValue common = builder
                .comment("Number of item slots in this mount's storage inventory at Common rarity",
                        "(right-click it while riding it to open). Rounded down to the nearest",
                        "multiple of 9, minimum 9.")
                .defineInRange("inventorySlots", defaultCommon, 9, 54);

        builder.push("inventorySlotsRarity");
        ModConfigSpec.IntValue uncommon = builder
                .comment("Storage inventory slot count for Uncommon-rarity whistles.")
                .defineInRange("uncommon", defaultUncommon, 9, 54);
        ModConfigSpec.IntValue rare = builder
                .comment("Storage inventory slot count for Rare-rarity whistles.")
                .defineInRange("rare", defaultRare, 9, 54);
        ModConfigSpec.IntValue epic = builder
                .comment("Storage inventory slot count for Epic-rarity whistles.")
                .defineInRange("epic", defaultEpic, 9, 54);
        builder.pop();

        return new RaritySlotCounts(common, uncommon, rare, epic);
    }

    private static InventoryMountSettings defineInventoryMount(ModConfigSpec.Builder builder, double defaultHealth,
                                                                 double defaultSpeed, double defaultJumpStrength,
                                                                 double defaultScale) {
        ModConfigSpec.DoubleValue health = defineHealth(builder, defaultHealth);
        RarityMultipliers healthRarity = defineRarityMultipliers(builder, "health", false);

        ModConfigSpec.DoubleValue speed = builder
                .comment("Movement speed attribute of this mount at Common rarity.")
                .defineInRange("speed", defaultSpeed, 0.01, 5.0);
        RarityMultipliers speedRarity = defineRarityMultipliers(builder, "speed", false);

        ModConfigSpec.DoubleValue jumpStrength = builder
                .comment("Jump strength attribute of this mount at Common rarity.")
                .defineInRange("jumpStrength", defaultJumpStrength, 0.1, 5.0);
        RarityMultipliers jumpStrengthRarity = defineRarityMultipliers(builder, "jumpStrength", false);

        ModConfigSpec.DoubleValue scale = defineScale(builder, defaultScale);
        RarityMultipliers scaleRarity = defineRarityMultipliers(builder, "scale", true);

        // Uncommon/Rare/Epic storage mounts get progressively more slots than Common, on top of
        // the usual stat rarity multipliers, as requested.
        RaritySlotCounts inventorySlots = defineInventorySlots(builder, 27, 36, 45, 54);

        return new InventoryMountSettings(health, speed, jumpStrength, scale, inventorySlots,
                healthRarity, speedRarity, jumpStrengthRarity, scaleRarity);
    }

    // Shared by every "swims like an axolotl" mount (Axolotl/Turtle/Dolphin - see SwimSpeedMount):
    // a single "speed" value can't represent friction-based land walking and impulse-based water
    // swimming at once, so each gets its own land/water/vertical speeds instead of speed+
    // jumpStrength. defaultWaterSpeed/defaultVerticalSpeed are small on purpose regardless of kind
    // - LivingEntity's water-swimming travel() branch adds this value to velocity each tick and
    // only decays it by 10%/tick, so the horizontal swim speed actually settles around 9x this
    // number once at full speed.
    private static AxolotlSettings defineSwimSettings(ModConfigSpec.Builder builder, double defaultHealth,
                                                        double defaultLandSpeed, double defaultWaterSpeed,
                                                        double defaultVerticalSpeed, double defaultScale) {
        ModConfigSpec.DoubleValue health = defineHealth(builder, defaultHealth);
        RarityMultipliers healthRarity = defineRarityMultipliers(builder, "health", false);

        ModConfigSpec.DoubleValue landSpeed = builder
                .comment("Movement speed while out of water, at Common rarity.")
                .defineInRange("landSpeed", defaultLandSpeed, 0.01, 5.0);
        RarityMultipliers landSpeedRarity = defineRarityMultipliers(builder, "landSpeed", false);

        ModConfigSpec.DoubleValue waterSpeed = builder
                .comment("Horizontal movement speed while swimming, at Common rarity. Small changes",
                        "go a long way here - the actual top speed ends up around 9x this value.")
                .defineInRange("waterSpeed", defaultWaterSpeed, 0.005, 2.0);
        RarityMultipliers waterSpeedRarity = defineRarityMultipliers(builder, "waterSpeed", false);

        ModConfigSpec.DoubleValue verticalSpeed = builder
                .comment("Swim up (hold jump) / down (hold Ctrl) speed at Common rarity. Same",
                        "9x-multiplier caveat as waterSpeed applies.")
                .defineInRange("verticalSpeed", defaultVerticalSpeed, 0.005, 2.0);
        RarityMultipliers verticalSpeedRarity = defineRarityMultipliers(builder, "verticalSpeed", false);

        ModConfigSpec.DoubleValue scale = defineScale(builder, defaultScale);
        RarityMultipliers scaleRarity = defineRarityMultipliers(builder, "scale", true);

        return new AxolotlSettings(health, landSpeed, waterSpeed, verticalSpeed, scale,
                healthRarity, landSpeedRarity, waterSpeedRarity, verticalSpeedRarity, scaleRarity);
    }

    private static FrogSettings defineFrog(ModConfigSpec.Builder builder) {
        ModConfigSpec.DoubleValue health = defineHealth(builder, 20.0);
        RarityMultipliers healthRarity = defineRarityMultipliers(builder, "health", false);

        ModConfigSpec.DoubleValue speed = builder
                .comment("Movement speed attribute of this mount at Common rarity. Land movement",
                        "only - see waterSpeed/verticalSpeed for swimming.")
                .defineInRange("speed", 0.225, 0.01, 5.0);
        RarityMultipliers speedRarity = defineRarityMultipliers(builder, "speed", false);

        // Standard jump strength x2 (0.7 -> 1.4), as requested.
        ModConfigSpec.DoubleValue jumpStrength = builder
                .comment("Jump strength attribute of this mount at Common rarity. Only applies to",
                        "the land jump (hold jump to charge, release to hop), same as the other",
                        "ground mounts.")
                .defineInRange("jumpStrength", 1.4, 0.1, 5.0);
        RarityMultipliers jumpStrengthRarity = defineRarityMultipliers(builder, "jumpStrength", false);

        ModConfigSpec.DoubleValue waterSpeed = builder
                .comment("Horizontal swimming speed multiplier while submerged, at Common rarity.",
                        "1.0 is the old default (full steering input, felt too fast); lower this to",
                        "slow it down.")
                .defineInRange("waterSpeed", 0.3, 0.05, 2.0);
        RarityMultipliers waterSpeedRarity = defineRarityMultipliers(builder, "waterSpeed", false);

        ModConfigSpec.DoubleValue verticalSpeed = builder
                .comment("Swim up (hold jump) / down (hold Ctrl) speed multiplier while submerged,",
                        "at Common rarity.")
                .defineInRange("verticalSpeed", 0.3, 0.05, 2.0);
        RarityMultipliers verticalSpeedRarity = defineRarityMultipliers(builder, "verticalSpeed", false);

        ModConfigSpec.DoubleValue scale = defineScale(builder, 2.0);
        RarityMultipliers scaleRarity = defineRarityMultipliers(builder, "scale", true);

        return new FrogSettings(health, speed, jumpStrength, waterSpeed, verticalSpeed, scale,
                healthRarity, speedRarity, jumpStrengthRarity, waterSpeedRarity, verticalSpeedRarity, scaleRarity);
    }

    public static final SharedSettings SHARED = defineShared();
    public static final MountSettings HORSE = defineMount(HORSE_BUILDER, 20.0, 0.225, 0.7, 1.0);
    public static final MountSettings WOLF = defineMount(WOLF_BUILDER, 30.0, 0.3, 0.7, 2.0);
    public static final InventoryMountSettings PANDA = defineInventoryMount(PANDA_BUILDER, 20.0, 0.225, 0.7, 1.0);
    public static final FrogSettings FROG = defineFrog(FROG_BUILDER);
    public static final AxolotlSettings AXOLOTL = defineSwimSettings(AXOLOTL_BUILDER, 20.0, 0.07, 0.08, 0.05, 2.0);
    // Ravager/PolarBear/Sniffer all use the same wolf-like base stats and standard (1.0) scale, as
    // requested - only their storage inventory sizing (see defineInventoryMount) differs by kind
    // via the shared 27/36/45/54 rarity defaults.
    public static final InventoryMountSettings RAVAGER = defineInventoryMount(RAVAGER_BUILDER, 30.0, 0.3, 0.7, 1.0);
    public static final InventoryMountSettings POLAR_BEAR = defineInventoryMount(POLAR_BEAR_BUILDER, 30.0, 0.3, 0.7, 1.0);
    public static final InventoryMountSettings SNIFFER = defineInventoryMount(SNIFFER_BUILDER, 30.0, 0.3, 0.7, 1.0);
    // Cat/Fox are simple mounts like the wolf (no storage inventory) - same wolf-like base stats.
    // Cat defaults to 3.0 scale (as requested); Fox keeps the standard 2.0 "much bigger" scale
    // used for every other small-critter mount (wolf/axolotl/frog), since a life-size fox would
    // look absurd with a rider on it.
    public static final MountSettings CAT = defineMount(CAT_BUILDER, 30.0, 0.3, 0.7, 3.0);
    public static final MountSettings FOX = defineMount(FOX_BUILDER, 30.0, 0.3, 0.7, 2.0);
    // Jump strength matches the frog's (1.4, double standard) as requested - "just as jumpy as the
    // frog", but with no swim/dive controls, unlike the frog/axolotl.
    public static final MountSettings RABBIT = defineMount(RABBIT_BUILDER, 30.0, 0.3, 1.4, 3.0);
    // Llama uses the exact same implementation approach as the horse (raw vanilla entity, no
    // custom Java subclass - see MountManager#createLlama), so it gets the same baseline stats too.
    public static final MountSettings LLAMA = defineMount(LLAMA_BUILDER, 20.0, 0.225, 0.7, 1.0);
    // Camel is a simple mount (no storage inventory - removed by request) - same wolf-like base
    // stats and standard (1.0) scale as the other new mounts.
    public static final MountSettings CAMEL = defineMount(CAMEL_BUILDER, 30.0, 0.3, 0.7, 1.0);
    // Goat is a simple mount (no storage inventory) - same wolf-like base stats. Scale later tuned
    // to 1.1 (was the standard 1.0), as requested.
    public static final MountSettings GOAT = defineMount(GOAT_BUILDER, 30.0, 0.3, 0.7, 1.1);
    // Pig/Cow/Sheep are simple mounts (no storage inventory) - same wolf-like base stats, 1.2
    // scale as requested. Pig's scale later tuned to 1.3 (was 1.2), as requested.
    public static final MountSettings PIG = defineMount(PIG_BUILDER, 30.0, 0.3, 0.7, 1.3);
    public static final MountSettings COW = defineMount(COW_BUILDER, 30.0, 0.3, 0.7, 1.2);
    public static final MountSettings SHEEP = defineMount(SHEEP_BUILDER, 30.0, 0.3, 0.7, 1.2);
    // Hoglin carries a storage inventory (like Ravager/PolarBear/Sniffer/Panda) - same wolf-like
    // base stats and standard (1.0) scale, since Hoglin is already a fairly large/bulky mob in
    // vanilla (no need to inflate it further, same reasoning as Camel/Goat/Llama).
    public static final InventoryMountSettings HOGLIN = defineInventoryMount(HOGLIN_BUILDER, 30.0, 0.3, 0.7, 1.0);
    // Strider is a simple mount (no storage inventory) - same wolf-like base stats, standard
    // (1.0) scale (it's already a tall mob in vanilla, same reasoning as Hoglin above).
    public static final MountSettings STRIDER = defineMount(STRIDER_BUILDER, 30.0, 0.3, 0.7, 1.0);
    // Bee is a simple mount (no storage inventory), 3.0 scale as requested. Speed is double the
    // standard 0.3 (as requested - flight felt too slow), and directly usable since
    // MountBee#getRiddenSpeed() returns this attribute raw with no water/land split to worry
    // about. jumpStrength has no effect (Bee doesn't implement PlayerRideableJumping - it flies
    // instead, see MountBee's class javadoc), but every mount reuses the same MountSettings shape
    // for consistency; the attribute just doesn't exist on Bee so MountManager#summon's
    // null-guard silently skips it.
    public static final MountSettings BEE = defineMount(BEE_BUILDER, 30.0, 0.6, 0.7, 3.0);
    // Ghast is a simple mount (no storage inventory), 0.5 scale as requested. Speed went
    // 0.3 (standard) -> 0.6 (doubled, flight felt too slow) -> 0.9 (a +0.3 bump that turned out to
    // have had no visible effect, only because of a since-fixed vanilla bug - FlyingMob#travel()'s
    // airborne branch ignored getSpeed() entirely) -> back to 0.6, which then turned out to fly far
    // too fast once that bug was fixed, exposing a SECOND vanilla quirk (the airborne branch's own
    // decay amplifies raw speed ~10x with no compensation, unlike the ground branch - see
    // MountGhast's AIR_SPEED_CORRECTION javadoc) -> down to the standard 0.3 once that was also
    // corrected for -> now doubled again to 0.6, as requested - this time with both fixes already
    // in place, so 0.6 should actually mean roughly double a normal ground mount's pace, not the
    // wildly-off speed 0.6 used to produce before either bug was found. jumpStrength is inert
    // (Ghast flies via its own FlyingMob#travel() override instead of jumping - see MountGhast's
    // class javadoc).
    public static final MountSettings GHAST = defineMount(GHAST_BUILDER, 30.0, 0.6, 0.7, 0.5);
    // Spider is a simple mount (no storage inventory), 1.5 scale as requested.
    public static final MountSettings SPIDER = defineMount(SPIDER_BUILDER, 30.0, 0.3, 0.7, 1.5);
    // Silverfish is a simple mount (no storage inventory) - same wolf-like base stats, kept at its
    // original 3.0 scale.
    public static final MountSettings SILVERFISH = defineMount(SILVERFISH_BUILDER, 30.0, 0.3, 0.7, 3.0);
    // Armadillo is a simple mount (no storage inventory) - same wolf-like base stats, standard 2.0
    // scale. Speed briefly went to 0.14 (vanilla's own native value) to fight the walk animation's
    // body-shake, but that only softened it and cost most of the mount's usable speed - the actual
    // fix now lives in MountArmadillo#updateWalkAnimation() instead (throttles the walk-cycle
    // playback rate directly, independent of real movement speed), so speed is back to the
    // standard 0.3 every other simple mount uses.
    public static final MountSettings ARMADILLO = defineMount(ARMADILLO_BUILDER, 30.0, 0.3, 0.7, 2.0);
    // Turtle: same "clumsy on land, capable swimmer" feel as the axolotl, as requested - same low
    // waterSpeed/verticalSpeed magnitudes, but a much lower landSpeed than the axolotl's (0.02 vs
    // 0.07): TurtleModel's land-walk leg animation formula (5x the frequency of its swim pose,
    // uncapped) was only ever tuned for vanilla's own AI-driven turtle, which never moves faster
    // than ~0.25 blocks/tick - anything close to or above that made a ridden turtle's legs spin
    // like a fan instead of walk. Keeping landSpeed comfortably below that threshold (even with
    // the Epic rarity multiplier applied) avoids it. Not requested to be resized, standard (1.0)
    // scale.
    public static final AxolotlSettings TURTLE = defineSwimSettings(TURTLE_BUILDER, 30.0, 0.02, 0.08, 0.05, 1.0);
    // Dolphin: "absolutely useless on land, good swimmer" as requested - landSpeed defaults to the
    // lowest value the schema allows (0.01), while waterSpeed/verticalSpeed default noticeably
    // higher than turtle/axolotl's. 1.5 scale as requested. waterSpeed later tuned down to 0.1 (was
    // 0.15), as requested.
    public static final AxolotlSettings DOLPHIN = defineSwimSettings(DOLPHIN_BUILDER, 30.0, 0.01, 0.1, 0.09, 1.5);
    // Pufferfish: explicitly requested to be built the same way as the dolphin ("purely aquatic"),
    // so it originally reused the dolphin's exact landSpeed/waterSpeed/verticalSpeed defaults.
    // waterSpeed later tuned down to 0.08 (was 0.15), as requested - now slightly slower in water
    // than the dolphin's own 0.1. 3.0 scale as requested.
    public static final AxolotlSettings PUFFERFISH = defineSwimSettings(PUFFERFISH_BUILDER, 30.0, 0.01, 0.08, 0.09, 3.0);

    static final ModConfigSpec SPEC_COMMON = COMMON_BUILDER.build();
    static final ModConfigSpec SPEC_HORSE = HORSE_BUILDER.build();
    static final ModConfigSpec SPEC_WOLF = WOLF_BUILDER.build();
    static final ModConfigSpec SPEC_PANDA = PANDA_BUILDER.build();
    static final ModConfigSpec SPEC_FROG = FROG_BUILDER.build();
    static final ModConfigSpec SPEC_AXOLOTL = AXOLOTL_BUILDER.build();
    static final ModConfigSpec SPEC_RAVAGER = RAVAGER_BUILDER.build();
    static final ModConfigSpec SPEC_POLAR_BEAR = POLAR_BEAR_BUILDER.build();
    static final ModConfigSpec SPEC_SNIFFER = SNIFFER_BUILDER.build();
    static final ModConfigSpec SPEC_CAT = CAT_BUILDER.build();
    static final ModConfigSpec SPEC_FOX = FOX_BUILDER.build();
    static final ModConfigSpec SPEC_RABBIT = RABBIT_BUILDER.build();
    static final ModConfigSpec SPEC_LLAMA = LLAMA_BUILDER.build();
    static final ModConfigSpec SPEC_CAMEL = CAMEL_BUILDER.build();
    static final ModConfigSpec SPEC_GOAT = GOAT_BUILDER.build();
    static final ModConfigSpec SPEC_PIG = PIG_BUILDER.build();
    static final ModConfigSpec SPEC_COW = COW_BUILDER.build();
    static final ModConfigSpec SPEC_SHEEP = SHEEP_BUILDER.build();
    static final ModConfigSpec SPEC_HOGLIN = HOGLIN_BUILDER.build();
    static final ModConfigSpec SPEC_STRIDER = STRIDER_BUILDER.build();
    static final ModConfigSpec SPEC_BEE = BEE_BUILDER.build();
    static final ModConfigSpec SPEC_GHAST = GHAST_BUILDER.build();
    static final ModConfigSpec SPEC_SPIDER = SPIDER_BUILDER.build();
    static final ModConfigSpec SPEC_SILVERFISH = SILVERFISH_BUILDER.build();
    static final ModConfigSpec SPEC_ARMADILLO = ARMADILLO_BUILDER.build();
    static final ModConfigSpec SPEC_TURTLE = TURTLE_BUILDER.build();
    static final ModConfigSpec SPEC_DOLPHIN = DOLPHIN_BUILDER.build();
    static final ModConfigSpec SPEC_PUFFERFISH = PUFFERFISH_BUILDER.build();
}
