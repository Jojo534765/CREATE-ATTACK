package io.github.jojo534765.aicoach.command;
import java.util.Comparator; import java.util.List;
import com.mojang.brigadier.Command; import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack; import net.minecraft.commands.Commands; import net.minecraft.server.permissions.Permissions;
import net.minecraft.network.chat.Component; import net.minecraft.server.level.ServerLevel; import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import io.github.jojo534765.aicoach.entity.CoachBotEntity; import io.github.jojo534765.aicoach.entity.CoachEntityTypes; import io.github.jojo534765.aicoach.security.CoachAccessPolicy;
public final class CoachCommands {
 private CoachCommands(){}
 public static void register(){ CommandRegistrationCallback.EVENT.register((dispatcher,registryAccess,environment)->dispatcher.register(Commands.literal("coachbot")
 .requires(source->source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
 .executes(c->{c.getSource().sendSuccess(()->Component.literal("/coachbot spawn | mirror | inventory | follow | despawn"),false);return Command.SINGLE_SUCCESS;})
 .then(Commands.literal("spawn").executes(c->spawn(c.getSource())))
 .then(Commands.literal("mirror").executes(c->mirror(c.getSource())))
 .then(Commands.literal("inventory").executes(c->showInventory(c.getSource())))
 .then(Commands.literal("follow").executes(c->toggleFollow(c.getSource())))
 .then(Commands.literal("despawn").executes(c->despawn(c.getSource()))))); }
 private static int spawn(CommandSourceStack s)throws CommandSyntaxException{ ServerPlayer p=s.getPlayerOrException();if(!allowed(s,p))return 0;
 Vec3 pos=p.position().add(p.getLookAngle().scale(1.8));CoachBotEntity b=new CoachBotEntity(CoachEntityTypes.COACH_BOT,p.level());b.setPos(pos.x,pos.y,pos.z);b.setYRot(p.getYRot());b.setYHeadRot(p.getYRot());b.setOwnerId(p.getUUID());b.setFollowingOwner(true);b.mirrorFrom(p);b.setPersistenceRequired();b.setInvulnerable(true);((ServerLevel)p.level()).addFreshEntity(b);s.sendSuccess(()->Component.literal("Combat Coach gespawnt; Ausrüstung kopiert."),false);return 1;}
 private static int mirror(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=s.getPlayerOrException();if(!allowed(s,p))return 0;CoachBotEntity b=nearest(p);if(b==null){s.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));return 0;}b.mirrorFrom(p);s.sendSuccess(()->Component.literal("Inventar und Ausrüstung erneut kopiert."),false);return 1;}
 private static int showInventory(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=s.getPlayerOrException();if(!allowed(s,p))return 0;CoachBotEntity b=nearest(p);if(b==null){s.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));return 0;}var inv=b.getMirroredInventory();int found=0;s.sendSuccess(()->Component.literal("§6[Coach] Kopiertes Inventar:"),false);for(int i=0;i<inv.getContainerSize();i++){var stack=inv.getItem(i);if(stack.isEmpty())continue;found++;int slot=i+1;String name=stack.getHoverName().getString();int count=stack.getCount();s.sendSuccess(()->Component.literal("§7Slot "+slot+": §f"+name+" x"+count),false);}if(found==0)s.sendSuccess(()->Component.literal("Inventar ist leer."),false);return found;}
 private static int toggleFollow(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=s.getPlayerOrException();if(!allowed(s,p))return 0;CoachBotEntity b=nearest(p);if(b==null){s.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));return 0;}b.setFollowingOwner(!b.isFollowingOwner());String status=b.isFollowingOwner()?"folgt dir jetzt":"bleibt stehen";s.sendSuccess(()->Component.literal("CoachBot "+status+"."),false);return 1;}
 private static int despawn(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=s.getPlayerOrException();if(!allowed(s,p))return 0;List<CoachBotEntity> bots=p.level().getEntitiesOfClass(CoachBotEntity.class,p.getBoundingBox().inflate(64),b->p.getUUID().equals(b.getOwnerId()));bots.forEach(CoachBotEntity::discard);s.sendSuccess(()->Component.literal("CoachBot(s) entfernt: "+bots.size()),false);return bots.size();}
 private static CoachBotEntity nearest(ServerPlayer p){return p.level().getEntitiesOfClass(CoachBotEntity.class,p.getBoundingBox().inflate(64),b->p.getUUID().equals(b.getOwnerId())).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);}
 private static boolean allowed(CommandSourceStack s,ServerPlayer p){if(CoachAccessPolicy.isAllowed(s.getServer(),p.getUUID()))return true;s.sendFailure(Component.literal("Auf dedizierten Servern gesperrt. Aktiviere config/ai-combat-coach.properties und trage deine UUID unter allowedPlayers ein."));return false;}
}
