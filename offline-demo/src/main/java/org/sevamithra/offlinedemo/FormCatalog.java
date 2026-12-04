package org.sevamithra.offlinedemo;

import android.content.res.AssetManager;
import android.graphics.Rect;
import com.google.mlkit.vision.text.Text;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Versioned, local allow-list. Unknown or ambiguous forms never receive guidance. */
final class FormCatalog {
  static final class Field {
    final String id;
    final int page;
    final List<String> aliases;
    Field(JSONObject data) throws Exception {
      id=data.getString("id"); page=data.getInt("page");
      aliases=new ArrayList<>();JSONArray values=data.getJSONArray("aliases");
      for(int i=0;i<values.length();i++)aliases.add(normalize(values.getString(i)));
    }
  }
  static final class Form {
    final String id,title,source;
    final List<String> anchors;
    final List<Field> fields;
    Form(JSONObject data) throws Exception {
      id=data.getString("id");title=data.getString("title");source=data.getString("source");
      anchors=new ArrayList<>();JSONArray a=data.getJSONArray("anchors");
      for(int i=0;i<a.length();i++)anchors.add(normalize(a.getString(i)));
      fields=new ArrayList<>();JSONArray f=data.getJSONArray("fields");
      for(int i=0;i<f.length();i++)fields.add(new Field(f.getJSONObject(i)));
    }
  }
  static final class Label {
    final Field field;
    final String text;
    final Rect box;
    final double lexicalScore;
    final String pass;
    Label(Field field,String text,Rect box,double score,String pass){
      this.field=field;this.text=text;this.box=box;this.lexicalScore=score;this.pass=pass;
    }
  }
  private final List<Form> forms=new ArrayList<>();
  private final List<List<String>> unsupportedAnchors=new ArrayList<>();

  FormCatalog(AssetManager assets) throws Exception {
    JSONObject catalog=new JSONObject(new String(assets.open("form_catalog.json").readAllBytes(),StandardCharsets.UTF_8));
    JSONArray array=catalog.getJSONArray("forms");
    for(int i=0;i<array.length();i++)forms.add(new Form(array.getJSONObject(i)));
    JSONArray unsupported=catalog.getJSONArray("knownButUnsupported");
    for(int i=0;i<unsupported.length();i++){
      List<String> anchors=new ArrayList<>();JSONArray values=unsupported.getJSONObject(i).getJSONArray("anchors");
      for(int j=0;j<values.length();j++)anchors.add(normalize(values.getString(j)));
      unsupportedAnchors.add(anchors);
    }
  }

  Form find(String id){for(Form form:forms)if(form.id.equals(id))return form;return null;}

  Form identify(Text ocr){
    String text=normalize(ocr.getText());
    Form winner=null;int best=0,runnerUp=0;
    for(Form form:forms){
      int score=anchorScore(text,form.anchors);
      if(score>best){runnerUp=best;best=score;winner=form;}
      else if(score>runnerUp)runnerUp=score;
    }
    return best>=2&&best>runnerUp?winner:null;
  }

  boolean isKnownUnsupported(Text ocr){
    String text=normalize(ocr.getText());
    for(List<String> anchors:unsupportedAnchors)if(anchorScore(text,anchors)>=2)return true;
    return false;
  }

  private static int anchorScore(String full,List<String> anchors){
    int score=0;for(String a:anchors)if(full.contains(a))score++;return score;
  }

