package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import com.novacurono.myfavoritemount.MyFavoriteMount;
import com.novacurono.myfavoritemount.mount.MountManager;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Ravager subclass that can actually be steered and jumped by its rider - vanilla ravagers have
 * no player riding controls at all (raiders "riding" one during a raid just sit on it passively
 * while its own AI walks it around; the passenger never steers). Movement/jump hooks mirror
 * MountWolf/MountPanda/AbstractHorse: rider control is a generic LivingEntity mechanism.
 * <br>
 * {@code registerGoals()} is overridden to a no-op: vanilla Ravager/Raider register a
 * {@code NearestAttackableTargetGoal<Player>} (attacks any nearby player, not just non-owners -
 * there's no owner concept here) plus raid-joining/movement goals, and
 * {@code updateControlFlags()} deliberately leaves those enabled while ridden by a non-Mob (i.e. a
 * player) - that's intentional for the vanilla "raid captain rides a ravager into battle" case, but
 * for a personal rider-controlled mount it would mean the ravager could go attack random nearby
 * players, or try to path off toward a raid, fighting the rider's own input the whole time. This is
 * a summoned, fully rider-controlled mount, so none of that autonomous AI serves any purpose here.
 * <br>
 * {@code aiStep()} is also overridden: vanilla Ravager unconditionally lerps
 * {@code Attributes.MOVEMENT_SPEED}'s base value 10% of the way toward a hardcoded 0.3 every tick
 * (independently of registerGoals()/goalSelector, so disabling goals above doesn't touch it) -
 * left alone, that would slowly overwrite whatever speed the config/rarity multiplier set at
 * summon time back to vanilla's constant. This re-asserts the configured value every tick instead,
 * effectively cancelling the lerp without having to duplicate the rest of aiStep()'s logic (jump
 * physics, breathing, etc. still run normally via super.aiStep()).
 * <br>
 * Used exclusively by MountManager for the "ravager" mount; never spawns naturally.
 */
public class MountRavager extends Ravager implements PlayerRideableJumping, StorageMount {

    private static final EntityDataAccessor<Float> DATA_CONFIGURED_SPEED =
            SynchedEntityData.defineId(MountRavager.class, EntityDataSerializers.FLOAT);

    private boolean isJumping;
    private float playerJumpPendingScale;
    // See MountWolf's javadoc for why handleStartJump (not the jump impulse in tickRidden) is what
    // sets this, and checkFallDamage() below for how it's used.
    private double jumpOriginY = Double.NaN;

    // Populated once at summon time from the equipped whistle's CONTAINER component (see
    // MountManager#summon / initInventory below) and written back to that same whistle on every
    // change, so the whistle - not this short-lived entity - is the actual source of truth.
    private SimpleContainer inventory = new SimpleContainer(27);

    // Set once by MountManager#summon right after creation. Used instead of getFirstPassenger()
    // for inventory persistence/menu-closing because those need to still resolve correctly during
    // this entity's own removal (death, dismiss, logout...), by which point setRemoved() has
    // already ejected the passenger and getFirstPassenger() returns null.
    @Nullable
    private ServerPlayer owner;

    public MountRavager(EntityType<? extends Ravager> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void setOwner(ServerPlayer owner) {
        this.owner = owner;
    }

    /**
     * Called once by MountManager right after summoning, before the rider mounts up. {@code slots}
     * comes straight from config (rounded down to a multiple of 9, minimum 9, matching a normal
     * chest's granularity) and {@code contents} is whatever was previously stored in the whistle.
     */
    @Override
    public void initInventory(int slots, ItemContainerContents contents) {
        int size = Math.max(9, (Math.max(1, slots) / 9) * 9);
        SimpleContainer newInventory = new SimpleContainer(size);
        contents.copyInto(newInventory.getItems());
        newInventory.addListener(container -> this.persistInventory());
        this.inventory = newInventory;
    }

    private void persistInventory() {
        if (!this.level().isClientSide && this.owner != null) {
            MountManager.writeStorageInventory(this.owner, MyFavoriteMount.RAVAGER_WHISTLE.get(), this.inventory);
        }
    }

    // Closes the rider's open storage menu the instant this entity is removed for any reason
    // (death, the summon key being pressed again, logout...) so a change made in a still-open but
    // now-orphaned menu can never fail to persist - without this, taking items out of the menu
    // after removal wouldn't write back to the whistle (getFirstPassenger()/owner having nothing
    // left to persist through), and summoning again would hand the same items out a second time.
    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.owner != null && this.owner.containerMenu instanceof ChestMenu chestMenu
                && chestMenu.getContainer() == this.inventory) {
            this.owner.closeContainer();
        }
    }

    // Ravager/Monster normally discards itself the instant the world difficulty is Peaceful (see
    // Monster#shouldDespawnInPeaceful()) - not just for natural spawns, but on every tick for any
    // existing instance, which would delete this managed mount out from under its rider.
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    /**
     * Triggered by MountManager#openStorage in response to OpenMountInventoryPayload (a dedicated
     * keybind, not right-click - a rider can never raycast-target the entity they're sitting on,
     * so a normal interact click never reaches this mount at all).
     */
    @Override
    public void openInventoryMenu(ServerPlayer player) {
        if (player != this.getFirstPassenger()) {
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, menuPlayer) -> new ChestMenu(
                        menuTypeFor(this.inventory.getContainerSize()), containerId, playerInventory,
                        this.inventory, this.inventory.getContainerSize() / 9),
                Component.translatable("container.myfavoritemount.ravager_storage")));
    }

    private static MenuType<ChestMenu> menuTypeFor(int slots) {
        return switch (Mth.clamp(slots / 9, 1, 6)) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Ravager.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CONFIGURED_SPEED, 0.3F);
    }

    public void setConfiguredSpeed(float speed) {
        this.entityData.set(DATA_CONFIGURED_SPEED, speed);
    }

    @Override
    protected void registerGoals() {
        // Deliberately not calling super - see the class javadoc for why the vanilla raid/attack
        // AI must never run on this managed mount.
    }

    @Override
    public void aiStep() {
        super.aiStep();
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(this.entityData.get(DATA_CONFIGURED_SPEED));
        }
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        this.setRot(player.getYRot(), player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();

        if (this.isControlledByLocalInstance() && this.onGround()) {
            this.isJumping = false;

            if (this.playerJumpPendingScale > 0.0F) {
                Vec3 delta = this.getDeltaMovement();
                this.setDeltaMovement(delta.x, this.getJumpPower(this.playerJumpPendingScale), delta.z);
                this.isJumping = true;
                this.hasImpulse = true;
                CommonHooks.onLivingJump(this);
            }
            this.playerJumpPendingScale = 0.0F;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.5F;
        float forward = player.zza;

        if (forward <= 0.0F) {
            forward *= 0.25F;
        }
        return new Vec3(strafe, 0.0, forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    public boolean canJump() {
        return true;
    }

    @Override
    public void onPlayerJump(int jumpPower) {
        if (jumpPower < 0) {
            jumpPower = 0;
        }
        this.playerJumpPendingScale = jumpPower >= 90 ? 1.0F : 0.4F + 0.4F * jumpPower / 90.0F;
    }

    @Override
    public void handleStartJump(int jumpPower) {
        // Deliberately unconditional (no isControlledByLocalInstance() guard) - this is the one
        // PlayerRideableJumping callback that runs on the server's own authoritative copy of this
        // entity (see MountWolf's javadoc), which is what checkFallDamage() below needs.
        this.jumpOriginY = this.getY();
    }

    @Override
    public void handleStopJump() {
        // No cosmetic wind-down needed.
    }

    // See MountWolf#checkFallDamage - identical logic, reduces fall damage by however far this
    // landing is above the elevation the current jump started from. The fallDistance > 0.0F check
    // is required - see MountWolf's comment for why (without it, the fix silently no-ops on every
    // jump because of a structural one-tick "still grounded" packet that arrives right after the
    // jump request but before the mount has actually left the ground).
    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (onGround && this.fallDistance > 0.0F && !Double.isNaN(this.jumpOriginY)) {
            double descentBelowJumpOrigin = this.jumpOriginY - this.getY();
            this.fallDistance = (float) Math.max(0.0, Math.min(this.fallDistance, descentBelowJumpOrigin));
            this.jumpOriginY = Double.NaN;
        }
        super.checkFallDamage(y, onGround, state, pos);
    }
}
