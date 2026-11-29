package com.cobbleraids.worldboss;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Owns only matching fixture panes; a missing chunk or manual edit cannot be overwritten. */
final class SanctuaryLightingLease {
    static final class EventGuard {
        private java.util.UUID editedEvent;
        void remember(java.util.UUID event,SanctuaryLightingLease lease) {
            if(lease.invalidated) editedEvent=event;
        }
        boolean allows(java.util.UUID event) {return !java.util.Objects.equals(event,editedEvent);}
    }
    interface Backend {
        boolean loaded(SanctuaryLightingPlan.Socket socket);
        boolean fixture(SanctuaryLightingPlan.Socket socket);
        SanctuaryLightingPlan.Tone read(SanctuaryLightingPlan.Socket socket);
        boolean write(SanctuaryLightingPlan.Socket socket,SanctuaryLightingPlan.Tone tone);
    }
    private final List<SanctuaryLightingPlan.Socket> sockets;
    private final Backend backend;
    private final Map<SanctuaryLightingPlan.Socket,SanctuaryLightingPlan.Tone> owned=new HashMap<>();
    private boolean invalidated;
    SanctuaryLightingLease(List<SanctuaryLightingPlan.Socket> sockets,Backend backend) {this.sockets=List.copyOf(sockets);this.backend=backend;}
    boolean apply(SanctuaryLightingPlan.Tone tone) {
        if(invalidated) {restore();return false;}
        for(var socket:sockets) if(!backend.loaded(socket) || !backend.fixture(socket) || backend.read(socket)==null) {invalidated=!owned.isEmpty();restore();return false;}
        for(var socket:sockets) {
            var current=backend.read(socket);
            var last=owned.get(socket);
            if(last!=null && current!=last) {invalidated=true;restore();return false;}
        }
        for(var socket:sockets) {
            if(backend.read(socket)==tone) {owned.put(socket,tone);continue;}
            // Remember the attempted value before a backend can side-effect then fail.
            owned.put(socket,tone);
            if(!backend.write(socket,tone)) {invalidated=true;restore();return false;}
        }
        return true;
    }
    void restore() {
        for(var entry:List.copyOf(owned.entrySet())) {
            var socket=entry.getKey();
            if(!backend.loaded(socket)) continue;
            if(backend.read(socket)!=entry.getValue()) {
                invalidated=true;owned.remove(socket);
            } else if(entry.getValue()==SanctuaryLightingPlan.Tone.GOLD
                    || backend.write(socket,SanctuaryLightingPlan.Tone.GOLD)) owned.remove(socket);
        }
    }
    boolean restored() {return owned.isEmpty();}
}
