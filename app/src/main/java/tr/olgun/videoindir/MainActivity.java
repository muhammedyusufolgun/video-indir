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

public class MainActivity extends Activity {
    private final int BLUE=0xff0284c7, BG=0xfff8fafc, INK=0xff172b40, MUTED=0xff64748b, LINE=0xffdce3eb;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final String[] LABELS={"1080p","720p","480p"};
    private static final String[] RES={"1080","720","480"};
    private EditText input; private Spinner quality; private Button download;
    private TextView status,percent,detail;
    private boolean busy=false;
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
        acceptShare(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);acceptShare(i);}
    private void acceptShare(Intent i){if(i!=null&&Intent.ACTION_SEND.equals(i.getAction())&&i.getStringExtra(Intent.EXTRA_TEXT)!=null)input.setText(i.getStringExtra(Intent.EXTRA_TEXT));}
    private String normalize(String text){
        try{
            String value=text.trim();
            if(value.length()>8192)return null;
            URI u=new URI(value);
            String scheme=u.getScheme();
            if(scheme==null||(!scheme.equalsIgnoreCase("https")&&!scheme.equalsIgnoreCase("http"))
                ||u.getHost()==null||u.getHost().isEmpty()||u.getUserInfo()!=null)return null;
            if(u.getPort()!=-1&&(u.getPort()<1||u.getPort()>65535))return null;
            return u.toASCIIString();
        }catch(Exception e){return null;}
    }
    private void start(){
        if(busy)return;String url=normalize(input.getText().toString());
        if(url==null){input.setError("Geçerli bir HTTP veya HTTPS video bağlantısı girin.");return;}
        String res=RES[quality.getSelectedItemPosition()];busy=true;download.setEnabled(false);quality.setEnabled(false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        percent.setText("0%");status.setText("Hazırlanıyor");detail.setText("");detail.setVisibility(View.GONE);
        worker.execute(()->runDownload(url,res));
    }
    private void runDownload(String url,String res){
        File folder=new File(getCacheDir(),"video-"+UUID.randomUUID());String id=UUID.randomUUID().toString();
        try{
            if(!folder.mkdirs())throw new IOException("Geçici klasör oluşturulamadı.");
            YoutubeDL.getInstance().init(getApplicationContext());FFmpeg.getInstance().init(getApplicationContext());
            YoutubeDLRequest req=new YoutubeDLRequest(url);
            req.addOption("--ignore-config");req.addOption("--no-playlist");req.addOption("--playlist-end","1");req.addOption("--newline");req.addOption("--no-colors");
            req.addOption("--socket-timeout","25");req.addOption("--retries","3");req.addOption("--windows-filenames");req.addOption("--trim-filenames","120");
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
            File f=files[0];store(f);
            runOnUiThread(()->{percent.setText("100%");status.setText("Tamamlandı");detail.setVisibility(View.GONE);});
        }catch(Exception e){runOnUiThread(()->{percent.setText("0%");status.setText("Hata");detail.setVisibility(View.VISIBLE);String msg=e.getMessage();detail.setText(msg==null?e.getClass().getSimpleName():msg.substring(0,Math.min(1500,msg.length())));});}
        finally{File[] contents=folder.listFiles();if(contents!=null)for(File f:contents)f.delete();folder.delete();runOnUiThread(()->{busy=false;download.setEnabled(true);quality.setEnabled(true);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);});}
    }
    private Uri store(File f)throws IOException{
        ContentValues values=new ContentValues();values.put(MediaStore.Downloads.DISPLAY_NAME,f.getName());values.put(MediaStore.Downloads.MIME_TYPE,"video/mp4");values.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/OlgunVideo");values.put(MediaStore.Downloads.IS_PENDING,1);
        Uri uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new IOException("Depolama kaydı oluşturulamadı.");
        try{try(InputStream is=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Kayıt açılamadı");byte[] buf=new byte[65536];int n;while((n=is.read(buf))!=-1)out.write(buf,0,n);}values.clear();values.put(MediaStore.Downloads.IS_PENDING,0);if(getContentResolver().update(uri,values,null,null)==0)throw new IOException("Kayıt tamamlanamadı");return uri;}
        catch(IOException|RuntimeException e){getContentResolver().delete(uri,null,null);throw e;}
    }
}
