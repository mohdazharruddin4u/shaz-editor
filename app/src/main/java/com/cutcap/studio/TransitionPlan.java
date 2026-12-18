package com.cutcap.studio;

import java.util.*;

/** Non-overlap, time-based transitions. Durations are split on either side of each cut. */
final class TransitionPlan {
    static final String[] NAMES={"Cut","Dip to Black","Dip to White","Zoom In","Zoom Out","Slide Left","Slide Right"};
    static final class Boundary {
        final long at,half; final String kind;
        Boundary(long at,long half,String kind){this.at=at;this.half=half;this.kind=kind;}
    }
    static final class Frame {
        float opacity=1,white=0,zoom=1,x=0;
    }
    final List<Boundary> boundaries=new ArrayList<>();
    TransitionPlan(Project p){
        long t=0;
        for(int i=0;i<p.clips.size()-1;i++){
            Project.Clip a=p.clips.get(i), b=p.clips.get(i+1);t+=a.length()*1000L;
            if("Cut".equals(a.transition))continue;
            long half=Math.min(a.transitionMs*500L,Math.min(a.length(),b.length())*500L);
            if(half>0)boundaries.add(new Boundary(t,half,a.transition));
        }
    }
    Frame frame(long t){
        Frame f=new Frame();
        for(Boundary b:boundaries){
            long delta=t-b.at;
            if(Math.abs(delta)>b.half)continue;
            float edge=1f-Math.abs(delta)/(float)b.half;
            // smoothstep: easing with zero velocity at each endpoint.
            float w=edge*edge*(3-2*edge);
            switch(b.kind){
                case "Dip to Black":f.opacity=1-w;break;
                case "Dip to White":f.opacity=1-w;f.white=w;break;
                case "Zoom In":f.zoom=1+0.38f*w;f.opacity=1-.28f*w;break;
                case "Zoom Out":f.zoom=1-.28f*w;f.opacity=1-.20f*w;break;
                case "Slide Left":f.x=(delta<0?-1:1)*2*w;break;
                case "Slide Right":f.x=(delta<0?1:-1)*2*w;break;
            }
            break;
        }
        return f;
    }
}
