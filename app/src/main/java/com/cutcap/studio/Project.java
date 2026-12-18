package com.cutcap.studio;

import org.json.*;
import java.util.*;
import java.io.*;

final class Project {
    String id=UUID.randomUUID().toString(), name="Untitled edit", aspect="Original", audioUri="", audioName="";
    long updated=System.currentTimeMillis(), audioDuration=0;
    int resolution=1080;
    final ArrayList<Clip> clips=new ArrayList<>();
    static final class Clip {
        String uri="", name="", filter="Original", text="", transition="Cut";
        int filterStrength=100, transitionMs=600;
        boolean image=false, mute=false, flip=false, hasAudio=true;
        long duration=0, start=0, end=0;
        float rotation=0, brightness=0, contrast=0, speed=1;
        long length(){return Math.max(1, (long)((end-start)/speed));}
        Clip copy() throws JSONException {return from(json());}
        JSONObject json() throws JSONException {return new JSONObject().put("uri",uri).put("name",name).put("image",image).put("hasAudio",hasAudio).put("duration",duration).put("start",start).put("end",end).put("filter",filter).put("filterStrength",filterStrength).put("transition",transition).put("transitionMs",transitionMs).put("text",text).put("mute",mute).put("flip",flip).put("rotation",rotation).put("brightness",brightness).put("contrast",contrast).put("speed",speed);}
        static Clip from(JSONObject j){Clip c=new Clip();c.uri=j.optString("uri");c.name=j.optString("name");c.image=j.optBoolean("image");c.hasAudio=j.optBoolean("hasAudio",!c.image);c.duration=j.optLong("duration");c.start=j.optLong("start");c.end=j.optLong("end",c.duration);c.filter=j.optString("filter","Original");c.filterStrength=Math.max(0,Math.min(100,j.optInt("filterStrength",100)));c.transition=j.optString("transition","Cut");c.transitionMs=Math.max(200,Math.min(1600,j.optInt("transitionMs",600)));c.text=j.optString("text");c.mute=j.optBoolean("mute");c.flip=j.optBoolean("flip");c.rotation=(float)j.optDouble("rotation");c.brightness=(float)j.optDouble("brightness");c.contrast=(float)j.optDouble("contrast");c.speed=(float)j.optDouble("speed",1);if(c.speed<=0)c.speed=1;return c;}
    }
    long length(){long t=0;for(Clip c:clips)t+=c.length();return t;}
    JSONObject json() throws JSONException {JSONArray a=new JSONArray();for(Clip c:clips)a.put(c.json());return new JSONObject().put("id",id).put("name",name).put("aspect",aspect).put("audioUri",audioUri).put("audioName",audioName).put("audioDuration",audioDuration).put("updated",updated).put("resolution",resolution).put("clips",a);}
    static Project from(JSONObject j){Project p=new Project();p.id=j.optString("id",p.id);p.name=j.optString("name",p.name);p.aspect=j.optString("aspect","Original");p.audioUri=j.optString("audioUri");p.audioName=j.optString("audioName");p.audioDuration=j.optLong("audioDuration");p.updated=j.optLong("updated");p.resolution=j.optInt("resolution",1080);JSONArray a=j.optJSONArray("clips");if(a!=null)for(int i=0;i<a.length();i++){JSONObject c=a.optJSONObject(i);if(c!=null)p.clips.add(Clip.from(c));}return p;}
    static Project read(File f) throws Exception {try(FileInputStream in=new FileInputStream(f)){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);return from(new JSONObject(out.toString("UTF-8")));}}
    void save(File dir) throws Exception {if(!dir.exists()&&!dir.mkdirs())throw new IOException("Cannot create project folder");updated=System.currentTimeMillis();File f=new File(dir,id+".json"), temp=new File(dir,id+".tmp");try(FileOutputStream out=new FileOutputStream(temp)){out.write(json().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));out.getFD().sync();}if(!temp.renameTo(f))throw new IOException("Cannot save project");}
}
