package com.cobbleraids.worldboss;
/** Presentation starts after secured terminal state. Live dispatch remains deliberately disabled. */
public final class WorldBossFinalePolicy {
 public enum Outcome { NONE, VICTORY, ESCAPE }
 private WorldBossFinalePolicy() {}
 public static Outcome select(boolean test,boolean active,boolean paid,boolean defeated,String closeReason,WorldBossClock.Phase phase) {
  if(!test || active || !paid)return Outcome.NONE;
  if(defeated && closeReason==null)return Outcome.VICTORY;
  return !defeated && "TIMEOUT".equals(closeReason) && phase==WorldBossClock.Phase.EXPIRED?Outcome.ESCAPE:Outcome.NONE;
 }
}
