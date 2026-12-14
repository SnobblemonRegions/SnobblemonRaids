package com.cobbleraids.veilclient;
/** Absolute eleven-second performance. Parent motion withdraws into the closing rift, never moves an entity. */
public final class VictoryActorTrack {
 private VictoryActorTrack() {}
 public static FinaleActorTrack.Frame at(long age) {
  if(age<0)return new FinaleActorTrack.Frame(EntranceActorTrack.NATIVE,0,0,0,false);
  if(age>=11000)return new FinaleActorTrack.Frame(EntranceActorTrack.NATIVE,0,12,-12,false);
  double t=age,unit=Math.PI/180*ramp(t,0,500)*(1-ramp(t,10400,11000));
  double shock=ramp(t,0,350)*(1-ramp(t,900,1500));
  double struggle=Math.sin(t*.0027)*ramp(t,1000,2200)*(1-ramp(t,4000,5000));
  double bow=ramp(t,3200,5000)*(1-ramp(t,7000,8000)),fold=ramp(t,1200,4000);
  double vow=ramp(t,7300,8100)*(1-ramp(t,9000,9700)),retreat=ramp(t,8600,10600);
  var pose=new EntranceActorTrack.Pose((-12*shock+16*bow-10*vow+3*struggle)*unit,2*Math.sin(t*.001)*struggle*unit,
   (-3*shock+5*bow-3*vow)*unit,(2*bow-2*shock)*unit,(-18*fold+6*struggle)*unit,
   (8*fold+3*shock)*unit,(-4*fold+2*struggle)*unit,(-8*ramp(t,1800,4600)+2*struggle)*unit,
   (5*shock+8*vow*(.7+.3*Math.sin(t*.014)))*unit);
  return new FinaleActorTrack.Frame(pose,1-retreat,12*retreat,-12*retreat,age<10600);
 }
 private static double ramp(double t,double a,double b) {double v=Math.clamp((t-a)/(b-a),0,1);return v*v*v*(v*(v*6-15)+10);}
}
