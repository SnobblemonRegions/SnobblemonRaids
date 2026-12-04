package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class EntrancePlaybackTest {
 @org.junit.jupiter.api.Test void perspectiveChangesReleaseCameraWithoutStoppingTheWorldPerformance() {
  var p=new EntrancePlayback();var cue=java.util.UUID.randomUUID();var event=java.util.UUID.randomUUID();var first=new Object();var third=new Object();
  p.accept(1,cue,event,"arena",0,true,0,true);assertTrue(p.perspective(cue,first));
  assertEquals(100,p.cameraAge("arena",event,100));assertFalse(p.perspective(cue,third));
  assertEquals(-1,p.cameraAge("arena",event,200));assertEquals(200,p.presentationAge("arena",event,200));
  p.perspective(cue,first);p.accept(2,cue,event,"arena",400,true,400,true);assertEquals(-1,p.cameraAge("arena",event,400));
  var next=java.util.UUID.randomUUID();p.accept(3,next,event,"arena",0,true,500,true);assertTrue(p.perspective(next,third));assertEquals(0,p.cameraAge("arena",event,500));
 }
 @Test void cameraReleaseDoesNotCancelTheWorldScore() {
  var playback=new EntrancePlayback();var scene=UUID.randomUUID();var event=UUID.randomUUID();
  assertTrue(playback.accept(1,scene,event,"arena",0,true,100,true));
  playback.releaseCamera();
  assertEquals(-1,playback.cameraAge("arena",event,600));assertEquals(500,playback.presentationAge("arena",event,600));
  playback.accept(2,scene,event,"arena",1000,true,1100,true);
  assertEquals(-1,playback.cameraAge("arena",event,1200));assertEquals(1100,playback.presentationAge("arena",event,1200));
 }
 @Test void lateViewerCatchesUpWithoutAForcedCamera() {
  var playback=new EntrancePlayback();var scene=UUID.randomUUID();var event=UUID.randomUUID();
  assertTrue(playback.accept(1,scene,event,"arena",7000,true,100,true));
  assertEquals(7500,playback.presentationAge("arena",event,600));assertEquals(-1,playback.cameraAge("arena",event,600));
 }
 @Test void cameraOptOutKeepsThePresentationAndExplicitSkipRetiresBoth() {
  var playback=new EntrancePlayback();var scene=UUID.randomUUID();var event=UUID.randomUUID();
  playback.accept(1,scene,event,"arena",0,true,100,false);
  assertEquals(-1,playback.cameraAge("arena",event,600));assertEquals(500,playback.presentationAge("arena",event,600));
  playback.skip();assertFalse(playback.accept(2,scene,event,"arena",1000,true,1100,true));
  assertEquals(-1,playback.presentationAge("arena",event,1200));
 }

 @Test void staleOrUnrelatedPacketsCannotStealTheCurrentCamera() {
  var p=new EntrancePlayback();var scene=UUID.randomUUID();var event=UUID.randomUUID();
  p.accept(10,scene,event,"arena",0,true,100,true);
  p.accept(9,UUID.randomUUID(),event,"arena",500,false,600,false);
  assertEquals(500,p.cameraAge("arena",event,600));
  p.accept(11,UUID.randomUUID(),event,"arena",1000,false,1100,false);
  assertEquals(1000,p.cameraAge("arena",event,1100));
 }

 @Test void enablingCameraMidSceneCannotReacquireAnOptedOutView() {
  var p=new EntrancePlayback();var scene=UUID.randomUUID();var event=UUID.randomUUID();
  p.accept(1,scene,event,"arena",0,true,100,false);p.accept(2,scene,event,"arena",1000,true,1100,true);
  assertEquals(-1,p.cameraAge("arena",event,1200));assertEquals(1100,p.presentationAge("arena",event,1200));
 }
 @Test void latePresentationStillExpiresAndDisconnectResetAllowsANewConnection() {
  var p=new EntrancePlayback();var scene=UUID.randomUUID();var event=UUID.randomUUID();
  p.accept(10,scene,event,"arena",12500,true,100,true);
  assertEquals(13999,p.presentationAge("arena",event,1599));assertEquals(-1,p.presentationAge("arena",event,1600));
  p.clear();assertTrue(p.accept(1,scene,event,"arena",0,true,2000,true));
  assertEquals(-1,p.presentationAge("other",event,2100));
 }
}
