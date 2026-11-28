package org.sevamithra.offlinedemo;

import android.app.Activity;
import android.os.Bundle;
import android.os.Debug;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.net.Uri;
import android.view.View;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.Gravity;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.speech.tts.TextToSpeech;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.sentencepiece.Model;
import com.sentencepiece.Scoring;
import com.sentencepiece.SentencePieceAlgorithm;
import org.tensorflow.lite.Interpreter;
import org.json.*;
import java.io.*;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MainActivity extends Activity {
  static final int PICK=10;
  LinearLayout root;
  TextView status, fieldTitle;
  ProgressBar progress;
  PageView pageView;
  Button next, speak, captions, previous, change;
  Bitmap bitmap;
  ArrayList<Match> matches=new ArrayList<>();
  int cursor=0;
  TextToSpeech tts;
  JSONObject guide;
  JSONObject guidanceByLanguage;
  JSONObject uiStrings, fieldNames;
  String language="en";
  boolean ttsReady=false;
  volatile boolean busy=false;
  static volatile Model cachedTokenizer;
  final Object tokenizerLock=new Object();
  JSONObject log=new JSONObject();
  static class Match { String id,text,guidance; Rect box; double score,ms; }
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    root=new LinearLayout(this); root.setOrientation(1); setContentView(root);
    showLanguageScreen();
    try{guide=new JSONObject(new String(getAssets().open("guide.json").readAllBytes(),StandardCharsets.UTF_8)).getJSONObject("fields");guidanceByLanguage=new JSONObject(new String(getAssets().open("guidance_multilingual.json").readAllBytes(),StandardCharsets.UTF_8)).getJSONObject("fields");uiStrings=new JSONObject(new String(getAssets().open("ui_strings.json").readAllBytes(),StandardCharsets.UTF_8));fieldNames=new JSONObject(new String(getAssets().open("field_names.json").readAllBytes(),StandardCharsets.UTF_8));}catch(Exception e){android.util.Log.e("SevaMithra","Cannot load guide",e);}
    tts=new TextToSpeech(this,code->{ttsReady=code==TextToSpeech.SUCCESS;if(ttsReady)saveVoiceReport();});
  }
  void showLanguageScreen(){
    root.removeAllViews();
    TextView title=new TextView(this);title.setText("SevaMithra\nChoose your language / உங்கள் மொழியைத் தேர்ந்தெடுக்கவும்");title.setTextSize(23);title.setPadding(24,30,24,20);root.addView(title);
    String[][] options={{"en","English"},{"ta","தமிழ்"},{"hi","हिन्दी"},{"ml","മലയാളം"},{"kn","ಕನ್ನಡ"},{"te","తెలుగు"}};
    for(String[] option:options){Button b=new Button(this);b.setText(option[1]);b.setOnClickListener(v->{language=option[0];showAppScreen();});root.addView(b);}
  }
  String tr(String key){try{return uiStrings.getJSONObject(language).getString(key);}catch(Exception e){return key;}}
  String name(String id){try{return fieldNames.getJSONObject(id).getString(language);}catch(Exception e){return id.replace('_',' ');}}
  void message(String text){if(status!=null)status.setText(text);}
  void setBusy(boolean value){busy=value;if(progress!=null)progress.setVisibility(value?View.VISIBLE:View.GONE);if(next!=null)next.setEnabled(!value&&!matches.isEmpty());if(previous!=null)previous.setEnabled(!value&&!matches.isEmpty());if(speak!=null)speak.setEnabled(!value&&!matches.isEmpty());if(captions!=null)captions.setEnabled(!value&&!matches.isEmpty());}
  void showAppScreen(){
    root.removeAllViews();
    LinearLayout actions=new LinearLayout(this);actions.setOrientation(1);
    Button pick=new Button(this);pick.setText(tr("choose_photo"));pick.setOnClickListener(v->{if(busy)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});actions.addView(pick);
    LinearLayout samples=new LinearLayout(this);
    Button p1=new Button(this);p1.setText(tr("sample_1"));p1.setOnClickListener(v->loadAsset("pan-page-1.png"));samples.addView(p1,new LinearLayout.LayoutParams(0,-2,1));
    Button p2=new Button(this);p2.setText(tr("sample_2"));p2.setOnClickListener(v->loadAsset("pan-page-2.png"));samples.addView(p2,new LinearLayout.LayoutParams(0,-2,1));actions.addView(samples);root.addView(actions);
    LinearLayout processing=new LinearLayout(this);processing.setGravity(Gravity.CENTER_VERTICAL);progress=new ProgressBar(this);progress.setVisibility(View.GONE);processing.addView(progress,new LinearLayout.LayoutParams((int)(40*getResources().getDisplayMetrics().density),(int)(40*getResources().getDisplayMetrics().density)));status=new TextView(this);status.setTextSize(16);processing.addView(status);root.addView(processing);message(tr("ready"));
    fieldTitle=new TextView(this);fieldTitle.setTextSize(20);fieldTitle.setPadding(16,8,16,8);root.addView(fieldTitle);
    pageView=new PageView();root.addView(pageView,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout bottom=new LinearLayout(this);
    previous=new Button(this);previous.setText(tr("previous"));previous.setEnabled(false);previous.setOnClickListener(v->{if(matches.isEmpty())return;cursor=(cursor-1+matches.size())%matches.size();showMatch();});bottom.addView(previous,new LinearLayout.LayoutParams(0,-2,1));
    next=new Button(this);next.setText(tr("next"));next.setEnabled(false);next.setOnClickListener(v->{if(matches.isEmpty())return;cursor=(cursor+1)%matches.size();showMatch();});bottom.addView(next,new LinearLayout.LayoutParams(0,-2,1));root.addView(bottom);
    LinearLayout bottom2=new LinearLayout(this);
    speak=new Button(this);speak.setText(tr("listen"));speak.setEnabled(false);speak.setOnClickListener(v->speak());bottom2.addView(speak,new LinearLayout.LayoutParams(0,-2,1));
    captions=new Button(this);captions.setText(tr("captions"));captions.setEnabled(false);captions.setOnClickListener(v->showCaptions());bottom2.addView(captions,new LinearLayout.LayoutParams(0,-2,1));
    change=new Button(this);change.setText(tr("language"));change.setOnClickListener(v->{if(!busy)showLanguageScreen();});bottom2.addView(change,new LinearLayout.LayoutParams(0,-2,1));root.addView(bottom2);
    if(!matches.isEmpty()){for(Match m:matches)try{m.guidance=guidanceByLanguage.getJSONObject(m.id).getString(language);}catch(Exception ignored){}setBusy(false);message("");showMatch();}
  }
  @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==PICK&&result==RESULT_OK&&data!=null&&!busy)try{Bitmap nextBitmap=decodePhoto(data.getData());if(nextBitmap==null)throw new IOException("Unreadable image");replaceBitmap(nextBitmap);process("chosen-photo");}catch(Exception e){message(tr("error"));android.util.Log.e("SevaMithra","Photo load failed",e);}}
  Bitmap decodePhoto(Uri uri)throws IOException{BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,bounds);}int longest=Math.max(bounds.outWidth,bounds.outHeight);int sample=1;while(longest/sample>2400)sample*=2;BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=sample;try(InputStream in=getContentResolver().openInputStream(uri)){return BitmapFactory.decodeStream(in,null,options);}}
  void replaceBitmap(Bitmap nextBitmap){if(bitmap!=null&&bitmap!=nextBitmap&&!bitmap.isRecycled())bitmap.recycle();bitmap=nextBitmap;if(pageView!=null){pageView.zoom=1;pageView.panX=pageView.panY=0;pageView.invalidate();}}
  void loadAsset(String file){if(busy)return;try(InputStream in=getAssets().open(file)){replaceBitmap(BitmapFactory.decodeStream(in));process(file);}catch(Exception e){message(tr("error"));android.util.Log.e("SevaMithra","Sample load failed",e);}}
  void process(String source){
    if(busy||bitmap==null)return;matches.clear();cursor=0;fieldTitle.setText("");pageView.invalidate();setBusy(true);message(tr("working"));
    long begin=System.nanoTime();
    com.google.mlkit.vision.text.TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    recognizer.process(InputImage.fromBitmap(bitmap,0))
      .addOnSuccessListener(text->{recognizer.close();double ocrMs=(System.nanoTime()-begin)/1e6;new Thread(()->match(source,text,ocrMs)).start();})
      .addOnFailureListener(e->{recognizer.close();setBusy(false);message(tr("error"));saveError(e);});
  }
  void match(String source,Text text,double ocrMs){
    try{
      File tokenizerFile=new File(getFilesDir(),"sentencepiece.model");
      if(!tokenizerFile.exists())try(InputStream in=getAssets().open("sentencepiece.model");OutputStream out=new FileOutputStream(tokenizerFile)){in.transferTo(out);}
      Model tokenizer=cachedTokenizer;
      if(tokenizer==null)synchronized(tokenizerLock){tokenizer=cachedTokenizer;if(tokenizer==null){tokenizer=Model.parseFrom(tokenizerFile.toPath());cachedTokenizer=tokenizer;}}
      SentencePieceAlgorithm algorithm=new SentencePieceAlgorithm(true,Scoring.HIGHEST_SCORE);
      AssetFileDescriptor afd=getAssets().openFd("model.tflite");
      long initStart=System.nanoTime();
      try(FileInputStream stream=new FileInputStream(afd.getFileDescriptor());FileChannel channel=stream.getChannel()){
        MappedByteBuffer mmap=channel.map(FileChannel.MapMode.READ_ONLY,afd.getStartOffset(),afd.getLength());
        try(Interpreter model=new Interpreter(mmap,new Interpreter.Options().setNumThreads(4))){
          double initMs=(System.nanoTime()-initStart)/1e6;
          ArrayList<String> ids=new ArrayList<>();ArrayList<float[]> refs=new ArrayList<>();
          Iterator<String> keys=guide.keys();while(keys.hasNext()){
            String id=keys.next();ids.add(id);
            refs.add(embed(model,tokenizer,algorithm,"title: none | text: "+guideDescription(id)));
          }
          ArrayList<Match> found=new ArrayList<>();JSONArray logs=new JSONArray();int count=0;
          for(Text.TextBlock block:text.getTextBlocks())for(Text.Line line:block.getLines()){
            String value=line.getText();
            if(!candidate(value))continue;
            long start=System.nanoTime();
            float[] vector=embed(model,tokenizer,algorithm,"task: search result | query: "+value);
            double ms=(System.nanoTime()-start)/1e6;
            int best=-1;double score=-2;
            for(int i=0;i<refs.size();i++){double s=cos(vector,refs.get(i));if(s>score){score=s;best=i;}}
            Match m=new Match();m.id=ids.get(best);m.text=value;m.box=line.getBoundingBox();m.score=score;m.ms=ms;
            String modelTop=m.id;
            String normalized=value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ");
            if(normalized.contains("mother s name optional"))m.id="mother_name";
            if(normalized.contains("father s name mandatory"))m.id="father_name";
            m.guidance=guidanceByLanguage.getJSONObject(m.id).getString(language);found.add(m);
            JSONObject row=new JSONObject();row.put("modelTop",modelTop);row.put("field",m.id);row.put("aliasOverride",!modelTop.equals(m.id));row.put("cosine",score);row.put("ms",ms);logs.put(row);count++;
            if(count>=45)break;
          }
          found.sort(Comparator.comparingInt(m->m.box==null?Integer.MAX_VALUE:m.box.top));
          Debug.MemoryInfo mem=new Debug.MemoryInfo();Debug.getMemoryInfo(mem);
          log=new JSONObject();log.put("source",source);log.put("language",language);log.put("offlinePermission",true);log.put("ocrMs",ocrMs);log.put("ocrLines",countLines(text));log.put("modelInitMs",initMs);log.put("matchedCandidates",logs);log.put("sampledPssKb",mem.getTotalPss());log.put("status","ok");saveLog();
          runOnUiThread(()->{matches=found;setBusy(false);message(found.isEmpty()?tr("no_fields"):"");if(!found.isEmpty())showMatch();});
        }
      }finally{afd.close();}
    }catch(Throwable e){saveError(e);runOnUiThread(()->{setBusy(false);message(tr("error"));});}
  }
  int countLines(Text text){int n=0;for(Text.TextBlock b:text.getTextBlocks())n+=b.getLines().size();return n;}
  boolean candidate(String s){
    String v=s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ").trim();
    return v.contains("full name full expanded name to")
      || v.contains("abbreviations of the above name")
      || v.contains("have you ever been known")
      || v.contains("gender for individual")
      || v.contains("date of birth incorporation")
      || v.contains("father s name mandatory")
      || v.contains("mother s name optional")
      || v.equals("residence address")
      || v.equals("office address") || v.equals("ofice address")
      || v.contains("telephone number email id details")
      || v.contains("status of applicant")
      || v.contains("registration number for company")
      || v.contains("please mention your aadhaar number")
      || v.contains("name as per aadhaar letter")
      || v.equals("source of income")
      || v.contains("representative assessee ra")
      || v.contains("documents submitted as proof of");
  }
  String guideDescription(String id){switch(id){case "full_name":return "Full Name of applicant as per proof of identity";case "pan_card_name":return "Abbreviations of the above name as you would like it printed on PAN card";case "other_name":return "Have you ever been known by any other name";case "gender":return "Gender of applicant";case "date_of_birth":return "Date of Birth Incorporation Agreement Partnership or Trust Deed";case "father_name":return "Father name of applicant";case "mother_name":return "Mother name of applicant";case "residence_address":return "Residence Address of applicant";case "office_address":return "Office Address of applicant";case "contact":return "Telephone Number and Email ID details";case "applicant_status":return "Status of applicant";case "registration_number":return "Registration Number for company firms LLPs";case "aadhaar_number":return "Please mention your AADHAAR number if allotted";case "aadhaar_name":return "Name as per AADHAAR letter or card";case "income_source":return "Source of Income";case "representative_assessee":return "Representative Assessee";case "proof_documents":return "Documents submitted as Proof of Identity POI Proof of Address POA and Proof of Date of Birth POB";default:return id;}}
  float[] embed(Interpreter model,Model tokenizer,SentencePieceAlgorithm algorithm,String content){
    List<Integer> pieces=tokenizer.encodeNormalized(content,algorithm);
    int[][] input=new int[1][256];input[0][0]=2;int n=Math.min(pieces.size(),254);for(int i=0;i<n;i++)input[0][i+1]=pieces.get(i);input[0][n+1]=1;
    float[][] output=new float[1][768];model.run(input,output);return output[0];
  }
  double cos(float[] a,float[] b){double sum=0,aa=0,bb=0;for(int i=0;i<a.length;i++){sum+=a[i]*b[i];aa+=a[i]*a[i];bb+=b[i]*b[i];}return sum/Math.sqrt(aa*bb);}
  void showMatch(){if(matches.isEmpty())return;Match m=matches.get(cursor);fieldTitle.setText(name(m.id)+"  ·  "+(cursor+1)+"/"+matches.size());pageView.invalidate();}
  void showCaptions(){if(matches.isEmpty())return;Match m=matches.get(cursor);android.app.Dialog dialog=new android.app.Dialog(this);LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(28,28,28,32);GradientDrawable background=new GradientDrawable();background.setColor(0xFF18202B);background.setCornerRadii(new float[]{32,32,32,32,0,0,0,0});panel.setBackground(background);TextView heading=new TextView(this);heading.setText(name(m.id));heading.setTextColor(Color.WHITE);heading.setTextSize(22);panel.addView(heading);ScrollView scroll=new ScrollView(this);TextView lines=new TextView(this);lines.setText(m.guidance);lines.setTextColor(0xFFFFF5CC);lines.setTextSize(24);lines.setLineSpacing(12,1);lines.setPadding(0,24,0,24);scroll.addView(lines);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));Button close=new Button(this);close.setText(tr("close"));close.setOnClickListener(v->dialog.dismiss());panel.addView(close);dialog.setContentView(panel);android.view.Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawableResource(android.R.color.transparent);window.setLayout(-1,(int)(getResources().getDisplayMetrics().heightPixels*0.67));window.setGravity(Gravity.BOTTOM);}dialog.show();window=dialog.getWindow();if(window!=null){window.setLayout(-1,(int)(getResources().getDisplayMetrics().heightPixels*0.67));window.setGravity(Gravity.BOTTOM);}}
  void speak(){
    if(tts==null||!ttsReady||matches.isEmpty()){message(tr("voice_wait"));return;}
    android.speech.tts.Voice offline=null;
    Set<android.speech.tts.Voice> voices=tts.getVoices();
    if(voices!=null)for(android.speech.tts.Voice voice:voices)
      if(!voice.isNetworkConnectionRequired()&&voice.getLocale().getLanguage().equals(language)&&!voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)){offline=voice;break;}
    if(offline==null){message(tr("voice_missing"));return;}
    tts.setVoice(offline);
    String text=matches.get(cursor).guidance;
    tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"guidance-speak");
    message("");
  }
  void saveError(Throwable e){try{log.put("status","error");log.put("errorType",e.getClass().getSimpleName());saveLog();}catch(Exception ignored){}}
  void saveVoiceReport(){try{JSONObject report=new JSONObject();Set<android.speech.tts.Voice> voices=tts.getVoices();for(String lang:new String[]{"en","ta","hi","ml","kn","te"}){JSONArray installed=new JSONArray();if(voices!=null)for(android.speech.tts.Voice voice:voices)if(voice.getLocale().getLanguage().equals(lang)&&!voice.isNetworkConnectionRequired()&&!voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))installed.put(voice.getName());report.put(lang,installed);}try(FileOutputStream f=openFileOutput("offline-voices.json",MODE_PRIVATE)){f.write(report.toString(2).getBytes(StandardCharsets.UTF_8));}}catch(Exception ignored){}}
  void saveLog(){try(FileOutputStream f=openFileOutput("offline-run.json",MODE_PRIVATE)){f.write(log.toString(2).getBytes(StandardCharsets.UTF_8));}catch(Exception ignored){}}
  @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
  class PageView extends View {
    Paint paint=new Paint(3);ScaleGestureDetector detector;float zoom=1,panX=0,panY=0,lastX,lastY;
    PageView(){super(MainActivity.this);detector=new ScaleGestureDetector(MainActivity.this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(ScaleGestureDetector d){zoom=Math.max(1,Math.min(5,zoom*d.getScaleFactor()));invalidate();return true;}});}
    @Override public boolean onTouchEvent(MotionEvent e){detector.onTouchEvent(e);if(e.getActionMasked()==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();return true;}if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&e.getPointerCount()==1){panX+=e.getX()-lastX;panY+=e.getY()-lastY;lastX=e.getX();lastY=e.getY();invalidate();return true;}return true;}
    @Override protected void onDraw(Canvas c){super.onDraw(c);if(bitmap==null)return;float scale=Math.min((float)getWidth()/bitmap.getWidth(),(float)getHeight()/bitmap.getHeight());float dx=(getWidth()-bitmap.getWidth()*scale)/2,dy=(getHeight()-bitmap.getHeight()*scale)/2;c.save();c.translate(getWidth()/2f+panX,getHeight()/2f+panY);c.scale(zoom,zoom);c.translate(-getWidth()/2f,-getHeight()/2f);paint.setColor(Color.WHITE);c.drawBitmap(bitmap,null,new RectF(dx,dy,dx+bitmap.getWidth()*scale,dy+bitmap.getHeight()*scale),paint);Rect box=null;if(!matches.isEmpty())box=matches.get(cursor).box;if(box!=null){paint.setStyle(Paint.Style.FILL);paint.setColor(0xFFFFFF5A);paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY));c.drawRoundRect(dx+box.left*scale-3,dy+box.top*scale-2,dx+box.right*scale+3,dy+box.bottom*scale+2,5,5,paint);paint.setXfermode(null);}c.restore();if(box!=null){String label=name(matches.get(cursor).id);paint.setTextSize(16*getResources().getDisplayMetrics().scaledDensity);paint.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));float x=getWidth()/2f+panX+(dx+box.left*scale-getWidth()/2f)*zoom;float y=getHeight()/2f+panY+(dy+box.top*scale-getHeight()/2f)*zoom-12;float width=Math.min(getWidth()-20,paint.measureText(label)+24);x=Math.max(8,Math.min(getWidth()-width-8,x));y=Math.max(38,Math.min(getHeight()-8,y));paint.setColor(0xFFFFEB62);c.drawRoundRect(x,y-34,x+width,y+5,12,12,paint);paint.setColor(Color.BLACK);c.drawText(label,x+12,y-7,paint);}}
  }
}
