package tr.olgun.videoindir;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.ffmpeg.FFmpeg;
import kotlin.Unit;
import java.io.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;

public class MainActivity extends Activity {
    private final int BLUE=0xff0284c7, BG=0xfff8fafc, INK=0xff172b40, MUTED=0xff64748b, LINE=0xffdce3eb;
    private static final String[][] CC0_VIDEOS={
        {"Gökkuşağı ve şelale","1080p · 6 sn","https://upload.wikimedia.org/wikipedia/commons/a/a7/V8.webm","https://commons.wikimedia.org/wiki/File:V8.webm"},
        {"Mma Legage Şelalesi","360p · 55 sn","https://upload.wikimedia.org/wikipedia/commons/f/f5/Mma_Legage_Waterfall_video.webm","https://commons.wikimedia.org/wiki/File:Mma_Legage_Waterfall_video.webm"},
        {"Doğadaki kuşlar","1080p · 28 sn","https://upload.wikimedia.org/wikipedia/commons/4/4b/Image_of_birds_chirping_in_a_farm.webm","https://commons.wikimedia.org/wiki/File:Image_of_birds_chirping_in_a_farm.webm"},
        {"Alaycı kuş yavrusunu besliyor","1080p · 10 sn","https://upload.wikimedia.org/wikipedia/commons/9/9e/NOMO_feeding.webm","https://commons.wikimedia.org/wiki/File:NOMO_feeding.webm"},
        {"CC0 kısa örnek video","1080p · 5 sn","https://upload.wikimedia.org/wikipedia/commons/5/5a/CC0_-_Public_Domain_Dedication_video_bumper.webm","https://commons.wikimedia.org/wiki/File:CC0_-_Public_Domain_Dedication_video_bumper.webm"}
    };
    private static final String WIKIMEDIA_AGENT="VideoIndir/1.3 (https://github.com/muhammedyusufolgun/video-indir)";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final String[] LABELS={"1080p","720p","480p"};
    private static final String[] RES={"1080","720","480"};
    private EditText input; private Spinner quality; private Button download;
    private TextView status,percent,detail;
    private boolean busy=false;
    private static final String ENGINE_SHA="64dc23fcd1838b1c085d20b4e60c63add7d8847f93348f58f28dc91ddf9a07cf";
    // The packaged, verified engine replaces the old cached copy before library initialization.
    private String sha256(File file)throws Exception{
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(file)){
            byte[] buffer=new byte[65536];int n;
            while((n=in.read(buffer))!=-1)digest.update(buffer,0,n);
        }
        StringBuilder hex=new StringBuilder();
        for(byte b:digest.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
        return hex.toString();
    }
    private void installEngine()throws Exception{
        File dir=new File(getNoBackupFilesDir(),"youtubedl-android/yt-dlp");
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("İndirme motoru klasörü oluşturulamadı.");
        File engine=new File(dir,"yt-dlp");
        if(engine.isFile()&&ENGINE_SHA.equals(sha256(engine)))return;
        File temp=File.createTempFile("engine-",".tmp",dir);
        try{
            try(InputStream in=getAssets().open("yt-dlp");OutputStream out=new FileOutputStream(temp)){
                byte[] buffer=new byte[65536];int n;
                while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            }
            if(!ENGINE_SHA.equals(sha256(temp)))throw new IOException("İndirme motoru bütünlük kontrolü başarısız.");
            Files.move(temp.toPath(),engine.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{temp.delete();}
    }
    private String userError(Exception e){
        String message=e.getMessage();
        if(message==null||message.trim().isEmpty())return "İşlem tamamlanamadı: "+e.getClass().getSimpleName();
        String lower=message.toLowerCase(Locale.ROOT);
        if(lower.contains("i/o operation on closed file"))return "Video kaynağı okunamadı (I/O). Bağlantıyı tekrar deneyin.";
        if(lower.contains("http error 403")||lower.contains("forbidden"))return "Sunucu video erişimini reddetti (403).";
        if(lower.contains("http error 404"))return "Video bağlantısı bulunamadı (404).";
        if(lower.contains("unsupported url")||lower.contains("no video found")||lower.contains("no video could be found"))return "Bu sayfada indirilebilir video akışı bulunamadı. Videonun doğrudan bağlantısını deneyin.";
        if(lower.contains("no video formats")||lower.contains("requested format is not available"))return "Bu videoda kullanılabilir görüntü biçimi bulunamadı.";
        if(lower.contains("timed out")||lower.contains("timeout"))return "Bağlantı zaman aşımına uğradı. Tekrar deneyin.";
        if(lower.contains("drm"))return "Video korumalı veya erişime kapalı.";
        String actual=message.trim();
        for(String line:message.split("\\r?\\n"))if(line.trim().startsWith("ERROR:"))actual=line.trim();
        return actual.substring(0,Math.min(500,actual.length()));
    }
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable bg(int fill,int border){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(6));if(border!=0)d.setStroke(dp(1),border);return d;}
    private TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private void add(LinearLayout l,View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);l.addView(v,p);}
    private LinearLayout panel(LinearLayout root){LinearLayout l=vertical();l.setPadding(dp(15),dp(15),dp(15),dp(15));l.setBackground(bg(Color.WHITE,LINE));add(root,l,12);return l;}
    private Button button(String s, boolean primary){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(primary?Color.WHITE:INK);b.setBackgroundTintList(ColorStateList.valueOf(primary?BLUE:0xffedf2f7));b.setMinHeight(dp(48));return b;}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(BG);
        LinearLayout root=vertical();root.setPadding(dp(13),dp(12),dp(13),dp(20));sc.addView(root);setContentView(sc);
        TextView header=txt("Video İndir",22,Color.WHITE,true);
        header.setGravity(Gravity.CENTER);
        GradientDrawable headerBg=new GradientDrawable();
        headerBg.setColor(Color.BLACK);
        headerBg.setCornerRadius(dp(22));
        header.setBackground(headerBg);
        root.addView(header,new LinearLayout.LayoutParams(-1,dp(54)));

