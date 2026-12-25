package com.cobbleraids.worldboss;

/** Where a player stood before a star ride, saved so {@code return} still leads there after a restart. */
public record WayBack(String dimension, double x, double y, double z, float yaw, float pitch, long savedAt) {}
