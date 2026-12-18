package com.cutcap.studio;

import android.app.*;
import android.os.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.*;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.media3.transformer.*;
import com.google.android.gms.ads.*;
import com.google.android.ump.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

@androidx.media3.common.util.UnstableApi
public final class MainActivity extends Activity {
    static final int BG=0xFF111111, PANEL=0xFF242424, LINE=0xFF414141, TXT=0xFFF8F8F8, MUTED=0xFFB0B0B0, LIME=0xFFF8F8F8, LAV=0xFFD1D1D1;
    static final int PICK=12, AUDIO=13, CREATE=14;
    LinearLayout root, toolbar, clipsPanel; FrameLayout preview; PlayerView playerView; TextView playButton, time, clipInfo;
    SeekBar seek; Timeline timeline; Project project; int selected=0;
    ExoPlayer player, music; boolean seeking=false, dragging=false, rebuilding=false, exporting=false, home=true;
    Transformer transformer; AdView adView; ConsentInformation consent;
    boolean adsInitialized=false, bannerLoaded=false;
    final Handler handler=new Handler(Looper.getMainLooper());
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final ArrayDeque<String> undo=new ArrayDeque<>(), redo=new ArrayDeque<>();
    final Map<String,Bitmap> thumbs=new HashMap<>();
    final Set<String> pendingThumbs=new HashSet<>();
    File projectsDir;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        projectsDir=new File(getFilesDir(),"projects"); projectsDir.mkdirs();
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        showHome();initAds();handler.post(ticker);
    }
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,float radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    GradientDrawable border(int color,float radius,int stroke){GradientDrawable g=shape(color,radius);g.setStroke(dp(1),stroke);return g;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);return t;}
    TextView button(String s,Runnable action,boolean primary){TextView t=text(s,14,primary?BG:TXT,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(14),dp(10),dp(14),dp(10));t.setBackground(shape(primary?LIME:PANEL,12));t.setMinHeight(dp(44));t.setOnClickListener(v->action.run());return t;}
    void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(-1,dp(n)));}
    void space(LinearLayout l){l.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));}
    void marginAdd(LinearLayout l,View v,int height,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height<0?height:dp(height));p.topMargin=dp(top);l.addView(v,p);}
    void base(){root=column();root.setBackgroundColor(BG);root.setPadding(dp(16),0,dp(16),0);setContentView(root);root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets s=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(16)+s.left,s.top+dp(7),dp(16)+s.right,s.bottom+dp(8));}else{v.setPadding(dp(16),dp(7),dp(16),dp(8));}return i;});root.requestApplyInsets();}
    void initAds(){consent=UserMessagingPlatform.getConsentInformation(this);consent.requestConsentInfoUpdate(this,new ConsentRequestParameters.Builder().build(),()->UserMessagingPlatform.loadAndShowConsentFormIfRequired(this,e->enableAds()),e->enableAds());if(consent.canRequestAds())enableAds();}
    void enableAds(){if(consent==null||!consent.canRequestAds()||adsInitialized)return;adsInitialized=true;MobileAds.initialize(this,s->runOnUiThread(()->{if(home)showHome();}));}
    void removeAd(){if(adView!=null){adView.destroy();adView=null;}}
    void addAd(LinearLayout l){if(!adsInitialized)return;adView=new AdView(this);adView.setAdUnitId(BuildConfig.BANNER_ID);adView.setAdSize(AdSize.BANNER);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(50));p.gravity=Gravity.CENTER;l.addView(adView,p);adView.loadAd(new AdRequest.Builder().build());}
    void showHome(){
        if(exporting)return;save();releasePreview();removeAd();home=true;project=null;undo.clear();redo.clear();base();
        LinearLayout brand=row();ImageView logo=new ImageView(this);logo.setImageResource(com.cutcap.studio.R.drawable.ic_shaz);brand.addView(logo,new LinearLayout.LayoutParams(dp(39),dp(39)));
        TextView word=text("SHAZ Editor",21,TXT,true);word.setPadding(dp(9),0,0,0);brand.addView(word);space(brand);brand.addView(button("Settings",this::settings,false));root.addView(brand);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);LinearLayout content=column();scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        gap(content,26);content.addView(text("Create your\nnext cut.",35,TXT,true));
        gap(content,6);content.addView(text("Edit video, create moments, share anywhere.",14,MUTED,false));
        LinearLayout hero=column();hero.setPadding(dp(19),dp(19),dp(19),dp(19));hero.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF292929,0xFF1D1D1D}));hero.getBackground().setTintMode(android.graphics.PorterDuff.Mode.SRC_OVER);
        LinearLayout heroTop=row();heroTop.addView(text("Start from scratch",19,TXT,true));space(heroTop);TextView badge=text("✦",26,LIME,true);heroTop.addView(badge);hero.addView(heroTop);gap(hero,5);hero.addView(text("Bring photos and videos together.",14,MUTED,false));marginAdd(hero,button("+  New project",()->pick(CREATE),true),50,16);marginAdd(content,hero,-2,20);
        LinearLayout header=row();header.addView(text("Your projects",21,TXT,true));space(header);header.addView(text("Saved on device",12,MUTED,false));marginAdd(content,header,42,22);
        File[] files=projectsDir.listFiles((d,n)->n.endsWith(".json"));List<Project> projects=new ArrayList<>();if(files!=null)for(File f:files)try{projects.add(Project.read(f));}catch(Exception ignored){}projects.sort((a,b)->Long.compare(b.updated,a.updated));
        if(projects.isEmpty()){
            LinearLayout empty=column();empty.setGravity(Gravity.CENTER);empty.setPadding(dp(18),dp(28),dp(18),dp(28));empty.setBackground(border(PANEL,15,LINE));empty.addView(text("No projects yet",16,TXT,true));gap(empty,5);empty.addView(text("Create a project to begin editing.",13,MUTED,false));marginAdd(content,empty,-2,8);
        }
        for(Project p:projects){LinearLayout item=row();item.setPadding(dp(10),dp(10),dp(10),dp(10));item.setBackground(shape(PANEL,13));ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);iv.setBackground(shape(LINE,8));item.addView(iv,new LinearLayout.LayoutParams(dp(76),dp(53)));if(!p.clips.isEmpty())loadThumb(p.clips.get(0),iv);
            LinearLayout words=column();words.setPadding(dp(13),0,dp(5),0);words.addView(text(p.name,15,TXT,true));words.addView(text(format(p.length())+"  ·  "+p.clips.size()+" clips",12,MUTED,false));item.addView(words,new LinearLayout.LayoutParams(0,-2,1));TextView more=button("⋯",()->projectMenu(p),false);item.addView(more);item.setOnClickListener(v->{project=p;selected=0;undo.clear();redo.clear();showEditor();});marginAdd(content,item,-2,8);}
        gap(content,18);addAd(root);
    }
    void projectMenu(Project p){new AlertDialog.Builder(this).setTitle(p.name).setItems(new String[]{"Rename","Delete project"},(d,i)->{if(i==0){EditText e=new EditText(this);e.setText(p.name);new AlertDialog.Builder(this).setTitle("Rename project").setView(e).setPositiveButton("Save",(a,b)->{p.name=e.getText().toString().trim();if(p.name.isEmpty())p.name="Untitled edit";try{p.save(projectsDir);}catch(Exception ex){toast("Save failed");}showHome();}).setNegativeButton("Cancel",null).show();}else new AlertDialog.Builder(this).setTitle("Delete this draft?").setMessage("Original media will not be deleted.").setPositiveButton("Delete",(a,b)->{new File(projectsDir,p.id+".json").delete();showHome();}).setNegativeButton("Cancel",null).show();}).show();}
    void settings(){
        new AlertDialog.Builder(this)
                .setTitle("SHAZ Editor "+BuildConfig.VERSION_NAME)
                .setMessage("Your drafts and edits stay on this device. Export saves a new MP4 in Movies/SHAZ Editor.\n\nAdvertising and Google consent controls are available in Ad privacy.")
                .setPositiveButton("Close",null)
                .setNegativeButton("Privacy policy",(d,w)->openExternal("https://shaz-editor-privacy.neathoopoe32.chatgpt.site"))
                .setNeutralButton("Ad privacy",(d,w)->{
                    if(consent!=null&&consent.getPrivacyOptionsRequirementStatus()==ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED)
                        UserMessagingPlatform.showPrivacyOptionsForm(this,e->{if(e!=null)toast(e.getMessage());});
                    else toast("No additional ad privacy options required.");
                }).show();
    }
    void openExternal(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("Open this address in your browser: "+url);}
    }
    void pick(int request){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);i.setType(request==AUDIO?"audio/*":"*/*");if(request!=AUDIO){i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"video/*","image/*"});i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);}try{startActivityForResult(i,request);}catch(Exception e){toast("No file picker available");}}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res!=RESULT_OK||data==null)return;ArrayList<Uri> uris=new ArrayList<>();if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());else if(data.getData()!=null)uris.add(data.getData());if(uris.isEmpty())return;
        for(Uri u:uris)try{getContentResolver().takePersistableUriPermission(u,data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        ProgressDialog progress=ProgressDialog.show(this,"Importing","Reading media…",true,false);
        worker.execute(()->{List<Project.Clip> loaded=new ArrayList<>();for(Uri u:uris){try{Project.Clip c=readClip(u,req==AUDIO);if(c!=null)loaded.add(c);}catch(Exception ignored){}}runOnUiThread(()->{progress.dismiss();if(loaded.isEmpty()){toast("Unable to import selected media");return;}if(req==AUDIO){if(project==null)return;remember();Project.Clip a=loaded.get(0);project.audioUri=a.uri;project.audioName=a.name;project.audioDuration=a.duration;refresh(false);}else{if(req==CREATE||project==null){project=new Project();project.name="Edit "+new SimpleDateFormat("MMM d, HH:mm",Locale.US).format(new Date());undo.clear();redo.clear();}else remember();selected=project.clips.size();project.clips.addAll(loaded);save();showEditor();}if(loaded.size()<uris.size())toast("Some files could not be imported.");});});
    }
    Project.Clip readClip(Uri u,boolean audio) throws Exception {Project.Clip c=new Project.Clip();c.uri=u.toString();c.name="Media";try(Cursor q=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(q!=null&&q.moveToFirst())c.name=q.getString(0);}String typ=getContentResolver().getType(u);c.image=!audio&&typ!=null&&typ.startsWith("image/");if(c.image){c.duration=3000;c.hasAudio=false;}else{MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(this,u);c.hasAudio="yes".equalsIgnoreCase(m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO));String s=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);if(s!=null)c.duration=Long.parseLong(s);}finally{m.release();}}if(c.duration<=0)return null;c.end=c.duration;return c;}
    void showEditor(){
        if(project==null||project.clips.isEmpty()){showHome();return;}removeAd();releasePreview();home=false;selected=Math.max(0,Math.min(selected,project.clips.size()-1));base();
        LinearLayout top=row();top.addView(button("‹",this::showHome,false));LinearLayout name=column();name.setPadding(dp(10),0,dp(4),0);TextView title=text(project.name,16,TXT,true);title.setMaxLines(1);title.setEllipsize(android.text.TextUtils.TruncateAt.END);name.addView(title);name.addView(text("LOCAL DRAFT",10,MUTED,true));name.setOnClickListener(v->rename());top.addView(name,new LinearLayout.LayoutParams(0,-2,1));top.addView(button("Export ↗",this::exportDialog,true));root.addView(top);
        gap(root,10);preview=new FrameLayout(this);preview.setBackground(shape(0xFF090909,16));preview.setClipToOutline(true);playerView=new PlayerView(this);playerView.setUseController(false);playerView.setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING);preview.addView(playerView,new FrameLayout.LayoutParams(-1,-1));root.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls=row();controls.addView(button("↶",this::undo,false));playButton=button("▶",this::togglePlay,true);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(53),dp(43));pp.leftMargin=dp(7);controls.addView(playButton,pp);TextView r=button("↷",this::redo,false);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-2,dp(43));rp.leftMargin=dp(7);controls.addView(r,rp);space(controls);time=text("00:00 / 00:00",12,MUTED,true);controls.addView(time);marginAdd(root,controls,52,6);
        seek=new SeekBar(this);seek.setMax(1000);seek.setContentDescription("Seek through selected clip");seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){seeking=true;}public void onStopTrackingTouch(SeekBar s){seeking=false;if(player!=null)syncMusic(false);}public void onProgressChanged(SeekBar s,int p,boolean byUser){if(byUser&&player!=null){player.seekTo((long)((clip().end-clip().start)*p/1000.0));timeline.invalidate();}}});root.addView(seek,new LinearLayout.LayoutParams(-1,dp(25)));
        LinearLayout timelineHeader=row();timelineHeader.addView(text("Timeline",16,TXT,true));space(timelineHeader);timelineHeader.addView(button("+ Media",()->pick(PICK),false));root.addView(timelineHeader);
        timeline=new Timeline();marginAdd(root,timeline,124,3);
        clipInfo=text("",12,MUTED,false);clipInfo.setMaxLines(1);root.addView(clipInfo);
        LinearLayout features=row();
        TextView filterAction=button("◉  Filters",()->{pause();filters();},false);
        TextView transitionAction=button("◇  Transitions",()->{pause();transitions(selected);},false);
        filterAction.setBackground(border(PANEL,11,LINE));transitionAction.setBackground(border(PANEL,11,LINE));
        features.addView(filterAction,new LinearLayout.LayoutParams(0,dp(44),1));
        LinearLayout.LayoutParams transParams=new LinearLayout.LayoutParams(0,dp(44),1);transParams.leftMargin=dp(7);features.addView(transitionAction,transParams);
        marginAdd(root,features,44,5);
        HorizontalScrollView h=new HorizontalScrollView(this);h.setHorizontalScrollBarEnabled(false);toolbar=row();h.addView(toolbar);marginAdd(root,h,65,3);tools();
        loadPlayer(0,false);update();
    }
    void rename(){EditText e=new EditText(this);e.setText(project.name);new AlertDialog.Builder(this).setTitle("Project name").setView(e).setPositiveButton("Save",(d,w)->{remember();project.name=e.getText().toString().trim();if(project.name.isEmpty())project.name="Untitled edit";save();showEditor();}).setNegativeButton("Cancel",null).show();}
    Project.Clip clip(){return project.clips.get(selected);}
    void tools(){toolbar.removeAllViews();tool("Trim","↔",this::trim);tool("Split","✂",this::split);tool("Text","T",this::addText);tool("Adjust","☼",this::adjust);tool("Ratio","▣",this::ratio);tool("Speed","»",this::speed);tool("Rotate","⟳",()->change(()->clip().rotation=(clip().rotation+90)%360));tool("Mirror","↔",()->change(()->clip().flip=!clip().flip));tool("Mute","♪",()->change(()->clip().mute=!clip().mute));tool("Audio","♫",this::audioOptions);tool("Duplicate","▤",this::duplicate);tool("Move","⇄",this::move);tool("Delete","×",this::delete);}
    void tool(String name,String icon,Runnable run){LinearLayout b=column();b.setGravity(Gravity.CENTER);b.setBackground(shape(PANEL,11));TextView i=text(icon,20,LIME,true);i.setGravity(Gravity.CENTER);b.addView(i);TextView label=text(name,11,TXT,false);label.setGravity(Gravity.CENTER);b.addView(label);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(66),dp(59));p.rightMargin=dp(6);toolbar.addView(b,p);b.setContentDescription(name);b.setOnClickListener(v->{pause();run.run();});}
    void releasePreview(){if(player!=null){player.release();player=null;}if(music!=null){music.release();music=null;}}
    void loadPlayer(long sourcePosition,boolean autoplay){
        if(project==null||project.clips.isEmpty())return;releasePreview();Project.Clip c=clip();
        player=new ExoPlayer.Builder(this).build();playerView.setPlayer(player);player.setMediaItem(EditEngine.media(c));player.setVolume(c.mute?0:1);player.setPlaybackSpeed(c.speed);
        try{player.setVideoEffects(EditEngine.previewEffects(project,selected));}catch(Exception ignored){}
        player.addListener(new Player.Listener(){@Override public void onPlaybackStateChanged(int state){if(state==Player.STATE_ENDED&&!rebuilding&&!home&&project!=null){if(selected<project.clips.size()-1){selected++;loadPlayer(0,true);update();}else{pause();}}}@Override public void onIsPlayingChanged(boolean playing){if(playButton!=null)playButton.setText(playing?"Ⅱ":"▶");}@Override public void onPlayerError(PlaybackException e){toast("Preview unavailable: "+e.getErrorCodeName());}});
        player.prepare();if(sourcePosition>0)player.seekTo(sourcePosition);
        if(!project.audioUri.isEmpty()&&project.audioDuration>0){music=new ExoPlayer.Builder(this).build();music.setMediaItem(MediaItem.fromUri(project.audioUri));music.setRepeatMode(Player.REPEAT_MODE_ONE);music.prepare();syncMusic(false);}
        if(autoplay){player.play();syncMusic(true);}
    }
    void syncMusic(boolean play){if(music!=null&&project!=null&&project.audioDuration>0){music.seekTo(global()%project.audioDuration);if(play)music.play();else music.pause();}}
    void pause(){if(player!=null)player.pause();if(music!=null)music.pause();}
    void togglePlay(){if(player==null)return;if(player.isPlaying()||player.getPlayWhenReady()){pause();return;}if(player.getPlaybackState()==Player.STATE_ENDED){selected=0;loadPlayer(0,true);}else {player.play();syncMusic(true);}}
    long global(){if(project==null||project.clips.isEmpty())return 0;long pos=0;for(int i=0;i<selected;i++)pos+=project.clips.get(i).length();if(player!=null)pos+=(long)(player.getCurrentPosition()/clip().speed);return Math.min(project.length(),pos);}
    final Runnable ticker=new Runnable(){public void run(){if(!home&&project!=null&&player!=null&&!project.clips.isEmpty()){if(time!=null)time.setText(format(global())+" / "+format(project.length()));if(seek!=null&&!seeking){long dur=Math.max(1,clip().end-clip().start);seek.setProgress((int)Math.min(1000,player.getCurrentPosition()*1000/dur));}if(timeline!=null)timeline.invalidate();}handler.postDelayed(this,160);}};
    void update(){if(project==null||project.clips.isEmpty())return;clipInfo.setText((selected+1)+"/"+project.clips.size()+"  ·  "+clip().name+"  ·  "+String.format(Locale.US,"%.1fs",clip().length()/1000.0)+(clip().mute?"  ·  Muted":"")+(!"Original".equals(clip().filter)?"  ·  "+clip().filter:""));if(timeline!=null)timeline.invalidate();}
    void refresh(boolean reload){save();if(reload)loadPlayer(0,false);else if(player!=null)loadPlayer(player.getCurrentPosition(),false);update();}
    void remember(){if(project==null)return;try{undo.push(project.json().toString());while(undo.size()>30)undo.removeLast();redo.clear();}catch(Exception ignored){}}
    void history(ArrayDeque<String> from,ArrayDeque<String> to){if(project==null||from.isEmpty()){toast("No changes");return;}try{to.push(project.json().toString());project=Project.from(new org.json.JSONObject(from.pop()));selected=Math.min(selected,project.clips.size()-1);save();showEditor();}catch(Exception e){toast("Unable to restore edit");}}
    void undo(){history(undo,redo);}void redo(){history(redo,undo);}
    void change(Runnable r){remember();r.run();refresh(true);}
    void save(){if(project!=null)try{project.save(projectsDir);}catch(Exception e){toast("Could not save draft");}}
    void trim(){Project.Clip c=clip();LinearLayout dialog=column();dialog.setPadding(dp(20),dp(8),dp(20),dp(8));if(c.image){EditText e=num(c.end-c.start);dialog.addView(text("Photo duration (milliseconds)",13,MUTED,false));dialog.addView(e);new AlertDialog.Builder(this).setTitle("Photo duration").setView(dialog).setPositiveButton("Apply",(d,w)->{try{long n=Long.parseLong(e.getText().toString());if(n<200||n>60000)throw new Exception();change(()->{c.duration=n;c.start=0;c.end=n;});}catch(Exception ex){toast("Enter 200–60000 ms");}}).setNegativeButton("Cancel",null).show();return;}
        EditText st=num(c.start), en=num(c.end);dialog.addView(text("Start (ms)",13,MUTED,false));dialog.addView(st);dialog.addView(text("End (ms)  •  max "+c.duration,13,MUTED,false));dialog.addView(en);new AlertDialog.Builder(this).setTitle("Trim clip").setView(dialog).setPositiveButton("Apply",(d,w)->{try{long a=Long.parseLong(st.getText().toString()),b=Long.parseLong(en.getText().toString());if(a<0||b>c.duration||b-a<150)throw new Exception();change(()->{c.start=a;c.end=b;});}catch(Exception ex){toast("Trim must be within clip duration, at least 150ms.");}}).setNegativeButton("Cancel",null).show();}
    EditText num(long n){EditText e=new EditText(this);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);e.setText(Long.toString(n));return e;}
    void split(){Project.Clip c=clip();long cut=c.start+(player==null?0:player.getCurrentPosition());if(c.image){toast("Split is available for videos");return;}if(cut-c.start<150||c.end-cut<150){toast("Move playhead away from clip edges");return;}try{Project.Clip right=c.copy();remember();right.start=cut;c.end=cut;c.transition="Cut";project.clips.add(selected+1,right);selected++;refresh(true);}catch(Exception e){toast("Unable to split");}}
    void addText(){EditText e=new EditText(this);e.setText(clip().text);e.setHint("Type your title or caption");e.setMaxLines(3);new AlertDialog.Builder(this).setTitle("Clip caption").setView(e).setPositiveButton("Apply",(d,w)->change(()->clip().text=e.getText().toString())).setNeutralButton("Remove",(d,w)->change(()->clip().text="")).setNegativeButton("Cancel",null).show();}
    void filters(){
        if(project==null||project.clips.isEmpty())return;
        Project.Clip current=clip();final int[] chosen={LookPresets.index(current.filter)},intensity={current.filterStrength};
        LinearLayout d=column();d.setPadding(dp(16),dp(8),dp(16),dp(8));
        ImageView hero=new ImageView(this);hero.setScaleType(ImageView.ScaleType.FIT_CENTER);hero.setBackground(shape(0xFF080808,10));hero.setClipToOutline(true);d.addView(hero,new LinearLayout.LayoutParams(-1,dp(116)));loadThumb(current,hero);
        TextView selectedName=text("",14,TXT,true);marginAdd(d,selectedName,26,6);
        LinearLayout strengthRow=row();strengthRow.addView(text("Intensity",12,MUTED,false));space(strengthRow);TextView value=text("",12,TXT,true);strengthRow.addView(value);d.addView(strengthRow);
        SeekBar intensitySlider=new SeekBar(this);intensitySlider.setMax(100);intensitySlider.setProgress(intensity[0]);d.addView(intensitySlider,new LinearLayout.LayoutParams(-1,dp(30)));
        ScrollView list=new ScrollView(this);LinearLayout choices=column();list.addView(choices);d.addView(list,new LinearLayout.LayoutParams(-1,dp(230)));
        final List<LinearLayout> cards=new ArrayList<>();final List<ImageView> images=new ArrayList<>();
        Runnable updateLooks=()->{
            selectedName.setText(LookPresets.NAMES[chosen[0]]);value.setText(intensity[0]+"%");
            hero.setColorFilter(new ColorMatrixColorFilter(LookPresets.thumbnail(LookPresets.NAMES[chosen[0]],intensity[0])));
            Bitmap thumb=thumbs.get(current.uri);
            for(int i=0;i<cards.size();i++){cards.get(i).setBackground(border(PANEL,9,i==chosen[0]?TXT:LINE));if(thumb!=null)images.get(i).setImageBitmap(thumb);images.get(i).setColorFilter(new ColorMatrixColorFilter(LookPresets.thumbnail(LookPresets.NAMES[i],intensity[0])));}
        };
        LinearLayout r=null;
        for(int i=0;i<LookPresets.NAMES.length;i++){
            if(i%4==0){r=row();choices.addView(r);}
            final int index=i;LinearLayout card=column();card.setGravity(Gravity.CENTER);card.setPadding(dp(4),dp(4),dp(4),dp(4));
            ImageView swatch=new ImageView(this);swatch.setScaleType(ImageView.ScaleType.CENTER_CROP);swatch.setBackground(shape(0xFF444444,5));swatch.setClipToOutline(true);card.addView(swatch,new LinearLayout.LayoutParams(-1,dp(48)));
            TextView label=text(LookPresets.NAMES[i],10,TXT,false);label.setGravity(Gravity.CENTER);label.setMaxLines(2);card.addView(label,new LinearLayout.LayoutParams(-1,dp(28)));cards.add(card);images.add(swatch);
            LinearLayout.LayoutParams item=new LinearLayout.LayoutParams(0,-2,1);item.setMargins(dp(2),dp(3),dp(2),dp(3));r.addView(card,item);
            card.setContentDescription(LookPresets.NAMES[i]+" filter");card.setOnClickListener(v->{chosen[0]=index;updateLooks.run();});
        }
        intensitySlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int n,boolean user){intensity[0]=n;updateLooks.run();}});
        updateLooks.run();
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Filters").setView(d).setPositiveButton("Apply",(x,y)->change(()->{current.filter=LookPresets.NAMES[chosen[0]];current.filterStrength=intensity[0];})).setNeutralButton("Apply all",(x,y)->change(()->{for(Project.Clip c:project.clips){c.filter=LookPresets.NAMES[chosen[0]];c.filterStrength=intensity[0];}})).setNegativeButton("Cancel",null).create();dialog.show();
        // Existing timeline thumbnails are normally ready; repaint once if import decoding is pending.
        handler.postDelayed(()->{if(dialog.isShowing()){Bitmap b=thumbs.get(current.uri);if(b!=null)hero.setImageBitmap(b);updateLooks.run();}},300);
    }
    void transitions(int boundary){
        if(project==null||project.clips.size()<2){toast("Add at least two clips to use transitions.");return;}
        int index=Math.max(0,Math.min(boundary,project.clips.size()-2));Project.Clip from=project.clips.get(index);
        int initial=0;for(int i=0;i<TransitionPlan.NAMES.length;i++)if(TransitionPlan.NAMES[i].equals(from.transition))initial=i;
        final int[] selectedEffect={initial},duration={from.transitionMs};
        LinearLayout d=column();d.setPadding(dp(20),dp(6),dp(20),dp(8));
        LinearLayout hdr=row();hdr.addView(text("Clip "+(index+1)+"  →  Clip "+(index+2),15,TXT,true));space(hdr);TextView badge=text("◇",26,TXT,true);hdr.addView(badge);d.addView(hdr);
        TextView selectedLabel=text("",13,MUTED,false);marginAdd(d,selectedLabel,27,4);
        LinearLayout durRow=row();durRow.addView(text("Duration",13,MUTED,false));space(durRow);TextView durText=text("",13,TXT,true);durRow.addView(durText);d.addView(durRow);
        SeekBar dur=new SeekBar(this);dur.setMax(14);dur.setProgress(Math.round((duration[0]-200)/100f));d.addView(dur,new LinearLayout.LayoutParams(-1,dp(30)));
        final List<TextView> transitionButtons=new ArrayList<>();
        Runnable render=()->{selectedLabel.setText(TransitionPlan.NAMES[selectedEffect[0]]);durText.setText(String.format(Locale.US,"%.1f s",duration[0]/1000f));for(int i=0;i<transitionButtons.size();i++){TextView t=transitionButtons.get(i);t.setTextColor(i==selectedEffect[0]?BG:TXT);t.setBackground(shape(i==selectedEffect[0]?TXT:PANEL,10));}};
        String[] glyph={"⌁","◐","◑","⊕","⊖","←","→"};LinearLayout r=null;
        for(int i=0;i<TransitionPlan.NAMES.length;i++){
            if(i%2==0){r=row();marginAdd(d,r,43,5);}
            final int which=i;TextView t=button(glyph[i]+"  "+TransitionPlan.NAMES[i],()->{selectedEffect[0]=which;render.run();},false);t.setTextSize(12);transitionButtons.add(t);
            LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(0,dp(42),1);pp.setMargins(dp(2),0,dp(2),0);r.addView(t,pp);
            if(i==TransitionPlan.NAMES.length-1)r.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        }
        dur.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int v,boolean user){duration[0]=200+v*100;render.run();}});
        render.run();new AlertDialog.Builder(this).setTitle("Transitions").setView(d).setPositiveButton("Apply & preview",(a,b)->{
            remember();from.transition=TransitionPlan.NAMES[selectedEffect[0]];from.transitionMs=duration[0];selected=index;save();
            long start=Math.max(0,from.end-from.start-(long)((duration[0]/2f+400)*from.speed));loadPlayer(start,true);update();
        }).setNeutralButton("Apply all",(a,b)->change(()->{for(int i=0;i<project.clips.size()-1;i++){Project.Clip c=project.clips.get(i);c.transition=TransitionPlan.NAMES[selectedEffect[0]];c.transitionMs=duration[0];}})).setNegativeButton("Cancel",null).show();
    }
    void adjust(){LinearLayout d=column();d.setPadding(dp(20),dp(10),dp(20),dp(10));SeekBar b=new SeekBar(this),c=new SeekBar(this);b.setMax(100);c.setMax(100);b.setProgress((int)(clip().brightness*100+50));c.setProgress((int)(clip().contrast*100+50));d.addView(text("Brightness",14,TXT,false));d.addView(b);d.addView(text("Contrast",14,TXT,false));d.addView(c);new AlertDialog.Builder(this).setTitle("Adjust colour").setView(d).setPositiveButton("Apply",(x,y)->change(()->{clip().brightness=(b.getProgress()-50)/100f;clip().contrast=(c.getProgress()-50)/100f;})).setNegativeButton("Cancel",null).show();}
    void ratio(){String[] a={"Original","9:16","16:9","1:1","4:5"};new AlertDialog.Builder(this).setTitle("Canvas ratio").setItems(a,(d,i)->change(()->project.aspect=a[i])).show();}
    void speed(){float[] values={.5f,.75f,1,1.25f,1.5f,2};String[] names={"0.5×","0.75×","1× normal","1.25×","1.5×","2×"};new AlertDialog.Builder(this).setTitle("Playback speed").setItems(names,(d,i)->change(()->clip().speed=values[i])).show();}
    void audioOptions(){new AlertDialog.Builder(this).setTitle("Music track").setItems(new String[]{project.audioUri.isEmpty()?"Import audio":"Replace audio","Remove audio"},(d,i)->{if(i==0)pick(AUDIO);else change(()->{project.audioUri="";project.audioName="";project.audioDuration=0;});}).show();}
    void duplicate(){try{Project.Clip c=clip().copy();remember();clip().transition="Cut";project.clips.add(selected+1,c);selected++;refresh(true);}catch(Exception e){toast("Could not duplicate");}}
    void move(){new AlertDialog.Builder(this).setTitle("Reorder clip").setItems(new String[]{"Move left","Move right"},(d,i)->{int target=selected+(i==0?-1:1);if(target>=0&&target<project.clips.size()){remember();Collections.swap(project.clips,selected,target);selected=target;refresh(true);}}).show();}
    void delete(){if(project.clips.size()==1){toast("Keep at least one clip in your project");return;}new AlertDialog.Builder(this).setTitle("Remove selected clip?").setPositiveButton("Remove",(d,w)->{remember();project.clips.remove(selected);selected=Math.min(selected,project.clips.size()-1);refresh(true);}).setNegativeButton("Cancel",null).show();}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    String format(long ms){long sec=Math.max(0,ms/1000);return String.format(Locale.US,"%02d:%02d",sec/60,sec%60);}
    void loadThumb(Project.Clip c,ImageView target){String key=c.uri;if(thumbs.containsKey(key)){if(target!=null)target.setImageBitmap(thumbs.get(key));return;}if(pendingThumbs.contains(key))return;pendingThumbs.add(key);worker.execute(()->{Bitmap result=null;try{Uri u=Uri.parse(c.uri);if(c.image)result=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),u),(decoder,info,src)->{int w=info.getSize().getWidth(),h=info.getSize().getHeight();float f=Math.min(1,240f/Math.max(w,h));decoder.setTargetSize(Math.max(1,(int)(w*f)),Math.max(1,(int)(h*f)));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});else{MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(this,u);result=m.getScaledFrameAtTime(0,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,240,135);}finally{m.release();}}}catch(Exception ignored){} Bitmap bitmap=result;runOnUiThread(()->{pendingThumbs.remove(key);thumbs.put(key,bitmap);if(target!=null)target.setImageBitmap(bitmap);if(timeline!=null)timeline.invalidate();});});}
    class Timeline extends View {
        Paint p=new Paint(3);float left=0, trackW=1;
        Timeline(){super(MainActivity.this);setContentDescription("Timeline. Tap a clip to select or scrub. Audio track below.");}
        void fill(Canvas c,float x,float y,float r,float b,int color,float rad){p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(x,y,r,b,dp(rad),dp(rad),p);}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(project==null||project.clips.isEmpty())return;float w=getWidth(),h=getHeight(),d=getResources().getDisplayMetrics().density;left=2*d;trackW=w-4*d;long length=Math.max(1,project.length());
            p.setTextSize(10*d);p.setColor(MUTED);for(int i=0;i<=4;i++){float x=left+trackW*i/4f;String l=format(length*i/4);canvas.drawText(l,Math.max(1,Math.min(w-29*d,x-12*d)),12*d,p);p.setColor(LINE);canvas.drawLine(x,16*d,x,22*d,p);p.setColor(MUTED);}
            long start=0;for(int i=0;i<project.clips.size();i++){Project.Clip clip=project.clips.get(i);float x=left+trackW*start/length, end=left+trackW*(start+clip.length())/length;float right=Math.max(x+1,end-2*d);fill(canvas,x,25*d,right,76*d,0xFF353535,5);Bitmap b=thumbs.get(clip.uri);if(b!=null){canvas.save();canvas.clipRect(x+1,26*d,right-1,75*d);RectF dest=new RectF(x,25*d,Math.max(x+32*d,right),76*d);p.setAlpha(255);canvas.drawBitmap(b,null,dest,p);canvas.restore();}else loadThumb(clip,null);
                fill(canvas,x,57*d,right,76*d,0xB0101010,4);canvas.save();canvas.clipRect(x,25*d,right,76*d);p.setColor(TXT);p.setTextSize(10*d);canvas.drawText((i+1)+" · "+clip.name,x+4*d,70*d,p);canvas.restore();if(i==selected){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*d);p.setColor(LIME);canvas.drawRoundRect(x+1,26*d,right-1,75*d,5*d,5*d,p);p.setStyle(Paint.Style.FILL);}start+=clip.length();}
            long boundaryTime=0;for(int i=0;i<project.clips.size()-1;i++){
                Project.Clip c=project.clips.get(i);boundaryTime+=c.length();float x=left+trackW*boundaryTime/length;
                fill(canvas,x-9*d,36*d,x+9*d,55*d,"Cut".equals(c.transition)?0xFF292929:TXT,4);
                p.setColor("Cut".equals(c.transition)?TXT:BG);p.setTextSize(12*d);p.setTextAlign(Paint.Align.CENTER);canvas.drawText("◇",x,50*d,p);p.setTextAlign(Paint.Align.LEFT);
            }
            fill(canvas,left,82*d,w-2*d,108*d,project.audioUri.isEmpty()?PANEL:0xFF353535,5);p.setColor(project.audioUri.isEmpty()?MUTED:LAV);p.setTextSize(12*d);canvas.drawText(project.audioUri.isEmpty()?"＋  Add music":"♫  "+project.audioName,left+7*d,99*d,p);
            float playhead=left+trackW*global()/length;p.setStrokeWidth(2*d);p.setColor(LIME);canvas.drawLine(playhead,17*d,playhead,112*d,p);fill(canvas,playhead-4*d,16*d,playhead+4*d,24*d,LIME,2);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){if(project==null||project.clips.isEmpty())return false;if(e.getAction()==MotionEvent.ACTION_DOWN&&e.getY()>dp(79)){pause();audioOptions();return true;}
            if(e.getAction()==MotionEvent.ACTION_DOWN&&e.getY()>=dp(32)&&e.getY()<=dp(59)){
                long boundary=0,length=Math.max(1,project.length());
                for(int i=0;i<project.clips.size()-1;i++){boundary+=project.clips.get(i).length();float x=left+trackW*boundary/length;if(Math.abs(e.getX()-x)<=dp(10)){pause();transitions(i);return true;}}
            }if(e.getAction()==MotionEvent.ACTION_DOWN||e.getAction()==MotionEvent.ACTION_MOVE){pause();long t=(long)(Math.max(0,Math.min(1,(e.getX()-left)/trackW))*project.length());long cum=0;for(int i=0;i<project.clips.size();i++){Project.Clip c=project.clips.get(i);if(t<cum+c.length()||i==project.clips.size()-1){long local=Math.min(c.end-c.start,(long)((t-cum)*c.speed));if(selected!=i){selected=i;loadPlayer(Math.max(0,local),false);}else if(player!=null)player.seekTo(Math.max(0,local));update();break;}cum+=c.length();}invalidate();return true;}if(e.getAction()==MotionEvent.ACTION_UP){performClick();return true;}return true;}
        @Override public boolean performClick(){super.performClick();return true;}
    }
    void exportDialog(){
        if(project==null||exporting)return;pause();String[] choices={"480p · compact","720p · HD","1080p · Full HD","2160p · 4K (device dependent)"};int[] sizes={480,720,1080,2160};final int[] chosen={2};for(int i=0;i<sizes.length;i++)if(project.resolution==sizes[i])chosen[0]=i;
        new AlertDialog.Builder(this).setTitle("Export video").setSingleChoiceItems(choices,chosen[0],(d,i)->chosen[0]=i).setPositiveButton("Export MP4",(d,w)->{project.resolution=sizes[chosen[0]];save();exportVideo();}).setNegativeButton("Cancel",null).show();
    }
    void exportVideo(){
        if(exporting||project==null)return;pause();exporting=true;String title=project.name;File temp=new File(getCacheDir(),"shaz-"+UUID.randomUUID()+".mp4");
        ProgressDialog progress=new ProgressDialog(this);progress.setTitle("Rendering video");progress.setMessage("Preparing your edit…");progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);progress.setMax(100);progress.setCancelable(false);progress.setButton(DialogInterface.BUTTON_NEGATIVE,"Cancel",(d,w)->{if(transformer!=null){transformer.cancel();}exporting=false;transformer=null;temp.delete();toast("Export cancelled");});progress.show();
        try{
            Composition composition=EditEngine.composition(project);
            transformer=new Transformer.Builder(this).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC).addListener(new Transformer.Listener(){
                @Override public void onCompleted(Composition c,ExportResult r){if(!exporting)return;transformer=null;progress.setMessage("Saving to gallery…");worker.execute(()->{Uri uri=null;Exception error=null;try{uri=saveToGallery(temp,title);}catch(Exception e){error=e;}temp.delete();Uri output=uri;Exception failure=error;runOnUiThread(()->{exporting=false;progress.dismiss();if(failure!=null){new AlertDialog.Builder(MainActivity.this).setTitle("Could not save video").setMessage(failure.getMessage()).setPositiveButton("Close",null).show();return;}new AlertDialog.Builder(MainActivity.this).setTitle("Video exported").setMessage("Saved to Movies/SHAZ Editor. Your original media is unchanged.").setPositiveButton("Share",(d,w)->share(output)).setNegativeButton("Done",null).show();});});}
                @Override public void onError(Composition c,ExportResult r,ExportException e){exporting=false;transformer=null;progress.dismiss();temp.delete();new AlertDialog.Builder(MainActivity.this).setTitle("Export failed").setMessage("Try a lower resolution or a different source file.\n"+e.getErrorCodeName()).setPositiveButton("OK",null).show();}
            }).build();transformer.start(composition,temp.getAbsolutePath());
            handler.post(new Runnable(){public void run(){if(!exporting||transformer==null)return;ProgressHolder holder=new ProgressHolder();if(transformer.getProgress(holder)==Transformer.PROGRESS_STATE_AVAILABLE){progress.setMessage("Rendering MP4…");progress.setProgress(holder.progress);}handler.postDelayed(this,250);}});
        }catch(Exception e){exporting=false;transformer=null;progress.dismiss();temp.delete();toast("Cannot start export: "+e.getMessage());}
    }
    Uri saveToGallery(File file,String title)throws Exception{if(!file.isFile()||file.length()==0)throw new IOException("No video produced");ContentValues v=new ContentValues();v.put(MediaStore.Video.Media.DISPLAY_NAME,title.replaceAll("[^a-zA-Z0-9 _-]","_")+"_"+System.currentTimeMillis()+".mp4");v.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");v.put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/SHAZ Editor");v.put(MediaStore.Video.Media.IS_PENDING,1);Uri out=getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,v);if(out==null)throw new IOException("Could not create gallery entry");try(InputStream in=new FileInputStream(file);OutputStream os=getContentResolver().openOutputStream(out)){if(os==null)throw new IOException("Could not open output");byte[] b=new byte[128*1024];int n;while((n=in.read(b))!=-1)os.write(b,0,n);}catch(Exception e){getContentResolver().delete(out,null,null);throw e;}v.clear();v.put(MediaStore.Video.Media.IS_PENDING,0);getContentResolver().update(out,v,null,null);return out;}
    void share(Uri u){Intent i=new Intent(Intent.ACTION_SEND);i.setType("video/mp4");i.putExtra(Intent.EXTRA_STREAM,u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share your video"));}
    @Override public void onBackPressed(){if(exporting){toast("Finish or cancel the export first");return;}if(!home)showHome();else super.onBackPressed();}
    @Override protected void onPause(){super.onPause();pause();if(adView!=null)adView.pause();}
    @Override protected void onResume(){super.onResume();if(adView!=null)adView.resume();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(transformer!=null)transformer.cancel();releasePreview();removeAd();worker.shutdown();super.onDestroy();}
}
