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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Panda subclass that can actually be steered and jumped by its rider - vanilla pandas have no
 * riding controls at all. Movement/jump hooks mirror MountWolf/AbstractHorse: rider control is a
 * generic LivingEntity mechanism, and the horse-style hold-to-charge/release-to-jump behaviour of
 * {@link PlayerRideableJumping} is exactly what we want here (unlike the axolotl's continuous
 * ascend/descend, this is a one-shot jump just like a horse's).
 * <br>
 * {@code checkFallDamage()} is overridden together with {@code handleStartJump()} so that landing
 * from this mount's own jump doesn't hurt it, while a genuine fall (e.g. walking off a ledge) still
 * does - see MountWolf's javadoc for exactly why {@code handleStartJump} (and not the jump impulse
 * in {@code tickRidden}) is what has to record the takeoff elevation.
 * <br>
 * Also carries a storage inventory - see MountRavager's class javadoc for the detailed reasoning
 * (the inventory lives in the equipped whistle's CONTAINER component, not on this short-lived
 * entity).
 * <br>
 * Used exclusively by MountManager for the "panda" mount; never spawns naturally.
 */
public class MountPanda extends Panda implements PlayerRideableJumping, StorageMount {

    private boolean isJumping;
    private float playerJumpPendingScale;
    private double jumpOriginY = Double.NaN;

    // Populated once at summon time from the equipped whistle's CONTAINER component (see
    // MountManager#summon / initInventory below) and written back to that same whistle on every
    // change, so the whistle - not this short-lived entity - is the actual source of truth.
    private SimpleContainer inventory = new SimpleContainer(27);

    // Set once by MountManager#summon right after creation. Used instead of getFirstPassenger()
    // for inventory persistence/menu-closing - see MountRavager's owner field for why.
    @Nullable
    private ServerPlayer owner;

    public MountPanda(EntityType<? extends Panda> entityType, Level level) {
        super(entityType, level);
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
            MountManager.writeStorageInventory(this.owner, MyFavoriteMount.PANDA_WHISTLE.get(), this.inventory);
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
                Component.translatable("container.myfavoritemount.panda_storage")));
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
