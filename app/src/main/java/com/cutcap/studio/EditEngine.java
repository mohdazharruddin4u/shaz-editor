package com.cutcap.studio;

import android.graphics.Color;
import android.net.Uri;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.audio.SpeedProvider;
import androidx.media3.effect.*;
import androidx.media3.transformer.*;
import java.util.*;

@androidx.media3.common.util.UnstableApi
final class EditEngine {
    static final String[] FILTERS=LookPresets.NAMES;
    static List<Effect> effects(Project.Clip c,String aspect,int resolution){
        List<Effect> v=new ArrayList<>();
        if(c.rotation!=0||c.flip)v.add(new ScaleAndRotateTransformation.Builder().setScale(c.flip?-1:1,1).setRotationDegrees(c.rotation).build());
        if(!"Original".equals(c.filter)&&c.filterStrength>0){
            final float[] matrix=LookPresets.gl(c.filter,c.filterStrength);
            v.add((RgbMatrix)(timestamp,hdr)->matrix);
        }
        if(c.brightness!=0)v.add(new Brightness(c.brightness));
        if(c.contrast!=0)v.add(new Contrast(c.contrast));
        if(!"Original".equals(aspect)){
            String[] parts=aspect.split(":");float ratio=Float.parseFloat(parts[0])/Float.parseFloat(parts[1]);
            if(resolution>0){
                int w,h;if(ratio>=1){h=resolution;w=(int)(h*ratio);}else{w=resolution;h=(int)(w/ratio);}
                v.add(Presentation.createForWidthAndHeight(w/2*2,h/2*2,Presentation.LAYOUT_SCALE_TO_FIT));
            }else v.add(Presentation.createForAspectRatio(ratio,Presentation.LAYOUT_SCALE_TO_FIT));
        }else if(resolution>0)v.add(Presentation.createForShortSide(resolution));
        if(!c.text.trim().isEmpty()){
            SpannableString s=new SpannableString(c.text.trim());s.setSpan(new ForegroundColorSpan(Color.WHITE),0,s.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            v.add(new OverlayEffect(Collections.singletonList(TextOverlay.createStaticTextOverlay(s,new StaticOverlaySettings.Builder().setBackgroundFrameAnchor(0,-.70f).setOverlayFrameAnchor(0,-1).setScale(.50f,.50f).build()))));
        }
        return v;
    }
    /** Time-based effects run on the final rendered composition. */
    static List<Effect> transitionEffects(Project p,long offsetUs,float previewSpeed){
        TransitionPlan plan=new TransitionPlan(p);
        List<Effect> effects=new ArrayList<>();
        if(plan.boundaries.isEmpty())return effects;
        effects.add((MatrixTransformation)timestamp->{
            TransitionPlan.Frame f=plan.frame(offsetUs+(long)(timestamp/previewSpeed));
            android.graphics.Matrix m=new android.graphics.Matrix();
            m.setScale(f.zoom,f.zoom);m.postTranslate(f.x,0);return m;
        });
        effects.add((RgbMatrix)(timestamp,hdr)->{
            TransitionPlan.Frame f=plan.frame(offsetUs+(long)(timestamp/previewSpeed));
            return new float[]{f.opacity,0,0,0,0,f.opacity,0,0,0,0,f.opacity,0,f.white,f.white,f.white,1};
        });
        return effects;
    }
    static List<Effect> previewEffects(Project p,int index){
        Project.Clip c=p.clips.get(index);List<Effect> v=effects(c,p.aspect,0);
        long start=0;for(int i=0;i<index;i++)start+=p.clips.get(i).length()*1000L;
        v.addAll(transitionEffects(p,start,c.speed));return v;
    }
    static MediaItem media(Project.Clip c){
        MediaItem.Builder b=new MediaItem.Builder().setUri(Uri.parse(c.uri));
        if(c.image)b.setImageDurationMs(c.end-c.start);
        else b.setClippingConfiguration(new MediaItem.ClippingConfiguration.Builder().setStartPositionMs(c.start).setEndPositionMs(c.end).build());
        return b.build();
    }
    static Composition composition(Project p){
        List<EditedMediaItem> list=new ArrayList<>();
        for(Project.Clip c:p.clips){
            List<Effect> v=effects(c,p.aspect,p.resolution);
            List<AudioProcessor> a=new ArrayList<>();
            if(c.speed!=1){
                if(c.mute||c.image||!c.hasAudio)v.add(0,new SpeedChangeEffect(c.speed));
                else {
                    SpeedProvider provider=new SpeedProvider(){public float getSpeed(long t){return c.speed;}public long getNextSpeedChangeTimeUs(long t){return androidx.media3.common.C.TIME_UNSET;}};
                    android.util.Pair<AudioProcessor,Effect> pair=Effects.createExperimentalSpeedChangingEffect(provider);a.add(pair.first);v.add(0,pair.second);
                }
            }
            EditedMediaItem.Builder b=new EditedMediaItem.Builder(media(c)).setRemoveAudio(c.mute).setEffects(new Effects(a,v));
            if(c.image)b.setFrameRate(30);
            list.add(b.build());
        }
        EditedMediaItemSequence primary=new EditedMediaItemSequence.Builder(list).experimentalSetForceAudioTrack(true).build();
        List<EditedMediaItemSequence> sequences=new ArrayList<>();sequences.add(primary);
        if(!p.audioUri.isEmpty()&&p.audioDuration>0){
            MediaItem source=new MediaItem.Builder().setUri(Uri.parse(p.audioUri)).setClippingConfiguration(new MediaItem.ClippingConfiguration.Builder().setEndPositionMs(Math.max(1,Math.min(p.audioDuration,p.length()))).build()).build();
            EditedMediaItem audio=new EditedMediaItem.Builder(source).setRemoveVideo(true).build();
            sequences.add(new EditedMediaItemSequence.Builder(audio).setIsLooping(p.audioDuration<p.length()).build());
        }
        return new Composition.Builder(sequences).setEffects(new Effects(Collections.emptyList(),transitionEffects(p,0,1))).setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL).build();
    }
}
