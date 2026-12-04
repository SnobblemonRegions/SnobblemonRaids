package com.cobbleraids.veilclient;

/** Three-second, camera-free phase score. Kinds: opening, secured binding, failed containment. */
public final class WardChoreography {
 public record Frame(double strength,double radius,double progress) {}
 private WardChoreography() {}
 public static Frame at(long age,int serial,int kind) {
  if(serial<1 || serial>2 || kind<0 || kind>2)throw new IllegalArgumentException("Invalid ward beat");
  if(age<=0 || age>=3000)return new Frame(0,0,0);
  double progress=smooth(age/2700.0),strength=smooth(age/450.0)*(1-smooth((age-2000)/1000.0));
  return new Frame(strength,kind==1?44-26*progress:6+(kind==2?38:32)*progress,progress);
 }
 private static double smooth(double t) {t=Math.clamp(t,0,1);return t*t*t*(t*(t*6-15)+10);}
}
