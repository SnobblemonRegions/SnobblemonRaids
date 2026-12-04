package com.cobbleraids.veilclient;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
/** A scoped pose over the inspected altered-form skeleton. Restores exact native floats after draw. */
final class EntranceActorPose {
 private static final String[] NAMES={"head","neck2","bone8","bone14","bone32","bone30","bone40","bone31","bone44","mouth"};
 private final ModelPart[] parts=new ModelPart[NAMES.length];
 private final float[] original=new float[NAMES.length*3];
 private boolean applied;
 private EntranceActorPose(Map<String,ModelPart> names) {for(int i=0;i<NAMES.length;i++)parts[i]=names.get(NAMES[i]);}
 static EntranceActorPose bind(Map<String,ModelPart> names) {
  var unique=new java.util.IdentityHashMap<ModelPart,Boolean>();
  for(var name:NAMES) {var part=names.get(name);if(part==null || unique.put(part,true)!=null)return null;}
  // Reject other forms/resource-pack skeletons rather than partly posing incompatible bones.
  if(!names.containsKey("bone28") || !names.containsKey("bone41") || !names.containsKey("torso"))return null;
  return new EntranceActorPose(names);
 }
 boolean applied() {return applied;}
 boolean apply(EntranceActorTrack.Pose pose) {
  if(applied)return false;
  for(var part:parts)if(!Float.isFinite(part.xRot) || !Float.isFinite(part.yRot) || !Float.isFinite(part.zRot))return false;
  for(int i=0;i<parts.length;i++) {original[i*3]=parts[i].xRot;original[i*3+1]=parts[i].yRot;original[i*3+2]=parts[i].zRot;}
  applied=true;
  parts[0].xRot+=(float)pose.headPitch();parts[0].yRot+=(float)pose.headYaw();parts[1].xRot+=(float)pose.neckPitch();parts[2].xRot+=(float)pose.chestPitch();
  parts[3].zRot+=(float)pose.shoulderRoll();parts[4].zRot-=(float)pose.shoulderRoll();
  parts[5].yRot+=(float)pose.wingYaw();parts[6].yRot-=(float)pose.wingYaw();parts[5].xRot+=(float)pose.wingPitch();parts[6].xRot+=(float)pose.wingPitch();
  parts[7].yRot+=(float)pose.tipYaw();parts[8].yRot-=(float)pose.tipYaw();parts[9].xRot+=(float)pose.mouthPitch();return true;
 }
 void restore() {if(!applied)return;for(int i=0;i<parts.length;i++) {parts[i].xRot=original[i*3];parts[i].yRot=original[i*3+1];parts[i].zRot=original[i*3+2];}applied=false;}
}
