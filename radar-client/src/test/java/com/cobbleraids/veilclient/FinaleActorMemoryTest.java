package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class FinaleActorMemoryTest {
 @Test void onlyTheSameEventWorldPlayerAndConnectionCanUseTheRememberedShowpiece() {
  var memory=new FinaleActorMemory<String>();var event=UUID.randomUUID();var world=new Object();var player=new Object();var connection=new Object();
  var owner=new FinaleActorMemory.Owner(world,player,connection);memory.remember(event,owner,"showpiece",100);
  assertEquals("showpiece",memory.read(event,new FinaleActorMemory.Owner(world,player,connection),101));
  assertNull(memory.read(UUID.randomUUID(),owner,102));
  memory.remember(event,owner,"showpiece",200);assertNull(memory.read(event,new FinaleActorMemory.Owner(world,new Object(),connection),201));
  memory.remember(event,owner,"showpiece",300);assertNull(memory.read(event,new FinaleActorMemory.Owner(new Object(),player,connection),301));
  memory.remember(event,owner,"showpiece",400);assertNull(memory.read(event,new FinaleActorMemory.Owner(world,player,new Object()),401));
 }
 @Test void expiryClockRewindAndExplicitClearReleaseTheVisualReference() {
  var memory=new FinaleActorMemory<String>();var event=UUID.randomUUID();var owner=new FinaleActorMemory.Owner(new Object(),new Object(),new Object());
  memory.remember(event,owner,"showpiece",100);assertEquals("showpiece",memory.read(event,owner,20099));assertNull(memory.read(event,owner,20100));
  memory.remember(event,owner,"showpiece",500);assertNull(memory.read(event,owner,499));assertNull(memory.read(event,owner,501));
  memory.remember(event,owner,"showpiece",1000);memory.clear();assertNull(memory.read(event,owner,1001));
 }
}
