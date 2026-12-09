package org.sevamithra.offlinedemo;

import android.app.Activity;
import android.os.Bundle;
import android.os.Debug;
import android.os.ParcelFileDescriptor;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.view.View;
import android.view.TextureView;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.Gravity;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.widget.*;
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
import java.security.MessageDigest;
import java.util.*;

public class MainActivity extends Activity {
  static final int PICK=10,PICK_SUPPORT=11,SAVE_FILLED=12,CAMERA_PERMISSION=200;
  LinearLayout root;
  TextView status, fieldTitle;
  ProgressBar progress;
  PageView pageView;
  Button next, speak, captions, previous, change;
  Button pagePrevious,pageNext;
  TextView documentTitle;
  TextView guidanceText;
  Button pickButton;
  static final int FOREST=0xFF07543D, CREAM=0xFFFFFCF5, INK=0xFF132B24, SOFT=0xFFE9F3E8, YELLOW=0xFFFFEF9A;
  Bitmap bitmap;
  PdfRenderer pdfRenderer;
  ParcelFileDescriptor pdfDescriptor;
  int pageNumber=0,pageCount=1;
  FormCatalog catalog;
  FixedFormReference fixedReferences;
  FixedFormReference.Form fixedForm;
  int fixedPurpose=0;
  FormCatalog.Form activeForm;
  String sourceName="";
  ArrayList<Match> matches=new ArrayList<>();
  final Map<Integer,ArrayList<Match>> pageCache=new HashMap<>();
  int cursor=0;
  IndicVoiceEngine voiceEngine;
  JSONObject guide;
  JSONObject guidanceByLanguage;
  JSONObject fixedGuidanceByLanguage,tourStrings;
  JSONObject uiStrings, fieldNames;
  JSONObject officialText;
  DocumentRequirements documentRequirements;
  VerifiedFieldMapping verifiedFieldMapping;
  JSONObject documentUi;
  JSONObject localizedDocumentNames;
  JSONObject intakeUi;
  JSONObject fillUi;
  Form8Autofill form8Autofill;
  Form8Autofill.Answers form8Answers;
  Bitmap filledPreviewBitmap;
  int filledPreviewPage=0;
  PrivateDocumentCamera privateCamera;
  boolean cameraInterrupted=false;
  Bitmap documentBitmap;
  final ArrayList<Bitmap> documentReviewPages=new ArrayList<>();
  int documentReviewPageIndex=0,documentReviewNumberPage=0;
  volatile int supportScanGeneration=0;
  String expectedDocumentType="";
  static class SessionValue {
    final String value,sourceDocument;final int sourceLine;final boolean corrected;
    SessionValue(String value,String sourceDocument,int sourceLine,boolean corrected){this.value=value;this.sourceDocument=sourceDocument;this.sourceLine=sourceLine;this.corrected=corrected;}
  }
  final Map<String,Map<String,SessionValue>> confirmedDocuments=new HashMap<>();
  ConfirmedFieldMapper.Result confirmedFormValues(){
    String formId=fixedForm!=null?fixedForm.id:(activeForm!=null?activeForm.id:null);
    if(verifiedFieldMapping==null)return ConfirmedFieldMapper.map(java.util.Collections.emptyList(),java.util.Collections.emptyMap());
    Map<String,Map<String,ConfirmedFieldMapper.Value>> documents=new HashMap<>();
    for(Map.Entry<String,Map<String,SessionValue>> document:confirmedDocuments.entrySet()){
      Map<String,ConfirmedFieldMapper.Value> values=new HashMap<>();
      for(Map.Entry<String,SessionValue> entry:document.getValue().entrySet()){
        SessionValue v=entry.getValue();
        values.put(entry.getKey(),new ConfirmedFieldMapper.Value(v.value,v.sourceDocument,v.sourceLine,v.corrected));
      }
      documents.put(document.getKey(),values);
    }
    return ConfirmedFieldMapper.map(verifiedFieldMapping.forForm(formId),documents);
  }
  boolean checklistShown=false;
  String language="en";
  static final boolean ALLOW_DEMO_CAPTURE=true;
  boolean languageReturnToGuide=false;
  boolean homeVisible=false;
  volatile boolean busy=false;
  volatile long processingStartNs=0;
  double pdfLoadMs=0;
  static volatile Model cachedTokenizer;
  final Object tokenizerLock=new Object();
  JSONObject log=new JSONObject();
  static class Match { String id,text,guidance; Rect box; double score,ms; DynamicFormGuide.Field dynamicField; }
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    if(!ALLOW_DEMO_CAPTURE)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
    getWindow().setStatusBarColor(FOREST);getWindow().setNavigationBarColor(INK);
    root=new LinearLayout(this); root.setOrientation(1);root.setBackgroundColor(CREAM);setContentView(root);
    if(android.os.Build.VERSION.SDK_INT<31)showBrandedSplash();
    try{guide=new JSONObject(new String(getAssets().open("guide.json").readAllBytes(),StandardCharsets.UTF_8)).getJSONObject("fields");guidanceByLanguage=new JSONObject(new String(getAssets().open("active_guidance_multilingual.json").readAllBytes(),StandardCharsets.UTF_8)).getJSONObject("fields");fixedGuidanceByLanguage=new JSONObject(new String(getAssets().open("fixed_guidance_multilingual.json").readAllBytes(),StandardCharsets.UTF_8)).getJSONObject("fields");tourStrings=new JSONObject(new String(getAssets().open("tour_strings.json").readAllBytes(),StandardCharsets.UTF_8));uiStrings=new JSONObject(new String(getAssets().open("ui_strings.json").readAllBytes(),StandardCharsets.UTF_8));fieldNames=new JSONObject(new String(getAssets().open("field_names.json").readAllBytes(),StandardCharsets.UTF_8));officialText=new JSONObject(new String(getAssets().open("official_field_text.json").readAllBytes(),StandardCharsets.UTF_8));catalog=new FormCatalog(getAssets());fixedReferences=new FixedFormReference(getAssets());documentRequirements=new DocumentRequirements(getAssets());verifiedFieldMapping=new VerifiedFieldMapping(getAssets());documentUi=new JSONObject(new String(getAssets().open("document_ui.json").readAllBytes(),StandardCharsets.UTF_8));localizedDocumentNames=new JSONObject(new String(getAssets().open("document_names_localized.json").readAllBytes(),StandardCharsets.UTF_8));intakeUi=new JSONObject(new String(getAssets().open("document_intake_ui.json").readAllBytes(),StandardCharsets.UTF_8));form8Autofill=new Form8Autofill(getAssets());}catch(Exception e){android.util.Log.e("SevaMithra","Cannot load guide",e);}
    try{voiceEngine=new IndicVoiceEngine(this);}catch(Exception e){android.util.Log.e("SevaMithra","Cannot initialize offline voice",e);}
    try{fillUi=new JSONObject(new String(getAssets().open("form8_autofill_ui.json").readAllBytes(),StandardCharsets.UTF_8));}catch(Exception e){android.util.Log.e("SevaMithra","Cannot load fill labels",e);}
    language=getPreferences(MODE_PRIVATE).getString("language","");
    Runnable open=()->{root.setGravity(Gravity.TOP);if(language.isEmpty())showLanguageScreen();else selectLanguage(language);};
    if(android.os.Build.VERSION.SDK_INT<31)root.postDelayed(open,650);else open.run();
  }
  void showBrandedSplash(){
    root.removeAllViews();root.setGravity(Gravity.CENTER);root.setPadding(dp(36),dp(24),dp(36),dp(24));
    ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.app_logo);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setContentDescription("SevaMithra");root.addView(icon,new LinearLayout.LayoutParams(dp(220),dp(220)));
    TextView name=label("SevaMithra",30,FOREST,true);name.setGravity(Gravity.CENTER);root.addView(name,new LinearLayout.LayoutParams(-1,dp(72)));
  }
  void showLanguageScreen(){
    homeVisible=false;
    if(voiceEngine!=null)voiceEngine.stop();
    root.removeAllViews();root.setPadding(dp(20),dp(24),dp(20),dp(12));
    LinearLayout brandRow=new LinearLayout(this);brandRow.setGravity(Gravity.CENTER_VERTICAL);ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.app_logo);brandRow.addView(mark,new LinearLayout.LayoutParams(dp(48),dp(48)));TextView brand=label("SevaMithra",24,FOREST,true);brand.setPadding(dp(10),0,0,0);brandRow.addView(brand);root.addView(brandRow);
    TextView title=label(language.isEmpty()?"Choose your language\nஉங்கள் மொழியைத் தேர்ந்தெடுக்கவும்":tr("choose_language"),25,INK,true);
    title.setPadding(0,dp(28),0,dp(10));root.addView(title);
    if(language.isEmpty()){TextView hint=label("You can change this later / பின்னர் மாற்றலாம்",18,INK,false);root.addView(hint);}
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout list=new LinearLayout(this);list.setOrientation(1);list.setPadding(0,dp(18),0,0);scroll.addView(list);
    String[][] options={{"en","English"},{"ta","தமிழ்"},{"hi","हिन्दी"},{"ml","മലയാളം"},{"kn","ಕನ್ನಡ"},{"te","తెలుగు"}};
    for(String[] option:options){boolean ready=voiceEngine!=null&&(voiceEngine.isBundled(option[0])||voiceEngine.isInstalled(option[0]));Button button=button(option[1]+(ready?"  ✓":"  ↓ 35 MB"),false);LinearLayout.LayoutParams row=new LinearLayout.LayoutParams(-1,dp(64));row.bottomMargin=dp(10);list.addView(button,row);button.setContentDescription(option[1]);button.setOnClickListener(v->selectLanguage(option[0]));}
  }
  String voiceDownloadPrompt(String code){switch(code){case "ta":return "இந்த மொழியின் குரலை முதலில் ஒருமுறை பதிவிறக்க வேண்டும் (சுமார் 35 MB). தொடரவா?";case "hi":return "इस भाषा की आवाज़ एक बार डाउनलोड करनी होगी (लगभग 35 MB)। जारी रखें?";case "ml":return "ഈ ഭാഷയുടെ ശബ്ദം ഒരിക്കൽ ഡൗൺലോഡ് ചെയ്യണം (ഏകദേശം 35 MB). തുടരണോ?";case "kn":return "ಈ ಭಾಷೆಯ ಧ್ವನಿಯನ್ನು ಒಮ್ಮೆ ಡೌನ್‌ಲೋಡ್ ಮಾಡಬೇಕು (ಸುಮಾರು 35 MB). ಮುಂದುವರಿಸಬೇಕೆ?";case "te":return "ఈ భాష వాయిస్‌ను ఒక్కసారి డౌన్‌లోడ్ చేయాలి (సుమారు 35 MB). కొనసాగించాలా?";default:return "Download this language's voice once (about 35 MB)?";}}
  void selectLanguage(String selected){selectLanguage(selected,false);}
  void selectLanguage(String selected,boolean confirmed){
    final boolean backToGuide=languageReturnToGuide&&bitmap!=null&&!matches.isEmpty();
    if(voiceEngine==null){finishLanguageSelection(selected,backToGuide);return;}
    if(!confirmed&&!voiceEngine.isBundled(selected)&&!voiceEngine.isInstalled(selected)){
      new android.app.AlertDialog.Builder(this).setMessage(voiceDownloadPrompt(selected)).setNegativeButton(android.R.string.cancel,null).setNeutralButton(tourPhrase(selected,"continue_text"),(d,w)->finishLanguageSelection(selected,backToGuide)).setPositiveButton(android.R.string.ok,(d,w)->selectLanguage(selected,true)).show();return;
    }
    voiceEngine.stop();
    root.removeAllViews();root.setPadding(dp(24),dp(24),dp(24),dp(24));
    TextView title=label(tourPhrase(selected,"installing"),23,FOREST,true);root.addView(title);
    ProgressBar spinner=new ProgressBar(this);spinner.setIndeterminateTintList(ColorStateList.valueOf(FOREST));LinearLayout.LayoutParams spinParams=new LinearLayout.LayoutParams(dp(48),dp(48));spinParams.topMargin=dp(32);root.addView(spinner,spinParams);
    ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setProgressTintList(ColorStateList.valueOf(FOREST));bar.setMax(100);LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,dp(14));params.topMargin=dp(20);root.addView(bar,params);
    TextView detail=label(tourPhrase(selected,"private_note"),18,INK,false);detail.setPadding(0,dp(18),0,0);root.addView(detail);
    voiceEngine.prepare(selected,(message,percent)->runOnUiThread(()->{title.setText(tourPhrase(selected,"installing")+"  "+percent+"%");bar.setProgress(percent);}),
      (success,error)->runOnUiThread(()->{
        spinner.setVisibility(View.GONE);
        finishLanguageSelection(selected,backToGuide);
        if(!success)new android.app.AlertDialog.Builder(this).setTitle(tourPhrase(selected,"voice_unavailable")).setMessage(tourPhrase(selected,"voice_retry_note")).setPositiveButton(tr("close"),null).show();
      }));
  }
  String tourPhrase(String code,String key){try{return tourStrings.getJSONObject(code).getString(key);}catch(Exception e){return key.replace('_',' ');}}
  void finishLanguageSelection(String selected,boolean backToGuide){
    language=selected;getPreferences(MODE_PRIVATE).edit().putString("language",language).apply();
    // A picker result can arrive while voice setup from a recreated Activity is still running.
    // Keep the newly imported form on screen when that older setup finishes.
    if(bitmap!=null&&!homeVisible&&!backToGuide)return;
    if(backToGuide)showAppScreen();
    else if(!getPreferences(MODE_PRIVATE).getBoolean("tourSeen",false)&&tourStrings!=null)showTourScreen(0);
    else showHomeScreen();
  }
  void showTourScreen(int step){
    homeVisible=false;root.removeAllViews();root.setPadding(dp(22),dp(24),dp(22),dp(20));
    JSONObject text;JSONArray slides;
    try{text=tourStrings.getJSONObject(language);slides=text.getJSONArray("slides");}catch(Exception e){showHomeScreen();return;}
    if(step>=slides.length()){getPreferences(MODE_PRIVATE).edit().putBoolean("tourSeen",true).apply();showHomeScreen();return;}
    JSONObject slide;try{slide=slides.getJSONObject(step);}catch(Exception e){showHomeScreen();return;}
    TextView brand=label("SevaMithra",25,FOREST,true);root.addView(brand);
    TextView count=label(tourPhrase(language,"step")+" "+(step+1)+" / "+slides.length(),17,FOREST,true);count.setPadding(0,dp(26),0,dp(16));root.addView(count);
    LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setGravity(Gravity.CENTER);card.setPadding(dp(22),dp(28),dp(22),dp(28));card.setBackground(shape(SOFT,0));root.addView(card,new LinearLayout.LayoutParams(-1,0,1));
    ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.app_logo);card.addView(icon,new LinearLayout.LayoutParams(dp(104),dp(124)));
    TextView heading=label(slide.optString("title"),27,FOREST,true);heading.setGravity(Gravity.CENTER);heading.setPadding(0,dp(26),0,dp(8));card.addView(heading);
    TextView body=label(slide.optString("body"),20,INK,false);body.setGravity(Gravity.CENTER);body.setLineSpacing(dp(5),1);card.addView(body);
    LinearLayout buttons=new LinearLayout(this);buttons.setPadding(0,dp(22),0,0);root.addView(buttons);
    Button skip=button(tourPhrase(language,"skip"),false);buttons.addView(skip,new LinearLayout.LayoutParams(0,dp(64),1));skip.setOnClickListener(v->showTourScreen(slides.length()));
    Button advance=button(tourPhrase(language,step+1==slides.length()?"start":"next"),true);LinearLayout.LayoutParams nextParams=new LinearLayout.LayoutParams(0,dp(64),1);nextParams.leftMargin=dp(10);buttons.addView(advance,nextParams);advance.setOnClickListener(v->showTourScreen(step+1));
  }
  int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
  GradientDrawable shape(int fill,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(16));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
  TextView label(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(null,Typeface.BOLD);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
  Button button(String value,boolean primary){Button b=new Button(this);b.setAllCaps(false);b.setText(value);b.setTextSize(16);b.setTypeface(null,Typeface.BOLD);b.setTextColor(primary?Color.WHITE:FOREST);b.setBackground(shape(primary?FOREST:CREAM,primary?0:FOREST));b.setElevation(0);b.setStateListAnimator(null);b.setMinHeight(dp(56));b.setPadding(dp(8),dp(5),dp(8),dp(5));return b;}
  void pickForm(){if(busy)return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","application/pdf"});i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
  String languageName(){switch(language){case "ta":return "தமிழ்";case "hi":return "हिन्दी";case "ml":return "മലയാളം";case "kn":return "ಕನ್ನಡ";case "te":return "తెలుగు";default:return "English";}}
  String voiceCreditsLabel(){switch(language){case "ta":return "குரல் மாதிரி உரிமங்கள்";case "hi":return "आवाज़ मॉडल के लाइसेंस";case "ml":return "ശബ്ദ മോഡൽ ലൈസൻസുകൾ";case "kn":return "ಧ್ವನಿ ಮಾದರಿ ಪರವಾನಗಿಗಳು";case "te":return "వాయిస్ మోడల్ లైసెన్సులు";default:return "Voice model licences";}}
  void addHeader(boolean back){LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(18),dp(10),dp(18),dp(8));root.addView(bar);
    if(back){Button backButton=button("‹",false);backButton.setContentDescription(tr("back_home"));bar.addView(backButton,new LinearLayout.LayoutParams(dp(56),dp(56)));backButton.setOnClickListener(v->{if(!busy)showHomeScreen();});}
    ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.app_logo);mark.setContentDescription(null);bar.addView(mark,new LinearLayout.LayoutParams(dp(44),dp(44)));
    TextView brand=label("SevaMithra",22,FOREST,true);LinearLayout.LayoutParams brandParams=new LinearLayout.LayoutParams(0,dp(56),1);brandParams.leftMargin=dp(8);bar.addView(brand,brandParams);
    Button choose=button(languageName()+"  ▾",false);choose.setTextSize(16);bar.addView(choose,new LinearLayout.LayoutParams(-2,dp(56)));choose.setContentDescription(tr("language")+": "+languageName());choose.setOnClickListener(v->{if(!busy){languageReturnToGuide=bitmap!=null&&!matches.isEmpty();showLanguageScreen();}});
  }
  void showHomeScreen(){
    supportScanGeneration++;
    homeVisible=true;
    if(voiceEngine!=null)voiceEngine.stop();
    closePrivateCamera();cameraInterrupted=false;clearDocumentBitmap();clearFilledPreview();form8Answers=null;confirmedDocuments.clear();expectedDocumentType="";setSensitiveScreen(false);
    closePdf();if(bitmap!=null&&!bitmap.isRecycled())bitmap.recycle();bitmap=null;matches.clear();pageCache.clear();activeForm=null;fixedForm=null;fixedPurpose=0;pageNumber=0;pageCount=1;checklistShown=false;
    root.removeAllViews();root.setPadding(0,0,0,0);addHeader(false);
    LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setGravity(Gravity.CENTER);body.setPadding(dp(22),dp(16),dp(22),dp(22));root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
    ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.app_logo);icon.setPadding(dp(12),dp(12),dp(12),dp(12));icon.setBackground(shape(SOFT,0));icon.setContentDescription(null);body.addView(icon,new LinearLayout.LayoutParams(dp(150),dp(150)));
    TextView title=label(tr("home_title"),24,INK,true);title.setGravity(Gravity.CENTER);title.setPadding(0,dp(22),0,dp(8));body.addView(title);
    TextView hint=label(tr("home_hint"),18,INK,false);hint.setGravity(Gravity.CENTER);body.addView(hint);
    Button add=button(tr("add_form")+"  →",true);android.graphics.drawable.Drawable doc=getDrawable(R.drawable.ic_document).mutate();doc.setTint(Color.WHITE);doc.setBounds(0,0,dp(26),dp(26));add.setCompoundDrawables(doc,null,null,null);add.setCompoundDrawablePadding(dp(8));LinearLayout.LayoutParams action=new LinearLayout.LayoutParams(-1,dp(64));action.topMargin=dp(32);body.addView(add,action);add.setOnClickListener(v->pickForm());
    TextView credits=label(tr("about"),14,FOREST,false);credits.setGravity(Gravity.CENTER);credits.setPadding(0,dp(16),0,0);body.addView(credits);credits.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle(voiceCreditsLabel()).setMessage("Indic Tiny TTS acoustic models by Sulabh Katiyar — CC BY 4.0. Training data: Rasa by AI4Bharat — CC BY 4.0. Vocos vocoder by Charactr — MIT. ONNX Runtime by Microsoft — MIT. See the model licence files and SevaMithra README for attribution details.").setPositiveButton(tr("close"),null).show());
    TextView offline=label("◉  "+tr("offline_private"),16,FOREST,true);offline.setGravity(Gravity.CENTER);offline.setPadding(dp(12),dp(12),dp(12),dp(12));offline.setBackground(shape(SOFT,0));offline.setMinHeight(dp(72));root.addView(offline,new LinearLayout.LayoutParams(-1,-2));
    if(voiceEngine==null||!voiceEngine.isInstalled(language)){
      TextView missing=label("↓  "+tr("voice_missing"),16,FOREST,true);missing.setGravity(Gravity.CENTER);missing.setPadding(dp(12),dp(8),dp(12),dp(8));root.addView(missing,new LinearLayout.LayoutParams(-1,dp(56)));missing.setOnClickListener(v->{languageReturnToGuide=false;showLanguageScreen();});
    }
  }
  void showNoticeScreen(String reason){
    homeVisible=false;
    root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setGravity(Gravity.CENTER);content.setPadding(dp(24),dp(20),dp(24),dp(20));root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
    TextView icon=label("!",42,FOREST,true);icon.setGravity(Gravity.CENTER);icon.setBackground(shape(SOFT,0));content.addView(icon,new LinearLayout.LayoutParams(dp(100),dp(100)));
    TextView title=label(reason,24,INK,true);title.setGravity(Gravity.CENTER);title.setPadding(0,dp(24),0,dp(24));content.addView(title);
    Button retry=button(tr("try_another"),true);content.addView(retry,new LinearLayout.LayoutParams(-1,dp(64)));retry.setOnClickListener(v->pickForm());
  }
  void showCompletionScreen(){
    homeVisible=false;
    root.removeAllViews();root.setPadding(0,0,0,0);addHeader(false);
    LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setGravity(Gravity.CENTER);content.setPadding(dp(24),dp(20),dp(24),dp(20));root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
    ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.ic_check);icon.setPadding(dp(36),dp(36),dp(36),dp(36));icon.setBackground(shape(SOFT,0));icon.setContentDescription(null);content.addView(icon,new LinearLayout.LayoutParams(dp(150),dp(150)));
    TextView title=label(tr("complete_title"),27,INK,true);title.setGravity(Gravity.CENTER);title.setPadding(0,dp(24),0,dp(10));content.addView(title);
    TextView detail=label(tr("complete_hint"),19,INK,false);detail.setGravity(Gravity.CENTER);content.addView(detail);
    if(form8Autofill!=null&&form8Autofill.eligible(fixedForm,fixedPurpose)&&(language.equals("en")||language.equals("ta"))){
      Button fill=button(fillTr("fill_draft"),true);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,dp(64));fp.topMargin=dp(24);content.addView(fill,fp);fill.setOnClickListener(v->showForm8AutofillInput());
    }
    Button another=button(tr("add_form"),true);LinearLayout.LayoutParams action=new LinearLayout.LayoutParams(-1,dp(64));action.topMargin=dp(28);content.addView(another,action);another.setOnClickListener(v->pickForm());
    Button review=button(tr("review_again"),false);LinearLayout.LayoutParams reviewParams=new LinearLayout.LayoutParams(-1,dp(64));reviewParams.topMargin=dp(12);content.addView(review,reviewParams);review.setOnClickListener(v->{if(bitmap==null){showHomeScreen();return;}showAppScreen();if(pageCount>1)openPage(0);else{cursor=0;showMatch();}});
  }
  void clearFilledPreview(){if(filledPreviewBitmap!=null&&!filledPreviewBitmap.isRecycled())filledPreviewBitmap.recycle();filledPreviewBitmap=null;}
  String confirmedValue(String document,String key){Map<String,SessionValue> values=confirmedDocuments.get(document);SessionValue value=values==null?null:values.get(key);return value==null?"":value.value;}
  EditText fillInput(LinearLayout body,String key,String value,int inputType){
    TextView title=label(fillTr(key),17,FOREST,true);title.setPadding(0,dp(18),0,dp(4));body.addView(title);
    EditText input=new EditText(this);input.setTextSize(19);input.setSingleLine(true);input.setInputType(inputType);input.setSaveEnabled(false);input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);input.setText(value);
    body.addView(input,new LinearLayout.LayoutParams(-1,dp(58)));return input;
  }
  void showForm8AutofillInput(){
    if(form8Autofill==null||!form8Autofill.eligible(fixedForm,fixedPurpose))return;
    setSensitiveScreen(true);homeVisible=false;root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(18),dp(12),dp(18),dp(28));scroll.addView(body);
    body.addView(label(fillTr("title"),25,FOREST,true));TextView intro=label(fillTr("intro"),17,INK,false);intro.setPadding(0,dp(8),0,dp(8));body.addView(intro);
    if(form8Answers==null){
      form8Answers=new Form8Autofill.Answers();
      String voterName=confirmedValue(DocumentTextRules.VOTER,"full_name"),aadhaarName=confirmedValue(DocumentTextRules.AADHAAR,"full_name");
      if(voterName.isEmpty()||aadhaarName.isEmpty()||voterName.equalsIgnoreCase(aadhaarName))form8Answers.applicantName=voterName.isEmpty()?aadhaarName:voterName;
      form8Answers.epicNumber=confirmedValue(DocumentTextRules.VOTER,"epic_number");
      form8Answers.aadhaarNumber=confirmedValue(DocumentTextRules.AADHAAR,"aadhaar_number");
      form8Answers.date=java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy",Locale.ROOT));
    }
    String voterName=confirmedValue(DocumentTextRules.VOTER,"full_name"),aadhaarName=confirmedValue(DocumentTextRules.AADHAAR,"full_name");
    if(!voterName.isEmpty()&&!aadhaarName.isEmpty()&&!voterName.equalsIgnoreCase(aadhaarName)){
      TextView conflict=label(fillTr("conflict"),17,INK,false);conflict.setPadding(dp(12),dp(12),dp(12),dp(12));conflict.setBackground(shape(YELLOW,0));body.addView(conflict);
    }
    final int textType=android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
    EditText assemblyNumber=fillInput(body,"assembly_number",form8Answers.assemblyNumber,android.text.InputType.TYPE_CLASS_NUMBER);
    EditText assemblyName=fillInput(body,"assembly_name",form8Answers.assemblyName,textType);
    EditText applicantName=fillInput(body,"applicant_name",form8Answers.applicantName,textType);
    EditText epic=fillInput(body,"epic_number",form8Answers.epicNumber,textType);
    EditText aadhaar=fillInput(body,"aadhaar_number",form8Answers.aadhaarNumber,android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
    CheckBox noAadhaar=new CheckBox(this);noAadhaar.setText(fillTr("no_aadhaar"));noAadhaar.setTextColor(INK);noAadhaar.setTextSize(17);noAadhaar.setChecked(form8Answers.noAadhaar);aadhaar.setEnabled(!form8Answers.noAadhaar);body.addView(noAadhaar);
    noAadhaar.setOnCheckedChangeListener((button,checked)->aadhaar.setEnabled(!checked));
    EditText mobile=fillInput(body,"mobile_self",form8Answers.mobile,android.text.InputType.TYPE_CLASS_PHONE);
    EditText email=fillInput(body,"email_self",form8Answers.email,android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
    TextView reasonLabel=label(fillTr("reason"),17,FOREST,true);reasonLabel.setPadding(0,dp(18),0,dp(4));body.addView(reasonLabel);
    Spinner reason=new Spinner(this);String[] choices={fillTr("reason_lost"),fillTr("reason_destroyed"),fillTr("reason_mutilated")};ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,choices);reason.setAdapter(adapter);reason.setSelection(form8Answers.reason);body.addView(reason,new LinearLayout.LayoutParams(-1,dp(60)));
    EditText date=fillInput(body,"declaration_date",form8Answers.date,android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_DATE);
    EditText place=fillInput(body,"declaration_place",form8Answers.place,textType);
    Button review=button(fillTr("check_answers"),true);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(68));rp.topMargin=dp(24);body.addView(review,rp);
    review.setOnClickListener(v->{
      Form8Autofill.Answers a=new Form8Autofill.Answers();a.assemblyNumber=assemblyNumber.getText().toString().trim();a.assemblyName=assemblyName.getText().toString().trim();a.applicantName=applicantName.getText().toString().trim();a.epicNumber=epic.getText().toString().trim().toUpperCase(Locale.ROOT);a.noAadhaar=noAadhaar.isChecked();a.aadhaarNumber=a.noAadhaar?"":aadhaar.getText().toString().trim();a.mobile=mobile.getText().toString().trim();a.email=email.getText().toString().trim();a.reason=reason.getSelectedItemPosition();a.date=date.getText().toString().trim();a.place=place.getText().toString().trim();form8Answers=a;
      List<String> errors=form8Autofill.validateAnswers(a);
      if(a.noAadhaar&&confirmedDocuments.containsKey(DocumentTextRules.AADHAAR)&&!errors.contains("aadhaar_number"))errors.add("aadhaar_number");
      if(!errors.isEmpty()){
        Map<String,EditText> inputs=new HashMap<>();inputs.put("assembly_number",assemblyNumber);inputs.put("assembly_name",assemblyName);inputs.put("applicant_name",applicantName);inputs.put("epic_number",epic);inputs.put("aadhaar_number",aadhaar);inputs.put("mobile_self",mobile);inputs.put("email_self",email);inputs.put("declaration_date",date);inputs.put("declaration_place",place);
        EditText first=inputs.get(errors.get(0));if(first!=null){first.setError(fillTr("missing"));first.requestFocus();}else new android.app.AlertDialog.Builder(this).setMessage(fillTr("missing")).setPositiveButton(tr("close"),null).show();return;
      }
      showForm8FilledPreview(0);
    });
  }
  void showForm8FilledPreview(int page){
    if(form8Answers==null||form8Autofill==null||!form8Autofill.eligible(fixedForm,fixedPurpose)||pdfRenderer==null)return;
    Bitmap original=null;
    try{original=renderPdfPage(page);Bitmap ready=form8Autofill.preview(original,page+1,form8Answers);clearFilledPreview();filledPreviewBitmap=ready;filledPreviewPage=page;}
    catch(Exception error){new android.app.AlertDialog.Builder(this).setMessage(fillTr("missing")).setPositiveButton(tr("close"),null).show();return;}
    finally{if(original!=null&&!original.isRecycled())original.recycle();}
    setSensitiveScreen(true);root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    TextView title=label(fillTr("draft_title"),24,FOREST,true);title.setPadding(dp(18),dp(8),dp(18),dp(4));root.addView(title);
    android.widget.FrameLayout frame=new android.widget.FrameLayout(this);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,0,1);fp.setMargins(dp(10),0,dp(10),dp(8));root.addView(frame,fp);
    FilledPreviewView view=new FilledPreviewView();view.setBackground(shape(Color.WHITE,0xFFDCE7DE));frame.addView(view,new android.widget.FrameLayout.LayoutParams(-1,-1));
    Button prior=button("‹",false);prior.setContentDescription(tr("previous_page"));android.widget.FrameLayout.LayoutParams left=new android.widget.FrameLayout.LayoutParams(dp(48),dp(58),Gravity.START|Gravity.CENTER_VERTICAL);frame.addView(prior,left);prior.setEnabled(page>0);prior.setOnClickListener(v->showForm8FilledPreview(page-1));
    Button later=button("›",false);later.setContentDescription(tr("next_page"));android.widget.FrameLayout.LayoutParams right=new android.widget.FrameLayout.LayoutParams(dp(48),dp(58),Gravity.END|Gravity.CENTER_VERTICAL);frame.addView(later,right);later.setEnabled(page<1);later.setOnClickListener(v->showForm8FilledPreview(page+1));
    TextView count=label(fillTr("page")+" "+(page+1)+" / 2",16,FOREST,true);count.setGravity(Gravity.CENTER);root.addView(count);
    TextView note=label(fillTr("draft_note"),16,INK,false);note.setPadding(dp(18),dp(4),dp(18),dp(8));root.addView(note);
    LinearLayout actions=new LinearLayout(this);actions.setPadding(dp(12),0,dp(12),dp(12));root.addView(actions);
    Button edit=button(fillTr("edit"),false);actions.addView(edit,new LinearLayout.LayoutParams(0,dp(68),1));edit.setOnClickListener(v->showForm8AutofillInput());
    Button save=button(fillTr("save"),true);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,dp(68),1);sp.leftMargin=dp(8);actions.addView(save,sp);
    save.setOnClickListener(v->{Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("application/pdf");intent.putExtra(Intent.EXTRA_TITLE,"SevaMithra-Form8-draft.pdf");startActivityForResult(intent,SAVE_FILLED);});
  }
  final class FilledPreviewView extends View {
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final ScaleGestureDetector detector;
    float zoom=1,panX=0,panY=0,lastX,lastY;
    FilledPreviewView(){super(MainActivity.this);detector=new ScaleGestureDetector(MainActivity.this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(ScaleGestureDetector d){zoom=Math.max(1,Math.min(5,zoom*d.getScaleFactor()));invalidate();return true;}});}
    @Override public boolean onTouchEvent(MotionEvent e){detector.onTouchEvent(e);if(e.getActionMasked()==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();return true;}if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&e.getPointerCount()==1){panX+=e.getX()-lastX;panY+=e.getY()-lastY;lastX=e.getX();lastY=e.getY();invalidate();return true;}return true;}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(filledPreviewBitmap==null||filledPreviewBitmap.isRecycled())return;float scale=Math.min((float)getWidth()/filledPreviewBitmap.getWidth(),(float)getHeight()/filledPreviewBitmap.getHeight());float dx=(getWidth()-filledPreviewBitmap.getWidth()*scale)/2,dy=(getHeight()-filledPreviewBitmap.getHeight()*scale)/2;canvas.save();canvas.translate(getWidth()/2f+panX,getHeight()/2f+panY);canvas.scale(zoom,zoom);canvas.translate(-getWidth()/2f,-getHeight()/2f);canvas.drawBitmap(filledPreviewBitmap,null,new RectF(dx,dy,dx+filledPreviewBitmap.getWidth()*scale,dy+filledPreviewBitmap.getHeight()*scale),paint);canvas.restore();}
  }
  void saveFilledPdf(Uri uri){
    String authority=uri==null?"":uri.getAuthority();
    if(!("com.android.externalstorage.documents".equals(authority)||"com.android.providers.downloads.documents".equals(authority))){
      new android.app.AlertDialog.Builder(this).setMessage(fillTr("local_only")).setPositiveButton(tr("close"),null).show();return;
    }
    if(form8Answers==null||form8Autofill==null||!form8Autofill.eligible(fixedForm,fixedPurpose)||pdfRenderer==null){
      new android.app.AlertDialog.Builder(this).setMessage(fillTr("save_failed")).setPositiveButton(tr("close"),null).show();return;
    }
    Bitmap[] originals=new Bitmap[2];
    try{
      originals[0]=renderPdfPage(0);originals[1]=renderPdfPage(1);
      try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){
        if(out==null)throw new IOException("No output stream");form8Autofill.writePdf(originals,form8Answers,out);
      }
      new android.app.AlertDialog.Builder(this).setMessage(fillTr("saved")).setPositiveButton(tr("close"),null).show();
    }catch(Exception e){new android.app.AlertDialog.Builder(this).setMessage(fillTr("save_failed")).setPositiveButton(tr("close"),null).show();}
    finally{for(Bitmap item:originals)if(item!=null&&!item.isRecycled())item.recycle();}
  }
  String tr(String key){try{return uiStrings.getJSONObject(language).getString(key);}catch(Exception e){return key;}}
  String docTr(String key){try{return documentUi.getJSONObject(language).getString(key);}catch(Exception e){return key;}}
  String intakeTr(String key){try{return intakeUi.getJSONObject(language).getString(key);}catch(Exception e){return key;}}
  String fillTr(String key){try{return fillUi.getJSONObject(language).getString(key);}catch(Exception e){return key.replace('_',' ');}}
  void setSensitiveScreen(boolean sensitive){
    if(sensitive||!ALLOW_DEMO_CAPTURE)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
    else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
  }
  void closePrivateCamera(){if(privateCamera!=null){privateCamera.stop();privateCamera=null;}}
  void clearDocumentBitmap(){for(Bitmap page:documentReviewPages)if(page!=null&&!page.isRecycled())page.recycle();documentReviewPages.clear();if(documentBitmap!=null&&!documentBitmap.isRecycled())documentBitmap.recycle();documentBitmap=null;documentReviewPageIndex=0;documentReviewNumberPage=0;}
  String localizedDocName(String category,String id){try{return localizedDocumentNames.getJSONObject(category).getJSONObject(id).getString(language);}catch(Exception e){return id.replace('_',' ');}}
  String documentPurpose(){if(fixedPurpose==1)return "shift";if(fixedPurpose==2)return "correct";if(fixedPurpose==3)return "replace";if(fixedPurpose==4)return "disability";return "";}
  void maybeShowChecklist(){
    if(checklistShown||documentRequirements==null||documentUi==null)return;
    String id=fixedForm!=null?fixedForm.id:(activeForm!=null?activeForm.id:null);
    if(id==null)return;
    if((id.equals("eci-form-8-en-supplied")||id.equals("eci-form-8-en"))&&fixedPurpose==0)return;
    checklistShown=true;showDocumentChecklist(id);
  }
  void showDocumentChecklist(String formId){
    homeVisible=false;root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(18),dp(20),dp(18),dp(24));scroll.addView(body);
    TextView title=label(docTr("title"),27,FOREST,true);body.addView(title);
    TextView hint=label(docTr("hint"),18,INK,false);hint.setPadding(0,dp(12),0,dp(16));body.addView(hint);
    List<DocumentRequirements.Requirement> list=documentRequirements.forForm(formId,documentPurpose());
    if(list.isEmpty()){
      TextView unverified=label(docTr("unverified"),18,INK,false);unverified.setPadding(dp(16),dp(16),dp(16),dp(16));unverified.setBackground(shape(SOFT,0));body.addView(unverified);
    }else for(DocumentRequirements.Requirement item:list){
      LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(18),dp(14),dp(18),dp(14));card.setBackground(shape(Color.WHITE,0xFFDCE7DE));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);body.addView(card,p);
      String heading=localizedDocName("requirements",item.id);
      TextView name=label(heading,19,FOREST,true);card.addView(name);
      String state=item.kind.equals("any_one")?docTr("one"):item.kind.equals("conditional")?docTr("conditional"):item.kind.equals("information")?docTr("information"):docTr("required");
      TextView stateText=label(state,15,FOREST,false);card.addView(stateText);
      for(String option:item.options){TextView row=label("•  "+localizedDocName("documents",option),17,INK,false);row.setPadding(0,dp(6),0,0);card.addView(row);}
      if(item.id.equals("age_proof")||item.id.equals("residence_proof")){
        TextView other=label(docTr("other_route"),15,INK,false);other.setPadding(0,dp(8),0,0);card.addView(other);
      }
      Button listen=button("▶  "+tr("listen_short"),false);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.topMargin=dp(10);card.addView(listen,lp);
      listen.setOnClickListener(v->{
        if(voiceEngine==null||!voiceEngine.isInstalled(language))return;
        StringBuilder speech=new StringBuilder(heading).append(". ").append(state).append(". ");
        for(String option:item.options)speech.append(localizedDocName("documents",option)).append(". ");
        voiceEngine.speakDynamic(language,speech.toString(),(success,error)->{});
      });
    }
    Button manual=button(docTr("manual"),true);LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(66));mp.topMargin=dp(8);body.addView(manual,mp);manual.setOnClickListener(v->showAppScreen());
    Button assist=button(docTr("assist"),false);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(66));ap.topMargin=dp(12);body.addView(assist,ap);assist.setOnClickListener(v->{if(list.isEmpty())new android.app.AlertDialog.Builder(this).setMessage(docTr("assist_unavailable")).setPositiveButton(docTr("continue"),(d,w)->showAppScreen()).show();else showDocumentCollection();});
  }
  void showDocumentCollection(){
    closePrivateCamera();clearDocumentBitmap();setSensitiveScreen(false);homeVisible=false;
    root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(18),dp(20),dp(18),dp(24));scroll.addView(body);
    TextView title=label(docTr("title"),27,FOREST,true);body.addView(title);
    TextView note=label(intakeTr("review_only"),18,INK,false);note.setPadding(0,dp(10),0,dp(18));body.addView(note);
    String formId=fixedForm!=null?fixedForm.id:(activeForm!=null?activeForm.id:null);
    Set<String> options=new LinkedHashSet<>();if(documentRequirements!=null)for(DocumentRequirements.Requirement r:documentRequirements.forForm(formId,documentPurpose()))options.addAll(r.options);
    boolean supported=false;
    for(String type:new String[]{DocumentTextRules.AADHAAR,DocumentTextRules.PAN,DocumentTextRules.DL,DocumentTextRules.VOTER})if(options.contains(type)||(type.equals(DocumentTextRules.VOTER)&&options.contains("epic_number"))||
      (type.equals(DocumentTextRules.AADHAAR)&&form8Autofill!=null&&form8Autofill.eligible(fixedForm,fixedPurpose))){
      supported=true;String label=intakeTr(type.equals(DocumentTextRules.AADHAAR)?"add_aadhaar":type.equals(DocumentTextRules.PAN)?"add_pan":type.equals(DocumentTextRules.DL)?"add_dl":"add_voter");
      Button add=button(label,false);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(72));p.bottomMargin=dp(4);body.addView(add,p);add.setOnClickListener(v->showCaptureGuide(type));
      if(confirmedDocuments.containsKey(type)){boolean partial=!confirmedDocuments.get(type).containsKey(DocumentTextRules.numberKey(type));TextView confirmed=label("✓  "+intakeTr(partial?"partial_confirmed":"confirmed"),16,FOREST,false);LinearLayout.LayoutParams state=new LinearLayout.LayoutParams(-1,-2);state.bottomMargin=dp(12);body.addView(confirmed,state);}
    }
    if(!supported){TextView unavailable=label(intakeTr("not_available"),18,INK,false);body.addView(unavailable);}
    Button manual=button(intakeTr(confirmedDocuments.isEmpty()?"continue_without_document":"continue_guide"),true);LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(66));mp.topMargin=dp(20);body.addView(manual,mp);manual.setOnClickListener(v->showAppScreen());
  }
  void showCaptureGuide(String type){
    if(DocumentTextRules.numberKey(type).isEmpty()){showDocumentCollection();return;}
    expectedDocumentType=type;closePrivateCamera();clearDocumentBitmap();setSensitiveScreen(true);homeVisible=false;
    root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(18),dp(18),dp(18),dp(24));scroll.addView(body);
    TextView title=label(intakeTr("capture_title"),27,FOREST,true);body.addView(title);
    TextView instruction=label(intakeTr("capture_hint"),18,INK,false);instruction.setPadding(0,dp(10),0,dp(16));body.addView(instruction);
    LinearLayout sample=new LinearLayout(this);sample.setOrientation(1);sample.setPadding(dp(20),dp(20),dp(20),dp(20));sample.setBackground(shape(0xFFDBEAF4,0xFF9DB5C4));body.addView(sample,new LinearLayout.LayoutParams(-1,-2));
    TextView mark=label(intakeTr("sample"),14,INK,true);mark.setGravity(Gravity.CENTER);sample.addView(mark);
    TextView doc=label(localizedDocName("documents",type),22,INK,true);doc.setPadding(0,dp(16),0,dp(12));sample.addView(doc);
    TextView sampleName=label("SAMPLE NAME",17,INK,false);sample.addView(sampleName);
    TextView number=label(type.equals(DocumentTextRules.AADHAAR)?"XXXX XXXX XXXX":type.equals(DocumentTextRules.PAN)?"XXXXX0000X":type.equals(DocumentTextRules.DL)?"TN00 0000 0000000":"ABC0000000",22,INK,true);number.setGravity(Gravity.CENTER);number.setPadding(dp(12),dp(12),dp(12),dp(12));number.setBackground(shape(0xFFF5FAFF,0xFFC62828));LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(18);sample.addView(number,np);
    Button listen=button("▶  "+tr("listen_short"),false);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(58));lp.topMargin=dp(14);body.addView(listen,lp);listen.setOnClickListener(v->{if(voiceEngine!=null&&voiceEngine.isInstalled(language))voiceEngine.speakDynamic(language,intakeTr("capture_hint"),(success,error)->{});});
    Button cameraButton=button(intakeTr("take_photo"),true);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(68));cp.topMargin=dp(22);body.addView(cameraButton,cp);cameraButton.setOnClickListener(v->{if(checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.CAMERA},CAMERA_PERMISSION);else showPrivateCameraScreen();});
    Button choose=button(intakeTr("choose_image"),false);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(68));ip.topMargin=dp(12);body.addView(choose,ip);choose.setOnClickListener(v->{Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("*/*");intent.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","application/pdf"});intent.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(intent,PICK_SUPPORT);});
  }
  @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
    super.onRequestPermissionsResult(requestCode,permissions,grantResults);
    if(requestCode==CAMERA_PERMISSION){if(grantResults.length>0&&grantResults[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)showPrivateCameraScreen();else new android.app.AlertDialog.Builder(this).setMessage(intakeTr("not_available")).setPositiveButton(tr("close"),null).show();}
  }
  void showPrivateCameraScreen(){
    cameraInterrupted=false;setSensitiveScreen(true);root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    TextView title=label(intakeTr("capture_hint"),19,FOREST,true);title.setPadding(dp(18),dp(10),dp(18),dp(10));root.addView(title);
    TextureView preview=new TextureView(this);root.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
    Button shutter=button(intakeTr("take_photo"),true);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(76));sp.setMargins(dp(18),dp(12),dp(18),dp(18));root.addView(shutter,sp);
    privateCamera=new PrivateDocumentCamera(this,new PrivateDocumentCamera.Callback(){
      public void captured(byte[] jpeg){runOnUiThread(()->{if(cameraInterrupted||isFinishing()){Arrays.fill(jpeg,(byte)0);return;}try{BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(jpeg,0,jpeg.length,bounds);int sample=1;while(Math.max(bounds.outWidth,bounds.outHeight)/sample>2400)sample*=2;BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=sample;options.inPreferredConfig=Bitmap.Config.RGB_565;Bitmap image=BitmapFactory.decodeByteArray(jpeg,0,jpeg.length,options);Arrays.fill(jpeg,(byte)0);closePrivateCamera();clearDocumentBitmap();documentBitmap=image;processSupportingDocument();}catch(Exception e){Arrays.fill(jpeg,(byte)0);closePrivateCamera();showCaptureGuide(expectedDocumentType);}});}
      public void failed(String reason){runOnUiThread(()->{closePrivateCamera();showCaptureGuide(expectedDocumentType);new android.app.AlertDialog.Builder(MainActivity.this).setMessage(intakeTr("unreadable")).setPositiveButton(tr("close"),null).show();});}
    });
    privateCamera.start(preview);shutter.setOnClickListener(v->{shutter.setEnabled(false);if(privateCamera!=null)privateCamera.takePhoto();});
  }
  void processSupportingDocument(){
    if(documentBitmap==null){showCaptureGuide(expectedDocumentType);return;}
    int token=++supportScanGeneration;
    ArrayList<Bitmap> pages=new ArrayList<>();pages.add(documentBitmap);
    showSupportProgress();scanSupportPages(pages,token);
  }
  void showSupportProgress(){
    setSensitiveScreen(true);root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    ProgressBar spinner=new ProgressBar(this);spinner.setIndeterminateTintList(ColorStateList.valueOf(FOREST));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(dp(56),dp(56));pp.gravity=Gravity.CENTER;pp.topMargin=dp(72);root.addView(spinner,pp);
    TextView reading=label(intakeTr("reading"),20,INK,true);reading.setGravity(Gravity.CENTER);root.addView(reading);
  }
  void recycleSupportPages(List<Bitmap> pages){for(Bitmap image:pages)if(image!=null&&!image.isRecycled()&&image!=documentBitmap)image.recycle();}
  void scanSupportPages(List<Bitmap> pages,int token){
    if(pages.isEmpty()||token!=supportScanGeneration){recycleSupportPages(pages);return;}
    com.google.mlkit.vision.text.TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    scanSupportPage(recognizer,pages,0,new ArrayList<>(),new ArrayList<>(),new ArrayList<>(),token);
  }
  void scanSupportPage(com.google.mlkit.vision.text.TextRecognizer recognizer,List<Bitmap> pages,int index,
                       ArrayList<String> lines,ArrayList<Rect> boxes,ArrayList<Integer> pageOfLine,int token){
    if(token!=supportScanGeneration){recognizer.close();recycleSupportPages(pages);return;}
    recognizer.process(InputImage.fromBitmap(pages.get(index),0)).addOnSuccessListener(text->{
      if(token!=supportScanGeneration){recognizer.close();recycleSupportPages(pages);return;}
      for(Text.TextBlock block:text.getTextBlocks())for(Text.Line line:block.getLines()){
        lines.add(line.getText());boxes.add(line.getBoundingBox());pageOfLine.add(index);
      }
      if(index+1<pages.size()){scanSupportPage(recognizer,pages,index+1,lines,boxes,pageOfLine,token);return;}
      recognizer.close();
      ArrayList<DocumentTextRules.LocatedLine> located=new ArrayList<>();
      for(int lineIndex=0;lineIndex<lines.size();lineIndex++){
        Rect box=boxes.get(lineIndex);
        located.add(new DocumentTextRules.LocatedLine(lines.get(lineIndex),box==null?0:box.left,box==null?0:box.top,
          box==null?0:box.right,box==null?0:box.bottom,pageOfLine.get(lineIndex)));
      }
      DocumentTextRules.Result result=DocumentTextRules.analyzeLocated(expectedDocumentType,located);
      if(result.status.equals("wrong_type_or_unreadable")||result.status.equals("unreadable")||result.status.equals("unsupported_type")){
        String warning=result.status.equals("wrong_type_or_unreadable")?intakeTr("wrong_type"):intakeTr("unreadable");recycleSupportPages(pages);showCaptureGuide(expectedDocumentType);new android.app.AlertDialog.Builder(this).setMessage(warning).setPositiveButton(tr("close"),null).show();
      }else{
        DocumentTextRules.Candidate candidate=result.values.get(DocumentTextRules.numberKey(expectedDocumentType));
        if(candidate==null)candidate=result.values.get("date_of_birth");
        int selected=candidate!=null&&candidate.line<pageOfLine.size()?pageOfLine.get(candidate.line):0;
        documentReviewPages.clear();documentReviewPages.addAll(pages);
        documentReviewPageIndex=selected;documentReviewNumberPage=candidate!=null&&candidate.field.equals(DocumentTextRules.numberKey(expectedDocumentType))?selected:-1;
        documentBitmap=pages.get(selected);
        showDocumentReview(result,boxes);
      }
    }).addOnFailureListener(error->{recognizer.close();recycleSupportPages(pages);if(token==supportScanGeneration){showCaptureGuide(expectedDocumentType);new android.app.AlertDialog.Builder(this).setMessage(intakeTr("unreadable")).setPositiveButton(tr("close"),null).show();}});
  }
  void showDocumentReview(DocumentTextRules.Result result,List<Rect> boxes){
    setSensitiveScreen(true);root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(18),dp(18),dp(18),dp(24));scroll.addView(body);
    TextView title=label(intakeTr("check_details"),27,FOREST,true);body.addView(title);
    TextView hint=label(intakeTr("check_hint"),18,INK,false);hint.setPadding(0,dp(8),0,dp(12));body.addView(hint);
    String numberKey=DocumentTextRules.numberKey(expectedDocumentType);
    DocumentTextRules.Candidate numberCandidate=result.values.get(numberKey);
    Rect numberBox=numberCandidate!=null&&numberCandidate.line<boxes.size()?boxes.get(numberCandidate.line):null;
    DocumentImagePreview image=new DocumentImagePreview(numberBox);body.addView(image,new LinearLayout.LayoutParams(-1,dp(205)));
    if(documentReviewPages.size()>1){
      LinearLayout pages=new LinearLayout(this);pages.setGravity(Gravity.CENTER_VERTICAL);body.addView(pages,new LinearLayout.LayoutParams(-1,dp(64)));
      Button prior=button("‹",false);prior.setContentDescription(tr("previous_page"));pages.addView(prior,new LinearLayout.LayoutParams(dp(64),dp(56)));
      TextView count=label("",16,FOREST,true);count.setGravity(Gravity.CENTER);pages.addView(count,new LinearLayout.LayoutParams(0,dp(56),1));
      Button later=button("›",false);later.setContentDescription(tr("next_page"));pages.addView(later,new LinearLayout.LayoutParams(dp(64),dp(56)));
      Runnable update=()->{count.setText(tr("page")+" "+(documentReviewPageIndex+1)+" / "+documentReviewPages.size());prior.setEnabled(documentReviewPageIndex>0);later.setEnabled(documentReviewPageIndex+1<documentReviewPages.size());documentBitmap=documentReviewPages.get(documentReviewPageIndex);image.source=documentReviewPageIndex==documentReviewNumberPage?numberBox:null;image.invalidate();};
      prior.setOnClickListener(v->{documentReviewPageIndex--;update.run();});later.setOnClickListener(v->{documentReviewPageIndex++;update.run();});update.run();
    }
    Button original=button(intakeTr("view_original"),false);LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(-1,dp(56));op.topMargin=dp(8);body.addView(original,op);
    original.setOnClickListener(v->{android.app.Dialog dialog=new android.app.Dialog(this);DocumentImagePreview large=new DocumentImagePreview(image.source);dialog.setContentView(large);dialog.show();android.view.Window w=dialog.getWindow();if(w!=null)w.setLayout(-1,(int)(getResources().getDisplayMetrics().heightPixels*0.72));});
    if(!result.status.equals("needs_user_review")){
      String warningKey=result.status.equals("type_unverified")?"type_unverified":result.status.equals("ambiguous_numbers")?"ambiguous_numbers":result.status.equals("number_masked")?"number_masked":"number_missing";
      TextView warning=label(intakeTr(warningKey),17,INK,false);warning.setPadding(0,dp(14),0,dp(8));body.addView(warning);
    }
    TextView numberLabel=label(intakeTr(numberKey),17,FOREST,true);numberLabel.setPadding(0,dp(16),0,dp(6));body.addView(numberLabel);
    EditText numberInput=new EditText(this);numberInput.setSingleLine(true);numberInput.setTextSize(20);numberInput.setSaveEnabled(false);numberInput.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
    numberInput.setInputType(expectedDocumentType.equals(DocumentTextRules.AADHAAR)?android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD:android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
    numberInput.setText(numberCandidate==null?"":numberCandidate.value);body.addView(numberInput,new LinearLayout.LayoutParams(-1,dp(62)));
    Button toggle=button(intakeTr("show"),false);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,dp(54));tp.topMargin=dp(6);body.addView(toggle,tp);
    toggle.setOnClickListener(v->{boolean hidden=numberInput.getTransformationMethod()!=null;numberInput.setTransformationMethod(hidden?null:new android.text.method.PasswordTransformationMethod());toggle.setText(intakeTr(hidden?"hide":"show"));});
    TextView dobLabel=label(intakeTr("date_of_birth"),17,FOREST,true);dobLabel.setPadding(0,dp(18),0,dp(6));body.addView(dobLabel);
    EditText dobInput=new EditText(this);dobInput.setSingleLine(true);dobInput.setTextSize(20);dobInput.setSaveEnabled(false);dobInput.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);dobInput.setInputType(android.text.InputType.TYPE_CLASS_DATETIME|android.text.InputType.TYPE_DATETIME_VARIATION_DATE);
    DocumentTextRules.Candidate dobCandidate=result.values.get("date_of_birth");dobInput.setText(dobCandidate==null?"":dobCandidate.value);body.addView(dobInput,new LinearLayout.LayoutParams(-1,dp(62)));
    TextView nameLabel=label(intakeTr("full_name"),17,FOREST,true);nameLabel.setPadding(0,dp(18),0,dp(6));body.addView(nameLabel);
    EditText nameInput=new EditText(this);nameInput.setSingleLine(true);nameInput.setTextSize(20);nameInput.setSaveEnabled(false);nameInput.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);nameInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    DocumentTextRules.Candidate nameCandidate=result.values.get("full_name");nameInput.setText(nameCandidate==null?"":nameCandidate.value);body.addView(nameInput,new LinearLayout.LayoutParams(-1,dp(62)));
    android.widget.CheckBox typeCheck=null;
    if(result.status.equals("type_unverified")){typeCheck=new android.widget.CheckBox(this);typeCheck.setText(intakeTr("unverified_confirm"));typeCheck.setTextColor(INK);typeCheck.setTextSize(17);body.addView(typeCheck);}
    final android.widget.CheckBox requiredTypeCheck=typeCheck;
    Button confirm=button(intakeTr("confirm"),true);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(66));cp.topMargin=dp(22);body.addView(confirm,cp);
    confirm.setOnClickListener(v->{
      String number=numberInput.getText().toString().trim().toUpperCase(Locale.ROOT).replace(" ","");
      if(!number.isEmpty()&&!DocumentTextRules.validNumber(expectedDocumentType,number)){numberInput.setError(intakeTr("number_format"));return;}
      if(requiredTypeCheck!=null&&!requiredTypeCheck.isChecked()){requiredTypeCheck.setError(intakeTr("unverified_confirm"));return;}
      String dob=dobInput.getText().toString().trim();if(!dob.isEmpty()&&!DocumentTextRules.validDateOfBirth(dob)){dobInput.setError(intakeTr("invalid"));return;}
      String personName=nameInput.getText().toString().trim();if(!personName.isEmpty()&&(personName.length()>60||!personName.matches("[\\p{L} .'-]+"))){nameInput.setError(intakeTr("invalid"));return;}
      if(number.isEmpty()&&dob.isEmpty()&&personName.isEmpty()){numberInput.setError(intakeTr("number_missing"));return;}
      Map<String,SessionValue> saved=new HashMap<>();if(!number.isEmpty())saved.put(numberKey,new SessionValue(number,expectedDocumentType,numberCandidate==null?-1:numberCandidate.line,numberCandidate==null||!number.equals(numberCandidate.value)));
      if(!dob.isEmpty())saved.put("date_of_birth",new SessionValue(dob,expectedDocumentType,dobCandidate==null?-1:dobCandidate.line,dobCandidate==null||!dob.equals(dobCandidate.value)));
      if(!personName.isEmpty())saved.put("full_name",new SessionValue(personName,expectedDocumentType,nameCandidate==null?-1:nameCandidate.line,nameCandidate==null||!personName.equals(nameCandidate.value)));
      confirmedDocuments.put(expectedDocumentType,saved);clearDocumentBitmap();setSensitiveScreen(false);showDocumentCollection();
      if(!confirmedFormValues().conflicts.isEmpty())new android.app.AlertDialog.Builder(this)
        .setMessage(intakeTr("conflicting_details")).setPositiveButton(tr("close"),null).show();
    });
    Button recapture=button(intakeTr("try_again"),false);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(62));rp.topMargin=dp(12);body.addView(recapture,rp);recapture.setOnClickListener(v->showCaptureGuide(expectedDocumentType));
  }
  final class DocumentImagePreview extends View {
    Rect source;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    DocumentImagePreview(Rect source){super(MainActivity.this);this.source=source;setBackground(shape(Color.WHITE,0xFFDCE7DE));}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(documentBitmap==null||documentBitmap.isRecycled())return;
      float scale=Math.min((float)getWidth()/documentBitmap.getWidth(),(float)getHeight()/documentBitmap.getHeight());
      float left=(getWidth()-documentBitmap.getWidth()*scale)/2f,top=(getHeight()-documentBitmap.getHeight()*scale)/2f;
      paint.setColor(Color.WHITE);paint.setStyle(Paint.Style.FILL);
      canvas.drawBitmap(documentBitmap,null,new RectF(left,top,left+documentBitmap.getWidth()*scale,top+documentBitmap.getHeight()*scale),paint);
      if(source!=null){paint.setStyle(Paint.Style.FILL);paint.setColor(0xFFFFFF5A);paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY));
        canvas.drawRoundRect(new RectF(left+source.left*scale,top+source.top*scale,left+source.right*scale,top+source.bottom*scale),dp(4),dp(4),paint);paint.setXfermode(null);}
    }
  }
  String name(String id){if(fixedForm!=null&&fixedForm.byId.containsKey(id))return fixedForm.byId.get(id).title(language);try{return fieldNames.getJSONObject(id).getString(language);}catch(Exception ignored){}try{String type=officialText.getJSONObject("fields").getJSONObject(id).getString("type");return officialText.getJSONObject("types").getJSONObject(type).getString(language);}catch(Exception e){return id.replace('_',' ');}}
  String matchName(Match m){return m.dynamicField==null?name(m.id):DynamicFormGuide.title(m.dynamicField,language);}
  String matchGuidance(Match m){return m.dynamicField==null?guidance(m.id):DynamicFormGuide.guidance(m.dynamicField,language);}
  String guidance(String id){
    String contextual=contextualGuidance(id);if(contextual!=null)return contextual;
    if(fixedForm!=null&&fixedForm.byId.containsKey(id)){if(language.equals("ta"))return fixedForm.byId.get(id).tamil.replace("**","");try{return fixedGuidanceByLanguage.getJSONObject(id).getString(language).replace("**","");}catch(Exception ignored){return guidanceUnavailable();}}
    try{if(language.equals("en"))return officialText.getJSONObject("fields").getJSONObject(id).getString("en");return guidanceByLanguage.getJSONObject(id).getString(language);}catch(Exception ignored){}return guidanceUnavailable();
  }
  String contextualGuidance(String id){
    if(fixedForm==null||!fixedForm.id.equals("eci-form-6-en-supplied")||!(language.equals("ta")||language.equals("en")))return null;
    ConfirmedFieldMapper.Value confirmed=confirmedFormValues().ready.get(id);
    if(confirmed==null)return null;
    String document=localizedDocName("documents",confirmed.sourceDocument);
    String tamilDocument=confirmed.sourceDocument.equals(DocumentTextRules.AADHAAR)?"ஆதார் அட்டையில":confirmed.sourceDocument.equals(DocumentTextRules.PAN)?"பான் அட்டையில":"ஓட்டுநர் உரிமத்தில";
    if(id.equals("eci-form-6-en-12"))return language.equals("ta")?
      "நீங்க சரிபார்த்த ஆதார் எண்ணை, ஆதார் எண் கேட்கும் இடத்தில் பார்த்து அப்படியே எழுதுங்க. பன்னிரண்டு இலக்கங்களும் சரியா இருக்கானு பாருங்க. ஆதார் இல்லாவிட்டால், அதற்கான பெட்டியை மட்டும் தேர்வு பண்ணுங்க.":
      "You checked your Aadhaar number. Copy all twelve digits into the Aadhaar number boxes. If you do not have Aadhaar, choose the no Aadhaar box instead. Do not choose both.";
    if(id.equals("eci-form-6-en-14"))return language.equals("ta")?
      "உங்க "+tamilDocument+" உள்ள பிறந்த தேதியை நீங்க சரிபார்த்துட்டீங்க. அந்த தேதியை நாள், மாதம், வருடம் வரிசையில் இங்கே பார்த்து அப்படியே எழுதுங்க. நீங்க இணைக்கும் வயதுச் சான்றிலும் இதே தேதி இருக்கானு பாருங்க.":
      "You have checked your birth date on your "+document+". Write that date here in day, month, year order. Check that the age-proof document you attach shows the same date.";
    return null;
  }
  String guidanceUnavailable(){switch(language){case "ta":return "இந்தப் பகுதிக்கான வழிகாட்டுதல் இன்னும் சரிபார்க்கப்படவில்லை. ஊகித்து நிரப்ப வேண்டாம்.";case "hi":return "इस हिस्से की मदद अभी जाँची नहीं गई है। अनुमान से न भरें।";case "ml":return "ഈ ഭാഗത്തിനുള്ള മാർഗനിർദേശം ഇനിയും പരിശോധിച്ചിട്ടില്ല. ഊഹിച്ച് പൂരിപ്പിക്കരുത്.";case "kn":return "ಈ ಭಾಗದ ಮಾರ್ಗದರ್ಶನ ಇನ್ನೂ ಪರಿಶೀಲಿಸಿಲ್ಲ. ಊಹಿಸಿ ತುಂಬಬೇಡಿ.";case "te":return "ఈ భాగానికి మార్గదర్శకం ఇంకా పరిశీలించలేదు. ఊహించి నింపవద్దు.";default:return "Guidance for this field has not been reviewed. Please do not guess.";}}
  String voiceRetryMessage(){switch(language){case "ta":return "குரல் நடுவில் நின்றுவிட்டது. மீண்டும் கேளுங்கள்.";case "hi":return "आवाज़ बीच में रुक गई। फिर से सुनें।";case "ml":return "ശബ്ദം ഇടയിൽ നിന്നു. വീണ്ടും കേൾക്കൂ.";case "kn":return "ಧ್ವನಿ ಮಧ್ಯದಲ್ಲಿ ನಿಂತಿತು. ಮತ್ತೆ ಕೇಳಿ.";case "te":return "వాయిస్ మధ్యలో ఆగింది. మళ్లీ వినండి.";default:return "The voice stopped early. Tap Listen to try again.";}}
  void message(String text){if(status!=null)status.setText(text);}
  void setBusy(boolean value){busy=value;if(progress!=null)progress.setVisibility(value?View.VISIBLE:View.GONE);if(next!=null)next.setEnabled(!value&&!matches.isEmpty());if(previous!=null)previous.setEnabled(!value&&(cursor>0||pageNumber>0));if(speak!=null)speak.setEnabled(!value&&!matches.isEmpty()&&voiceEngine!=null&&voiceEngine.isInstalled(language));if(captions!=null)captions.setEnabled(!value&&!matches.isEmpty());if(pagePrevious!=null){pagePrevious.setVisibility(pageCount>1?View.VISIBLE:View.GONE);pagePrevious.setEnabled(!value&&pageNumber>0);}if(pageNext!=null){pageNext.setVisibility(pageCount>1?View.VISIBLE:View.GONE);pageNext.setEnabled(!value&&pageNumber+1<pageCount);}}
  void showAppScreen(){
    homeVisible=false;
    root.removeAllViews();root.setPadding(0,0,0,0);addHeader(true);
    documentTitle=label("",18,INK,true);documentTitle.setPadding(dp(18),dp(4),dp(18),0);root.addView(documentTitle);updateDocumentTitle();
    LinearLayout processing=new LinearLayout(this);processing.setGravity(Gravity.CENTER_VERTICAL);processing.setPadding(dp(18),0,dp(18),0);root.addView(processing);
    progress=new ProgressBar(this);progress.setIndeterminateTintList(ColorStateList.valueOf(FOREST));progress.setVisibility(View.GONE);processing.addView(progress,new LinearLayout.LayoutParams(dp(28),dp(28)));
    status=label("",17,INK,false);status.setPadding(dp(8),0,0,0);processing.addView(status);message("");
    fieldTitle=label("",23,FOREST,true);fieldTitle.setPadding(dp(18),dp(8),dp(18),dp(8));root.addView(fieldTitle);
    android.widget.FrameLayout previewContainer=new android.widget.FrameLayout(this);LinearLayout.LayoutParams preview=new LinearLayout.LayoutParams(-1,0,1);preview.setMargins(dp(12),0,dp(12),dp(8));root.addView(previewContainer,preview);
    pageView=new PageView();pageView.setContentDescription(tr("form_preview"));pageView.setBackground(shape(Color.WHITE,0xFFE1E5DF));previewContainer.addView(pageView,new android.widget.FrameLayout.LayoutParams(-1,-1));
    pagePrevious=button("‹",false);pagePrevious.setContentDescription(tr("previous_page"));android.widget.FrameLayout.LayoutParams leftPage=new android.widget.FrameLayout.LayoutParams(dp(48),dp(58),Gravity.START|Gravity.CENTER_VERTICAL);previewContainer.addView(pagePrevious,leftPage);pagePrevious.setOnClickListener(v->openPage(pageNumber-1));
    pageNext=button("›",false);pageNext.setContentDescription(tr("next_page"));android.widget.FrameLayout.LayoutParams rightPage=new android.widget.FrameLayout.LayoutParams(dp(48),dp(58),Gravity.END|Gravity.CENTER_VERTICAL);previewContainer.addView(pageNext,rightPage);pageNext.setOnClickListener(v->openPage(pageNumber+1));
    guidanceText=label("",18,INK,false);guidanceText.setPadding(dp(16),dp(10),dp(16),dp(10));guidanceText.setBackground(shape(SOFT,0));guidanceText.setMaxLines(3);guidanceText.setEllipsize(TextUtils.TruncateAt.END);LinearLayout.LayoutParams guidanceParams=new LinearLayout.LayoutParams(-1,dp(104));guidanceParams.setMargins(dp(12),0,dp(12),dp(8));root.addView(guidanceText,guidanceParams);guidanceText.setOnClickListener(v->showGuidanceSheet());
    LinearLayout voiceRow=new LinearLayout(this);voiceRow.setPadding(dp(12),0,dp(12),dp(6));root.addView(voiceRow);
    speak=button(tr("listen_short"),true);android.graphics.drawable.Drawable audio=getDrawable(R.drawable.ic_speaker);audio.setBounds(0,0,dp(24),dp(24));speak.setCompoundDrawables(audio,null,null,null);speak.setCompoundDrawablePadding(dp(8));voiceRow.addView(speak,new LinearLayout.LayoutParams(0,dp(64),1));speak.setOnClickListener(v->speak());speak.setContentDescription(tr("listen"));
    captions=button(tr("captions"),false);LinearLayout.LayoutParams captionParams=new LinearLayout.LayoutParams(0,dp(64),1);captionParams.leftMargin=dp(8);voiceRow.addView(captions,captionParams);captions.setOnClickListener(v->showGuidanceSheet());
    LinearLayout bottom=new LinearLayout(this);bottom.setPadding(dp(12),0,dp(12),dp(12));root.addView(bottom);
    previous=button("‹  "+tr("previous_short"),false);bottom.addView(previous,new LinearLayout.LayoutParams(0,dp(72),1));previous.setOnClickListener(v->{if(cursor>0){cursor--;showMatch();}else if(pageNumber>0)openPage(pageNumber-1);});previous.setContentDescription(tr("previous"));
    next=button(tr("next_short")+"  ›",true);LinearLayout.LayoutParams nextParams=new LinearLayout.LayoutParams(0,dp(72),1);nextParams.leftMargin=dp(8);bottom.addView(next,nextParams);next.setOnClickListener(v->{if(matches.isEmpty())return;if(cursor+1<matches.size()){cursor++;showMatch();}else if(pageNumber+1<pageCount)openPage(pageNumber+1);else showCompletionScreen();});next.setContentDescription(tr("next"));
    if(!matches.isEmpty()){for(Match m:matches)m.guidance=matchGuidance(m);setBusy(false);showMatch();if(matches.get(0).dynamicField!=null)message(tr("dynamic_notice"));}else{setBusy(false);guidanceText.setText(tr("working"));}
  }
  @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);
    if(req==SAVE_FILLED){if(result==RESULT_OK&&data!=null)saveFilledPdf(data.getData());return;}
    if(req==PICK_SUPPORT){
      if(result==RESULT_OK&&data!=null&&data.getData()!=null){
        Uri uri=data.getData();String mime=getContentResolver().getType(uri);boolean selectedPdf="application/pdf".equals(mime);int token=++supportScanGeneration;
        clearDocumentBitmap();showSupportProgress();
        new Thread(()->{
          ArrayList<Bitmap> pages=new ArrayList<>();
          try{
            if(selectedPdf)pages=renderSupportingPdf(uri);
            else if(mime!=null&&mime.startsWith("image/")){Bitmap image=decodePhoto(uri);if(image!=null)pages.add(image);}
            if(pages.isEmpty())throw new IOException("Unsupported or unreadable document");
            ArrayList<Bitmap> ready=pages;
            runOnUiThread(()->{if(token==supportScanGeneration)scanSupportPages(ready,token);else recycleSupportPages(ready);});
          }catch(Exception error){ArrayList<Bitmap> failed=pages;String warning=selectedPdf?("too_many_pages".equals(error.getMessage())?"too_many_pages":"pdf_open_failed"):"unreadable";runOnUiThread(()->{recycleSupportPages(failed);if(token==supportScanGeneration){showCaptureGuide(expectedDocumentType);new android.app.AlertDialog.Builder(this).setMessage(intakeTr(warning)).setPositiveButton(tr("close"),null).show();}});}
        },"support-document-decode").start();
      }
      return;
    }
    if(req==PICK&&result==RESULT_OK&&data!=null&&!busy)try{
      long importStart=System.nanoTime();
      Uri uri=data.getData();if(uri==null)throw new IOException("No document selected");
      String mime=getContentResolver().getType(uri);if(mime==null)throw new IOException("Unknown document type");
      closePrivateCamera();clearDocumentBitmap();clearFilledPreview();form8Answers=null;confirmedDocuments.clear();setSensitiveScreen(false);activeForm=null;fixedForm=null;fixedPurpose=0;checklistShown=false;pageNumber=0;sourceName=mime.equals("application/pdf")?"selected-pdf":"selected-image";
      if(mime.equals("application/pdf")){
        closePdf();pdfDescriptor=getContentResolver().openFileDescriptor(uri,"r");
        if(pdfDescriptor==null)throw new IOException("Unreadable PDF");
        pdfRenderer=new PdfRenderer(pdfDescriptor);pageCount=pdfRenderer.getPageCount();
        if(pageCount<1||pageCount>20)throw new IOException("Unsupported PDF page count");
        if(fixedReferences!=null){try(InputStream in=getContentResolver().openInputStream(uri)){
          MessageDigest digest=MessageDigest.getInstance("SHA-256");byte[] chunk=new byte[65536];int count;
          while((count=in.read(chunk))!=-1)digest.update(chunk,0,count);
          StringBuilder hex=new StringBuilder();for(byte value:digest.digest())hex.append(String.format(Locale.US,"%02x",value&255));
          fixedForm=fixedReferences.find(hex.toString(),pageCount);
        }catch(Exception e){android.util.Log.w("SevaMithra","PDF fingerprint unavailable",e);}}
        replaceBitmap(renderPdfPage(0));
      }else if(mime.startsWith("image/")){
        closePdf();pageCount=1;Bitmap nextBitmap=decodePhoto(uri);
        if(nextBitmap==null)throw new IOException("Unreadable image");replaceBitmap(nextBitmap);
      }else throw new IOException("Unsupported type");
      pdfLoadMs=(System.nanoTime()-importStart)/1e6;
      pageCache.clear();matches.clear();showAppScreen();updateDocumentTitle();process(sourceName);
      if(fixedForm!=null&&fixedForm.id.equals("eci-form-8-en-supplied"))chooseVoterPurpose();
    }catch(Exception e){showNoticeScreen(tr("error"));android.util.Log.e("SevaMithra","Photo load failed",e);}}
  void closePdf(){if(pdfRenderer!=null){pdfRenderer.close();pdfRenderer=null;}if(pdfDescriptor!=null){try{pdfDescriptor.close();}catch(IOException ignored){}pdfDescriptor=null;}}
  Bitmap renderPdfPage(int index)throws IOException{if(pdfRenderer==null||index<0||index>=pageCount)throw new IOException("Invalid page");try(PdfRenderer.Page page=pdfRenderer.openPage(index)){
      double scale=Math.min(2.5,2400.0/Math.max(page.getWidth(),page.getHeight()));
      int width=Math.max(1,(int)(page.getWidth()*scale)),height=Math.max(1,(int)(page.getHeight()*scale));
      Bitmap rendered=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);rendered.eraseColor(Color.WHITE);
      page.render(rendered,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);return rendered;
    }}
  void openPage(int index){if(busy||pdfRenderer==null||index<0||index>=pageCount)return;try{replaceBitmap(renderPdfPage(index));pageNumber=index;updateDocumentTitle();ArrayList<Match> cached=pageCache.get(index);if(cached!=null){matches=cached;cursor=0;for(Match m:matches)m.guidance=matchGuidance(m);setBusy(false);if(matches.isEmpty())guidanceText.setText(tr("no_fields"));else{showMatch();if(matches.get(0).dynamicField!=null)message(tr("dynamic_notice"));}pageView.invalidate();}else process(sourceName);}catch(Exception e){showNoticeScreen(tr("error"));}}
  void updateDocumentTitle(){if(documentTitle==null)return;String title=fixedForm!=null?fixedForm.title:(activeForm==null?(matches.isEmpty()?"":tr("dynamic_form")):activeForm.title);documentTitle.setText(title+(pageCount>1?"  ·  "+tr("page")+" "+(pageNumber+1)+"/"+pageCount:""));}
  Bitmap decodePhoto(Uri uri)throws IOException{BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,bounds);}int longest=Math.max(bounds.outWidth,bounds.outHeight);int sample=1;while(longest/sample>2400)sample*=2;BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=sample;try(InputStream in=getContentResolver().openInputStream(uri)){return BitmapFactory.decodeStream(in,null,options);}}
  ArrayList<Bitmap> renderSupportingPdf(Uri uri)throws IOException{
    ArrayList<Bitmap> pages=new ArrayList<>();
    try(ParcelFileDescriptor descriptor=getContentResolver().openFileDescriptor(uri,"r")){
      if(descriptor==null)throw new IOException("PDF cannot be opened");
      try(PdfRenderer renderer=new PdfRenderer(descriptor)){
        int count=renderer.getPageCount();if(count<1||count>3)throw new IOException("too_many_pages");
        for(int i=0;i<count;i++)try(PdfRenderer.Page page=renderer.openPage(i)){
          double scale=Math.min(2.2,1800.0/Math.max(page.getWidth(),page.getHeight()));
          int width=Math.max(1,(int)(page.getWidth()*scale)),height=Math.max(1,(int)(page.getHeight()*scale));
          Bitmap image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);image.eraseColor(Color.WHITE);
          page.render(image,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);pages.add(image);
        }
      }
    }catch(Exception e){for(Bitmap image:pages)if(!image.isRecycled())image.recycle();if(e instanceof IOException)throw (IOException)e;throw new IOException("PDF cannot be rendered",e);}
    return pages;
  }
  void replaceBitmap(Bitmap nextBitmap){if(bitmap!=null&&bitmap!=nextBitmap&&!bitmap.isRecycled())bitmap.recycle();bitmap=nextBitmap;if(pageView!=null){pageView.zoom=1;pageView.panX=pageView.panY=0;pageView.invalidate();}}
  void loadAsset(String file){if(busy)return;try(InputStream in=getAssets().open(file)){replaceBitmap(BitmapFactory.decodeStream(in));process(file);}catch(Exception e){message(tr("error"));android.util.Log.e("SevaMithra","Sample load failed",e);}}
  void process(String source){
    if(busy||bitmap==null)return;matches=new ArrayList<>();cursor=0;fieldTitle.setText("");guidanceText.setText(tr("working"));pageView.invalidate();setBusy(true);message(tr("working"));
    long begin=System.nanoTime();processingStartNs=begin;
    if(fixedForm!=null){showFixedPage(source,begin);return;}
    com.google.mlkit.vision.text.TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    recognizer.process(InputImage.fromBitmap(bitmap,0))
      .addOnSuccessListener(text->{recognizer.close();double ocrMs=(System.nanoTime()-begin)/1e6;new Thread(()->match(source,text,ocrMs)).start();})
      .addOnFailureListener(e->{recognizer.close();setBusy(false);showNoticeScreen(tr("error"));saveError(e);});
  }
  void showFixedPage(String source,long begin){
    ArrayList<Match> found=new ArrayList<>();double[] size=fixedForm.pageSizes[pageNumber];
    for(FixedFormReference.Field field:fixedForm.page(pageNumber+1)){
      if(!fixedFieldApplies(field))continue;
      Match match=new Match();match.id=field.id;match.text=field.label;match.box=field.box(bitmap.getWidth(),bitmap.getHeight(),size[0],size[1]);match.guidance=guidance(match.id);match.score=1;found.add(match);
    }
    found.sort(Comparator.comparingInt(m->m.box.top));
    matches=found;pageCache.put(pageNumber,found);
    try{Debug.MemoryInfo memory=new Debug.MemoryInfo();Debug.getMemoryInfo(memory);log=new JSONObject();log.put("source",source);log.put("formId",fixedForm.id);log.put("page",pageNumber+1);log.put("pages",pageCount);log.put("referenceFields",found.size());log.put("matchMode","exact-pdf-sha256-reference");log.put("pdfLoadMs",pdfLoadMs);log.put("matchMs",(System.nanoTime()-begin)/1e6);log.put("sampledPssKb",memory.getTotalPss());log.put("status","ok");saveLog();}catch(Exception ignored){}
    setBusy(false);message("");updateDocumentTitle();if(!found.isEmpty())showMatch();else guidanceText.setText(tr("no_fields"));maybeShowChecklist();
  }
  boolean fixedFieldApplies(FixedFormReference.Field field){
    return field.branch==0||field.branch==fixedPurpose;
  }
  void chooseVoterPurpose(){
    String[] choices=new String[4];
    try{JSONArray values=documentUi.getJSONObject(language).getJSONArray("form8_purpose_choices");for(int i=0;i<4;i++)choices[i]=values.getString(i);}
    catch(Exception e){choices=new String[]{"Change address","Correct details","Replace voter card","Mark disability"};}
    new android.app.AlertDialog.Builder(this)
      .setTitle("Form 8: "+docTr("form8_purpose_title"))
      .setSingleChoiceItems(choices,-1,(dialog,which)->{fixedPurpose=which+1;pageCache.clear();dialog.dismiss();process(sourceName);})
      .setCancelable(false).show();
  }
  void match(String source,Text text,double ocrMs){
    try{
      FormCatalog.Form form=activeForm;
      if(pageNumber==0||form==null)form=catalog.identify(text);
      if(form==null){boolean obsolete=catalog.isKnownUnsupported(text);if(!obsolete&&(language.equals("en")||language.equals("ta"))){showDynamicPage(source,text,ocrMs);return;}final String outcome=obsolete?"unsupported_form":"unknown_form";
        log=new JSONObject();log.put("source",source);log.put("page",pageNumber+1);log.put("ocrMs",ocrMs);log.put("ocrLines",countLines(text));log.put("totalMs",(System.nanoTime()-processingStartNs)/1e6);log.put("status",outcome);saveLog();
        runOnUiThread(()->{activeForm=null;matches.clear();setBusy(false);showNoticeScreen(tr(outcome));});return;
      }
      List<FormCatalog.Label> labels=catalog.locate(form,text,pageNumber+1);
      ArrayList<Match> found=new ArrayList<>();JSONArray rows=new JSONArray();
      List<FormCatalog.Label> fuzzy=new ArrayList<>();for(FormCatalog.Label label:labels)if(label.pass.equals("fuzzy")&&label.lexicalScore<0.95)fuzzy.add(label);
      Set<String> approved=new HashSet<>();
      for(FormCatalog.Label label:labels)if(label.pass.equals("alias")||label.lexicalScore>=0.95)approved.add(label.field.id);
      double modelInitMs=0;int modelCalls=0;
      if(!fuzzy.isEmpty()){
        File tokenizerFile=new File(getFilesDir(),"sentencepiece.model");
        if(!tokenizerFile.exists())try(InputStream in=getAssets().open("sentencepiece.model");OutputStream out=new FileOutputStream(tokenizerFile)){in.transferTo(out);}
        Model tokenizer=cachedTokenizer;
        if(tokenizer==null)synchronized(tokenizerLock){tokenizer=cachedTokenizer;if(tokenizer==null){tokenizer=Model.parseFrom(tokenizerFile.toPath());cachedTokenizer=tokenizer;}}
        SentencePieceAlgorithm algorithm=new SentencePieceAlgorithm(true,Scoring.HIGHEST_SCORE);
        try(AssetFileDescriptor afd=getAssets().openFd("model.tflite");FileInputStream stream=new FileInputStream(afd.getFileDescriptor());FileChannel channel=stream.getChannel()){
          long init=System.nanoTime();MappedByteBuffer mmap=channel.map(FileChannel.MapMode.READ_ONLY,afd.getStartOffset(),afd.getLength());
          try(Interpreter model=new Interpreter(mmap,new Interpreter.Options().setNumThreads(4))){
            modelInitMs=(System.nanoTime()-init)/1e6;
            ArrayList<FormCatalog.Field> fields=new ArrayList<>();ArrayList<float[]> refs=new ArrayList<>();
            for(FormCatalog.Field f:form.fields)if(f.page==pageNumber+1){fields.add(f);refs.add(embed(model,tokenizer,algorithm,"title: none | text: "+f.aliases.get(0)));modelCalls++;}
            for(FormCatalog.Label label:fuzzy){
              float[] vector=embed(model,tokenizer,algorithm,"task: search result | query: "+label.text);modelCalls++;
              double best=-2,runner=-2;String bestId="";
              for(int i=0;i<refs.size();i++){double score=cos(vector,refs.get(i));if(score>best){runner=best;best=score;bestId=fields.get(i).id;}else if(score>runner)runner=score;}
              if(bestId.equals(label.field.id)&&best-runner>=0.05)approved.add(label.field.id);
            }
          }
        }
      }
      for(FormCatalog.Label label:labels){
        if(!approved.contains(label.field.id))continue;
        Match m=new Match();m.id=label.field.id;m.text=label.text;m.box=label.box;m.score=label.lexicalScore;m.ms=0;m.guidance=guidance(m.id);found.add(m);
        JSONObject row=new JSONObject();row.put("field",m.id);row.put("pass",label.pass);row.put("lexicalScore",label.lexicalScore);rows.put(row);
      }
      found.sort(Comparator.comparingInt(m->m.box.top));
      Debug.MemoryInfo mem=new Debug.MemoryInfo();Debug.getMemoryInfo(mem);
      log=new JSONObject();log.put("source",source);log.put("formId",form.id);log.put("page",pageNumber+1);log.put("pages",pageCount);log.put("language",language);log.put("offlinePermission",true);log.put("ocrMs",ocrMs);log.put("ocrLines",countLines(text));log.put("modelInitMs",modelInitMs);log.put("modelCalls",modelCalls);log.put("matchedCandidates",rows);log.put("sampledPssKb",mem.getTotalPss());log.put("totalMs",(System.nanoTime()-processingStartNs)/1e6);log.put("status","ok");saveLog();
      FormCatalog.Form selected=form;
      runOnUiThread(()->{activeForm=selected;matches=found;pageCache.put(pageNumber,found);updateDocumentTitle();setBusy(false);message("");if(!found.isEmpty())showMatch();else if(pageNumber+1>=pageCount)showCompletionScreen();else guidanceText.setText(tr("no_fields"));if(selected.id.equals("eci-form-8-en")&&fixedPurpose==0)chooseVoterPurpose();else maybeShowChecklist();});
    }catch(Throwable e){saveError(e);runOnUiThread(()->{setBusy(false);showNoticeScreen(tr("error"));});}
  }
  void showDynamicPage(String source,Text text,double ocrMs){
    ArrayList<DynamicFormGuide.Line> lines=new ArrayList<>();
    for(Text.TextBlock block:text.getTextBlocks())for(Text.Line line:block.getLines()){
      Rect box=line.getBoundingBox();if(box!=null)lines.add(new DynamicFormGuide.Line(line.getText(),box.left,box.top,box.right,box.bottom));
    }
    List<DynamicFormGuide.Field> detected=DynamicFormGuide.detect(lines);
    ArrayList<Match> found=new ArrayList<>();
    for(DynamicFormGuide.Field field:detected){
      Match m=new Match();m.id="dynamic_"+found.size();m.text=field.label;m.box=new Rect(field.left,field.top,field.right,field.bottom);m.dynamicField=field;m.guidance=DynamicFormGuide.guidance(field,language);m.score=1;found.add(m);
    }
    try{Debug.MemoryInfo memory=new Debug.MemoryInfo();Debug.getMemoryInfo(memory);log=new JSONObject();log.put("source",source);log.put("page",pageNumber+1);log.put("pages",pageCount);log.put("language",language);log.put("matchMode","dynamic-local-field-types");log.put("ocrMs",ocrMs);log.put("ocrLines",lines.size());log.put("guidedFields",found.size());log.put("sampledPssKb",memory.getTotalPss());log.put("totalMs",(System.nanoTime()-processingStartNs)/1e6);log.put("status","ok");saveLog();}catch(Exception ignored){}
    runOnUiThread(()->{activeForm=null;matches=found;cursor=0;pageCache.put(pageNumber,found);setBusy(false);message(found.isEmpty()?"":tr("dynamic_notice"));updateDocumentTitle();if(found.isEmpty())guidanceText.setText(tr("no_fields"));else showMatch();});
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
  void showMatch(){if(matches.isEmpty())return;if(voiceEngine!=null)voiceEngine.stop();Match m=matches.get(cursor);fieldTitle.setText(matchName(m)+"  ·  "+(cursor+1)+"/"+matches.size());guidanceText.setText(m.guidance);guidanceText.setContentDescription(matchName(m)+". "+m.guidance);pageView.invalidate();setBusy(false);}
  void showGuidanceSheet(){if(matches.isEmpty())return;Match m=matches.get(cursor);LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(24),dp(20),dp(24),dp(20));content.setBackgroundColor(CREAM);TextView heading=label(matchName(m),24,FOREST,true);content.addView(heading);if(m.dynamicField!=null){TextView source=label(tr("printed_label")+": "+m.dynamicField.label,17,INK,false);source.setPadding(0,dp(8),0,dp(4));content.addView(source);}TextView explanation=label(m.guidance,20,INK,false);explanation.setPadding(0,dp(18),0,dp(14));content.addView(explanation);new android.app.AlertDialog.Builder(this).setView(content).setPositiveButton(tr("close"),(d,w)->d.dismiss()).show();}
  void showCaptions(){if(matches.isEmpty())return;Match m=matches.get(cursor);android.app.Dialog dialog=new android.app.Dialog(this);LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(28,28,28,32);GradientDrawable background=new GradientDrawable();background.setColor(0xFF18202B);background.setCornerRadii(new float[]{32,32,32,32,0,0,0,0});panel.setBackground(background);TextView heading=new TextView(this);heading.setText(matchName(m));heading.setTextColor(Color.WHITE);heading.setTextSize(22);panel.addView(heading);ScrollView scroll=new ScrollView(this);TextView lines=new TextView(this);lines.setText(m.guidance);lines.setTextColor(0xFFFFF5CC);lines.setTextSize(24);lines.setLineSpacing(12,1);scroll.addView(lines);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));Button close=new Button(this);close.setText(tr("close"));close.setOnClickListener(v->dialog.dismiss());panel.addView(close);dialog.setContentView(panel);android.view.Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawableResource(android.R.color.transparent);window.setLayout(-1,(int)(getResources().getDisplayMetrics().heightPixels*0.67));window.setGravity(Gravity.BOTTOM);}dialog.show();window=dialog.getWindow();if(window!=null){window.setLayout(-1,(int)(getResources().getDisplayMetrics().heightPixels*0.67));window.setGravity(Gravity.BOTTOM);}}
  void speak(){
    if(voiceEngine==null||matches.isEmpty()){message(tr("voice_wait"));return;}
    message(tr("working"));speak.setEnabled(false);
    Match selected=matches.get(cursor);String field=selected.id;
    IndicVoiceEngine.Result onDone=(success,error)->runOnUiThread(()->{
      speak.setEnabled(true);message(success?(selected.dynamicField!=null?tr("dynamic_notice"):""):voiceRetryMessage());
      if(success)android.util.Log.i("SevaMithraVoice",voiceEngine.metrics()+" language="+language+" field="+field);
      else android.util.Log.e("SevaMithraVoice","Playback failed: "+error);
    });
    if(selected.dynamicField!=null||contextualGuidance(field)!=null)voiceEngine.speakDynamic(language,selected.guidance,onDone);
    else voiceEngine.speak(language,field,selected.guidance,onDone);
  }
  void saveError(Throwable e){try{log.put("status","error");log.put("errorType",e.getClass().getSimpleName());saveLog();}catch(Exception ignored){}}
  void saveLog(){try(FileOutputStream f=openFileOutput("offline-run.json",MODE_PRIVATE)){f.write(log.toString(2).getBytes(StandardCharsets.UTF_8));}catch(Exception ignored){}}
  @Override public void onBackPressed(){if(busy)return;if(!homeVisible&&!language.isEmpty())showHomeScreen();else super.onBackPressed();}
  @Override protected void onPause(){if(privateCamera!=null){cameraInterrupted=true;closePrivateCamera();}super.onPause();}
  @Override protected void onResume(){super.onResume();if(cameraInterrupted&&!expectedDocumentType.isEmpty()){cameraInterrupted=false;root.post(()->showCaptureGuide(expectedDocumentType));}}
  @Override protected void onDestroy(){closePrivateCamera();clearDocumentBitmap();clearFilledPreview();confirmedDocuments.clear();closePdf();if(voiceEngine!=null)voiceEngine.release();super.onDestroy();}
  class PageView extends View {
    Paint paint=new Paint(3);ScaleGestureDetector detector;float zoom=1,panX=0,panY=0,lastX,lastY;
    PageView(){super(MainActivity.this);detector=new ScaleGestureDetector(MainActivity.this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(ScaleGestureDetector d){zoom=Math.max(1,Math.min(5,zoom*d.getScaleFactor()));invalidate();return true;}});}
    @Override public boolean onTouchEvent(MotionEvent e){detector.onTouchEvent(e);if(e.getActionMasked()==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();return true;}if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&e.getPointerCount()==1){panX+=e.getX()-lastX;panY+=e.getY()-lastY;lastX=e.getX();lastY=e.getY();invalidate();return true;}return true;}
    @Override protected void onDraw(Canvas c){super.onDraw(c);if(bitmap==null)return;float scale=Math.min((float)getWidth()/bitmap.getWidth(),(float)getHeight()/bitmap.getHeight());float dx=(getWidth()-bitmap.getWidth()*scale)/2,dy=(getHeight()-bitmap.getHeight()*scale)/2;c.save();c.translate(getWidth()/2f+panX,getHeight()/2f+panY);c.scale(zoom,zoom);c.translate(-getWidth()/2f,-getHeight()/2f);paint.setColor(Color.WHITE);c.drawBitmap(bitmap,null,new RectF(dx,dy,dx+bitmap.getWidth()*scale,dy+bitmap.getHeight()*scale),paint);Rect box=null;if(!matches.isEmpty())box=matches.get(cursor).box;if(box!=null){paint.setStyle(Paint.Style.FILL);paint.setColor(0xFFFFFF5A);paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY));c.drawRoundRect(dx+box.left*scale-3,dy+box.top*scale-2,dx+box.right*scale+3,dy+box.bottom*scale+2,5,5,paint);paint.setXfermode(null);}c.restore();}
  }
}
