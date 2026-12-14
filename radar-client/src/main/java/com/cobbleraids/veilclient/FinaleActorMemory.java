package com.cobbleraids.veilclient;
import java.util.Objects;
import java.util.UUID;
/** One short-lived visual reference. Never transfers across an event or client identity. */
final class FinaleActorMemory<T> {
 record Owner(Object world,Object player,Object connection) {
  Owner {Objects.requireNonNull(world);Objects.requireNonNull(player);Objects.requireNonNull(connection);}
  boolean same(Owner other) {return other!=null && world==other.world && player==other.player && connection==other.connection;}
 }
 private UUID event;private Owner owner;private T value;private long seen;
 void remember(UUID event,Owner owner,T value,long now) {this.event=Objects.requireNonNull(event);this.owner=Objects.requireNonNull(owner);this.value=Objects.requireNonNull(value);seen=now;}
 void expire(Owner current,long now) {if(value!=null && (!owner.same(current) || now<seen || now-seen>=20000))clear();}
 T read(UUID event,Owner owner,long now) {expire(owner,now);if(value!=null && !this.event.equals(event))clear();return value;}
 void clear() {event=null;owner=null;value=null;seen=0;}
}
