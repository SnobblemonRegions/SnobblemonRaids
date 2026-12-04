package com.cobbleraids.veilclient;

/** Conservative swept near-plane envelope against block collision boxes. */
public final class CameraClearance {
 public record Point(double x,double y,double z) {
  public Point {if(!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z))throw new IllegalArgumentException("Invalid camera point");}
 }
 public record Box(double minX,double minY,double minZ,double maxX,double maxY,double maxZ) {
  public Box {
   if(!Double.isFinite(minX) || !Double.isFinite(minY) || !Double.isFinite(minZ) || !Double.isFinite(maxX) || !Double.isFinite(maxY) || !Double.isFinite(maxZ)
     || minX>maxX || minY>maxY || minZ>maxZ)throw new IllegalArgumentException("Invalid camera bounds");
  }
 }
 private CameraClearance() {}
 public static Box bounds(Point from,Point to,double radius) {
  validate(radius);
  return new Box(Math.min(from.x,to.x)-radius,Math.min(from.y,to.y)-radius,Math.min(from.z,to.z)-radius,
   Math.max(from.x,to.x)+radius,Math.max(from.y,to.y)+radius,Math.max(from.z,to.z)+radius);
 }
 public static boolean intersects(Point from,Point to,double radius,Box box) {
  validate(radius);double enter=0,exit=1;
  double[] origin={from.x,from.y,from.z},delta={to.x-from.x,to.y-from.y,to.z-from.z};
  double[] low={box.minX-radius,box.minY-radius,box.minZ-radius},high={box.maxX+radius,box.maxY+radius,box.maxZ+radius};
  for(int axis=0;axis<3;axis++) {
   if(Math.abs(delta[axis])<1e-12) {if(origin[axis]<low[axis] || origin[axis]>high[axis])return false;}
   else {
    double a=(low[axis]-origin[axis])/delta[axis],b=(high[axis]-origin[axis])/delta[axis];
    enter=Math.max(enter,Math.min(a,b));exit=Math.min(exit,Math.max(a,b));if(enter>exit)return false;
   }
  }
  return true;
 }
 private static void validate(double radius) {if(!Double.isFinite(radius) || radius<0)throw new IllegalArgumentException("Invalid camera margin");}
}