        LinearLayout p=panel(root);
        p.addView(txt("Video bağlantısı",13,INK,true));
        input=new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        input.setTextSize(15);
        input.setHint("Video bağlantısını yapıştırın");
        input.setPadding(dp(10),dp(8),dp(10),dp(8));
        input.setBackground(bg(Color.WHITE,LINE));
        LinearLayout urlRow=new LinearLayout(this);
        urlRow.setGravity(Gravity.CENTER_VERTICAL);
        urlRow.addView(input,new LinearLayout.LayoutParams(0,dp(48),1));
        Button clear=button("Sil",false);
        clear.setMinWidth(0);
        clear.setMinimumWidth(0);
        LinearLayout.LayoutParams clearLp=new LinearLayout.LayoutParams(dp(64),dp(48));
        clearLp.leftMargin=dp(6);
        urlRow.addView(clear,clearLp);
        add(p,urlRow,7);
        clear.setOnClickListener(v->{input.setText("");input.setError(null);input.requestFocus();});

        add(p,txt("Görüntü kalitesi",13,INK,true),15);
        quality=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,LABELS);
        quality.setAdapter(adapter);
        quality.setSelection(0);
        quality.setBackground(bg(0xfff8fafc,LINE));
        LinearLayout.LayoutParams qualityLp=new LinearLayout.LayoutParams(-1,dp(48));
        qualityLp.topMargin=dp(6);
        p.addView(quality,qualityLp);

        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        download=button("Video İndir",true);
        download.setMinWidth(0);
        download.setMinimumWidth(0);
        download.setPadding(dp(6),0,dp(6),0);
        download.setSingleLine(true);
        download.setTextSize(14);
        row.addView(download,new LinearLayout.LayoutParams(0,dp(52),1.35f));
        percent=txt("0%",19,BLUE,true);
        percent.setGravity(Gravity.CENTER);
        percent.setSingleLine(true);
        row.addView(percent,new LinearLayout.LayoutParams(0,-2,.80f));
        status=txt("Hazır",13,INK,true);
        status.setGravity(Gravity.CENTER);
        status.setSingleLine(true);
        status.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        row.addView(status,new LinearLayout.LayoutParams(0,dp(52),1.05f));
        add(p,row,16);
        detail=txt("",12,MUTED,false);
        detail.setVisibility(View.GONE);
        add(p,detail,6);
        download.setOnClickListener(v->start());
        LinearLayout sources=panel(root);
        sources.addView(txt("Telif kısıtı olmayan örnekler",16,INK,true));
        add(sources,txt("Wikimedia Commons · CC0 1.0 · Seç ve indir",12,MUTED,false),5);
        for(String[] item:CC0_VIDEOS){
            LinearLayout sourceRow=new LinearLayout(this);
            sourceRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout info=vertical();
            info.addView(txt(item[0],14,INK,true));
            info.addView(txt(item[1]+" · CC0",11,MUTED,false));
            sourceRow.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            Button license=button("Lisans",false);
            license.setTextSize(11);license.setMinWidth(0);license.setMinimumWidth(0);
            license.setPadding(dp(6),0,dp(6),0);
            sourceRow.addView(license,new LinearLayout.LayoutParams(dp(58),dp(46)));
            license.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(item[3])));}catch(Exception ex){Toast.makeText(this,"Lisans sayfası açılamadı.",Toast.LENGTH_SHORT).show();}});
            Button select=button("Seç",true);
            select.setTextSize(12);select.setMinWidth(0);select.setMinimumWidth(0);select.setPadding(dp(5),0,dp(5),0);
            sourceRow.addView(select,new LinearLayout.LayoutParams(dp(54),dp(46)));
            select.setOnClickListener(v->{if(busy){Toast.makeText(this,"Mevcut indirme tamamlanana kadar bekleyin.",Toast.LENGTH_SHORT).show();return;}input.setText(item[2]);input.setError(null);input.setSelection(0);sc.smoothScrollTo(0,0);});
            add(sources,sourceRow,7);
            View divider=new View(this);divider.setBackgroundColor(LINE);sources.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
        }
        add(sources,txt("Yalnızca izinli videoları indirin. Liste dışındaki bağlantıların hak ve güvenlik durumu değişebilir.",11,MUTED,false),8);
        Space space=new Space(this);root.addView(space,new LinearLayout.LayoutParams(-1,0,1));
        TextView signature=txt("Muhammed Yusuf OLGUN",12,0xffb0b7c0,false);
        signature.setGravity(Gravity.CENTER);
        add(root,signature,18);
        acceptShare(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);acceptShare(i);}
    private void acceptShare(Intent i){if(i!=null&&Intent.ACTION_SEND.equals(i.getAction())&&i.getStringExtra(Intent.EXTRA_TEXT)!=null)input.setText(i.getStringExtra(Intent.EXTRA_TEXT));}
    private void start(){
        if(busy)return;String url=PublicVideoUrl.normalize(input.getText().toString());
        if(url==null){input.setError("Geçerli bir herkese açık HTTPS video bağlantısı girin.");return;}
        String res=RES[quality.getSelectedItemPosition()];busy=true;download.setEnabled(false);quality.setEnabled(false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        percent.setText("0%");status.setText("Hazırlanıyor");detail.setText("");detail.setVisibility(View.GONE);
        worker.execute(()->runDownload(url,res));
    }
    private void runDownload(String url,String res){
        File folder=new File(getCacheDir(),"video-"+UUID.randomUUID());String id=UUID.randomUUID().toString();
        try{
            PublicVideoUrl.verifyPublicHost(url);
            if(!folder.mkdirs())throw new IOException("Geçici klasör oluşturulamadı.");
            installEngine();
            YoutubeDL.getInstance().init(getApplicationContext());FFmpeg.getInstance().init(getApplicationContext());
            YoutubeDLRequest req=new YoutubeDLRequest(url);
            req.addOption("--ignore-config");req.addOption("--no-plugin-dirs");req.addOption("--no-remote-components");req.addOption("--no-playlist");req.addOption("--playlist-end","1");req.addOption("--newline");req.addOption("--no-colors");
            if("upload.wikimedia.org".equalsIgnoreCase(new URI(url).getHost())) req.addOption("--user-agent",WIKIMEDIA_AGENT);
            req.addOption("--socket-timeout","30");req.addOption("--retries","3");req.addOption("--extractor-retries","3");req.addOption("--fragment-retries","3");req.addOption("--windows-filenames");req.addOption("--trim-filenames","120");
            req.addOption("-f","bv*+ba/b");req.addOption("-S", "res:"+res+",vcodec:h264,acodec:aac");
            req.addOption("--merge-output-format","mp4");req.addOption("--recode-video","mp4");
            req.addOption("-o",new File(folder,"%(title)s [%(id)s].%(ext)s").getAbsolutePath());
            YoutubeDL.getInstance().execute(req,id,(progress,eta,line)->{
                runOnUiThread(()->{if(isFinishing()||isDestroyed())return;
                    if(progress!=null&&progress>=0&&progress<=100){percent.setText(String.format(Locale.US,"%d%%",Math.min(99,Math.round(progress))));}
                    boolean merging=line!=null&&(line.contains("[Merger]")||line.contains("[VideoConvertor]")||line.contains("[Fixup"));
                    status.setText(merging?"Birleştiriliyor":"İndiriliyor");
                });return Unit.INSTANCE;
            });
            File[] files=folder.listFiles((dir,name)->name.toLowerCase(Locale.ROOT).endsWith(".mp4"));if(files==null||files.length==0||files[0].length()==0)throw new IOException("MP4 dosyası oluşturulamadı.");
            File f=files[0];if(!PublicVideoUrl.hasMp4Header(f))throw new IOException("Video dosyasının MP4 başlığı geçersiz; kayıt yapılmadı.");store(f);
            runOnUiThread(()->{percent.setText("100%");status.setText("Tamamlandı");detail.setVisibility(View.GONE);});
        }catch(Exception e){runOnUiThread(()->{percent.setText("0%");status.setText("Hata");detail.setVisibility(View.VISIBLE);detail.setText(userError(e));});}
        finally{File[] contents=folder.listFiles();if(contents!=null)for(File f:contents)f.delete();folder.delete();runOnUiThread(()->{busy=false;download.setEnabled(true);quality.setEnabled(true);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);});}
    }
    private Uri store(File f)throws IOException{
        ContentValues values=new ContentValues();values.put(MediaStore.Downloads.DISPLAY_NAME,f.getName());values.put(MediaStore.Downloads.MIME_TYPE,"video/mp4");values.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/Video-İndir");values.put(MediaStore.Downloads.IS_PENDING,1);
        Uri uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new IOException("Depolama kaydı oluşturulamadı.");
        try{try(InputStream is=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Kayıt açılamadı");byte[] buf=new byte[65536];int n;while((n=is.read(buf))!=-1)out.write(buf,0,n);}values.clear();values.put(MediaStore.Downloads.IS_PENDING,0);if(getContentResolver().update(uri,values,null,null)==0)throw new IOException("Kayıt tamamlanamadı");return uri;}
        catch(IOException|RuntimeException e){getContentResolver().delete(uri,null,null);throw e;}
    }
}
