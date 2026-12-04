package com.cobbleraids.worldboss;
/** Minecraft yaw toward the fixed audience entrance, independent of a Pokemon's random spawn yaw. */
final class WorldBossStageFacing {
 private WorldBossStageFacing() {}
 static float toward(double x,double z,double entranceX,double entranceZ) {
  double dx=entranceX-x,dz=entranceZ-z;
  if(!Double.isFinite(x) || !Double.isFinite(z) || !Double.isFinite(dx) || !Double.isFinite(dz) || dx==0 && dz==0)throw new IllegalArgumentException("Invalid actor stage direction");
  return (float)Math.toDegrees(Math.atan2(-dx,dz));
 }
}
