package org.sevamithra.offlinedemo;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.app.Instrumentation;
import android.app.Activity;
import android.os.Bundle;
import java.io.ByteArrayOutputStream;

/** Uses invented values only; never reads an on-phone document or UI state. */
public final class Form8AutofillDeviceTest extends Instrumentation {
  @Override public void onCreate(Bundle arguments){super.onCreate(arguments);start();}
  @Override public void onStart(){
    Bundle result=new Bundle();
    try{runSynthetic();result.putString("status","PASS synthetic preview and PDF");finish(Activity.RESULT_OK,result);}
    catch(Throwable e){result.putString("status","FAIL "+e.getClass().getSimpleName()+": "+e.getMessage());finish(Activity.RESULT_CANCELED,result);}
  }
  private void runSynthetic() throws Exception {
    Form8Autofill maker=new Form8Autofill(getTargetContext().getAssets());
    Form8Autofill.Answers answers=new Form8Autofill.Answers();
    answers.assemblyNumber="100";
    answers.assemblyName="SAMPLE CONSTITUENCY";
    answers.applicantName="RAVI KUMAR";
    answers.epicNumber="ABC1234567";
    answers.aadhaarNumber="000000000000";
    answers.mobile="9000000000";
    answers.email="sample@example.test";
    answers.date="01/12/2026";
    answers.place="SAMPLE TOWN";
    if(!maker.validateAnswers(answers).isEmpty())throw new AssertionError("Synthetic answers invalid: "+maker.validateAnswers(answers));
    Bitmap[] blank={Bitmap.createBitmap(1224,1684,Bitmap.Config.ARGB_8888),Bitmap.createBitmap(1224,1684,Bitmap.Config.ARGB_8888)};
    for(Bitmap page:blank)page.eraseColor(Color.WHITE);
    Bitmap first=maker.preview(blank[0],1,answers);
    Bitmap second=maker.preview(blank[1],2,answers);
    if(!hasInk(first)||!hasInk(second))throw new AssertionError("Missing drawn answers");
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    maker.writePdf(blank,answers,out);
    if(out.size()<=2000)throw new AssertionError("PDF too small");
    byte[] bytes=out.toByteArray();
    if(bytes[0]!='%'||bytes[1]!='P'||bytes[2]!='D'||bytes[3]!='F')throw new AssertionError("PDF header missing");
    first.recycle();second.recycle();for(Bitmap page:blank)page.recycle();
  }
  private static boolean hasInk(Bitmap page){
    for(int y=0;y<page.getHeight();y+=2)for(int x=0;x<page.getWidth();x+=2)if(page.getPixel(x,y)!=Color.WHITE)return true;
    return false;
  }
}
