package com.cutcap.studio;

import java.io.File;
import java.nio.file.Files;
import org.json.JSONObject;

public class ProjectModelTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Project p=new Project();p.name="Round trip";p.aspect="9:16";p.audioUri="content://music/1";p.audioName="Track";p.audioDuration=8000;
        Project.Clip c=new Project.Clip();c.uri="content://videos/1";c.name="Example";c.duration=10000;c.start=1000;c.end=9000;c.speed=2;c.filter="Warm";c.text="Test caption";c.rotation=90;c.mute=true;p.clips.add(c);
        check(p.length()==4000,"Trim + speed length");
        Project.Clip right=c.copy();right.start=5000;c.end=5000;
        p.clips.add(right);check(p.length()==4000,"Split must preserve duration");
        Project q=Project.from(new JSONObject(p.json().toString()));check(q.clips.size()==2,"Clip count preserved");check(q.clips.get(1).start==5000,"Split boundary persists");check(q.clips.get(0).text.equals("Test caption"),"Caption persists");check(q.audioName.equals("Track"),"Audio metadata persists");check(q.aspect.equals("9:16"),"Aspect ratio persists");
        File dir=Files.createTempDirectory("cutcap-test").toFile();q.save(dir);File f=new File(dir,q.id+".json");Project loaded=Project.read(f);check(loaded.length()==4000,"Disk round trip");check(loaded.clips.get(0).rotation==90,"Rotation persists");
        check(loaded.clips.get(0).mute,"Mute persists");check(loaded.clips.get(0).filter.equals("Warm"),"Filter persists");
        
        loaded.clips.get(0).filterStrength=65;loaded.clips.get(0).transition="Dip to Black";loaded.clips.get(0).transitionMs=600;
        Project restored=Project.from(new JSONObject(loaded.json().toString()));
        check(restored.clips.get(0).filterStrength==65,"Filter strength persistence");
        check(restored.clips.get(0).transition.equals("Dip to Black"),"Transition persistence");
        check(restored.clips.get(0).transitionMs==600,"Transition duration persistence");
        TransitionPlan plan=new TransitionPlan(restored);
        check(plan.boundaries.size()==1,"One selected cut");long cut=restored.clips.get(0).length()*1000L;
        check(plan.frame(cut).opacity==0,"Black dip at cut");
        check(plan.frame(cut-300000).opacity==1,"Start of dip");check(plan.frame(cut+300000).opacity==1,"End of dip");
        check(plan.frame(cut-150000).opacity>0&&plan.frame(cut-150000).opacity<1,"Intermediate fade");
        restored.clips.get(0).transition="Dip to White";plan=new TransitionPlan(restored);
        check(plan.frame(cut).white==1&&plan.frame(cut).opacity==0,"White dip at cut");
        restored.clips.get(0).transition="Slide Left";plan=new TransitionPlan(restored);
        check(plan.frame(cut-1000).x<0&&plan.frame(cut+1000).x>0,"Slide moves in opposite directions around boundary");
        restored.clips.get(0).transition="Zoom In";plan=new TransitionPlan(restored);check(plan.frame(cut).zoom>1,"Zoom in at cut");
        restored.clips.get(0).transition="Zoom Out";plan=new TransitionPlan(restored);check(plan.frame(cut).zoom<1,"Zoom out at cut");
        float[] identity=LookPresets.gl("Cinema",0);check(identity[0]==1&&identity[5]==1&&identity[10]==1&&identity[12]==0,"Zero strength is identity");
        float[] mono=LookPresets.gl("Mono",100);check(mono[0]==mono[1]&&mono[1]==mono[2],"Monochrome matrix");
        float[] warm=LookPresets.gl("Warm",100),cool=LookPresets.gl("Cool",100);check(warm[0]>cool[0],"Distinct color presets");
        f.delete();dir.delete();System.out.println("PASS: timeline, disk round-trip, all transition types and fade timing, filter strength and color matrices.");
    }
}
