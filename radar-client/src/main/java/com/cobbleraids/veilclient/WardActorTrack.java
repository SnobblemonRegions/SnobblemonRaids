package com.cobbleraids.veilclient;

/** Three-second additive ward reactions, eased back into native playback. No camera track. */
public final class WardActorTrack {
 private WardActorTrack() {}
 public static EntranceActorTrack.Pose at(long elapsed,int serial,int kind) {
  if(serial<1 || serial>2 || kind<0 || kind>2)throw new IllegalArgumentException("Invalid ward beat");
  if(elapsed<=0 || elapsed>=3000)return EntranceActorTrack.NATIVE;
  double t=elapsed,unit=Math.PI/180;
  if(kind==1) {
   double hit=ramp(t,0,220)*(1-ramp(t,420,1000));
   double bound=ramp(t,300,1050)*(1-ramp(t,1700,3000));
   double tips=ramp(t,650,1300)*(1-ramp(t,1750,2900));
   double strength=serial==2?1.08:1;
   unit*=strength;
   return new EntranceActorTrack.Pose((-10*hit+14*bound)*unit,-2*Math.sin(t*.001)*bound*unit,
    (-3*hit+5*bound)*unit,(-2*hit+3*bound)*unit,(-16*hit-10*bound)*unit,
    (7*hit+8*bound)*unit,-3*bound*unit,-6*tips*unit,3*hit*unit);
  }
  if(kind==2) {
   double gather=ramp(t,0,650)*(1-ramp(t,1050,1900));
   double threat=ramp(t,650,1350)*(1-ramp(t,2050,3000));
   double tips=ramp(t,1050,1650)*(1-ramp(t,2150,2950));
   double snarl=ramp(t,1000,1400)*(1-ramp(t,1700,2300));
   unit*=serial==2?1.04:1;
   return new EntranceActorTrack.Pose((6*gather-16*threat)*unit,2*Math.sin(t*.0015)*threat*unit,
    (2*gather-5*threat)*unit,(-1.5*gather+3*threat)*unit,(-10*gather+24*threat)*unit,
    (5*gather-7*threat)*unit,3.5*threat*unit,7*tips*unit,8*snarl*unit);
  }
  if(serial==2) {
   double coil=ramp(t,100,850)*(1-ramp(t,1900,3000));
   double head=ramp(t,350,1150)*(1-ramp(t,2100,3000));
   double tips=ramp(t,500,1350)*(1-ramp(t,1700,2850));
   double snarl=ramp(t,850,1250)*(1-ramp(t,1750,2400));
   return new EntranceActorTrack.Pose(12*head*unit,-2*Math.sin(t*.0016)*head*unit,
    5*head*unit,-2*coil*unit,-18*coil*unit,9*coil*unit,-3*coil*unit,-7*tips*unit,3*snarl*unit);
  }
  double recoil=ramp(t,0,350)*(1-ramp(t,600,1150));
  double threat=ramp(t,600,1300)*(1-ramp(t,2000,3000));
  double snarl=ramp(t,950,1300)*(1-ramp(t,1700,2250));
  return new EntranceActorTrack.Pose((9*recoil-12*threat)*unit,1.5*Math.sin(t*.0018)*threat*unit,
   (3*recoil-4*threat)*unit,(-3*recoil+2*threat)*unit,(-8*recoil+22*threat)*unit,
   (3*recoil-5*threat)*unit,3*threat*unit,(4+Math.sin(t*.002))*threat*unit,7*snarl*unit);
 }
 private static double ramp(double t,double a,double b) {double v=Math.clamp((t-a)/(b-a),0,1);return v*v*v*(v*(v*6-15)+10);}
}
