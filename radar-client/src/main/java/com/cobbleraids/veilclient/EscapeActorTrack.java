package com.cobbleraids.veilclient;
/** Containment fails: gather, break outward, rise to taunt, then depart on the boss's terms. */
public final class EscapeActorTrack {
 private EscapeActorTrack() {}
 public static FinaleActorTrack.Frame at(long age) {
  if(age<0)return new FinaleActorTrack.Frame(EntranceActorTrack.NATIVE,0,0,0,false);
  if(age>=8000)return new FinaleActorTrack.Frame(EntranceActorTrack.NATIVE,0,12,-16,false);
  double t=age,unit=Math.PI/180*ramp(t,0,450)*(1-ramp(t,7400,8000));
  double gather=ramp(t,0,550)*(1-ramp(t,800,1600)),dominion=ramp(t,900,2200);
  double roar=ramp(t,1100,1800)*(1-ramp(t,2900,3700));
  double taunt=ramp(t,3500,4200)*(1-ramp(t,5300,6000)),retreat=ramp(t,5600,7700);
  var pose=new EntranceActorTrack.Pose((6*gather-16*dominion-5*taunt)*unit,2.5*Math.sin(t*.001)*dominion*unit,
   (2*gather-5*dominion)*unit,(-gather+4*dominion)*unit,(-10*gather+24*dominion*(1-.5*retreat))*unit,
   (6*gather-9*dominion)*unit,4*dominion*unit,8*ramp(t,1250,2200)*(1-ramp(t,6400,7900))*unit,
   (5*roar+8*taunt*(.75+.25*Math.sin(t*.013)))*unit);
  double rise=3*dominion*(1-ramp(t,5800,6800));
  return new FinaleActorTrack.Frame(pose,1-retreat,rise+12*retreat,-16*retreat,age<7700);
 }
 private static double ramp(double t,double a,double b) {double v=Math.clamp((t-a)/(b-a),0,1);return v*v*v*(v*(v*6-15)+10);}
}
