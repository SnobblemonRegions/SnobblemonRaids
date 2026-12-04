package com.cobbleraids.veilclient;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RiftCrownLayoutTest {
    @Test void normalPhaseBadgeClearsThePartyPanelAndCentralActorSilhouette() {
        for(int width:new int[]{640,960,1280})for(int half:new int[]{80,100}) {
            int center=RiftCrownLayout.wardTitleCenter(width,half);
            assertTrue(center-half>=64);
            assertTrue(center+half<=width/2-32);
        }
        assertEquals(213,RiftCrownLayout.wardTitleCenter(426,100));
        assertEquals(320,RiftCrownLayout.wardTitleCenter(640,200),"an unexpectedly wide label retains the centered fallback");
    }
    @Test void phaseTitleAndMovementHintClearBothCommunityCaptionRows() {
        String key="cobblemon.battle.ui.hide_label";
        for(int width:new int[]{240,320,426,640,1280}) {
            int y=RiftCrownLayout.wardTitleY(width,true);
            assertTrue(y-6>=RiftCrownLayout.at(width).reserve(2)+6);
            assertTrue(RiftCrownLayout.battleHintY(width,72,true,key,true)>=y+18);
            assertEquals(72,RiftCrownLayout.battleHintY(width,72,true,"other",true));
        }
        assertEquals(108,RiftCrownLayout.wardTitleY(640,false));
        assertEquals(108,RiftCrownLayout.wardTitleY(239,true));
        assertEquals(72,RiftCrownLayout.battleHintY(640,72,false,key,true));
    }
    @Test void nativeMovementHintClearsTheOwnedHudWithoutChangingOtherBattleText() {
        String key="cobblemon.battle.ui.hide_label";
        for(int width:new int[]{240,320,426,640,1280}) {
            var p=RiftCrownLayout.at(width);
            float original=72; // Actual 640x360 GUI: native hint is placed at height/5.
            assertTrue(RiftCrownLayout.battleHintY(width,original,true,key)>=p.reserve(2)+6);
            assertEquals(original,RiftCrownLayout.battleHintY(width,original,false,key));
            assertEquals(original,RiftCrownLayout.battleHintY(width,original,true,"cobblemon.battle.ui.forfeit_confirmation"));
        }
        assertEquals(72,RiftCrownLayout.battleHintY(239,72,true,key),"native bar fallback must retain native hint");
        assertEquals(200,RiftCrownLayout.battleHintY(640,200,true,key),"an already separated hint must not move upward");
    }
    @Test void normalAndMinimumGuiWidthsKeepTheArtworkAndTrackInsideTheViewport() {
        var normal=RiftCrownLayout.at(640);
        assertEquals(140,normal.x());assertEquals(360,normal.width());assertEquals(320,normal.center());
        for(int width:new int[]{320,426,640,1280}) {
            var p=RiftCrownLayout.at(width);
            assertTrue(p.x()>=8);assertTrue(p.x()+p.width()<=width-8);
            assertTrue(p.railX()>=p.x());assertTrue(p.railX()+p.railWidth()<=p.x()+p.width());
            assertTrue(p.railY()>p.titleY());assertTrue(p.infoY()>=p.railY()+p.railHeight());
        }
    }
    @Test void crowdedCaptionsStackAndReserveRoomBeforeOtherBossBars() {
        var normal=RiftCrownLayout.at(640);
        assertEquals(1,normal.rows(65,95,false));
        var small=RiftCrownLayout.at(320);
        assertEquals(2,small.rows(85,110,false));
        assertEquals(2,small.rows(999,120,true),"narrow preparation splits its time and readiness facts, without displaying health");
        assertTrue(small.reserve(2)>=small.infoY()+20+3);
        assertThrows(IllegalArgumentException.class,()->RiftCrownLayout.at(20));
    }
    @Test void smallViewportProtectsTheNativePartyPanel() {
        var p=RiftCrownLayout.at(320);
        assertTrue(p.x()>=64,"wing tips need the same side gutter as the native party panel");
        assertTrue(p.x()+p.width()<=320-64);
        assertEquals(360,RiftCrownLayout.at(640).width(),"normal-size art remains unchanged");
    }
}
