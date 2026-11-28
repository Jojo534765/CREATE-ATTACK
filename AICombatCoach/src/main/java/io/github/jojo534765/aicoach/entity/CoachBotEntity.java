package io.github.jojo534765.aicoach.entity;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Server-authoritative humanoid companion.
 *
 * The current milestone supports scripted chat responses and ordinary melee
 * retaliation. It is not yet controlled by a language model.
 */
public final class CoachBotEntity extends PathfinderMob {
    private UUID ownerId;
    private boolean followingOwner = true;
    private String activeLesson = "";
    private int lessonStep;
    private SimpleContainer mirroredInventory = new SimpleContainer(41);

    public CoachBotEntity(EntityType<? extends CoachBotEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.ATTACK_SPEED, 1.2D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, false));
        goalSelector.addGoal(2, new FollowOwnerGoal(this));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    /**
     * If a living attacker damages the coach, the coach turns and fights back.
     * This is intentionally ordinary melee combat, not yet advanced PvP logic.
     */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean damaged = super.hurtServer(level, source, damage);
        if (damaged && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            setTarget(attacker);
            setAggressive(true);
            followingOwner = false;
        }
        return damaged;
    }

    public void setOwnerId(UUID id) {
        ownerId = id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public boolean isFollowingOwner() {
        return followingOwner;
    }

    public void setFollowingOwner(boolean value) {
        followingOwner = value;
        if (!value) {
            getNavigation().stop();
        }
    }

    public SimpleContainer getMirroredInventory() {
        return mirroredInventory;
    }

    public String getActiveLesson() {
        return activeLesson;
    }

    public int getLessonStep() {
        return lessonStep;
    }

    public void setLesson(String lesson, int step) {
        activeLesson = lesson == null ? "" : lesson;
        lessonStep = Math.max(0, step);
    }

    public void stopCombatAndResumeFollowing() {
        setTarget(null);
        setAggressive(false);
        setFollowingOwner(true);
    }

    /** Makes an independent copy; the player's real items are not removed. */
    public void mirrorFrom(Player player) {
        int size = player.getInventory().getContainerSize();
        mirroredInventory = new SimpleContainer(size);

        for (int slot = 0; slot < size; slot++) {
            mirroredInventory.setItem(slot, player.getInventory().getItem(slot).copy());
        }

        copyEquipment(player, EquipmentSlot.HEAD);
        copyEquipment(player, EquipmentSlot.CHEST);
        copyEquipment(player, EquipmentSlot.LEGS);
        copyEquipment(player, EquipmentSlot.FEET);
        copyEquipment(player, EquipmentSlot.MAINHAND);
        copyEquipment(player, EquipmentSlot.OFFHAND);
        setCustomName(Component.translatable("entity.aicoach.coach_bot"));
        setCustomNameVisible(true);
    }

    private void copyEquipment(Player player, EquipmentSlot slot) {
        setItemSlot(slot, player.getItemBySlot(slot).copy());
    }

    private ServerPlayer getOwnerPlayer() {
        if (ownerId == null || !(level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(ownerId);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (ownerId != null) {
            output.putString("CoachOwner", ownerId.toString());
        }
        output.putBoolean("CoachFollowing", followingOwner);
        output.putString("CoachActiveLesson", activeLesson);
        output.putInt("CoachLessonStep", lessonStep);

        var inventoryOutput = output.list("CoachInventory", ItemStackWithSlot.CODEC);
        for (int slot = 0; slot < mirroredInventory.getContainerSize(); slot++) {
            var stack = mirroredInventory.getItem(slot);
            if (!stack.isEmpty()) {
                inventoryOutput.add(new ItemStackWithSlot(slot, stack.copy()));
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getString("CoachOwner").ifPresent(value -> {
            try {
                ownerId = UUID.fromString(value);
            } catch (IllegalArgumentException ignored) {
                ownerId = null;
            }
        });
        followingOwner = input.getBooleanOr("CoachFollowing", true);
        activeLesson = input.getString("CoachActiveLesson").orElse("");
        lessonStep = input.getInt("CoachLessonStep").orElse(0);

        mirroredInventory.clearContent();
        for (ItemStackWithSlot savedStack : input.listOrEmpty("CoachInventory", ItemStackWithSlot.CODEC)) {
            if (savedStack.isValidInContainer(mirroredInventory.getContainerSize())) {
                mirroredInventory.setItem(savedStack.slot(), savedStack.stack().copy());
            }
        }
    }

    private static final class FollowOwnerGoal extends Goal {
        private final CoachBotEntity bot;
        private int repathDelay;

        private FollowOwnerGoal(CoachBotEntity bot) {
            this.bot = bot;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            ServerPlayer owner = bot.getOwnerPlayer();
            return bot.followingOwner
                    && bot.getTarget() == null
                    && owner != null
                    && bot.distanceToSqr(owner) > 6.25D;
        }

        @Override
        public boolean canContinueToUse() {
            ServerPlayer owner = bot.getOwnerPlayer();
            return bot.followingOwner
                    && bot.getTarget() == null
                    && owner != null
                    && bot.distanceToSqr(owner) > 4.0D;
        }

        @Override
        public void start() {
            repathDelay = 0;
        }

        @Override
        public void tick() {
            ServerPlayer owner = bot.getOwnerPlayer();
            if (owner == null || bot.getTarget() != null) {
                bot.getNavigation().stop();
                return;
            }

            bot.getLookControl().setLookAt(owner, 30.0F, 30.0F);
            if (--repathDelay <= 0) {
                repathDelay = 10;
                PathNavigation navigation = bot.getNavigation();
                if (bot.distanceToSqr(owner) > 6.25D) {
                    navigation.moveTo(owner, 1.12D);
                } else {
                    navigation.stop();
                }
            }
        }

        @Override
        public void stop() {
            bot.getNavigation().stop();
        }
    }
}
