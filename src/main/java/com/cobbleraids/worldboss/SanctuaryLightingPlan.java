package com.cobbleraids.worldboss;

import java.util.ArrayList;
import java.util.List;

/** Authored fixture positions for the R74 sanctuary prototype, relative to boss feet. */
final class SanctuaryLightingPlan {
    enum Tone { GOLD, VIOLET, CRIMSON, DIM }
    record Socket(int x,int y,int z,int backingX,int backingZ) {}
    static List<Socket> sockets() {
        int[] angles={-155,-115,-75,-35,5,155}, heights={42,50,58,52,44,42};
        var result=new ArrayList<Socket>();
        for(int i=0;i<angles.length;i++) for(int t:new int[]{12,28}) {
            double a=Math.toRadians(angles[i]),r=90-14*Math.pow(t/(double)heights[i],1.65);
            int x=(int)Math.round(r*Math.cos(a)),z=(int)Math.round(r*Math.sin(a));
            int dx=Math.abs(Math.cos(a))>=Math.abs(Math.sin(a)) ? (int)Math.signum(Math.cos(a)) : 0;
            int dz=dx==0 ? (int)Math.signum(Math.sin(a)) : 0;
            result.add(new Socket(x-4*dx,t+2,z-4*dz,x-3*dx,z-3*dz));
        }
        result.add(new Socket(75,4,12,76,12));result.add(new Socket(75,4,20,76,20));
        var faces=new ArrayList<Socket>();
        for(var center:result) {
            int dx=center.x()-center.backingX(),dz=center.z()-center.backingZ();
            for(int u=-1;u<=1;u++) for(int v=-1;v<=1;v++)
                faces.add(new Socket(center.x()-u*dz,center.y()+v,center.z()+u*dx,center.backingX()-u*dz,center.backingZ()+u*dx));
        }
        return List.copyOf(faces);
    }
    static Tone tone(boolean held,boolean preparing,double healthPercent,boolean ward,WorldBossWards.Status pulse) {
        if(!Double.isFinite(healthPercent) || healthPercent<0 || healthPercent>100) throw new IllegalArgumentException("Invalid sanctuary health");
        if(held) return Tone.DIM;
        if(preparing || pulse==WorldBossWards.Status.SUCCESS) return Tone.GOLD;
        if(pulse==WorldBossWards.Status.FAILED || healthPercent<=35) return Tone.CRIMSON;
        return ward || healthPercent<=70 ? Tone.VIOLET : Tone.GOLD;
    }
    private SanctuaryLightingPlan() {}
}
