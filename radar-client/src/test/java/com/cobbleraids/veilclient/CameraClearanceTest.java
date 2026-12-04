package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class CameraClearanceTest {
 @Test void nearPlaneMarginRejectsAWallWhileCenterIsInAir() {
  var eye=new CameraClearance.Point(.9,1.6,.5);
  var wall=new CameraClearance.Box(1,1,0,2,2,1);
  assertTrue(CameraClearance.intersects(eye,eye,.25,wall));
  assertFalse(CameraClearance.intersects(eye,eye,.05,wall));
 }
 @Test void sweptSegmentCannotTunnelThroughAThinShape() {
  var from=new CameraClearance.Point(0,2,0);var to=new CameraClearance.Point(2,2,0);
  var pane=new CameraClearance.Box(.99,1.5,-.1,1.01,2.5,.1);
  assertFalse(CameraClearance.intersects(from,from,.25,pane));
  assertFalse(CameraClearance.intersects(to,to,.25,pane));
  assertTrue(CameraClearance.intersects(from,to,.25,pane));
 }
 @Test void diagonalSweepDoesNotTreatItsEntireBoundingBoxAsSolid() {
  assertFalse(CameraClearance.intersects(new CameraClearance.Point(0,2,0),new CameraClearance.Point(2,2,2),.25,new CameraClearance.Box(0,1.5,1.5,.2,2.5,1.7)));
 }
 @Test void boundariesAndInvalidValuesFailSafely() {
  var p=new CameraClearance.Point(0,0,0);var box=new CameraClearance.Box(.25,0,0,1,1,1);
  assertTrue(CameraClearance.intersects(p,p,.25,box));
  assertThrows(IllegalArgumentException.class,()->CameraClearance.intersects(p,p,Double.NaN,box));
  assertThrows(IllegalArgumentException.class,()->new CameraClearance.Point(Double.POSITIVE_INFINITY,0,0));
 }
}
