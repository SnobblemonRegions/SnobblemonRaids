package com.cobbleraids.veilclient;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.cobbleraids.veilclient.RibbonStrip.V;
class WingDiscontinuityTest {
 private static final UUID BOSS=new UUID(0,1),CUE=new UUID(0,2);
 private static final Object MODEL=new Object();
 private static List<V> points(double tip) {return List.of(new V(0,0,0),new V(0,tip,1));}
 @Test void hardActorExitSnapsAnchorsToTheRestoredNativeWing() {
  var motion=new WingMotion(2);motion.update(BOSS,MODEL,points(0),0,CUE);
  assertNotEquals(points(10),motion.update(BOSS,MODEL,points(10),16,CUE));
  assertEquals(points(0),motion.update(BOSS,MODEL,points(0),32,null));
 }
 @Test void newCueStartsFreshWhileContinuousMotionKeepsDamping() {
  var motion=new WingMotion(2);motion.update(BOSS,MODEL,points(0),0,CUE);
  assertNotEquals(points(10),motion.update(BOSS,MODEL,points(10),16,CUE));
  assertEquals(points(20),motion.update(BOSS,MODEL,points(20),32,new UUID(0,3)));
  assertNotEquals(points(25),motion.update(BOSS,MODEL,points(25),48,new UUID(0,3)));
 }
}
