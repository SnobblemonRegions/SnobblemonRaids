package com.cobbleraids.radarprobe;
import java.nio.file.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Screenshot;
import net.minecraft.world.BossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import com.cobbleraids.veilclient.WorldBossHud;
import com.cobbleraids.visual.protocol.BossHudPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
/** Disposable native render/input rehearsal on the owned rig; excluded from the player companion. */
public final class VeilCaptureProbe implements ClientModInitializer {
 private String previous = "", previousHud = "", previousCamera = ""; private int ticks; private boolean releaseCameraMove;
 private int restoreWidth, restoreHeight, restoreGuiScale;
 private final java.util.Map<net.minecraft.sounds.SoundSource,Double> voiceRestore=new java.util.EnumMap<>(net.minecraft.sounds.SoundSource.class);
 private net.minecraft.client.resources.sounds.SoundInstance voiceSentinel;
 private java.util.List<String> voicePackRestore,voicePackOptionRestore;
 private net.minecraft.client.multiplayer.ServerData.ServerPackStatus packPolicyRestore;
 private java.util.UUID packWatch;
 private java.util.concurrent.CompletableFuture<Void> packFuture;
 private String packResult="idle",packChoice="none",packProbeFailure="";
 private Object observedPlayer, observedLevel;
 private int playerGeneration, levelGeneration, deadTicks;
 private net.minecraft.client.multiplayer.ServerData reconnectTarget;private int reconnectTicks;
 private String sequence;private int sequenceFrames,sequenceTail;private long sequenceDeadline;private boolean sequenceSeen,sequenceUi;
 private boolean wardWalking;private double wardGoalX,wardGoalZ;private long wardWalkUntil;
 private static final java.util.UUID EXTRA = new java.util.UUID(487,99);
 private static final net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId BEFORE=new net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId(8000);
 private static final net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId DURING=new net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId(8000);
 private static com.google.gson.JsonObject notificationState(net.minecraft.client.Minecraft client) throws ReflectiveOperationException {
  var result=new com.google.gson.JsonObject();var component=client.getToasts();
  var resolver=net.fabricmc.loader.api.FabricLoader.getInstance().getMappingResolver();
  var visible=component.getClass().getDeclaredField(resolver.mapFieldName("intermediary","net.minecraft.class_374","field_2239","Ljava/util/List;"));visible.setAccessible(true);
  var queued=component.getClass().getDeclaredField(resolver.mapFieldName("intermediary","net.minecraft.class_374","field_2240","Ljava/util/Deque;"));queued.setAccessible(true);
  var showing=(java.util.List<?>)visible.get(component);var pending=(java.util.Deque<?>)queued.get(component);
  result.addProperty("keepToasts",Boolean.getBoolean("cobbleraids.veil.capture.keepToasts"));
  result.addProperty("clock",net.minecraft.Util.getMillis());result.addProperty("visible",showing.size());result.addProperty("queued",pending.size());
  result.addProperty("beforePresent",component.getToast(net.minecraft.client.gui.components.toasts.SystemToast.class,BEFORE)!=null);
  result.addProperty("duringPresent",component.getToast(net.minecraft.client.gui.components.toasts.SystemToast.class,DURING)!=null);
  var instances=new com.google.gson.JsonArray();
  for(Object instance:showing) {
   var type=instance.getClass();var toast=type.getDeclaredField(resolver.mapFieldName("intermediary","net.minecraft.class_374$class_375","field_2241","Lnet/minecraft/class_368;"));toast.setAccessible(true);
   Object value=toast.get(instance);
   if(value instanceof net.minecraft.client.gui.components.toasts.SystemToast system && (system.getToken()==BEFORE || system.getToken()==DURING)) {
    var row=new com.google.gson.JsonObject();row.addProperty("fixture",system.getToken()==BEFORE?"before":"during");
    for(String name:new String[]{"animationTime","visibleTime"}) {var field=type.getDeclaredField(resolver.mapFieldName("intermediary","net.minecraft.class_374$class_375",name.equals("animationTime")?"field_2243":"field_2242","J"));field.setAccessible(true);row.addProperty(name,field.getLong(instance));}
    instances.add(row);
   }
  }
  result.add("fixtures",instances);return result;
 }
 private void voicePack(net.minecraft.client.Minecraft client,boolean enabled) {
  var repository=client.getResourcePackRepository();
  if(!enabled) {
   if(voicePackRestore!=null)return;
   voicePackRestore=new java.util.ArrayList<>(repository.getSelectedIds());voicePackOptionRestore=new java.util.ArrayList<>(client.options.resourcePacks);
   var selected=new java.util.ArrayList<>(voicePackRestore);selected.remove("file/private-giratina-voice-test.zip");repository.setSelected(selected);
   client.options.resourcePacks=new java.util.ArrayList<>(voicePackOptionRestore);client.options.resourcePacks.remove("file/private-giratina-voice-test.zip");
  }else {
   if(voicePackRestore==null)return;
   repository.setSelected(voicePackRestore);client.options.resourcePacks=new java.util.ArrayList<>(voicePackOptionRestore);voicePackRestore=null;voicePackOptionRestore=null;
  }
  client.reloadResourcePacks();
 }
 private static boolean packPrompt(net.minecraft.client.Minecraft client) {
  return client.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen
   && client.screen.getNarrationMessage().getString().contains("PRIVATE WORLD BOSS VOICE TEST");
 }
 private void packControl(net.minecraft.client.Minecraft client,String command) {
  var server=client.getCurrentServer();
  if(server==null || !"127.0.0.1:25741".equals(server.ip))throw new IllegalStateException("Pack probe requires the owned loopback rig");
  if(command.startsWith("pack-prompt:")) {
   if(packPolicyRestore==null)packPolicyRestore=server.getResourcePackStatus();
   server.setResourcePackStatus(net.minecraft.client.multiplayer.ServerData.ServerPackStatus.PROMPT);packChoice="none";packProbeFailure="";
  }
  if(command.startsWith("pack-watch:")) {
   if(packFuture!=null && !packFuture.isDone())throw new IllegalStateException("Previous native pack feedback is pending");
   var id=java.util.UUID.fromString(command.split(":")[1]);packWatch=id;packResult="pending";
   packFuture=client.getDownloadedPackSource().waitForPackFeedback(id);
   packFuture.whenComplete((unused,error)->client.execute(()->{if(id.equals(packWatch))packResult=error==null?"APPLIED":error.toString();}));
  }
  if(command.startsWith("pack-accept:") || command.startsWith("pack-decline:")) {
   if(!packPrompt(client))throw new IllegalStateException("No marked native QA pack prompt");
   boolean accept=command.startsWith("pack-accept:");
   var label=accept?net.minecraft.network.chat.CommonComponents.GUI_YES:net.minecraft.network.chat.CommonComponents.GUI_NO;
   var button=client.screen.children().stream().filter(child->child instanceof net.minecraft.client.gui.components.Button)
    .map(child->(net.minecraft.client.gui.components.Button)child).filter(child->child.active && child.visible && child.getMessage().getString().equals(label.getString())).findFirst().orElseThrow();
   packChoice=accept?"accepted-native-button":"declined-native-button";button.onPress();
  }
  if(command.startsWith("pack-policy-restore:") && packPolicyRestore!=null) {
   server.setResourcePackStatus(packPolicyRestore);net.minecraft.client.multiplayer.ServerList.saveSingleServer(server);packPolicyRestore=null;
  }
 }
 public void onInitializeClient() {
  if (!Boolean.getBoolean("cobbleraids.veil.capture")) return;
  Path output = Path.of(System.getProperty("cobbleraids.veil.capture.output"));
  net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{packWatch=null;packFuture=null;packResult="connection-ended";packChoice="none";packProbeFailure="";});
  WorldRenderEvents.START.register(context -> {
   // Explicit client-only presentation fixtures, excluded from every player/server artifact.
   // The live server pool and its opening rules are never changed by these captures.
   try {
    Path captionMode=output.resolve("caption-mode.txt");
    if(Files.exists(captionMode)) {
     String modeValue=Files.readString(captionMode).strip();
     if(modeValue.equals("long") || modeValue.equals("word")) {
      String line=modeValue.equals("word")?"W".repeat(256):"The sanctuary remembers every bond. ".repeat(8).substring(0,256);
      var field=com.cobbleraids.veilclient.FinaleClient.class.getDeclaredField("frame");field.setAccessible(true);
      var p=(com.cobbleraids.visual.protocol.FinalePayload)field.get(null);
      if(p!=null)field.set(null,new com.cobbleraids.visual.protocol.FinalePayload(p.sequence(),p.cue(),p.event(),p.dimension(),p.x(),p.y(),p.z(),p.kind(),p.elapsed(),p.active(),p.rehearsal(),p.detail(),p.subtitles(),p.title(),line));
     }
    }
    Path mode = output.resolve("hud-mode.txt");
    if (!Files.exists(mode)) return;
    String value = Files.readString(mode).strip();
    if (value.equals("combat") || value.equals("crowded")) {
     var field = WorldBossHud.class.getDeclaredField("frame"); field.setAccessible(true);
     var p = (BossHudPayload) field.get(null);
     if (p != null) field.set(null,new BossHudPayload(p.sequence(),p.active(),p.bar(),p.dimension(),
             value.equals("crowded")?"Giratina III":p.title(),
             value.equals("crowded")?"50 FIGHTING  /  14m REMAINING":"COMBAT PRESENTATION FIXTURE",8000,8000,p.detail(),false));
    } else if (value.equals("stale")) {
     var field = WorldBossHud.class.getDeclaredField("received");field.setAccessible(true);field.setLong(null,0);
    }
   } catch(Exception failure) {
    try { Files.writeString(output.resolve("hud-fixture-failure.txt"),failure.toString()); } catch(Exception ignored) {}
   }
  });
  ClientTickEvents.END_CLIENT_TICK.register(client -> {
   if(observedPlayer!=client.player) {observedPlayer=client.player;playerGeneration++;}
   if(observedLevel!=client.level) {observedLevel=client.level;levelGeneration++;}
   if(client.player!=null && !client.player.isAlive())deadTicks++;
   if(reconnectTarget!=null && --reconnectTicks<=0) {
    var target=reconnectTarget;reconnectTarget=null;
    net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new net.minecraft.client.gui.screens.TitleScreen(),client,net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(target.ip),target,false,null);
   }
   if (releaseCameraMove) {client.options.keyUp.setDown(false);releaseCameraMove=false;}
   if(wardWalking) {
    if(client.player==null || client.level==null || System.nanoTime()/1000000>=wardWalkUntil || Math.hypot(client.player.getX()-wardGoalX,client.player.getZ()-wardGoalZ)<.3) {
     wardWalking=false;client.options.keyUp.setDown(false);
    } else {
     client.player.setYRot((float)Math.toDegrees(Math.atan2(client.player.getX()-wardGoalX,wardGoalZ-client.player.getZ())));
     client.player.setXRot(8);client.options.keyUp.setDown(true);
    }
   }
   if (client.player != null && client.level != null) {
    try {
     Path control=output.resolve("camera-control.txt");
     if(Files.exists(control)) {
      String command=Files.readString(control).strip();
      if(!command.equals(previousCamera)) {
       if(command.startsWith("skip:"))com.cobbleraids.veilclient.EntrancePreviewClient.skip("native-skip-probe");
       if(command.startsWith("move:")) {client.options.keyUp.setDown(true);releaseCameraMove=true;}
       if(command.startsWith("menu:"))client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
       if(command.startsWith("close:"))client.setScreen(null);
       if(command.startsWith("ward-use:")) {
        var target=client.getCurrentServer();
        if(target==null || !"127.0.0.1:25741".equals(target.ip) || client.gameMode==null || !(client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit))throw new IllegalStateException("Ward use probe requires a real block raycast on the owned loopback rig");
        var result=client.gameMode.useItemOn(client.player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
        Files.writeString(output.resolve("ward-use-result.json"),new com.google.gson.Gson().toJson(java.util.Map.of("x",hit.getBlockPos().getX(),"y",hit.getBlockPos().getY(),"z",hit.getBlockPos().getZ(),"clientResult",result.toString())));
       }
       if(command.startsWith("ward-walk:") || command.startsWith("ward-look:") || command.startsWith("ward-stop:")) {
        var target=client.getCurrentServer();if(target==null || !"127.0.0.1:25741".equals(target.ip))throw new IllegalStateException("Ward movement probe requires the owned loopback rig");
        if(command.startsWith("ward-walk:")) {
         var args=command.split(":");wardGoalX=Double.parseDouble(args[1]);wardGoalZ=Double.parseDouble(args[2]);
         if(!Double.isFinite(wardGoalX) || !Double.isFinite(wardGoalZ) || Math.hypot(client.player.getX()-wardGoalX,client.player.getZ()-wardGoalZ)>64)throw new IllegalArgumentException("Invalid ward walk target");
         wardWalkUntil=System.nanoTime()/1000000+15000;wardWalking=true;
        } else {
         wardWalking=false;client.options.keyUp.setDown(false);if(command.startsWith("ward-look:"))client.player.setXRot(90);
        }
       }
       if(command.startsWith("perspective-first:"))client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
       if(command.startsWith("perspective-back:"))client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
       if(command.startsWith("perspective-front:"))client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
       if(command.startsWith("camera-off:"))System.setProperty("cobbleraids.worldboss.entranceCameraPrototype","false");
       if(command.startsWith("camera-on:"))System.setProperty("cobbleraids.worldboss.entranceCameraPrototype","true");
       if(command.startsWith("pack-")) {try {packControl(client,command);}catch(RuntimeException failure) {packProbeFailure=failure.toString();}}
       if(command.startsWith("voice-")) {
        var target=client.getCurrentServer();if(target==null || !"127.0.0.1:25741".equals(target.ip))throw new IllegalStateException("Voice probe requires the owned loopback rig");
        if(command.startsWith("voice-isolate:")) {
         for(var source:net.minecraft.sounds.SoundSource.values()) {
          voiceRestore.putIfAbsent(source,(double)client.options.getSoundSourceVolume(source));
          client.options.getSoundSourceOptionInstance(source).set(source==net.minecraft.sounds.SoundSource.MASTER?0.5:source==net.minecraft.sounds.SoundSource.VOICE?1.0:0.0);
         }
        }
        if(command.startsWith("voice-restore:")) {
         if(voiceSentinel!=null)client.getSoundManager().stop(voiceSentinel);voiceSentinel=null;
         voiceRestore.forEach((source,volume)->client.options.getSoundSourceOptionInstance(source).set(volume));voiceRestore.clear();voicePack(client,true);
        }
        if(command.startsWith("voice-pack-off:"))voicePack(client,false);
        if(command.startsWith("voice-pack-on:"))voicePack(client,true);
        if(command.startsWith("voice-mute:"))client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.VOICE).set(0.0);
        if(command.startsWith("voice-unmute:"))client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.VOICE).set(1.0);
        if(command.startsWith("voice-stop-sentinel:") && voiceSentinel!=null) {client.getSoundManager().stop(voiceSentinel);voiceSentinel=null;}
        if(command.startsWith("voice-sentinel:")) {
         var field=com.cobbleraids.veilclient.CinematicVoiceClient.class.getDeclaredField("owned");field.setAccessible(true);
         var original=(net.minecraft.client.resources.sounds.SoundInstance)field.get(null);
         if(original==null)throw new IllegalStateException("No playing voice to compare ownership");
         if(voiceSentinel!=null)client.getSoundManager().stop(voiceSentinel);
         voiceSentinel=new net.minecraft.client.resources.sounds.SimpleSoundInstance(original.getLocation(),net.minecraft.sounds.SoundSource.VOICE,0.15f,1f,net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom(),false,0,net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,0,0,0,true);
         client.getSoundManager().play(voiceSentinel);
        }
       }
       if(command.startsWith("reload:"))client.reloadResourcePacks();
       if(command.startsWith("reconnect:")) {
        var target=client.getCurrentServer();
        if(target==null || !"127.0.0.1:25741".equals(target.ip))throw new IllegalStateException("Reconnect probe requires the owned loopback cinematic rig");
        reconnectTarget=target;reconnectTicks=2;client.disconnect(new net.minecraft.client.gui.screens.TitleScreen(),true);
       }
        if(command.startsWith("respawn:") && !client.player.isAlive())client.player.respawn();
       if(command.matches("record(?:-ui)?:[a-z0-9-]{1,36}")) {sequenceUi=command.startsWith("record-ui:");sequence=command.substring(sequenceUi?10:7);sequenceFrames=0;sequenceTail=0;sequenceSeen=sequenceUi;sequenceDeadline=System.nanoTime()+20000000000L;}
       previousCamera=command;
      }
     }
    } catch(Exception failure) {try {Files.writeString(output.resolve("camera-probe-failure.txt"),failure.toString());} catch(Exception ignored) {}}
   }
   if(sequence!=null && client.player!=null && client.level!=null) {
    try {
     boolean active=sequenceUi || Boolean.TRUE.equals(com.cobbleraids.veilclient.EntrancePreviewClient.diagnostics().get("overriding"));
     sequenceSeen|=active;if(!Boolean.getBoolean("cobbleraids.veil.capture.keepToasts"))client.getToasts().clear();
     if(sequenceSeen && sequenceFrames<320) {
      Screenshot.grab(output.toFile(),sequence+"-"+String.format(java.util.Locale.ROOT,"%04d",sequenceFrames++)+".png",client.getMainRenderTarget(),message->{});
      if(!active)sequenceTail++;
     }
     if(sequenceTail>=10 || sequenceFrames>=320 || System.nanoTime()>=sequenceDeadline) {
      Files.writeString(output.resolve(sequence+"-done.json"),"{\"frames\":"+sequenceFrames+",\"nominal_fps\":20}");sequence=null;
     }
    } catch(Exception failure) {sequence=null;try {Files.writeString(output.resolve("sequence-failure.txt"),failure.toString());}catch(Exception ignored){}}
   }
   if (++ticks % 10 != 0 || client.player == null || client.level == null) return;
   try {
    // Local presentation fixture only: never changes the server pool, contribution or rewards.
    Path hudRequest = output.resolve("hud-command.txt");
    if (Files.exists(hudRequest)) {
     String command = Files.readString(hudRequest).strip();
     if (!command.equals(previousHud)) {
      var id = WorldBossHud.owned();
      if(command.startsWith("toast:before") || command.startsWith("toast:during")) {
       var token=command.startsWith("toast:before")?BEFORE:DURING;
       client.getToasts().addToast(new net.minecraft.client.gui.components.toasts.SystemToast(token,Component.literal("World Boss notification check"),Component.literal(token==BEFORE?"Visible before the entrance":"Queued during the entrance")));
      } else if (command.startsWith("progress:") && id != null) {
       float progress = Float.parseFloat(command.split(":")[1]);
       if (!Float.isFinite(progress) || progress < 0 || progress > 1) throw new IllegalArgumentException("Fixture progress");
       var event = new BossEvent(id,Component.literal("fixture"),BossEvent.BossBarColor.BLUE,BossEvent.BossBarOverlay.PROGRESS) {};
       event.setProgress(progress);client.gui.getBossOverlay().update(ClientboundBossEventPacket.createUpdateProgressPacket(event));
      } else if (command.equals("extra:on")) {
       var event = new BossEvent(EXTRA,Component.literal("Independent boss bar â€” compatibility fixture"),BossEvent.BossBarColor.PINK,BossEvent.BossBarOverlay.PROGRESS) {};
       event.setProgress(.7f);client.gui.getBossOverlay().update(ClientboundBossEventPacket.createAddPacket(event));
      } else if (command.equals("extra:off")) client.gui.getBossOverlay().update(ClientboundBossEventPacket.createRemovePacket(EXTRA));
      else if(command.equals("viewport:small")) {
       if(restoreWidth==0) {
        restoreWidth=client.getWindow().getWidth();restoreHeight=client.getWindow().getHeight();
        restoreGuiScale=client.options.guiScale().get();
       }
       client.getWindow().setWindowed(960,720);client.options.guiScale().set(3);client.resizeDisplay();
      } else if(command.equals("viewport:restore") && restoreWidth>0) {
       client.getWindow().setWindowed(restoreWidth,restoreHeight);client.options.guiScale().set(restoreGuiScale);client.resizeDisplay();
       restoreWidth=0;
      }
      previousHud = command;
     }
    }
    Path request = output.resolve("request.txt");
    if (!Files.exists(request)) return;
    String name = Files.readString(request).strip();
    if (name.equals(previous) || !name.matches("[a-z0-9-]{1,64}\\.png")) return;
    if (!Boolean.getBoolean("cobbleraids.veil.capture.keepScreen")) client.setScreen(null);
    if(!Boolean.getBoolean("cobbleraids.veil.capture.keepToasts"))client.getToasts().clear();
    Screenshot.grab(output.toFile(), name, client.getMainRenderTarget(), message -> {});
    var camera=client.gameRenderer.getMainCamera();
    var cameraPosition=camera.getPosition();
    var capture=new com.google.gson.JsonObject();
    capture.addProperty("dimension",client.level.dimension().location().toString());
    capture.addProperty("x",cameraPosition.x);capture.addProperty("y",cameraPosition.y);capture.addProperty("z",cameraPosition.z);
    capture.addProperty("perspective",client.options.getCameraType().name());capture.addProperty("cameraDetached",camera.isDetached());
    double eyeDx=cameraPosition.x-client.player.getX(),eyeDy=cameraPosition.y-client.player.getEyeY(),eyeDz=cameraPosition.z-client.player.getZ();
    capture.addProperty("eyeDistance",Math.sqrt(eyeDx*eyeDx+eyeDy*eyeDy+eyeDz*eyeDz));
    capture.addProperty("yaw",camera.getYRot());capture.addProperty("pitch",camera.getXRot());
    capture.addProperty("capturedEpochMillis",System.currentTimeMillis());
    capture.add("notifications",notificationState(client));
    capture.addProperty("reloadOverlay",client.getOverlay()!=null);
    capture.addProperty("screen",client.screen==null?"":client.screen.getClass().getName());
    var cobblemonClient=Class.forName("com.cobblemon.mod.common.client.CobblemonClient");
    capture.addProperty("nativeBattle",cobblemonClient.getMethod("getBattle").invoke(cobblemonClient.getField("INSTANCE").get(null))!=null);
    capture.addProperty("viewerSpectator",client.player.isSpectator());
    capture.add("playerLifecycle",new com.google.gson.Gson().toJsonTree(java.util.Map.of("playerGeneration",playerGeneration,"levelGeneration",levelGeneration,"alive",client.player.isAlive(),"deadTicks",deadTicks)));
    capture.addProperty("playerX",client.player.getX());capture.addProperty("playerY",client.player.getY());capture.addProperty("playerZ",client.player.getZ());
    capture.add("entranceActor",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.WingAttachments.actorDiagnostics()));
    capture.addProperty("packPrompt",packPrompt(client));capture.addProperty("packChoice",packChoice);capture.addProperty("packFeedback",packResult);
    capture.addProperty("packProbeFailure",packProbeFailure);
    capture.addProperty("packWatch",packWatch==null?"":packWatch.toString());
    capture.addProperty("serverPackPolicy",client.getCurrentServer()==null?"":client.getCurrentServer().getResourcePackStatus().name());
    String voicePath=System.getProperty("cobbleraids.voicePackProbe.soundPath","");
    capture.addProperty("observedVoiceAvailable",voicePath.matches("[a-z0-9_]+_[0-9a-f]{64}") && client.getSoundManager().getSoundEvent(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleraids_worldboss","voice/"+voicePath))!=null);
    capture.addProperty("voicePackEnabled",client.getResourcePackRepository().getSelectedIds().contains("file/private-giratina-voice-test.zip"));
    capture.addProperty("voiceSentinelActive",voiceSentinel!=null && client.getSoundManager().isActive(voiceSentinel));
    var voiceVolumes=new com.google.gson.JsonObject();for(var source:net.minecraft.sounds.SoundSource.values())voiceVolumes.addProperty(source.name(),client.options.getSoundSourceVolume(source));capture.add("voiceVolumes",voiceVolumes);
    capture.add("cinematicVoice",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.CinematicVoiceClient.diagnostics()));
    capture.add("finaleActor",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.FinaleActor.diagnostics()));
    capture.add("wingMotion",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.WingAttachments.motionDiagnostics()));
    capture.add("wingLight",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.WingAttachments.lightDiagnostics()));
    capture.add("cameraClearance",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.EntrancePreviewClient.clearanceDiagnostics()));
    capture.add("finaleLayout",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.FinaleClient.layoutDiagnostics()));
    capture.add("entranceCamera",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.EntrancePreviewClient.diagnostics()));
     capture.add("wardPresentation",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.WardPresentationClient.diagnostics()));
     capture.add("wardGuidance",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.WardGuidanceClient.diagnostics()));
     capture.add("wardAftermath",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.WardAftermathClient.diagnostics()));
     capture.add("finale",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.FinaleClient.diagnostics()));
    long entranceAge=capture.getAsJsonObject("entranceCamera").get("presentationElapsed").getAsLong();
    capture.add("entranceScore",new com.google.gson.Gson().toJsonTree(com.cobbleraids.veilclient.EntranceChoreography.at(entranceAge)));
    var ritual=Class.forName("com.cobbleraids.veilclient.EntranceRitualRenderer").getDeclaredMethod("lastQuads");ritual.setAccessible(true);
    capture.addProperty("entranceRitualQuads",(Integer)ritual.invoke(null));
    Files.writeString(output.resolve(name+".camera.json"),capture.toString());
    var entities=new com.google.gson.JsonArray();
    for(var entity:client.level.entitiesForRendering()) {
     if(!entity.getClass().getName().equals("com.cobblemon.mod.common.entity.pokemon.PokemonEntity")) continue;
     var entry=new com.google.gson.JsonObject();
     entry.addProperty("id",entity.getId());entry.addProperty("uuid",entity.getUUID().toString());
     entry.addProperty("x",entity.getX());entry.addProperty("y",entity.getY());entry.addProperty("z",entity.getZ());
     entry.addProperty("yaw",entity.getYRot());
     if(entity instanceof net.minecraft.world.entity.LivingEntity facing) {entry.addProperty("bodyYaw",facing.yBodyRot);entry.addProperty("headYaw",facing.yHeadRot);}
     entry.addProperty("showpiece",entity.getTags().contains("cobbleraids_world_boss_showpiece"));
     entry.addProperty("invisible",entity.isInvisible());entry.addProperty("invisibleToViewer",entity.isInvisibleTo(client.player));
     entry.addProperty("hiddenDuelDraw",com.cobbleraids.veilclient.HiddenDuelClient.hidden(entity));
     if(entity instanceof net.minecraft.world.entity.LivingEntity living)
      entry.addProperty("invisibilityEffect",living.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY));
     entities.add(entry);
    }
    Files.writeString(output.resolve(name+".entities.json"),entities.toString());
    var accessor = Class.forName("com.cobbleraids.veilclient.DistortionVeilClient").getDeclaredMethod("frame");
    accessor.setAccessible(true);
    var frame = (com.cobbleraids.visual.protocol.VeilPayload) accessor.invoke(null);
    if (frame != null) {
     var boss = client.level.getEntity(frame.entityId());
     if (boss != null) Files.writeString(output.resolve(name + ".txt"), "guiWidth="+client.getWindow().getGuiScaledWidth()+" guiHeight="+client.getWindow().getGuiScaledHeight()+" hudOwner=" + WorldBossHud.owned() + " width=" + boss.getBbWidth() + " height=" + boss.getBbHeight() + " position=" + boss.position() + " render=" + boss.shouldRenderAtSqrDistance(boss.distanceToSqr(client.player)) + " bounds=" + boss.getBoundingBoxForCulling() + " " + com.cobbleraids.veilclient.WingAttachments.diagnostics());
    }
    previous = name;
   } catch (Exception error) {
    try { Files.writeString(output.resolve("failure.txt"), error.toString()); } catch (Exception ignored) {}
   }
  });
 }
}
