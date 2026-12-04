package com.cobbleraids.worldboss;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** One absolute scene epoch with bounded, connection-aware membership and sticky viewer dismissal. */
public final class WorldBossFinaleAudience {
 public static final int CAPACITY=75;
 public record Offer(boolean changed,int elapsed) {}
 private record Member(Object connection,boolean dismissed) {}
 private final long began;
 private final int duration;
 private final Map<UUID,Member> members=new HashMap<>();
 public WorldBossFinaleAudience(long began,int duration) {
  if(duration!=8000 && duration!=11000)throw new IllegalArgumentException("Invalid finale duration");this.began=began;this.duration=duration;
 }
 public int elapsed(long now) {long age=now-began;return now<began || age<0 || age>=duration?-1:(int)age;}
 public Offer offer(UUID viewer,Object connection,long now) {
  Objects.requireNonNull(viewer);Objects.requireNonNull(connection);int age=elapsed(now);if(age<0)return null;
  var member=members.get(viewer);if(member!=null && member.dismissed())return null;
  if(member!=null && member.connection()==connection)return new Offer(false,age);
  if(duration-age<1000 || member==null && members.size()>=CAPACITY)return null;
  members.put(viewer,new Member(connection,false));return new Offer(true,age);
 }
 public void dismiss(UUID viewer) {
  Objects.requireNonNull(viewer);if(members.containsKey(viewer) || members.size()<CAPACITY)members.put(viewer,new Member(null,true));
 }
}
