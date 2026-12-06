package org.sevamithra.offlinedemo;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.StatFs;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Offline Indic Tiny TTS inference. Network access is used only for optional model installation. */
final class IndicVoiceEngine {
  interface Progress { void update(String message, int percent); }
  interface Result { void done(boolean success, String message); }
  private static final int SAMPLE_RATE=24000, FFT=1024, HOP=256;
  private static final int OUTPUT_TAIL_MS=700;
  private final Context context;
  private final JSONObject catalog, tokens;
  private final RuntimeVoiceTokenizer runtimeTokenizer;
  private final ExecutorService worker=Executors.newSingleThreadExecutor();
  private final OrtEnvironment env=OrtEnvironment.getEnvironment();
  private OrtSession encoder, decoder, vocoder;
  private String loadedLanguage;
  private volatile int generation=0;
  private volatile AudioTrack track;
  private volatile long lastLoadMs,lastSynthesisMs,lastFirstAudioMs,lastPlaybackMs,lastAudioDurationMs;

  IndicVoiceEngine(Context context) throws Exception {
    this.context=context.getApplicationContext();
    catalog=new JSONObject(new String(context.getAssets().open("tts/catalog.json").readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
    tokens=new JSONObject(new String(context.getAssets().open("tts/guide_tokens.json").readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
    runtimeTokenizer=new RuntimeVoiceTokenizer(context.getAssets());
  }

  void prepare(String language,Progress progress,Result result) {
    worker.execute(()->{
      try { ensureFiles(language,progress); result.done(true,""); }
      catch(Exception e) { result.done(false,e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()); }
    });
  }

  private File root(){File f=new File(context.getFilesDir(),"tts-v1");if(!f.exists()&&!f.mkdirs())throw new IllegalStateException("Cannot create private voice storage");return f;}
  private JSONObject languageInfo(String code) throws Exception{return catalog.getJSONObject("languages").getJSONObject(code);}
  boolean isBundled(String code){try{return languageInfo(code).getBoolean("bundled");}catch(Exception ignored){return false;}}
  boolean isInstalled(String code){
    try {
      JSONObject info=languageInfo(code);File folder=new File(context.getFilesDir(),"tts-v1/"+code);
      for(String graph:new String[]{"text_encoder","flow_decoder"})if(new File(folder,graph+".onnx").length()!=info.getJSONObject("files").getJSONObject(graph).getLong("bytes"))return false;
      return true;
    }catch(Exception ignored){return false;}
  }
  private String hash(File file) throws Exception {
    MessageDigest md=MessageDigest.getInstance("SHA-256");
    try(InputStream in=new FileInputStream(file)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))>=0)md.update(buf,0,n);}
    StringBuilder out=new StringBuilder();for(byte b:md.digest())out.append(String.format(java.util.Locale.US,"%02x",b&255));return out.toString();
  }
  private boolean verified(File file,JSONObject metadata) throws Exception {
    return file.isFile()&&file.length()==metadata.getLong("bytes")&&hash(file).equalsIgnoreCase(metadata.getString("sha256"));
  }
  private void install(InputStream input,File target,JSONObject metadata,Progress callback,String label) throws Exception {
    StatFs stat=new StatFs(root().getAbsolutePath());
    if(stat.getAvailableBytes()<metadata.getLong("bytes")+30L*1024*1024)throw new java.io.IOException("Not enough free space for the voice pack");
    File part=new File(target.getPath()+".part");if(part.exists()&&!part.delete())throw new java.io.IOException("Cannot replace incomplete voice pack");
    long expected=metadata.getLong("bytes"),written=0;
    try(InputStream in=input;FileOutputStream out=new FileOutputStream(part)){
      byte[] buf=new byte[65536];int n,last=-1;
      while((n=in.read(buf))>=0){out.write(buf,0,n);written+=n;int pct=(int)Math.min(100,written*100/expected);if(pct!=last){callback.update(label,pct);last=pct;}}
      out.getFD().sync();
    }catch(Exception e){part.delete();throw e;}
    if(!verified(part,metadata)){part.delete();throw new java.io.IOException("Voice download failed integrity check");}
    Files.move(part.toPath(),target.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
  }
  private void ensureFiles(String language,Progress callback) throws Exception {
    JSONObject info=languageInfo(language);
    File shared=new File(root(),"vocoder.onnx");
    if(!verified(shared,catalog.getJSONObject("vocoder")))install(context.getAssets().open("tts/shared/vocoder.onnx"),shared,catalog.getJSONObject("vocoder"),callback,"Preparing shared voice");
    File dir=new File(root(),language);if(!dir.exists()&&!dir.mkdirs())throw new java.io.IOException("Cannot prepare voice folder");
    for(String graph:new String[]{"text_encoder","flow_decoder"}){
      File target=new File(dir,graph+".onnx");JSONObject meta=info.getJSONObject("files").getJSONObject(graph);
      if(verified(target,meta))continue;
      String label="Installing "+language+" voice: "+graph;
      if(info.getBoolean("bundled"))install(context.getAssets().open("tts/"+language+"/"+graph+".onnx"),target,meta,callback,label);
      else {
        URL url=new URL("https://huggingface.co/"+info.getString("repo")+"/resolve/"+info.getString("revision")+"/onnx/"+graph+".onnx?download=true");
        HttpURLConnection connection=(HttpURLConnection)url.openConnection();connection.setConnectTimeout(15000);connection.setReadTimeout(30000);connection.setInstanceFollowRedirects(true);
        try {if(connection.getResponseCode()!=200)throw new java.io.IOException("Voice download unavailable (HTTP "+connection.getResponseCode()+")");install(connection.getInputStream(),target,meta,callback,label);}
        finally {connection.disconnect();}
      }
    }
    callback.update("Voice ready",100);
  }

  void speak(String code,String field,String visibleText,Result result){speakPrepared(code,field,visibleText,false,result);}
  void speakDynamic(String code,String visibleText,Result result){speakPrepared(code,"dynamic",visibleText,true,result);}
  private void speakPrepared(String code,String field,String visibleText,boolean dynamic,Result result){
    final int request=++generation;AudioTrack old=track;if(old!=null){try{old.pause();old.flush();}catch(Exception ignored){}}
    worker.execute(()->{
      try {
        if(request!=generation)return;
        JSONArray chunks;
        if(dynamic)chunks=runtimeTokenizer.chunks(code,visibleText);
        else {
          JSONObject langTokens=tokens.getJSONObject("languages").getJSONObject(code);
          if(!langTokens.has(field))throw new IllegalArgumentException("No voice guidance for this field");
          JSONObject entry=langTokens.getJSONObject(field);
          MessageDigest digest=MessageDigest.getInstance("SHA-256");
          StringBuilder textHash=new StringBuilder();
          for(byte b:digest.digest(visibleText.getBytes(java.nio.charset.StandardCharsets.UTF_8)))textHash.append(String.format(java.util.Locale.US,"%02x",b&255));
          if(!textHash.toString().equals(entry.getString("sha256")))throw new java.io.IOException("Voice text is out of date. Please reinstall the latest app.");
          chunks=entry.getJSONArray("chunks");
        }
        ensureFiles(code,(message,percent)->{});
        load(code);
        JSONObject info=languageInfo(code);
        long start=System.nanoTime(),computeNs=0,submittedSamples=0;boolean first=true;int completedChunks=0;
        AudioTrack player=new AudioTrack.Builder()
          .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
          .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
          .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(Math.max(AudioTrack.getMinBufferSize(SAMPLE_RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT),SAMPLE_RATE*2))
          .build();
        track=player;player.play();
        try {
          for(int i=0;i<chunks.length()&&request==generation;i++){
            JSONArray chunk=chunks.getJSONArray(i);long[] ids=new long[chunk.length()];for(int j=0;j<ids.length;j++)ids[j]=chunk.getLong(j);
            long computeStart=System.nanoTime();float[] audio=synthesize(ids,info);computeNs+=System.nanoTime()-computeStart;
            if(request!=generation)break;
            if(first){lastFirstAudioMs=(System.nanoTime()-start)/1000000;first=false;}
            short[] pcm=new short[audio.length];for(int j=0;j<audio.length;j++)pcm[j]=(short)(Math.max(-1,Math.min(1,audio[j]))*32767);
            submittedSamples+=writeFully(player,pcm,request);
            if(request!=generation)return;
            completedChunks++;
            if(i+1<chunks.length())submittedSamples+=writeFully(player,new short[(int)(info.optDouble("pause_s",0.15)*SAMPLE_RATE)],request);
          }
          if(request!=generation)return;
          if(completedChunks!=chunks.length()||completedChunks==0)throw new java.io.IOException("Voice stopped before all guidance was generated");
          submittedSamples+=writeFully(player,new short[SAMPLE_RATE*OUTPUT_TAIL_MS/1000],request);
          if(request!=generation)return;
          long deadline=System.currentTimeMillis()+Math.max(3000,submittedSamples*1000/SAMPLE_RATE+3000);
          while(request==generation&&(player.getPlaybackHeadPosition()&0xffffffffL)<submittedSamples&&System.currentTimeMillis()<deadline)Thread.sleep(20);
          if(request!=generation)return;
          if((player.getPlaybackHeadPosition()&0xffffffffL)<submittedSamples)throw new java.io.IOException("Audio output ended before guidance finished");
          lastSynthesisMs=computeNs/1000000;lastPlaybackMs=(System.nanoTime()-start)/1000000;lastAudioDurationMs=submittedSamples*1000/SAMPLE_RATE;
        }finally {if(track==player)track=null;try{player.stop();}catch(Exception ignored){}player.release();}
        if(request==generation)result.done(true,"");
      }catch(Exception e){if(request==generation)result.done(false,e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}
    });
  }

  private int writeFully(AudioTrack player,short[] samples,int request) throws Exception {
    int offset=0,stalls=0;
    while(offset<samples.length&&request==generation){
      int n=player.write(samples,offset,Math.min(8192,samples.length-offset),AudioTrack.WRITE_BLOCKING);
      if(n<0)throw new java.io.IOException("Audio output write failed: "+n);
      if(n==0){if(++stalls>100)throw new java.io.IOException("Audio output stalled");Thread.sleep(10);continue;}
      stalls=0;offset+=n;
    }
    return offset;
  }

  private void load(String code) throws Exception {
    if(code.equals(loadedLanguage)&&encoder!=null)return;
    closeLanguageSessions();long start=System.nanoTime();File base=root();
    OrtSession.SessionOptions options=new OrtSession.SessionOptions();options.setIntraOpNumThreads(2);options.setInterOpNumThreads(1);
    try {
      encoder=env.createSession(new File(base,code+"/text_encoder.onnx").getAbsolutePath(),options);
      decoder=env.createSession(new File(base,code+"/flow_decoder.onnx").getAbsolutePath(),options);
      if(vocoder==null)vocoder=env.createSession(new File(base,"vocoder.onnx").getAbsolutePath(),options);
      loadedLanguage=code;lastLoadMs=(System.nanoTime()-start)/1000000;
    }finally {options.close();}
  }
  private Map<String,OnnxTensor> tensors(Object... pairs) throws Exception {
    Map<String,OnnxTensor> values=new HashMap<>();for(int i=0;i<pairs.length;i+=2)values.put((String)pairs[i],OnnxTensor.createTensor(env,pairs[i+1]));return values;
  }
  private void close(Map<String,OnnxTensor> values){for(OnnxTensor t:values.values())t.close();}
  private float[] synthesize(long[] ids,JSONObject info) throws Exception {
    Map<String,OnnxTensor> input=tensors("tokens",new long[][]{ids},"token_lengths",new long[]{ids.length},"language",new long[]{info.getLong("language_id")},"speaker",new long[]{info.getLong("speaker_id")},"style",new long[]{info.getLong("style_id")});
    float[][][] mu,logw;float[][] cond;
    try(OrtSession.Result out=encoder.run(input)){mu=(float[][][])out.get(0).getValue();logw=(float[][][])out.get(1).getValue();cond=(float[][])out.get(2).getValue();}finally{close(input);}
    int count=ids.length;float[] durations=new float[count];double total=0;
    for(int i=0;i<count;i++){durations[i]=(float)(Math.ceil(Math.exp(logw[0][0][i]))*info.getDouble("length_scale"));total+=durations[i];}
    int frames=Math.max(1,(int)total),pad=(frames+1)/2*2;float[][][] target=new float[1][100][pad],mask=new float[1][1][pad];
    int token=0;double end=durations[0];for(int frame=0;frame<frames;frame++){while(token<count-1&&frame>=end){token++;end+=durations[token];}if(frame>=end)continue;mask[0][0][frame]=1;for(int c=0;c<100;c++)target[0][c][frame]=mu[0][c][token];}
    float[][][] x=new float[1][100][pad];Random random=new Random(0);float temperature=(float)info.getDouble("temperature");for(int c=0;c<100;c++)for(int j=0;j<pad;j++)x[0][c][j]=(float)random.nextGaussian()*temperature;
    int steps=info.getInt("timesteps");
    for(int step=0;step<steps;step++){
      input=tensors("x",x,"mask",mask,"mu",target,"t",new float[]{(float)step/steps},"cond",cond);
      float[][][] velocity;
      try(OrtSession.Result out=decoder.run(input)){velocity=(float[][][])out.get(0).getValue();}finally{close(input);}
      for(int c=0;c<100;c++)for(int j=0;j<pad;j++)x[0][c][j]+=velocity[0][c][j]/steps;
    }
    float[][][] mel=new float[1][100][frames];float mean=(float)info.getDouble("mel_mean"),std=(float)info.getDouble("mel_std");
    for(int c=0;c<100;c++)for(int j=0;j<frames;j++)mel[0][c][j]=x[0][c][j]*std+mean;
    input=tensors("mel",mel);float[][][] real,imag;
    try(OrtSession.Result out=vocoder.run(input)){real=(float[][][])out.get(0).getValue();imag=(float[][][])out.get(1).getValue();}finally{close(input);}
    return istft(real[0],imag[0]);
  }
  private float[] istft(float[][] real,float[][] imag){
    int frames=real[0].length,total=FFT+HOP*(frames-1),crop=FFT/2;double[] sum=new double[total],envSum=new double[total];
    org.jtransforms.fft.FloatFFT_1D fft=new org.jtransforms.fft.FloatFFT_1D(FFT);
    double[] window=new double[FFT];for(int n=0;n<FFT;n++)window[n]=0.5-0.5*Math.cos(2*Math.PI*n/FFT);
    float[] spectrum=new float[FFT*2];
    for(int frame=0;frame<frames;frame++){
      java.util.Arrays.fill(spectrum,0);for(int f=0;f<=FFT/2;f++){spectrum[2*f]=real[f][frame];spectrum[2*f+1]=imag[f][frame];}
      for(int f=1;f<FFT/2;f++){spectrum[2*(FFT-f)]=real[f][frame];spectrum[2*(FFT-f)+1]=-imag[f][frame];}
      fft.complexInverse(spectrum,true);int base=frame*HOP;
      for(int n=0;n<FFT;n++){double w=window[n];sum[base+n]+=spectrum[2*n]*w;envSum[base+n]+=w*w;}
    }
    float[] audio=new float[Math.max(0,total-2*crop)];for(int n=0;n<audio.length;n++){int at=n+crop;audio[n]=(float)(sum[at]/Math.max(envSum[at],1e-11));}return audio;
  }
  void stop(){generation++;AudioTrack current=track;if(current!=null){try{current.pause();current.flush();}catch(Exception ignored){}}}
  void release(){stop();worker.execute(this::closeSessions);worker.shutdown();}
  private void closeLanguageSessions(){
    if(encoder!=null){try{encoder.close();}catch(Exception ignored){}encoder=null;}
    if(decoder!=null){try{decoder.close();}catch(Exception ignored){}decoder=null;}
    loadedLanguage=null;
  }
  private void closeSessions(){
    closeLanguageSessions();
    if(vocoder!=null){try{vocoder.close();}catch(Exception ignored){}vocoder=null;}
  }
  String metrics(){return "loadMs="+lastLoadMs+" firstAudioMs="+lastFirstAudioMs+" synthesisMs="+lastSynthesisMs+" playbackMs="+lastPlaybackMs+" audioDurationMs="+lastAudioDurationMs;}
}
