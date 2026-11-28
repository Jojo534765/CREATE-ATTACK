package io.github.jojo534765.aicoach.entity;
import net.minecraft.core.Registry; import net.minecraft.core.registries.BuiltInRegistries; import net.minecraft.resources.Identifier; import net.minecraft.resources.ResourceKey; import net.minecraft.world.entity.Entity; import net.minecraft.world.entity.EntityType; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.entity.MobCategory; import net.minecraft.world.entity.ai.attributes.AttributeSupplier; import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry; import io.github.jojo534765.aicoach.AICombatCoachMod;
public final class CoachEntityTypes{
 public static final ResourceKey<EntityType<?>> KEY=ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,Identifier.fromNamespaceAndPath(AICombatCoachMod.MOD_ID,"coach_bot"));
 public static final EntityType<CoachBotEntity> COACH_BOT=register(KEY,EntityType.Builder.<CoachBotEntity>of(CoachBotEntity::new,MobCategory.MISC).sized(.6F,1.8F).clientTrackingRange(10).updateInterval(2),CoachBotEntity.createAttributes());
 private CoachEntityTypes(){}
 private static <T extends Entity> EntityType<T> register(ResourceKey<EntityType<?>> key,EntityType.Builder<T> builder){return Registry.register(BuiltInRegistries.ENTITY_TYPE,key,builder.build(key));}
 private static <T extends LivingEntity> EntityType<T> register(ResourceKey<EntityType<?>> key,EntityType.Builder<T> builder,AttributeSupplier.Builder attributes){EntityType<T> type=register(key,builder);FabricDefaultAttributeRegistry.register(type,attributes);return type;}
 public static void initialize(){}
}
