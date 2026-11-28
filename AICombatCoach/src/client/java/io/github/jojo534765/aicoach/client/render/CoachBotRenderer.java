package io.github.jojo534765.aicoach.client.render;
import net.minecraft.client.model.HumanoidModel;import net.minecraft.client.model.geom.ModelLayers;import net.minecraft.client.renderer.entity.ArmorModelSet;import net.minecraft.client.renderer.entity.EntityRendererProvider;import net.minecraft.client.renderer.entity.HumanoidMobRenderer;import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;import net.minecraft.client.renderer.entity.state.HumanoidRenderState;import net.minecraft.resources.Identifier;import net.minecraft.world.entity.HumanoidArm;import net.minecraft.world.item.ItemStack;import io.github.jojo534765.aicoach.entity.CoachBotEntity;
public final class CoachBotRenderer extends HumanoidMobRenderer<CoachBotEntity,HumanoidRenderState,HumanoidModel<HumanoidRenderState>>{
 private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("aicoach","textures/entity/coach_bot.png");
 public CoachBotRenderer(EntityRendererProvider.Context c){super(c,new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER)),.5F);addLayer(new HumanoidArmorLayer<>(this,ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR,c.getModelSet(),HumanoidModel::new),c.getEquipmentRenderer()));}
 @Override public HumanoidRenderState createRenderState(){return new HumanoidRenderState();}
 @Override public Identifier getTextureLocation(HumanoidRenderState s){return TEXTURE;}
 @Override protected HumanoidModel.ArmPose getArmPose(CoachBotEntity e,HumanoidArm arm){ItemStack held=e.getItemHeldByArm(arm);if(held.isEmpty())return HumanoidModel.ArmPose.EMPTY;if(HumanoidMobRenderer.usesSpearPose(held,arm,e))return HumanoidModel.ArmPose.SPEAR;return HumanoidModel.ArmPose.ITEM;}
}
