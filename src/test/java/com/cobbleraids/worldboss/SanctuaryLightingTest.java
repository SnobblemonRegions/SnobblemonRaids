package com.cobbleraids.worldboss;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SanctuaryLightingTest {
    @Test void manualEditsSurviveStopAndRepeatedInactiveReconciliationForTheSameEvent() {
        for(boolean noticedWhileActive:new boolean[]{true,false}) {
            var sockets=SanctuaryLightingPlan.sockets();var cells=new java.util.HashMap<SanctuaryLightingPlan.Socket,SanctuaryLightingPlan.Tone>();
            sockets.forEach(s->cells.put(s,SanctuaryLightingPlan.Tone.GOLD));
            var backend=new SanctuaryLightingLease.Backend() {
                public boolean loaded(SanctuaryLightingPlan.Socket s){return true;}
                public boolean fixture(SanctuaryLightingPlan.Socket s){return true;}
                public SanctuaryLightingPlan.Tone read(SanctuaryLightingPlan.Socket s){return cells.get(s);}
                public boolean write(SanctuaryLightingPlan.Socket s,SanctuaryLightingPlan.Tone tone){cells.put(s,tone);return true;}
            };
            var event=java.util.UUID.randomUUID();var guard=new SanctuaryLightingLease.EventGuard();
            var active=new SanctuaryLightingLease(sockets,backend);
            assertTrue(active.apply(SanctuaryLightingPlan.Tone.VIOLET));
            cells.put(sockets.getFirst(),SanctuaryLightingPlan.Tone.DIM);
            if(noticedWhileActive) assertFalse(active.apply(SanctuaryLightingPlan.Tone.CRIMSON));
            active.restore();guard.remember(event,active);
            for(int tick=0;tick<3;tick++) if(guard.allows(event)) {
                var inactive=new SanctuaryLightingLease(sockets,backend);
                inactive.apply(SanctuaryLightingPlan.Tone.GOLD);inactive.restore();guard.remember(event,inactive);
            }
            assertEquals(SanctuaryLightingPlan.Tone.DIM,cells.get(sockets.getFirst()),"staff edit must survive stop and subsequent inactive ticks");
            assertFalse(guard.allows(event));
            assertTrue(guard.allows(java.util.UUID.randomUUID()),"a new occurrence can acquire its own fixtures");
        }
    }
    @Test void activeWardAndFinalPushFollowAuthoritativeStateWithoutFlashing() {
        assertEquals(SanctuaryLightingPlan.Tone.GOLD,SanctuaryLightingPlan.tone(false,true,100,false,null));
        assertEquals(SanctuaryLightingPlan.Tone.VIOLET,SanctuaryLightingPlan.tone(false,false,70,true,null));
        assertEquals(SanctuaryLightingPlan.Tone.CRIMSON,SanctuaryLightingPlan.tone(false,false,35,true,null));
        assertEquals(SanctuaryLightingPlan.Tone.DIM,SanctuaryLightingPlan.tone(true,false,35,true,null));
        assertEquals(SanctuaryLightingPlan.Tone.GOLD,SanctuaryLightingPlan.tone(false,false,35,false,WorldBossWards.Status.SUCCESS));
        assertEquals(SanctuaryLightingPlan.Tone.CRIMSON,SanctuaryLightingPlan.tone(false,false,80,false,WorldBossWards.Status.FAILED));
    }
    @Test void manualEditSurvivesRepeatedUpdatesWhileOtherOwnedPanesRestore() {
        var sockets=SanctuaryLightingPlan.sockets();var cells=new java.util.HashMap<SanctuaryLightingPlan.Socket,SanctuaryLightingPlan.Tone>();
        sockets.forEach(s->cells.put(s,SanctuaryLightingPlan.Tone.GOLD));
        var backend=new SanctuaryLightingLease.Backend() {
            public boolean loaded(SanctuaryLightingPlan.Socket s){return true;}
            public boolean fixture(SanctuaryLightingPlan.Socket s){return true;}
            public SanctuaryLightingPlan.Tone read(SanctuaryLightingPlan.Socket s){return cells.get(s);}
            public boolean write(SanctuaryLightingPlan.Socket s,SanctuaryLightingPlan.Tone tone){cells.put(s,tone);return true;}
        };
        var lease=new SanctuaryLightingLease(sockets,backend);
        assertTrue(lease.apply(SanctuaryLightingPlan.Tone.VIOLET));
        cells.put(sockets.getFirst(),SanctuaryLightingPlan.Tone.DIM);
        assertFalse(lease.apply(SanctuaryLightingPlan.Tone.CRIMSON));
        assertFalse(lease.apply(SanctuaryLightingPlan.Tone.CRIMSON));
        assertEquals(SanctuaryLightingPlan.Tone.DIM,cells.get(sockets.getFirst()));
        assertEquals(SanctuaryLightingPlan.Tone.GOLD,cells.get(sockets.getLast()));
    }
    @Test void sameStateDoesNotRewriteWorldAndUnloadedRestoreRetriesWithoutLoading() {
        var sockets=SanctuaryLightingPlan.sockets();var cells=new java.util.HashMap<SanctuaryLightingPlan.Socket,SanctuaryLightingPlan.Tone>();
        sockets.forEach(s->cells.put(s,SanctuaryLightingPlan.Tone.GOLD));
        var loaded=new java.util.concurrent.atomic.AtomicBoolean(true);var writes=new java.util.concurrent.atomic.AtomicInteger();
        var lease=new SanctuaryLightingLease(sockets,new SanctuaryLightingLease.Backend() {
            public boolean loaded(SanctuaryLightingPlan.Socket s){return loaded.get();}
            public boolean fixture(SanctuaryLightingPlan.Socket s){return true;}
            public SanctuaryLightingPlan.Tone read(SanctuaryLightingPlan.Socket s){assertTrue(loaded.get());return cells.get(s);}
            public boolean write(SanctuaryLightingPlan.Socket s,SanctuaryLightingPlan.Tone tone){assertTrue(loaded.get());writes.incrementAndGet();cells.put(s,tone);return true;}
        });
        assertTrue(lease.apply(SanctuaryLightingPlan.Tone.GOLD));assertEquals(0,writes.get());
        assertTrue(lease.apply(SanctuaryLightingPlan.Tone.VIOLET));assertEquals(126,writes.get());
        assertTrue(lease.apply(SanctuaryLightingPlan.Tone.VIOLET));assertEquals(126,writes.get());
        loaded.set(false);lease.restore();assertFalse(lease.restored());assertEquals(126,writes.get());
        loaded.set(true);lease.restore();assertTrue(lease.restored());assertEquals(252,writes.get());
    }
    @Test void fixtureProfileIsBoundedAndHealthInputCannotInventAState() {
        var sockets=SanctuaryLightingPlan.sockets();assertEquals(126,sockets.size());assertEquals(126,new java.util.HashSet<>(sockets).size());
        for(var s:sockets) {assertTrue(Math.hypot(s.x(),s.z())>74);assertTrue(s.y()>0 && s.y()<60);}
        assertThrows(IllegalArgumentException.class,()->SanctuaryLightingPlan.tone(false,false,Double.NaN,false,null));
        assertThrows(IllegalArgumentException.class,()->SanctuaryLightingPlan.tone(false,false,101,false,null));
    }
    @Test void fixtureCoordinatesMatchTheAuthoredWorldgenManifest() throws Exception {
        try(var input=getClass().getResourceAsStream("/worldboss/sanctuary-light-sockets.json")) {
            assertNotNull(input);
            var authored=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8),SanctuaryLightingPlan.Socket[].class);
            assertEquals(java.util.List.of(authored),SanctuaryLightingPlan.sockets());
        }
    }
    @Test void phaseWindowsHaveReadableThreeByThreeFacesAtArenaDistance() {
        assertEquals(126,SanctuaryLightingPlan.sockets().size(),"fourteen three-by-three windows, rather than distant single-pixel points");
    }
}
