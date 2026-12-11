package com.cobbleraids.visual.protocol;
import java.util.Objects;
import java.util.UUID;
/** Minecraft-free immutable identity shared by the wire and speech ownership clock. */
public record CinematicVoiceKey(UUID id,UUID event,String dimension,String script,String scriptHash,int duration,int kind) {
 public CinematicVoiceKey {
  Objects.requireNonNull(id);Objects.requireNonNull(event);Objects.requireNonNull(dimension);Objects.requireNonNull(script);Objects.requireNonNull(scriptHash);
  if(dimension.length()>96 || !dimension.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || !script.matches("[a-z0-9_]{1,64}")
   || !scriptHash.matches("[0-9a-f]{64}") || duration<1000 || duration>14000 || kind<0 || kind>2)throw new IllegalArgumentException("Invalid cinematic voice key");
 }
}
