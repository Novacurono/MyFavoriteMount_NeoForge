package com.novacurono.myfavoritemount;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    /**
     * Fields every mount kind has regardless of how it actually moves.
     */
    public interface CommonMountSettings {
        ModConfigSpec.DoubleValue summonDelaySeconds();

        ModConfigSpec.DoubleValue health();

        ModConfigSpec.BooleanValue invulnerable();

        ModConfigSpec.DoubleValue scale();

        default int getSummonDelayTicks() {
            return (int) Math.round(this.summonDelaySeconds().get() * 20.0);
        }
    }

    /**
     * One full set of tunables for a ground-walking mount kind (horse/wolf/panda), each living in
     * its own TOML section so every mount can be configured independently.
     */
    public static final class MountSettings implements CommonMountSettings {
        public final ModConfigSpec.DoubleValue summonDelaySeconds;
        public final ModConfigSpec.DoubleValue health;
        public final ModConfigSpec.BooleanValue invulnerable;
        public final ModConfigSpec.DoubleValue speed;
        public final ModConfigSpec.DoubleValue jumpStrength;
        public final ModConfigSpec.DoubleValue scale;

        private MountSettings(ModConfigSpec.DoubleValue summonDelaySeconds, ModConfigSpec.DoubleValue health,
                               ModConfigSpec.BooleanValue invulnerable, ModConfigSpec.DoubleValue speed,
                               ModConfigSpec.DoubleValue jumpStrength, ModConfigSpec.DoubleValue scale) {
            this.summonDelaySeconds = summonDelaySeconds;
            this.health = health;
            this.invulnerable = invulnerable;
            this.speed = speed;
            this.jumpStrength = jumpStrength;
            this.scale = scale;
        }

        @Override
        public ModConfigSpec.DoubleValue summonDelaySeconds() {
            return this.summonDelaySeconds;
        }

        @Override
        public ModConfigSpec.DoubleValue health() {
            return this.health;
        }

        @Override
        public ModConfigSpec.BooleanValue invulnerable() {
            return this.invulnerable;
        }

        @Override
        public ModConfigSpec.DoubleValue scale() {
            return this.scale;
        }
    }

    /**
     * The axolotl moves completely differently from the other mounts (friction-based walking on
     * land, impulse-based swimming with a vertical component in water), so a single "speed" value
     * can't represent it well - it gets its own land/water speeds instead of speed+jumpStrength.
     */
    public static final class AxolotlSettings implements CommonMountSettings {
        public final ModConfigSpec.DoubleValue summonDelaySeconds;
        public final ModConfigSpec.DoubleValue health;
        public final ModConfigSpec.BooleanValue invulnerable;
        public final ModConfigSpec.DoubleValue landSpeed;
        public final ModConfigSpec.DoubleValue waterSpeed;
        public final ModConfigSpec.DoubleValue verticalSpeed;
        public final ModConfigSpec.DoubleValue scale;

        private AxolotlSettings(ModConfigSpec.DoubleValue summonDelaySeconds, ModConfigSpec.DoubleValue health,
                                 ModConfigSpec.BooleanValue invulnerable, ModConfigSpec.DoubleValue landSpeed,
                                 ModConfigSpec.DoubleValue waterSpeed, ModConfigSpec.DoubleValue verticalSpeed,
                                 ModConfigSpec.DoubleValue scale) {
            this.summonDelaySeconds = summonDelaySeconds;
            this.health = health;
            this.invulnerable = invulnerable;
            this.landSpeed = landSpeed;
            this.waterSpeed = waterSpeed;
            this.verticalSpeed = verticalSpeed;
            this.scale = scale;
        }

        @Override
        public ModConfigSpec.DoubleValue summonDelaySeconds() {
            return this.summonDelaySeconds;
        }

        @Override
        public ModConfigSpec.DoubleValue health() {
            return this.health;
        }

        @Override
        public ModConfigSpec.BooleanValue invulnerable() {
            return this.invulnerable;
        }

        @Override
        public ModConfigSpec.DoubleValue scale() {
            return this.scale;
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
        public final ModConfigSpec.DoubleValue summonDelaySeconds;
        public final ModConfigSpec.DoubleValue health;
        public final ModConfigSpec.BooleanValue invulnerable;
        public final ModConfigSpec.DoubleValue speed;
        public final ModConfigSpec.DoubleValue jumpStrength;
        public final ModConfigSpec.DoubleValue waterSpeed;
        public final ModConfigSpec.DoubleValue verticalSpeed;
        public final ModConfigSpec.DoubleValue scale;

        private FrogSettings(ModConfigSpec.DoubleValue summonDelaySeconds, ModConfigSpec.DoubleValue health,
                              ModConfigSpec.BooleanValue invulnerable, ModConfigSpec.DoubleValue speed,
                              ModConfigSpec.DoubleValue jumpStrength, ModConfigSpec.DoubleValue waterSpeed,
                              ModConfigSpec.DoubleValue verticalSpeed, ModConfigSpec.DoubleValue scale) {
            this.summonDelaySeconds = summonDelaySeconds;
            this.health = health;
            this.invulnerable = invulnerable;
            this.speed = speed;
            this.jumpStrength = jumpStrength;
            this.waterSpeed = waterSpeed;
            this.verticalSpeed = verticalSpeed;
            this.scale = scale;
        }

        @Override
        public ModConfigSpec.DoubleValue summonDelaySeconds() {
            return this.summonDelaySeconds;
        }

        @Override
        public ModConfigSpec.DoubleValue health() {
            return this.health;
        }

        @Override
        public ModConfigSpec.BooleanValue invulnerable() {
            return this.invulnerable;
        }

        @Override
        public ModConfigSpec.DoubleValue scale() {
            return this.scale;
        }
    }

    private static ModConfigSpec.DoubleValue defineSummonDelay() {
        return BUILDER
                .comment(
                        "Delay in seconds between pressing the summon key and this mount appearing.",
                        "Set to 0 for an instant summon. Mounting it once it appears is always instant.")
                .defineInRange("summonDelaySeconds", 0.0, 0.0, 30.0);
    }

    private static ModConfigSpec.DoubleValue defineHealth(double defaultHealth) {
        return BUILDER
                .comment("Maximum health of this mount.")
                .defineInRange("health", defaultHealth, 1.0, 2048.0);
    }

    private static ModConfigSpec.BooleanValue defineInvulnerable() {
        return BUILDER
                .comment("Whether this mount is immune to all damage.")
                .define("invulnerable", true);
    }

    private static ModConfigSpec.DoubleValue defineScale(double defaultScale) {
        return BUILDER
                .comment("Size multiplier for this mount. 1.0 is normal size, 3.0 is triple size.")
                .defineInRange("scale", defaultScale, 0.1, 10.0);
    }

    private static MountSettings defineMount(String key, double defaultHealth, double defaultSpeed,
                                              double defaultJumpStrength, double defaultScale) {
        BUILDER.push(key);

        ModConfigSpec.DoubleValue summonDelaySeconds = defineSummonDelay();
        ModConfigSpec.DoubleValue health = defineHealth(defaultHealth);
        ModConfigSpec.BooleanValue invulnerable = defineInvulnerable();

        ModConfigSpec.DoubleValue speed = BUILDER
                .comment("Movement speed attribute of this mount.")
                .defineInRange("speed", defaultSpeed, 0.01, 5.0);

        ModConfigSpec.DoubleValue jumpStrength = BUILDER
                .comment("Jump strength attribute of this mount.")
                .defineInRange("jumpStrength", defaultJumpStrength, 0.1, 5.0);

        ModConfigSpec.DoubleValue scale = defineScale(defaultScale);

        BUILDER.pop();
        return new MountSettings(summonDelaySeconds, health, invulnerable, speed, jumpStrength, scale);
    }

    private static AxolotlSettings defineAxolotl() {
        BUILDER.push("axolotl");

        ModConfigSpec.DoubleValue summonDelaySeconds = defineSummonDelay();
        ModConfigSpec.DoubleValue health = defineHealth(20.0);
        ModConfigSpec.BooleanValue invulnerable = defineInvulnerable();

        ModConfigSpec.DoubleValue landSpeed = BUILDER
                .comment("Movement speed while out of water. Axolotls are meant to be slow and",
                        "clumsy on land - keep this low.")
                .defineInRange("landSpeed", 0.07, 0.01, 5.0);

        // Axolotl.travel() adds this value to velocity each tick and only decays it by 10%/tick,
        // so the horizontal swim speed actually settles around 9x this number once at full speed -
        // keep it much lower than a normal "speed" attribute would suggest.
        ModConfigSpec.DoubleValue waterSpeed = BUILDER
                .comment("Horizontal movement speed while swimming. Small changes go a long way",
                        "here - the actual top speed ends up around 9x this value.")
                .defineInRange("waterSpeed", 0.08, 0.005, 2.0);

        ModConfigSpec.DoubleValue verticalSpeed = BUILDER
                .comment("Swim up (hold jump) / down (hold Ctrl) speed. Same 9x-multiplier caveat",
                        "as waterSpeed applies.")
                .defineInRange("verticalSpeed", 0.05, 0.005, 2.0);

        ModConfigSpec.DoubleValue scale = defineScale(2.0);

        BUILDER.pop();
        return new AxolotlSettings(summonDelaySeconds, health, invulnerable, landSpeed, waterSpeed, verticalSpeed, scale);
    }

    private static FrogSettings defineFrog() {
        BUILDER.push("frog");

        ModConfigSpec.DoubleValue summonDelaySeconds = defineSummonDelay();
        ModConfigSpec.DoubleValue health = defineHealth(20.0);
        ModConfigSpec.BooleanValue invulnerable = defineInvulnerable();

        ModConfigSpec.DoubleValue speed = BUILDER
                .comment("Movement speed attribute of this mount. Land movement only - see",
                        "waterSpeed/verticalSpeed for swimming.")
                .defineInRange("speed", 0.225, 0.01, 5.0);

        // Standard jump strength x2 (0.7 -> 1.4), as requested.
        ModConfigSpec.DoubleValue jumpStrength = BUILDER
                .comment("Jump strength attribute of this mount. Only applies to the land jump",
                        "(hold jump to charge, release to hop), same as the other ground mounts.")
                .defineInRange("jumpStrength", 1.4, 0.1, 5.0);

        ModConfigSpec.DoubleValue waterSpeed = BUILDER
                .comment("Horizontal swimming speed multiplier while submerged. 1.0 is the old",
                        "default (full steering input, felt too fast); lower this to slow it down.")
                .defineInRange("waterSpeed", 0.3, 0.05, 2.0);

        ModConfigSpec.DoubleValue verticalSpeed = BUILDER
                .comment("Swim up (hold jump) / down (hold Ctrl) speed multiplier while submerged.")
                .defineInRange("verticalSpeed", 0.3, 0.05, 2.0);

        ModConfigSpec.DoubleValue scale = defineScale(2.0);

        BUILDER.pop();
        return new FrogSettings(summonDelaySeconds, health, invulnerable, speed, jumpStrength, waterSpeed,
                verticalSpeed, scale);
    }

    public static final MountSettings HORSE = defineMount("horse", 20.0, 0.225, 0.7, 1.0);
    public static final MountSettings WOLF = defineMount("wolf", 30.0, 0.3, 0.7, 3.0);
    public static final MountSettings PANDA = defineMount("panda", 20.0, 0.225, 0.7, 1.0);
    public static final FrogSettings FROG = defineFrog();
    public static final AxolotlSettings AXOLOTL = defineAxolotl();

    static final ModConfigSpec SPEC = BUILDER.build();
}
