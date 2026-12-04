package com.cobbleraids.worldboss;

import com.cobbleraids.visual.protocol.WardGuidanceRole;

/** Selects one honest next action; combatants never get sent to a world interaction. */
final class WorldBossWardGuide {
 record Input(boolean fighting,boolean canSupport,int units,boolean focused,boolean pylonAvailable,
              boolean routeAvailable,boolean nearPylon,boolean relayPreferred,int focusMillis,
              int remainingMillis,WorldBossRelay.Phase spark,boolean relayed,boolean needsMerit) {
  Input {if(units<0 || units>3 || focusMillis<0 || focusMillis>6000 || remainingMillis<0 || remainingMillis>45000)throw new IllegalArgumentException("Invalid ward guidance state");}
 }
 private WorldBossWardGuide() {}
 static WardGuidanceRole role(Input s) {
  if(s.fighting())return s.units()>=3?WardGuidanceRole.FIGHT_DONE:WardGuidanceRole.FIGHT;
  if(!s.canSupport())return WardGuidanceRole.WAIT;
  if(s.units()>=3 && (!s.needsMerit() || s.focused() && s.relayed()) && s.focusMillis()==0 && s.spark()==null)return WardGuidanceRole.COMPLETE;
  if(!s.pylonAvailable())return WardGuidanceRole.UNAVAILABLE;
  if(s.focusMillis()>0)return WardGuidanceRole.FOCUSING;
  if(s.spark()!=null) {
   if(!s.routeAvailable())return WardGuidanceRole.UNAVAILABLE;
   switch(s.spark()) {
    case TO_CHECKPOINT:return WardGuidanceRole.CHECKPOINT;
    case TO_PYLON:return WardGuidanceRole.SPARK_PYLON;
    case READY:return s.remainingMillis()>6000?WardGuidanceRole.DELIVER:WardGuidanceRole.ENDING;
    case CHANNEL:return WardGuidanceRole.DELIVERING;
    case COMPLETE:return WardGuidanceRole.WAIT;
    default:break;
   }
  }
  if(s.remainingMillis()<=6000)return WardGuidanceRole.ENDING;
  if(s.focused() && s.relayed())return WardGuidanceRole.COMPLETE;
  if(s.focused())return s.routeAvailable() && !s.relayed()?WardGuidanceRole.CACHE:WardGuidanceRole.FOCUSED;
  if(s.relayPreferred() && !s.relayed() && s.routeAvailable())return WardGuidanceRole.CACHE;
  return s.nearPylon()?WardGuidanceRole.FOCUS:WardGuidanceRole.PYLON;
 }
}
