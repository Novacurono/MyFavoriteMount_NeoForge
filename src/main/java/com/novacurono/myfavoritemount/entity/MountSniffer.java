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
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Sniffer subclass that can actually be steered and jumped by its rider, carries a storage
 * inventory, and doesn't hurt itself landing its own jump - see MountRavager's class javadoc for
 * the detailed reasoning behind each of those mechanisms (rider control is a generic LivingEntity
 * mechanism; the storage inventory lives in the equipped whistle's CONTAINER component; the jump
 * fall-damage fix hinges on handleStartJump being the callback vanilla replays server-side).
 * <br>
 * {@code customServerAiStep()} is overridden to a no-op instead of {@code registerGoals()}: unlike
 * the goal-based mounts, vanilla Sniffer has no goalSelector/targetSelector at all - its wandering/
 * digging-for-seeds/scenting behaviour is entirely Brain-driven (see {@code SnifferAi}), ticked
 * from {@code customServerAiStep()} exactly like {@code MountFrog} disables Frog's own Brain AI for
 * the same reason (autonomous behaviour fighting the rider's own input, and the Sniffer's digging
 * pose shrinking its own hitbox mid-ride).
 * <br>
 * {@code updateWalkAnimation()} is overridden for the same reason and by the same mechanism as
 * {@code MountArmadillo}'s own override - see its class javadoc for the full explanation.
 * {@code SnifferAnimation.SNIFFER_WALK} has the identical kind of body-rotation keyframe channel
 * (±2.5° here, vs. the armadillo's ±6.89°) driven by {@code SnifferModel}'s own
 * {@code animateWalk(..., 9.0F, 100.0F)} call - a lower {@code maxAnimationSpeed} (9.0 vs. 16.5)
 * than the armadillo's, so a correspondingly milder {@link #WALK_ANIMATION_DAMPENING}.
 * <br>
 * Used exclusively by MountManager for the "sniffer" mount; never spawns naturally.
 */
public class MountSniffer extends Sniffer implements PlayerRideableJumping, StorageMount {

    // See the class javadoc's updateWalkAnimation() paragraph.
    private static final float WALK_ANIMATION_DAMPENING = 0.09F;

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

    public MountSniffer(EntityType<? extends Sniffer> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Sniffer.createAttributes().add(Attributes.JUMP_STRENGTH, 0.7);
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
            MountManager.writeStorageInventory(this.owner, MyFavoriteMount.SNIFFER_WHISTLE.get(), this.inventory);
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
                Component.translatable("container.myfavoritemount.sniffer_storage")));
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
        // Deliberately not calling super - see the class javadoc for why the vanilla Brain AI
        // (digging for seeds, scenting, wandering) must never run on this managed mount.
    }

    // See the class javadoc.
    @Override
    protected void updateWalkAnimation(float partialTick) {
        super.updateWalkAnimation(partialTick * WALK_ANIMATION_DAMPENING);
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
