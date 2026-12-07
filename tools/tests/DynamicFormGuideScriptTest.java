package org.sevamithra.offlinedemo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** JVM-only checks; no Android device, emulator, or network required. */
public final class DynamicFormGuideScriptTest {
  private static DynamicFormGuide.Line line(String text,int y){return new DynamicFormGuide.Line(text,30,y,500,y+25);}
  private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
  private static DynamicFormGuide.Field one(String text,String expected){
    List<DynamicFormGuide.Field> result=DynamicFormGuide.detect(Arrays.asList(line(text,100)));
    check(result.size()==1,text+" did not yield one field");
    check(result.get(0).type.equals(expected),text+" classified as "+result.get(0).type);
    return result.get(0);
  }
  public static void main(String[] args){
    String[][] examples={{"Applicant's full name","name"},{"Father's name","relative_name"},{"Date of birth (DD/MM/YYYY)","dob"},{"Email ID (if available)","email"},{"Mobile Number","mobile"},{"Present Residential Address","address"},{"PIN Code","pin"},{"PAN Number","pan"},{"Aadhaar Number (if allotted)","aadhaar"},{"EPIC No.","epic"},{"Proof of Address","proof"},{"Gender","gender"},{"Signature of Applicant","signature"},{"Place of Birth","birth_place"},{"Marital Status","marital_status"},{"Nationality","nationality"},{"Educational Qualification","education"},{"Occupation","occupation"},{"Previous Passport Number","previous_document"},{"Class of Vehicle (COV)","vehicle_class"}};
    for(String[] pair:examples){DynamicFormGuide.Field field=one(pair[0],pair[1]);for(String lang:new String[]{"en","ta"}){check(!DynamicFormGuide.title(field,lang).isEmpty(),pair[0]+" title");check(DynamicFormGuide.guidance(field,lang).length()>35,pair[0]+" guidance");}}
    DynamicFormGuide.Field email=one("Email ID (if available)","email");
    check(email.optional,"optional cue was lost");
    check(DynamicFormGuide.guidance(email,"en").contains("leave it blank"),"English optional guidance missing");
    check(DynamicFormGuide.guidance(email,"ta").contains("காலியாக"),"Tamil optional guidance missing");
    DynamicFormGuide.Field aadhaar=one("Aadhaar Number (if allotted)","aadhaar");
    check(aadhaar.conditional,"conditional cue was lost");
    check(DynamicFormGuide.guidance(aadhaar,"ta").contains("பொருந்தினால்"),"Tamil condition missing");
    check(!one("Father/Legal Guardian's Full Name (including surname, if any)","relative_name").optional,
          "A surname qualifier must not make the whole father/guardian name optional");
    check(!DynamicFormGuide.guidance(one("Proof of Identity","proof"),"en").contains("accepted: "),"No accepted-document list may be invented");
    List<DynamicFormGuide.Line> rejected=Arrays.asList(line("For office use only",10),line("Application Number",40),line("Signature of verifying officer",70),line("Please attach proof of address",100),line("நிரப்ப வேண்டிய பெயர்",130),line("Random unexplained clause",160),line("I hereby declare that the information is true",190));
    check(DynamicFormGuide.detect(rejected).isEmpty(),"Non-user fields or unsupported script were assigned guidance");
    List<DynamicFormGuide.Field> sorted=DynamicFormGuide.detect(Arrays.asList(line("Mobile Number",400),line("Full Name",100),line("Mobile Number",405),line("Email ID",300)));
    check(sorted.size()==3&&sorted.get(0).type.equals("name")&&sorted.get(1).type.equals("email")&&sorted.get(2).type.equals("mobile"),"Order or duplicate handling failed");
    List<DynamicFormGuide.Line> noisy=new ArrayList<>();noisy.add(line("No. & Name of Assembly Constituency",15));noisy.add(line("First Name followed by Middle Name",80));noisy.add(line("Surname (if any)",120));noisy.add(line("(4) Email ID of Self (if available)",170));
    List<DynamicFormGuide.Field> noisyResult=DynamicFormGuide.detect(noisy);
    check(noisyResult.size()>=2,"OCR-like form labels should be recoverable");
    check(one("Have you ever been issued a previous passport? If yes, give the previous passport number and place and date of issue as printed on the old passport.","previous_document").label.length()>105,"Long conditional questions must remain candidates");
    System.out.println("PASS: 20 typed fields, English/Tamil dynamic guidance, long questions, optional/conditional cues, abstention, geometry order, OCR-like labels");
  }
}
