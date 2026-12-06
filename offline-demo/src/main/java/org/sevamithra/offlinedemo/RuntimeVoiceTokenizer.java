package org.sevamithra.offlinedemo;

import android.content.res.AssetManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

/** Tokenizes newly composed guidance with the pinned voice character vocab. */
final class RuntimeVoiceTokenizer {
  private final JSONObject vocab;
  RuntimeVoiceTokenizer(AssetManager assets) throws Exception {
    vocab=new JSONObject(new String(assets.open("tts/runtime_vocab.json").readAllBytes(),StandardCharsets.UTF_8));
  }
  JSONArray chunks(String language,String text) throws Exception {
    if(!language.equals("en")&&!language.equals("ta"))throw new IllegalArgumentException("Runtime voice supports English and Tamil only");
    JSONObject symbols=vocab.getJSONObject(language);
    String normalized=Normalizer.normalize(text,Normalizer.Form.NFC).replaceAll("\\s+"," ").trim();
    if(normalized.isEmpty()||normalized.length()>900)throw new IllegalArgumentException("Invalid runtime speech text");
    JSONArray result=new JSONArray();
    // Keep each synthesis chunk short enough to bound peak RAM and latency.
    for(String sentence:normalized.split("(?<=[.!?])\\s+")){
      String remaining=sentence.trim();
      while(!remaining.isEmpty()){
        int end=Math.min(110,remaining.length());
        if(end<remaining.length()){
          int breakAt=remaining.lastIndexOf(' ',end);
          if(breakAt>35)end=breakAt;
          while(end>1&&Character.getType(remaining.charAt(end))==Character.NON_SPACING_MARK)end--;
        }
        String piece=remaining.substring(0,end).trim();
        remaining=remaining.substring(end).trim();
        if(piece.isEmpty())continue;
        JSONArray ids=new JSONArray();ids.put(0);
        int letters=0;
        for(int i=0;i<piece.length();){
          int cp=piece.codePointAt(i);String symbol=new String(Character.toChars(cp));i+=Character.charCount(cp);
          if(!symbols.has(symbol))throw new IllegalArgumentException("Speech character unavailable for "+language);
          ids.put(symbols.getInt(symbol));ids.put(0);
          if(Character.isLetter(cp))letters++;
        }
        if(letters>0)result.put(ids);
      }
    }
    if(result.length()==0)throw new IllegalArgumentException("No speakable text");
    return result;
  }
}
