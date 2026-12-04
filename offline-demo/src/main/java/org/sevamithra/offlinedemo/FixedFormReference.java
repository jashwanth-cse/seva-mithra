package org.sevamithra.offlinedemo;

import android.content.res.AssetManager;
import android.graphics.Rect;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Human-audited label positions for exact blank PDF versions; never used for an unrecognized file. */
final class FixedFormReference {
  static final class Field {
    final String id,label,titleTa,tamil,rule,source;
    final JSONObject titles;
    final int page,branch;
    final boolean skip;
    final double x0,y0,x1,y1;
    Field(JSONObject data)throws Exception{
      id=data.getString("id");label=data.getString("label");titleTa=data.getString("titleTa");titles=data.getJSONObject("titles");tamil=data.getString("ta");rule=data.getString("rule");source=data.getString("source");page=data.getInt("page");branch=data.optInt("branch",0);skip=data.getBoolean("skip");
      JSONArray box=data.getJSONArray("box");x0=box.getDouble(0);y0=box.getDouble(1);x1=box.getDouble(2);y1=box.getDouble(3);
    }
    String title(String language){return titles.optString(language,titles.optString("en",label));}
    Rect box(int width,int height,double pdfWidth,double pdfHeight){
      double sx=width/pdfWidth,sy=height/pdfHeight;
      return new Rect((int)Math.floor(x0*sx),(int)Math.floor(y0*sy),(int)Math.ceil(x1*sx),(int)Math.ceil(y1*sy));
    }
  }
  static final class Form {
    final String id,title,sha256;
    final int pages;
    final double[][] pageSizes;
    final List<Field> fields=new ArrayList<>();
    final Map<String,Field> byId=new HashMap<>();
    Form(JSONObject data)throws Exception{
      id=data.getString("id");title=data.getString("title");sha256=data.getString("sha256");pages=data.getInt("pages");
      JSONArray sizes=data.getJSONArray("pageSizes");pageSizes=new double[sizes.length()][2];
      for(int i=0;i<sizes.length();i++){JSONArray size=sizes.getJSONArray(i);pageSizes[i][0]=size.getDouble(0);pageSizes[i][1]=size.getDouble(1);}
      JSONArray entries=data.getJSONArray("fields");for(int i=0;i<entries.length();i++){Field field=new Field(entries.getJSONObject(i));fields.add(field);byId.put(field.id,field);}
    }
    List<Field> page(int number){List<Field> result=new ArrayList<>();for(Field field:fields)if(field.page==number&&!field.skip)result.add(field);return result;}
  }
  private final Map<String,Form> byHash=new HashMap<>();
  FixedFormReference(AssetManager assets)throws Exception{
    JSONObject root=new JSONObject(new String(assets.open("fixed_form_reference.json").readAllBytes(),StandardCharsets.UTF_8));
    JSONArray forms=root.getJSONArray("forms");for(int i=0;i<forms.length();i++){Form form=new Form(forms.getJSONObject(i));byHash.put(form.sha256,form);}
  }
  Form find(String hash,int pages){Form form=byHash.get(hash);return form!=null&&form.pages==pages?form:null;}
}
