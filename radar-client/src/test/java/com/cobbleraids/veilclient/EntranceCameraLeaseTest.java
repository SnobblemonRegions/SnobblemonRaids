package com.cobbleraids.veilclient;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class EntranceCameraLeaseTest {
 @Test void ownsOnlyItsFourteenSecondEventAndExpiresWithoutHeartbeats() {
  var lease=new EntranceCameraLease();var scene=UUID.randomUUID();var event=UUID.randomUUID();
  assertTrue(lease.accept(1,scene,event,"arena",0,true,100));
  assertEquals(500,lease.elapsed("arena",event,600));
  assertEquals(-1,lease.elapsed("arena",event,2401));
  assertFalse(lease.accept(2,scene,event,"arena",2400,true,2500));
 }

 @Test void skipAndStopCannotBeUndoneByRefreshOrStalePackets() {
  var l=new EntranceCameraLease();var a=UUID.randomUUID();var b=UUID.randomUUID();var e=UUID.randomUUID();
  assertTrue(l.accept(1,a,e,"arena",0,true,0));l.dismiss();
  assertFalse(l.accept(2,a,e,"arena",500,true,500));
  assertTrue(l.accept(3,b,e,"arena",0,true,600));
  assertFalse(l.accept(2,a,e,"arena",0,false,650));assertEquals(50,l.elapsed("arena",e,650));
  l.accept(4,b,e,"arena",100,false,700);assertEquals(-1,l.elapsed("arena",e,700));
 }
 @Test void clockCorrectionCannotRewindOrExtendTheScene() {
  var l=new EntranceCameraLease();var a=UUID.randomUUID();var e=UUID.randomUUID();
  l.accept(1,a,e,"arena",0,true,0);l.accept(2,a,e,"arena",10,true,1000);
  assertEquals(1200,l.elapsed("arena",e,1200));
  for(int i=2;i<=14;i++)l.accept(i+1,a,e,"arena",i*1000,true,i*1000);
  assertEquals(-1,l.elapsed("arena",e,14000));
 }
 @Test void worldEventChangeRewindAndLateFirstPacketFailClosed() {
  var a=UUID.randomUUID();var e=UUID.randomUUID();
  for(int mode=0;mode<3;mode++) {
   var l=new EntranceCameraLease();l.accept(1,a,e,"arena",0,true,100);
   assertEquals(-1,l.elapsed(mode==0?"other":"arena",mode==1?UUID.randomUUID():e,mode==2?99:200));
  }
  var l=new EntranceCameraLease();assertFalse(l.accept(1,a,e,"arena",5000,true,0));
  l.clear();assertTrue(l.accept(1,a,e,"arena",0,true,0));
 }
 @Test void trackIsSmoothBoundedAndBlendsBackToNativeView() {
  var nativePose=new EntranceCameraTrack.Pose(0,129.62,68,179,12);
  assertEquals(nativePose,EntranceCameraTrack.sample(0,0,128,0,nativePose));
  assertEquals(nativePose,EntranceCameraTrack.sample(14000,0,128,0,nativePose));
  var mid=EntranceCameraTrack.sample(7000,0,128,0,nativePose);
  assertTrue(mid.z()>30 && mid.z()<70);assertTrue(mid.y()>128 && mid.y()<152);
  double maxStep=0;
  var previous=EntranceCameraTrack.sample(0,0,128,0,nativePose);
  for(int t=16;t<14000;t+=16) {
   var pose=EntranceCameraTrack.sample(t,0,128,0,nativePose);
   assertTrue(Double.isFinite(pose.x()+pose.y()+pose.z()+pose.yaw()+pose.pitch()));
   maxStep=Math.max(maxStep,Math.sqrt(Math.pow(pose.x()-previous.x(),2)+Math.pow(pose.y()-previous.y(),2)+Math.pow(pose.z()-previous.z(),2)));
   previous=pose;
  }
  assertTrue(maxStep<1.5,"A single render frame must not jump between shots");
 }

 @Test void pairedViewersShareTimeButNeverShareSkipOwnership() {
  var a=new EntranceCameraLease();var b=new EntranceCameraLease();var scene=UUID.randomUUID();var event=UUID.randomUUID();
  a.accept(1,scene,event,"arena",0,true,100);b.accept(2,scene,event,"arena",0,true,100);
  assertEquals(a.elapsed("arena",event,600),b.elapsed("arena",event,600));
  a.dismiss();a.accept(3,scene,event,"arena",1000,true,1100);b.accept(4,scene,event,"arena",1000,true,1100);
  assertEquals(-1,a.elapsed("arena",event,1200));assertEquals(1100,b.elapsed("arena",event,1200));
 }
}
