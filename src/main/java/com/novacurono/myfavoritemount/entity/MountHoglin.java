package com.novacurono.myfavoritemount.entity;

import javax.annotation.Nullable;

import com.novacurono.myfavoritemount.MyFavoriteMount;
import com.novacurono.myfavoritemount.mount.MountManager;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Hoglin subclass that can actually be steered and jumped by its rider, and carries a storage
 * inventory - see MountRavager's class javadoc for the detailed reasoning behind those mechanisms
 * (rider control is a generic LivingEntity mechanism; the storage inventory lives in the equipped
 * whistle's CONTAINER component; the jump fall-damage fix hinges on handleStartJump being the
 * callback vanilla replays server-side).
 * <br>
 * {@code customServerAiStep()} is overridden to a no-op instead of {@code registerGoals()}: like
 * Goat, Hoglin has no goalSelector/targetSelector goals at all - its attack/knockback/retaliation
 * behaviour is entirely Brain-driven (see {@code HoglinAi}), ticked from
 * {@code customServerAiStep()} - not calling {@code super} here stops the brain from ever ticking,
 * so it can never set an attack-target memory or fire the FIGHT activity in the first place,
 * exactly like {@code MountGoat} disables its ram behaviour the same way.
 * <br>
 * The constructor also calls {@code setImmuneToZombification(true)}. Without it, this mount
 * visibly trembles/shakes in the Overworld: {@code Hoglin#isConverting()} - {@code
 * !level().dimensionType().piglinSafe() && !isImmuneToZombification() && !isNoAi()} - is what
 * {@code HoglinRenderer#isShaking()} checks each frame to decide whether to render the shake, and
 * that's a purely client-side visual read with no connection to whether an actual conversion timer
 * is running. Disabling {@code customServerAiStep()} above already stops the timer/transformation
 * itself from ever completing (that logic lives inside the very method being no-op'd), but does
 * nothing about {@code isConverting()}'s own return value, since neither of its other two
 * conditions depend on the goal/brain tick - piglinSafe() is a per-dimension constant, and this
 * mount never calls {@code setNoAi()}. {@code setImmuneToZombification(true)} is the one piece of
 * that expression this class can actually flip, and it's vanilla's own intended way to permanently
 * mark a Hoglin as unconvertable, so it stops the shake at its actual source.
 * <br>
 * Used exclusively by MountManager for the "hoglin" mount; never spawns naturally.
 */
public class MountHoglin extends Hoglin implements PlayerRideableJumping, StorageMount {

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
    // for inventory persistence/menu-closing - see MountRavager's owner field for why.
    @Nullable
    private ServerPlayer owner;

    public MountHoglin(EntityType<? extends Hoglin> entityType, Level level) {
        super(entityType, level);
        // See the class javadoc - stops the Overworld shake visual.
        this.setImmuneToZombification(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Hoglin.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
    }

    @Override
    public void setOwner(ServerPlayer owner) {
        this.owner = owner;
    }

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
            MountManager.writeStorageInventory(this.owner, MyFavoriteMount.HOGLIN_WHISTLE.get(), this.inventory);
        }
    }

    // See MountRavager#remove - identical logic, closes the rider's open storage menu the instant
    // this entity is removed for any reason so a change made in a still-open orphaned menu can
    // never fail to persist.
    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (this.owner != null && this.owner.containerMenu instanceof ChestMenu chestMenu
                && chestMenu.getContainer() == this.inventory) {
            this.owner.closeContainer();
        }
    }

    @Override
    public void openInventoryMenu(ServerPlayer player) {
        if (player != this.getFirstPassenger()) {
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                (containerId, playerInventory, menuPlayer) -> new ChestMenu(
                        menuTypeFor(this.inventory.getContainerSize()), containerId, playerInventory,
                        this.inventory, this.inventory.getContainerSize() / 9),
                Component.translatable("container.myfavoritemount.hoglin_storage")));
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

    @Override
    protected void customServerAiStep() {
        // Deliberately not calling super - see the class javadoc for why the Brain-driven attack/
        // retaliation AI must never run on this managed mount.
    }

    // Vanilla Hoglin doesn't override this itself (it stays at Mob's own default of false, unlike
    // Ghast/other Monster subclasses), but forcing it explicitly here anyway costs nothing and
    // guarantees a managed mount can never auto-despawn out from under its rider on Peaceful
    // difficulty regardless of anything else in the inheritance chain.
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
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
    // landing is above the elevation the current jump started from.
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
