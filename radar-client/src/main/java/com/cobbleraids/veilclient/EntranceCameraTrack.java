package com.cobbleraids.veilclient;

/** One continuous eased dolly, with no roll/FOV changes or hard shot boundaries. */
public final class EntranceCameraTrack {
 public record Pose(double x,double y,double z,float yaw,float pitch) {}
 private EntranceCameraTrack() {}
 public static boolean detached(double eyeDistance) {
  if(!Double.isFinite(eyeDistance) || eyeDistance<0)throw new IllegalArgumentException("Invalid camera distance");
  return eyeDistance>=1;
 }
 public static Pose sample(long elapsed,double x,double y,double z,Pose nativePose) {
  if(elapsed<=0 || elapsed>=EntranceCameraLease.DURATION)return nativePose;
  double t=smooth(elapsed/14000.0);
  double px=x+bezier(0,3,23,30,t),py=y+bezier(3,6,12,15,t),pz=z+bezier(66,61,47,34,t);
  double tx=x,ty=y+bezier(12,15,19,20,t),tz=z;
  float yaw=(float)Math.toDegrees(Math.atan2(-(tx-px),tz-pz));
  float pitch=(float)-Math.toDegrees(Math.atan2(ty-py,Math.hypot(tx-px,tz-pz)));
  double weight=Math.min(smooth(elapsed/1800.0),smooth((14000-elapsed)/7000.0));
  return new Pose(mix(nativePose.x,px,weight),mix(nativePose.y,py,weight),mix(nativePose.z,pz,weight),
    (float)(nativePose.yaw+wrap(yaw-nativePose.yaw)*weight),(float)mix(nativePose.pitch,pitch,weight));
 }
 private static double smooth(double t) {t=Math.clamp(t,0,1);return t*t*t*(t*(t*6-15)+10);}
 private static double bezier(double a,double b,double c,double d,double t) {double u=1-t;return u*u*u*a+3*u*u*t*b+3*u*t*t*c+t*t*t*d;}
 private static double mix(double a,double b,double t) {return a+(b-a)*t;}
 private static double wrap(double a) {return ((a+180)%360+360)%360-180;}
}
