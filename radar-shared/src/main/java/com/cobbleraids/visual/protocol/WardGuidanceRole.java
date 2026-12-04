package com.cobbleraids.visual.protocol;

/** Player-facing next action. No gameplay authority or client-only types. */
public enum WardGuidanceRole {
 FIGHT("Keep battling to charge the ward",false),
 FIGHT_DONE("Charge complete. Keep battling.",false),
 WAIT("Getting your ward slot ready",false),
 PYLON("Follow the marker to the pylon",true),
 FOCUS("Right-click pylon to focus",true),
 FOCUSING("Hold still to focus",true),
 CACHE("Collect a spark at the cache",true),
 COLLECT("Right-click cache to collect spark",true),
 CHECKPOINT("Carry spark through checkpoint",true),
 SPARK_PYLON("Carry spark to the pylon",true),
 DELIVER("Right-click pylon to deliver",true),
 DELIVERING("Hold still to deliver",true),
 COMPLETE("Your ward charge is complete",false),
 FOCUSED("Focus complete. Await next duel.",false),
 ENDING("Ward is closing",false),
 UNAVAILABLE("Ward marker unavailable",false),
 NEED_PARTY("Bring a Pokemon to contribute",false),
 BUSY("Finish this battle to help the ward",false),
 WALK("Dismount and land to help the ward",false);
 private final String instruction;
 private final boolean destination;
 WardGuidanceRole(String instruction,boolean destination) {this.instruction=instruction;this.destination=destination;}
 public String instruction() {return instruction;}
 public boolean destination() {return destination;}
}
