package tr.olgun.videoindir;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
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
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private final int BLUE=0xff0284c7, BG=0xfff8fafc, INK=0xff172b40, MUTED=0xff64748b, LINE=0xffdce3eb;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final String[] LABELS={"En yüksek kaynak kalitesi","4K · 2160p","1440p","1080p · Full HD","720p · HD","480p","360p"};
    private static final String[] RES={"","2160","1440","1080","720","480","360"};
    private EditText input; private Spinner quality; private CheckBox consent; private Button download;
    private TextView status,percent,detail,result,institution; private ProgressBar bar;
    private boolean busy=false; private int taps=0; private long lastTap=0; private Uri saved;
    private static final Pattern VIDEO_ID=Pattern.compile("[A-Za-z0-9_-]{11}");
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
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(10),dp(12),dp(10),dp(12));header.setBackground(bg(Color.WHITE,LINE));root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        ImageView logo=new ImageView(this);logo.setImageResource(tr.olgun.videoindir.R.drawable.ic_app);header.addView(logo,new LinearLayout.LayoutParams(dp(38),dp(38)));
        LinearLayout title=vertical();LinearLayout.LayoutParams titleLP=new LinearLayout.LayoutParams(0,-2,1);titleLP.leftMargin=dp(9);header.addView(title,titleLP);
        title.addView(txt("Olgun Video",19,INK,true));title.addView(txt("Video İndirme Yöneticisi",11,MUTED,false));
        institution=txt(getPreferences(MODE_PRIVATE).getString("institution","OLGUN BAŞKANLIĞI"),10,BLUE,true);institution.setGravity(Gravity.RIGHT);institution.setMaxWidth(dp(115));header.addView(institution);
        institution.setOnClickListener(v->{long now=System.currentTimeMillis();taps=now-lastTap<1000?taps+1:1;lastTap=now;if(taps==5){taps=0;EditText e=new EditText(this);e.setText(institution.getText());new AlertDialog.Builder(this).setTitle("Kurum başlığı").setView(e).setPositiveButton("Kaydet",(d,w)->{String s=e.getText().toString().trim();if(!s.isEmpty()){s=s.substring(0,Math.min(70,s.length()));institution.setText(s);getPreferences(MODE_PRIVATE).edit().putString("institution",s).apply();}}).setNegativeButton("Vazgeç",null).show();}});
        View accent=new View(this);accent.setBackgroundColor(BLUE);root.addView(accent,new LinearLayout.LayoutParams(-1,dp(3)));
        add(root,txt("Yerel motor · Harici indirme sunucusu yok",12,MUTED,false),12);
        LinearLayout p=panel(root);p.addView(txt("Video indir",18,INK,true));add(p,txt("YouTube / Shorts bağlantısı",13,INK,true),15);
        input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);input.setTextSize(15);input.setHint("https://youtube.com/shorts/…");input.setPadding(dp(9),dp(9),dp(9),dp(9));input.setBackground(bg(Color.WHITE,LINE));
        LinearLayout urlRow=new LinearLayout(this);urlRow.setGravity(Gravity.CENTER_VERTICAL);urlRow.addView(input,new LinearLayout.LayoutParams(0,dp(48),1));Button paste=button("Yapıştır",false);urlRow.addView(paste);add(p,urlRow,7);
        paste.setOnClickListener(v->{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);ClipData c=cm.getPrimaryClip();if(c!=null&&c.getItemCount()>0)input.setText(c.getItemAt(0).coerceToText(this));});
        add(p,txt("Görüntü kalitesi · MP4",13,INK,true),13);
        quality=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,LABELS);quality.setAdapter(adapter);quality.setSelection(3);quality.setBackground(bg(0xfff8fafc,LINE));p.addView(quality,new LinearLayout.LayoutParams(-1,dp(48)));
        add(p,txt("Kaynakta bulunan en uygun kalite seçilir.",12,MUTED,false),4);
        consent=new CheckBox(this);consent.setText("Bu içeriği indirme hakkım veya iznim var.");consent.setTextColor(INK);consent.setTextSize(13);add(p,consent,8);
        download=button("Videoyu indir",true);add(p,download,9);download.setOnClickListener(v->start());
        LinearLayout q=panel(root);q.addView(txt("İndirme durumu",17,INK,true));percent=txt("—",28,BLUE,true);add(q,percent,12);
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgressTintList(ColorStateList.valueOf(BLUE));add(q,bar,8);status=txt("Hazır",15,INK,true);add(q,status,10);detail=txt("Ses ve video ayrı akışlarda indirilebilir. Yüzde yeniden başlayabilir.",12,MUTED,false);add(q,detail,5);
        LinearLayout o=panel(root);o.addView(txt("Kayıt konumu",17,INK,true));result=txt("Dosyalarım → İndirilenler → OlgunVideo",13,MUTED,false);add(o,result,8);
        Button open=button("Son videoyu aç",false);add(o,open,8);open.setOnClickListener(v->{if(saved==null){Toast.makeText(this,"Henüz tamamlanan video yok.",Toast.LENGTH_SHORT).show();return;}try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(saved,"video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){Toast.makeText(this,"Videoyu Dosyalarım ile açın.",Toast.LENGTH_SHORT).show();}});
        TextView footer=txt("Muhammed Yusuf OLGUN",11,MUTED,false);footer.setGravity(Gravity.CENTER);add(root,footer,18);
        acceptShare(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);acceptShare(i);}
    private void acceptShare(Intent i){if(i!=null&&Intent.ACTION_SEND.equals(i.getAction())&&i.getStringExtra(Intent.EXTRA_TEXT)!=null)input.setText(i.getStringExtra(Intent.EXTRA_TEXT));}
    private String normalize(String text){
        try{
            Uri u=Uri.parse(text.trim());String host=u.getHost(), id=null;List<String> path=u.getPathSegments();
            if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443)||host==null)return null;
            if(host.equalsIgnoreCase("youtu.be")&&path.size()==1)id=path.get(0);
            else if(Arrays.asList("youtube.com","www.youtube.com","m.youtube.com","music.youtube.com").contains(host.toLowerCase(Locale.ROOT))){
                if(path.size()==1&&path.get(0).equals("watch"))id=u.getQueryParameter("v");
                else if(path.size()==2&&Arrays.asList("shorts","live","embed").contains(path.get(0)))id=path.get(1);
            }
            return id!=null&&VIDEO_ID.matcher(id).matches()?"https://www.youtube.com/watch?v="+id:null;
        }catch(Exception e){return null;}
    }
    private void start(){
        if(busy)return;String url=normalize(input.getText().toString());
        if(url==null){input.setError("Geçerli HTTPS YouTube veya Shorts bağlantısı girin.");return;}
        if(!consent.isChecked()){consent.setError("İndirme iznini onaylayın.");return;}consent.setError(null);
        String res=RES[quality.getSelectedItemPosition()];busy=true;download.setEnabled(false);quality.setEnabled(false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        percent.setText("—");bar.setIndeterminate(true);status.setText("Yerel motor hazırlanıyor…");detail.setText("İlk çalıştırma biraz zaman alabilir.");
        worker.execute(()->runDownload(url,res));
    }
    private void runDownload(String url,String res){
        File folder=new File(getCacheDir(),"video-"+UUID.randomUUID());String id=UUID.randomUUID().toString();
        try{
            if(!folder.mkdirs())throw new IOException("Geçici klasör oluşturulamadı.");
            YoutubeDL.getInstance().init(getApplicationContext());FFmpeg.getInstance().init(getApplicationContext());
            YoutubeDLRequest req=new YoutubeDLRequest(url);
            req.addOption("--ignore-config");req.addOption("--no-playlist");req.addOption("--newline");req.addOption("--no-colors");
            req.addOption("--socket-timeout","25");req.addOption("--retries","3");req.addOption("--windows-filenames");req.addOption("--trim-filenames","120");
            req.addOption("-f","bv*+ba/b");req.addOption("-S", "res"+(res.isEmpty()?"":":"+res)+",vcodec:h264,acodec:aac");
            req.addOption("--merge-output-format","mp4");req.addOption("--recode-video","mp4");
            req.addOption("-o",new File(folder,"%(title)s [%(id)s].%(ext)s").getAbsolutePath());
            YoutubeDL.getInstance().execute(req,id,(progress,eta,line)->{
                runOnUiThread(()->{if(isFinishing()||isDestroyed())return;
                    if(progress!=null&&progress>=0&&progress<=100){bar.setIndeterminate(false);bar.setProgress(progress.intValue());percent.setText(String.format(Locale.US,"%.1f%%",progress));}
                    status.setText(line!=null&&(line.contains("[Merger]")||line.contains("[VideoConvertor]"))?"MP4 hazırlanıyor":"İndirme işlemi sürüyor");
                    if(line!=null&&!line.isEmpty())detail.setText(line.substring(0,Math.min(220,line.length())));
                });return Unit.INSTANCE;
            });
            File[] files=folder.listFiles((dir,name)->name.toLowerCase(Locale.ROOT).endsWith(".mp4"));if(files==null||files.length==0||files[0].length()==0)throw new IOException("MP4 dosyası oluşturulamadı.");
            File f=files[0];Uri output=store(f);
            runOnUiThread(()->{saved=output;bar.setIndeterminate(false);bar.setProgress(100);percent.setText("100%");status.setText("Tamamlandı");detail.setText("MP4 dosyası İndirilenler klasörüne kaydedildi.");result.setText("İndirilenler / OlgunVideo / "+f.getName());});
        }catch(Exception e){runOnUiThread(()->{bar.setIndeterminate(false);bar.setProgress(0);percent.setText("—");status.setText("İndirme tamamlanamadı");String msg=e.getMessage();detail.setText(msg==null?e.getClass().getSimpleName():msg.substring(0,Math.min(1500,msg.length())));});}
        finally{File[] contents=folder.listFiles();if(contents!=null)for(File f:contents)f.delete();folder.delete();runOnUiThread(()->{busy=false;download.setEnabled(true);quality.setEnabled(true);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);});}
    }
    private Uri store(File f)throws IOException{
        ContentValues values=new ContentValues();values.put(MediaStore.Downloads.DISPLAY_NAME,f.getName());values.put(MediaStore.Downloads.MIME_TYPE,"video/mp4");values.put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/OlgunVideo");values.put(MediaStore.Downloads.IS_PENDING,1);
        Uri uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new IOException("Depolama kaydı oluşturulamadı.");
        try{try(InputStream is=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Kayıt açılamadı");byte[] buf=new byte[65536];int n;while((n=is.read(buf))!=-1)out.write(buf,0,n);}values.clear();values.put(MediaStore.Downloads.IS_PENDING,0);if(getContentResolver().update(uri,values,null,null)==0)throw new IOException("Kayıt tamamlanamadı");return uri;}
        catch(IOException|RuntimeException e){getContentResolver().delete(uri,null,null);throw e;}
    }
}
