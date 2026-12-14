package com.cobbleraids.veilclient;
import com.cobbleraids.visual.protocol.CinematicVoiceKey;
import com.cobbleraids.visual.protocol.CinematicVoicePayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

/** Owns exactly one speech instance; never uses a global or resource-wide sound stop. */
public final class CinematicVoiceClient {
 private static final CinematicVoiceClock CLOCK=new CinematicVoiceClock();
 private static Object connection,world,player;
 private static SoundInstance owned;
 private static boolean failed;
 private static long starts,stops,missing;
 private static String reason="idle",lastScript="";
 private CinematicVoiceClient() {}
 static void register() {
  VisualProtocol.once("cinematic-voice-v1",()->PayloadTypeRegistry.playS2C().register(CinematicVoicePayload.TYPE,CinematicVoicePayload.CODEC));
  ClientPlayNetworking.registerGlobalReceiver(CinematicVoicePayload.TYPE,(payload,context)-> {
   var owner=context.client().getConnection();
   context.client().execute(()-> {
    try {
     var mc=context.client();if(mc.getConnection()!=owner)return;
     if(connection!=owner) {clear();connection=owner;}
     if(failed)return;
     var cue=new CinematicVoiceKey(payload.cue(),payload.event(),payload.dimension(),payload.script(),payload.scriptHash(),payload.duration(),payload.kind());
     var change=CLOCK.accept(payload.sequence(),cue,payload.elapsed(),payload.active(),payload.volume(),DistortionVeilClient.millis());
     if(change.stop())stopOwned("server-stop-or-replacement");
     if(!change.start())return;
     if(!sourceMatches(cue) || mc.level==null || mc.player==null || !mc.player.isAlive() || mc.getOverlay()!=null) {CLOCK.dismiss();reason="source-unavailable";return;}
     var sound=ResourceLocation.fromNamespaceAndPath("cobbleraids_worldboss","voice/"+cue.script()+"_"+cue.scriptHash());
     if(mc.getSoundManager().getSoundEvent(sound)==null) {CLOCK.dismiss();missing++;reason="recording-unavailable";return;}
     world=mc.level;player=mc.player;lastScript=cue.script();
     owned=new SimpleSoundInstance(sound,SoundSource.VOICE,payload.volume()/100f,1f,SoundInstance.createUnseededRandom(),false,0,SoundInstance.Attenuation.NONE,0,0,0,true);
     mc.getSoundManager().play(owned);starts++;reason="playing";
    }catch(RuntimeException failure) {fault(failure);}
   });
  });
  ClientTickEvents.END_CLIENT_TICK.register(mc->{try {tick(mc);}catch(RuntimeException failure) {fault(failure);}});
  ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{try {clear();}catch(RuntimeException failure) {fault(failure);}});
 }
 private static boolean sourceMatches(CinematicVoiceKey cue) {
  return cue.kind()==0?EntrancePreviewClient.voiceMatches(cue.id(),cue.event()):FinaleClient.voiceMatches(cue.id(),cue.event(),cue.kind()-1);
 }
 private static void tick(Minecraft mc) {
  if(failed)return;
  var cue=CLOCK.current();
  if(cue==null) {if(owned!=null)stopOwned("cue-ended");return;}
  if(mc.getConnection()!=connection || mc.level==null || mc.player==null || mc.level!=world || mc.player!=player || !mc.player.isAlive()
   || mc.getOverlay()!=null || !mc.level.dimension().location().toString().equals(cue.dimension()) || !sourceMatches(cue)) {
   CLOCK.dismiss();stopOwned("owner-or-presentation-ended");return;
  }
  if(CLOCK.age(DistortionVeilClient.millis())<0)stopOwned("clock-ended");
 }
 private static void stopOwned(String why) {
  var sound=owned;owned=null;world=null;player=null;
  if(sound!=null) {Minecraft.getInstance().getSoundManager().stop(sound);stops++;}
  reason=why;
 }
 private static void clear() {CLOCK.clear();try {stopOwned("connection-ended");}finally {connection=null;world=null;player=null;failed=false;}}
 private static void fault(RuntimeException failure) {CLOCK.dismiss();try {stopOwned("fault");}catch(RuntimeException stopFailure) {failure.addSuppressed(stopFailure);}finally {failed=true;DistortionVeilClient.reportFault("cinematic-voice",failure);}}
 public static java.util.Map<String,Object> diagnostics() {
  var result=new java.util.LinkedHashMap<String,Object>();var cue=CLOCK.current();
  result.put("starts",starts);result.put("stops",stops);result.put("missing",missing);result.put("owned",owned!=null);
  result.put("nativeActive",owned!=null && Minecraft.getInstance().getSoundManager().isActive(owned));
  result.put("elapsed",CLOCK.age(DistortionVeilClient.millis()));result.put("cue",cue==null?"":cue.id().toString());
  result.put("worldBound",world!=null);result.put("playerBound",player!=null);result.put("script",lastScript);result.put("reason",reason);result.put("failed",failed);return result;
 }
}
