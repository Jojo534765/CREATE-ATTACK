package io.github.jojo534765.aicoach.entity;
import java.util.EnumSet; import java.util.UUID;
import net.minecraft.network.chat.Component; import net.minecraft.world.ItemStackWithSlot; import net.minecraft.world.SimpleContainer; import net.minecraft.world.entity.EntityType; import net.minecraft.world.entity.EquipmentSlot; import net.minecraft.world.entity.PathfinderMob; import net.minecraft.world.entity.ai.attributes.AttributeSupplier; import net.minecraft.world.entity.ai.attributes.Attributes; import net.minecraft.world.entity.ai.goal.FloatGoal; import net.minecraft.world.entity.ai.goal.Goal; import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal; import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal; import net.minecraft.world.entity.ai.navigation.PathNavigation; import net.minecraft.world.entity.player.Player; import net.minecraft.server.level.ServerLevel; import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.level.Level; import net.minecraft.world.level.storage.ValueInput; import net.minecraft.world.level.storage.ValueOutput;
public final class CoachBotEntity extends PathfinderMob {
 private UUID ownerId; private boolean followingOwner=true; private SimpleContainer mirroredInventory=new SimpleContainer(41);
 public CoachBotEntity(EntityType<? extends CoachBotEntity> type,Level level){super(type,level);setPersistenceRequired();setInvulnerable(true);}
 public static AttributeSupplier.Builder createAttributes(){return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH,40).add(Attributes.MOVEMENT_SPEED,.34).add(Attributes.FOLLOW_RANGE,48);}
 @Override protected void registerGoals(){goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(1,new FollowOwnerGoal(this));goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,12));goalSelector.addGoal(3,new RandomLookAroundGoal(this));}
 public void setOwnerId(UUID id){ownerId=id;} public UUID getOwnerId(){return ownerId;} public boolean isFollowingOwner(){return followingOwner;}
 public void setFollowingOwner(boolean value){followingOwner=value;if(!value)getNavigation().stop();}
 public SimpleContainer getMirroredInventory(){return mirroredInventory;}
 public void mirrorFrom(Player player){int size=player.getInventory().getContainerSize();mirroredInventory=new SimpleContainer(size);for(int i=0;i<size;i++)mirroredInventory.setItem(i,player.getInventory().getItem(i).copy());copy(player,EquipmentSlot.HEAD);copy(player,EquipmentSlot.CHEST);copy(player,EquipmentSlot.LEGS);copy(player,EquipmentSlot.FEET);copy(player,EquipmentSlot.MAINHAND);copy(player,EquipmentSlot.OFFHAND);setCustomName(Component.translatable("entity.aicoach.coach_bot"));setCustomNameVisible(true);}
 private void copy(Player p,EquipmentSlot slot){setItemSlot(slot,p.getItemBySlot(slot).copy());}
 private ServerPlayer owner(){if(ownerId==null||!(level() instanceof ServerLevel sl))return null;return sl.getServer().getPlayerList().getPlayer(ownerId);}
 @Override protected void addAdditionalSaveData(ValueOutput out){super.addAdditionalSaveData(out);if(ownerId!=null)out.putString("CoachOwner",ownerId.toString());out.putBoolean("CoachFollowing",followingOwner);var list=out.list("CoachInventory",ItemStackWithSlot.CODEC);for(int i=0;i<mirroredInventory.getContainerSize();i++){var stack=mirroredInventory.getItem(i);if(!stack.isEmpty())list.add(new ItemStackWithSlot(i,stack.copy()));}}
 @Override protected void readAdditionalSaveData(ValueInput in){super.readAdditionalSaveData(in);in.getString("CoachOwner").ifPresent(v->{try{ownerId=UUID.fromString(v);}catch(IllegalArgumentException ignored){ownerId=null;}});followingOwner=in.getBoolean("CoachFollowing").orElse(true);mirroredInventory.clearContent();for(ItemStackWithSlot s:in.listOrEmpty("CoachInventory",ItemStackWithSlot.CODEC))if(s.isValidInContainer(mirroredInventory.getContainerSize()))mirroredInventory.setItem(s.slot(),s.stack().copy());}
 private static final class FollowOwnerGoal extends Goal{
  private final CoachBotEntity bot;private int delay;FollowOwnerGoal(CoachBotEntity b){bot=b;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
  @Override public boolean canUse(){ServerPlayer p=bot.owner();return bot.followingOwner&&p!=null&&bot.distanceToSqr(p)>6.25;}
  @Override public boolean canContinueToUse(){ServerPlayer p=bot.owner();return bot.followingOwner&&p!=null&&bot.distanceToSqr(p)>4;}
  @Override public void start(){delay=0;}
  @Override public void tick(){ServerPlayer p=bot.owner();if(p==null){bot.getNavigation().stop();return;}bot.getLookControl().setLookAt(p,30,30);if(--delay<=0){delay=10;PathNavigation nav=bot.getNavigation();if(bot.distanceToSqr(p)>6.25)nav.moveTo(p,1.12);else nav.stop();}}
  @Override public void stop(){bot.getNavigation().stop();}
 }
}
