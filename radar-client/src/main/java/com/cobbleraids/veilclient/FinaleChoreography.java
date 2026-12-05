package com.cobbleraids.veilclient;
/** An independent post-event score; zero at both boundaries, with no camera or gameplay effect. */
public final class FinaleChoreography {
 public record Frame(double strength,double gold,double rift,double progress) {}
 private FinaleChoreography() {}
 public static int duration(int kind) {if(kind<0 || kind>1)throw new IllegalArgumentException("Invalid finale kind");return kind==0?11000:8000;}
 public static Frame at(long age,int kind) {
  int duration=duration(kind);if(age<=0 || age>=duration)return new Frame(0,0,0,0);
  double strength=ramp(age,0,800)*(1-ramp(age,duration-(kind==0?1800:1000),duration));
  return new Frame(strength,kind==0?strength*ramp(age,1200,4300):0,
   strength*ramp(age,500,2600)*(1-ramp(age,kind==0?8500:6500,kind==0?10800:7900)),ramp(age,0,duration));
 }
 private static double ramp(double age,double start,double end) {double t=Math.clamp((age-start)/(end-start),0,1);return t*t*t*(t*(t*6-15)+10);}
}
