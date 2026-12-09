package org.sevamithra.offlinedemo;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Exact-version answer overlay for Form 8 replacement of EPIC without correction. */
final class Form8Autofill {
  static final int REASON_LOST=0,REASON_DESTROYED=1,REASON_MUTILATED=2;
  static final class Answers {
    String assemblyNumber="",assemblyName="",applicantName="",epicNumber="",aadhaarNumber="";
    String mobile="",email="",date="",place="";
    boolean noAadhaar=false;
    int reason=REASON_LOST;
  }
  private final JSONObject layout,cells,lines,checks;
  final String hash;
  Form8Autofill(AssetManager assets)throws Exception{
    layout=new JSONObject(new String(assets.open("form8_replacement_layout.json").readAllBytes(),StandardCharsets.UTF_8));
    hash=layout.getString("sha256");cells=layout.getJSONObject("cells");lines=layout.getJSONObject("lines");checks=layout.getJSONObject("checks");
  }
  boolean eligible(FixedFormReference.Form form,int purpose){return form!=null&&purpose==3&&
    layout.optString("formId").equals(form.id)&&hash.equals(form.sha256)&&form.pages==2;}
  static List<String> validate(Answers a){
    ArrayList<String> errors=new ArrayList<>();
    if(!a.assemblyNumber.matches("[0-9]{1,3}"))errors.add("assembly_number");
    if(!a.assemblyName.matches("[A-Za-z .'-]{2,36}"))errors.add("assembly_name");
    if(!a.applicantName.matches("[A-Za-z .'-]{2,22}"))errors.add("applicant_name");
    if(!a.epicNumber.matches("[A-Z0-9]{10}"))errors.add("epic_number");
    if(a.noAadhaar){if(!a.aadhaarNumber.isEmpty())errors.add("aadhaar_number");}
    else if(!a.aadhaarNumber.matches("[0-9]{12}"))errors.add("aadhaar_number");
    if(!a.mobile.isEmpty()&&!a.mobile.matches("[0-9]{10}"))errors.add("mobile_self");
    if(!a.email.isEmpty()&&(a.email.length()>60||!a.email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")))errors.add("email_self");
    if(a.reason<0||a.reason>2)errors.add("reason");
    try{LocalDate d=LocalDate.parse(a.date,DateTimeFormatter.ofPattern("dd/MM/uuuu",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT));if(d.isAfter(LocalDate.now()))errors.add("declaration_date");}
    catch(Exception e){errors.add("declaration_date");}
    if(!a.place.matches("[A-Za-z .'-]{2,25}"))errors.add("declaration_place");
    return errors;
  }
  List<String> validateAnswers(Answers a){
    List<String> errors=validate(a);
    try{
      for(String key:new String[]{"assembly_number","assembly_name","epic_number","email_self","declaration_date","declaration_place"}){
        String value=key.equals("assembly_number")?a.assemblyNumber:key.equals("assembly_name")?a.assemblyName.toUpperCase(Locale.ROOT):
          key.equals("epic_number")?a.epicNumber:key.equals("email_self")?a.email:key.equals("declaration_date")?a.date:a.place.toUpperCase(Locale.ROOT);
        JSONObject spec=lines.getJSONObject(key);Paint paint=textPaint((float)spec.getDouble("fontSize"));
        if(paint.measureText(value)>(float)spec.getDouble("maxWidth")&&!errors.contains(key))errors.add(key);
      }
    }catch(Exception e){if(!errors.contains("layout"))errors.add("layout");}
    return errors;
  }
  Bitmap preview(Bitmap original,int page,Answers a)throws Exception{
    Bitmap copy=original.copy(Bitmap.Config.ARGB_8888,true);
    Canvas canvas=new Canvas(copy);canvas.save();canvas.scale(copy.getWidth()/612f,copy.getHeight()/841.68f);draw(canvas,page,a);canvas.restore();return copy;
  }
  void writePdf(Bitmap[] originals,Answers a,OutputStream out)throws Exception{
    if(originals.length!=2||!validateAnswers(a).isEmpty())throw new IllegalArgumentException("Incomplete form answers");
    PdfDocument document=new PdfDocument();
    try{
      for(int index=0;index<2;index++){
        PdfDocument.Page page=document.startPage(new PdfDocument.PageInfo.Builder(612,842,index+1).create());
        Canvas canvas=page.getCanvas();
        Paint imagePaint=new Paint(Paint.FILTER_BITMAP_FLAG);
        canvas.drawBitmap(originals[index],null,new RectF(0,0,612,841.68f),imagePaint);
        draw(canvas,index+1,a);document.finishPage(page);
      }
      document.writeTo(out);
    }finally{document.close();}
  }
  private void draw(Canvas canvas,int page,Answers a)throws Exception{
    putCells(canvas,"applicant_name",page,a.applicantName.toUpperCase(Locale.ROOT));
    if(!a.noAadhaar)putCells(canvas,"aadhaar_number",page,a.aadhaarNumber);
    if(!a.mobile.isEmpty())putCells(canvas,"mobile_self",page,a.mobile);
    putLine(canvas,"assembly_number",page,a.assemblyNumber);
    putLine(canvas,"assembly_name",page,a.assemblyName.toUpperCase(Locale.ROOT));
    putLine(canvas,"epic_number",page,a.epicNumber);
    if(!a.email.isEmpty())putLine(canvas,"email_self",page,a.email);
    putLine(canvas,"declaration_date",page,a.date);
    putLine(canvas,"declaration_place",page,a.place.toUpperCase(Locale.ROOT));
    putCheck(canvas,a.noAadhaar?"aadhaar_unavailable":"aadhaar_provided",page);
    putCheck(canvas,"replacement_purpose",page);
    putCheck(canvas,a.reason==REASON_LOST?"reason_lost":a.reason==REASON_DESTROYED?"reason_destroyed":"reason_mutilated",page);
  }
  private void putCells(Canvas canvas,String key,int page,String value)throws Exception{
    JSONObject spec=cells.getJSONObject(key);if(spec.getInt("page")!=page)return;
    JSONArray edges=spec.getJSONArray("edges");if(value.length()>edges.length()-1)throw new IllegalArgumentException("Answer exceeds printed cells: "+key);
    Paint paint=textPaint(8);float baseline=(float)spec.getDouble("top")+10.4f;
    for(int i=0;i<value.length();i++){
      String ch=value.substring(i,i+1);float center=(float)((edges.getDouble(i)+edges.getDouble(i+1))/2);
      canvas.drawText(ch,center-paint.measureText(ch)/2,baseline,paint);
    }
  }
  private void putLine(Canvas canvas,String key,int page,String value)throws Exception{
    JSONObject spec=lines.getJSONObject(key);if(spec.getInt("page")!=page)return;
    Paint paint=textPaint((float)spec.getDouble("fontSize"));
    if(paint.measureText(value)>(float)spec.getDouble("maxWidth"))throw new IllegalArgumentException("Answer exceeds line: "+key);
    canvas.drawText(value,(float)spec.getDouble("x"),(float)spec.getDouble("baseline"),paint);
  }
  private void putCheck(Canvas canvas,String key,int page)throws Exception{
    JSONObject spec=checks.getJSONObject(key);if(spec.getInt("page")!=page)return;
    Paint paint=textPaint(11);float x=(float)spec.getDouble("x"),y=(float)spec.getDouble("y");
    canvas.drawText("X",x-paint.measureText("X")/2,y+3.5f,paint);
  }
  private static Paint textPaint(float size){Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);paint.setColor(Color.BLACK);paint.setTextSize(size);paint.setTypeface(android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.NORMAL));return paint;}
}
