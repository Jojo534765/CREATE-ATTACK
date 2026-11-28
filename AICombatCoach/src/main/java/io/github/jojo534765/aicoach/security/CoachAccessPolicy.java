package io.github.jojo534765.aicoach.security;
import java.io.IOException;import java.nio.file.Files;import java.nio.file.Path;import java.util.Arrays;import java.util.Set;import java.util.UUID;import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;import net.minecraft.server.MinecraftServer;
public final class CoachAccessPolicy{
 private static final String DEFAULT="# AI Combat Coach access\nallowDedicatedServer=false\nallowedPlayers=\n";
 private CoachAccessPolicy(){}
 public static boolean isAllowed(MinecraftServer server,UUID player){if(!server.isDedicatedServer())return true;Path path=FabricLoader.getInstance().getConfigDir().resolve("ai-combat-coach.properties");try{if(Files.notExists(path)){Files.createDirectories(path.getParent());Files.writeString(path,DEFAULT);return false;}java.util.Properties p=new java.util.Properties();try(var r=Files.newBufferedReader(path)){p.load(r);}if(!Boolean.parseBoolean(p.getProperty("allowDedicatedServer","false")))return false;Set<String> ids=Arrays.stream(p.getProperty("allowedPlayers","").split(",")).map(String::trim).filter(v->!v.isEmpty()).collect(Collectors.toSet());return ids.contains(player.toString());}catch(IOException e){return false;}}
}
