package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;
class EntranceActorPoseTest {
 @Test void escapePerformanceRestoresExactNativeBonesForTheNextEntity() {
  var bones=skeleton();var actor=EntranceActorPose.bind(bones);
  for(int time:new int[]{500,2500,4500,6500,7500}) {
   assertTrue(actor.apply(EscapeActorTrack.at(time).pose()));actor.restore();assertFalse(actor.applied());
   for(var part:bones.values()) {assertEquals(.123f,part.xRot);assertEquals(-.456f,part.yRot);assertEquals(Float.floatToRawIntBits(-0.0f),Float.floatToRawIntBits(part.zRot));}
  }
 }
 @Test void victoryPerformanceRestoresExactNativeBonesForTheNextEntity() {
  var bones=skeleton();var actor=EntranceActorPose.bind(bones);
  for(int time:new int[]{500,5500,8300,9600,10599}) {
   assertTrue(actor.apply(VictoryActorTrack.at(time).pose()));actor.restore();assertFalse(actor.applied());
   for(var part:bones.values()) {assertEquals(.123f,part.xRot);assertEquals(-.456f,part.yRot);assertEquals(Float.floatToRawIntBits(-0.0f),Float.floatToRawIntBits(part.zRot));}
  }
 }
 private Map<String,ModelPart> skeleton() {
  Map<String,ModelPart> parts=new HashMap<>();
  for(var name:List.of("head","neck2","bone8","bone14","bone32","bone30","bone40","bone31","bone44","mouth","bone28","bone41","torso")) {
   var part=new ModelPart(List.of(),Map.of());part.xRot=.123f;part.yRot=-.456f;part.zRot=-0.0f;part.x=42;parts.put(name,part);
  }
  return parts;
 }
 @Test void drawingRestoresTheExactNativePoseBeforeSharedModelsAreReused() {
  var bones=skeleton();var actor=EntranceActorPose.bind(bones);assertNotNull(actor);
  assertTrue(actor.apply(EntranceActorTrack.at(8000)));assertNotEquals(.123f,bones.get("head").xRot);
  assertFalse(actor.apply(EntranceActorTrack.at(9000)));actor.restore();actor.restore();assertFalse(actor.applied());
  for(var part:bones.values()) {assertEquals(.123f,part.xRot);assertEquals(-.456f,part.yRot);assertEquals(Float.floatToRawIntBits(-0.0f),Float.floatToRawIntBits(part.zRot));assertEquals(42,part.x);}
  bones.get("head").xRot=.789f;actor.apply(EntranceActorTrack.at(5000));actor.restore();assertEquals(.789f,bones.get("head").xRot);
 }
 @Test void incompatibleOrAliasedSkeletonsAndNonFiniteNativePosesStayUntouched() {
  var bones=skeleton();bones.remove("head");assertNull(EntranceActorPose.bind(bones));
  bones=skeleton();bones.put("bone40",bones.get("bone30"));assertNull(EntranceActorPose.bind(bones));
  bones=skeleton();var actor=EntranceActorPose.bind(bones);bones.get("head").xRot=Float.NaN;
  assertFalse(actor.apply(EntranceActorTrack.at(5000)));assertFalse(actor.applied());assertEquals(-.456f,bones.get("bone30").yRot);
 }
 @Test void phaseReactionRestoresNativeBonesBetweenEveryDraw() {
  var bones=skeleton();var actor=EntranceActorPose.bind(bones);
  for(int serial:new int[]{1,2})for(int kind=0;kind<=2;kind++)for(int time:new int[]{450,1500,2500,2999}) {
   assertTrue(actor.apply(WardActorTrack.at(time,serial,kind)));
   actor.restore();assertFalse(actor.applied());
   for(var part:bones.values()) {
    assertEquals(.123f,part.xRot);assertEquals(-.456f,part.yRot);
    assertEquals(Float.floatToRawIntBits(-0.0f),Float.floatToRawIntBits(part.zRot));assertEquals(42,part.x);
   }
  }
 }
}