  /** Pass 1 exact/contained alias, then pass 2 conservative OCR-tolerant similarity. */
  List<Label> locate(Form form,Text ocr,int page){
    if(form==null)return Collections.emptyList();
    List<Text.Line> lines=new ArrayList<>();
    for(Text.TextBlock block:ocr.getTextBlocks())lines.addAll(block.getLines());
    Map<String,Label> selected=new HashMap<>();
    for(int pass=1;pass<=2;pass++)for(Text.Line line:lines){
      String normalized=normalize(line.getText());
      if(normalized.isEmpty()||normalized.length()>125||normalized.contains("i am not able to furnish"))continue;
      Field bestField=null;double best=0,second=0;
      for(Field field:form.fields){
        if(field.page!=page)continue;
        for(String alias:field.aliases){
          double s=pass==1?exactScore(normalized,alias):fuzzyScore(normalized,alias);
          if(s>best){second=best;best=s;bestField=field;}
          else if(s>second&&!field.equals(bestField))second=s;
        }
      }
      double threshold=pass==1?0.90:0.82;
      if(bestField==null||best<threshold||best-second<0.10)continue;
      Rect box=line.getBoundingBox();if(box==null)continue;
      Label prior=selected.get(bestField.id);
      if(prior!=null){
        // ML Kit's block order can put a lower duplicate label before the
        // upper one. For a field with several printed aliases, guide from the
        // first visible label instead of the first OCR result.
        if(pass==2&&prior.pass.equals("alias"))continue;
        if(prior.box.top<box.top||(prior.box.top==box.top&&prior.lexicalScore>=best))continue;
      }
      selected.put(bestField.id,new Label(bestField,line.getText(),box,best,pass==1?"alias":"fuzzy"));
    }
    // The UIDAI form prints Gender and Date of Birth on the same OCR line.
    // Use the word's own box so we never highlight the neighbouring field.
    if(form.id.equals("uidai-form-1-adult-en")&&page==1&&!selected.containsKey("uidai1_gender")){
      Field gender=null;for(Field field:form.fields)if(field.id.equals("uidai1_gender"))gender=field;
      if(gender!=null)for(Text.Line line:lines){
        String lineText=normalize(line.getText());
        Rect lineBox=line.getBoundingBox();
        if(!lineText.contains("gender")||lineText.contains("third gender")||lineBox==null||lineBox.top>750)continue;
        for(Text.Element element:line.getElements()){
          String word=normalize(element.getText());
          if((word.equals("gender")||word.equals("b gender"))&&element.getBoundingBox()!=null){
            selected.put(gender.id,new Label(gender,element.getText(),element.getBoundingBox(),1,"element"));break;
          }
        }
        if(!selected.containsKey(gender.id)&&lineText.contains("female")){
          Rect genderSection=new Rect(lineBox);
          genderSection.right=Math.min(genderSection.right,genderSection.left+300);
          selected.put(gender.id,new Label(gender,line.getText(),genderSection,0.96,"section"));
        }
        if(selected.containsKey(gender.id))break;
      }
    }
    List<Label> result=new ArrayList<>(selected.values());
    result.sort((a,b)->Integer.compare(a.box.top,b.box.top));
    return result;
  }

  private static double exactScore(String value,String alias){
    if(value.equals(alias))return 1.0;
    if(alias.split(" ").length==1){
      return value.matches("^(?:[0-9]+|[a-z])? ?"+java.util.regex.Pattern.quote(alias)+"$")?0.96:0;
    }
    if(value.contains(alias)&&value.length()<=alias.length()+55)return 0.96;
    return 0;
  }
  private static double fuzzyScore(String value,String alias){
    if(alias.length()<8||value.length()>alias.length()+25)return 0;
    Set<String> a=new HashSet<>();for(String part:alias.split(" "))if(part.length()>2)a.add(part);
    Set<String> v=new HashSet<>();for(String part:value.split(" "))if(part.length()>2)v.add(part);
    if(a.isEmpty())return 0;
    int shared=0;for(String part:a)if(v.contains(part))shared++;
    double token=(double)shared/a.size();
    if(token<0.65)return 0;
    double edit=1.0-(double)distance(value,alias)/Math.max(value.length(),alias.length());
    return 0.55*token+0.45*edit;
  }
  private static int distance(String a,String b){
    int[] old=new int[b.length()+1],next=new int[b.length()+1];
    for(int j=0;j<=b.length();j++)old[j]=j;
    for(int i=1;i<=a.length();i++){
      next[0]=i;
      for(int j=1;j<=b.length();j++)next[j]=Math.min(Math.min(next[j-1]+1,old[j]+1),old[j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));
      int[] swap=old;old=next;next=swap;
    }
    return old[b.length()];
  }
  static String normalize(String value){
    return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ").replaceAll(" +"," ").trim();
  }
}
