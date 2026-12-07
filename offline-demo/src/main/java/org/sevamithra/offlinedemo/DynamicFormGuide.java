package org.sevamithra.offlinedemo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Conservative, runtime guide for previously unknown English-printed forms. */
final class DynamicFormGuide {
  static final class Line {
    final String text;
    final int left,top,right,bottom;
    Line(String text,int left,int top,int right,int bottom){this.text=text;this.left=left;this.top=top;this.right=right;this.bottom=bottom;}
  }
  static final class Field {
    final String type,label;
    final int left,top,right,bottom;
    final boolean optional,conditional;
    Field(String type,Line line,boolean optional,boolean conditional){this.type=type;this.label=line.text.trim();this.left=line.left;this.top=line.top;this.right=line.right;this.bottom=line.bottom;this.optional=optional;this.conditional=conditional;}
  }
  private static final Pattern OFFICE=Pattern.compile("(?i)\\b(for office use|to be filled by (the )?office|official use only|application (no|number)|form (no|number)|acknowledg(e)?ment|receipt no|signature of (the )?(verifying )?(officer|verifier)|fee paid|verification by officer)\\b");
  // "if any" often qualifies only a subpart (e.g. surname), not the whole field.
  private static final Pattern OPTIONAL=Pattern.compile("(?i)\\b(optional|if available|not mandatory)\\b");
  private static final Pattern CONDITIONAL=Pattern.compile("(?i)\\b(if applicable|where applicable|only if|if allotted|if married)\\b");
  private static final Pattern SENTENCE=Pattern.compile("(?i)^(please|note|instructions?|attach|enclose|submit|read|i hereby|i declare|you must)\\b");

  static List<Field> detect(List<Line> lines){
    List<Field> found=new ArrayList<>();
    for(Line line:lines){
      String raw=line.text==null?"":line.text.trim();
      if(raw.length()<3||line.right<=line.left||line.bottom<=line.top||OFFICE.matcher(raw).find()||SENTENCE.matcher(raw).find())continue;
      // Latin-only OCR is bundled. Never pretend an Indic-script label was read.
      if(raw.codePoints().anyMatch(cp->cp>=0x0900&&cp<=0x0D7F))continue;
      String clean=raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]+"," ").replaceAll("\\s+"," ").trim();
      String type=type(clean);
      if(type==null)continue;
      found.add(new Field(type,line,OPTIONAL.matcher(raw).find(),CONDITIONAL.matcher(raw).find()));
    }
    found.sort(Comparator.comparingInt((Field f)->f.top).thenComparingInt(f->f.left));
    List<Field> dedup=new ArrayList<>();
    for(Field field:found){
      boolean duplicate=false;
      for(Field prior:dedup)if(prior.type.equals(field.type)&&Math.abs(prior.top-field.top)<Math.max(20,field.bottom-field.top)*2){duplicate=true;break;}
      if(!duplicate)dedup.add(field);
    }
    return dedup;
  }

  private static String type(String s){
    if(s.matches(".*\\b(father|mother|husband|wife|spouse|guardian|relative)\\b.*\\bname\\b.*")||s.matches(".*\\bname\\b.*\\b(father|mother|husband|wife|spouse|guardian|relative)\\b.*"))return "relative_name";
    if(s.matches(".*\\b(place of birth|birth place|born at)\\b.*"))return "birth_place";
    if(s.matches(".*\\b(marital status|married|unmarried|divorced|widowed)\\b.*"))return "marital_status";
    if(s.matches(".*\\b(nationality|citizenship)\\b.*"))return "nationality";
    if(s.matches(".*\\b(qualification|education|educational)\\b.*"))return "education";
    if(s.matches(".*\\b(occupation|profession|employment)\\b.*"))return "occupation";
    if(s.matches(".*\\b(previous|old|existing)\\b.*\\b(passport|licen[cs]e)\\b.*"))return "previous_document";
    if(s.matches(".*\\b(class of vehicle|vehicle class|cov)\\b.*"))return "vehicle_class";
    if(s.matches(".*\\b(aadhaar|aadhar)\\b.*\\b(no|number|details)\\b.*"))return "aadhaar";
    if(s.matches(".*\\b(pan)\\b.*\\b(no|number)\\b.*"))return "pan";
    if(s.matches(".*\\b(epic|voter id|voter card)\\b.*\\b(no|number)\\b.*"))return "epic";
    if(s.matches(".*\\b(e mail|email|mail id)\\b.*"))return "email";
    if(s.matches(".*\\b(mobile|phone|telephone|contact)\\b.*\\b(no|number|details)?\\b.*"))return "mobile";
    if(s.matches(".*\\b(date of birth|birth date|dob)\\b.*"))return "dob";
    if(s.matches(".*\\b(proof of identity|identity proof|proof of address|address proof|age proof|proof of date of birth|supporting document|documents enclosed)\\b.*"))return "proof";
    if(s.matches(".*\\b(address|residence|residential)\\b.*"))return "address";
    if(s.matches(".*\\b(full name|applicant s name|name of applicant|your name|first name|middle name|surname|last name)\\b.*"))return "name";
    if(s.matches(".*\\b(gender|sex)\\b.*"))return "gender";
    if(s.matches(".*\\b(declaration|signature|thumb impression)\\b.*"))return "signature";
    if(s.matches(".*\\b(pin code|postal code|pincode|zip code)\\b.*"))return "pin";
    return null;
  }

  static String title(Field field,String language){
    boolean tamil="ta".equals(language);
    switch(field.type){
      case "relative_name":return tamil?"உறவினர் பெயர்":"Relative's name";
      case "birth_place":return tamil?"பிறந்த இடம்":"Place of birth";
      case "marital_status":return tamil?"திருமண நிலை":"Marital status";
      case "nationality":return tamil?"குடியுரிமை":"Nationality or citizenship";
      case "education":return tamil?"கல்வித் தகுதி":"Education";
      case "occupation":return tamil?"தொழில்":"Occupation";
      case "previous_document":return tamil?"முந்தைய ஆவணம்":"Previous document";
      case "vehicle_class":return tamil?"வாகன வகை":"Vehicle class";
      case "aadhaar":return tamil?"ஆதார் எண்":"Aadhaar number";
      case "pan":return tamil?"PAN எண்":"PAN number";
      case "epic":return tamil?"வாக்காளர் அட்டை எண்":"Voter card number";
      case "email":return tamil?"மின்னஞ்சல் முகவரி":"Email address";
      case "mobile":return tamil?"கைபேசி எண்":"Mobile number";
      case "dob":return tamil?"பிறந்த தேதி":"Date of birth";
      case "address":return tamil?"முகவரி":"Address";
      case "proof":return tamil?"சான்று ஆவணம்":"Supporting document";
      case "name":return tamil?"உங்கள் பெயர்":"Your name";
      case "gender":return tamil?"பாலினம்":"Gender";
      case "signature":return tamil?"கையொப்பம்":"Signature or declaration";
      default:return tamil?"அஞ்சல் குறியீடு":"PIN code";
    }
  }

  static String guidance(Field field,String language){
    boolean tamil="ta".equals(language);
    String main;
    switch(field.type){
      case "relative_name":main=tamil?"படிவத்தில் கேட்டிருக்கும் உறவினரின் பெயரை, அவருடைய ஆவணத்தில் இருப்பதைப் பார்த்து இங்கே எழுதுங்க.":"Write the requested relative's name here. Check its spelling against that person's document.";break;
      case "birth_place":main=tamil?"நீங்க பிறந்த ஊர் அல்லது நகரம், மாவட்டம், மாநிலம் எது கேட்கப்பட்டிருக்கோ அதை இங்கே நிரப்புங்க. பிறந்த தேதியையும் பிறந்த இடத்தையும் குழப்பிக்காதீங்க.":"Fill in the place where you were born. Include the town, district or state only where this form asks for them. This is different from your date of birth.";break;
      case "marital_status":main=tamil?"உங்களுக்குப் பொருந்தும் திருமண நிலையை இங்குள்ள தேர்வுகளில் குறிக்குங்க. படிவத்தில் உள்ள தேர்வுகளை முதலில் படிச்சுப் பாருங்க.":"Choose your current marital status from the options printed here. Read the choices before marking one.";break;
      case "nationality":main=tamil?"உங்க குடியுரிமை அல்லது தேசியம் எது என்று இந்த இடம் கேட்கிறதோ அதைப் பார்த்து நிரப்புங்க. தெரியாவிட்டால் ஊகிக்காதீங்க.":"Enter the nationality or citizenship this field asks for. If you are unsure of your status, do not guess.";break;
      case "education":main=tamil?"படிவத்தில் கேட்டிருக்கும் கல்வித் தகுதியை மட்டும் இங்கே தேர்வு செய்யுங்க அல்லது எழுதுங்க. கொடுக்கப்பட்ட தேர்வுகளைப் பார்த்து உங்களுக்குப் பொருந்துவதைத் தேர்ந்தெடுங்க.":"Select or write the education level this form asks for. Choose the option that actually applies to you.";break;
      case "occupation":main=tamil?"உங்க தற்போதைய வேலை அல்லது தொழில் எது என்று இங்கே நிரப்புங்க. படிவத்தில் தேர்வுகள் இருந்தால் பொருந்துவதைத் தேர்ந்தெடுங்க.":"Enter your current occupation here, or select the matching option if the form provides choices.";break;
      case "previous_document":main=tamil?"முன்பு வழங்கப்பட்ட பாஸ்போர்ட் அல்லது ஓட்டுநர் உரிமம் பற்றிக் கேட்டிருந்தால், அந்த ஆவணத்தில் இருக்கும் விவரத்தைப் பார்த்து நிரப்புங்க. உங்களிடம் அது இல்லையென்றால் படிவத்தில் உள்ள நிபந்தனையைப் பாருங்க.":"If you have the earlier passport or licence requested here, copy the details from it. If you do not, follow the condition printed on this form.";break;
      case "vehicle_class":main=tamil?"எந்த வகை வாகனத்துக்காக விண்ணப்பிக்கிறீங்க என்று இங்குள்ள பட்டியலில் பார்த்து அந்த வகையை மட்டும் குறிக்குங்க.":"Mark the vehicle class you are applying for from the options printed here.";break;
      case "aadhaar":main=tamil?"உங்களிடம் ஆதார் எண் இருந்தால், ஆதார் அட்டையைப் பார்த்து இங்கே நிரப்புங்க. இல்லாவிட்டால் படிவத்தில் உள்ள வழியைப் பாருங்க.":"If you have an Aadhaar number, copy it from your Aadhaar card. If not, check what this form says to do.";break;
      case "pan":main=tamil?"உங்களிடம் பான் எண் இருந்தால், பான் அட்டையைப் பார்த்து ஒவ்வொரு எழுத்தையும் எண்ணையும் சரிபார்த்து நிரப்புங்க.":"If you have a PAN number, copy it from your PAN card. Check every letter and digit.";break;
      case "epic":main=tamil?"உங்களிடம் வாக்காளர் அட்டை இருந்தால், அதிலுள்ள எண்ணைப் பார்த்து இங்கே நிரப்புங்க.":"If you have a voter card, copy its number here. Check each character.";break;
      case "email":main=tamil?"நீங்க பயன்படுத்தும் மின்னஞ்சல் முகவரியை இங்கே எழுதுங்க. எழுதின பிறகு எழுத்துகளையும் குறிகளையும் சரிபாருங்க.":"Write an email address you use here. Check its letters and symbols after writing.";break;
      case "mobile":main=tamil?"நீங்க பயன்படுத்தும் கைபேசி எண்ணை இங்கே நிரப்புங்க. ஒவ்வொரு எண்ணையும் சரிபாருங்க.":"Write a mobile number you use here. Check every digit.";break;
      case "dob":main=tamil?"உங்க பிறந்த தேதியை, படிவம் கேட்கும் வரிசையில் இங்கே நிரப்புங்க. உங்க ஆவணத்தைப் பார்த்து தேதியைச் சரிபாருங்க.":"Write your date of birth in the order printed on the form. Check the date against your document.";break;
      case "address":main=tamil?"படிவம் கேட்கும் முகவரியை, ஒவ்வொரு பகுதியாக இங்கே நிரப்புங்க. அஞ்சல் குறியீட்டையும் சரிபாருங்க.":"Write the address this form asks for, one part at a time. Check the PIN code too.";break;
      case "proof":main=tamil?"இந்த இடத்தில் கேட்டுள்ள சான்று ஆவணத்தைப் பற்றி படிவத்தின் வழிமுறையைப் பாருங்க. ஏற்றுக்கொள்ளும் ஆவணங்கள் படிவத்துக்கு மாறலாம். ஊகித்து தேர்வு செய்யாதீங்க.":"Check this form's instructions for the proof requested here. Accepted documents vary by form, so do not guess.";break;
      case "name":main=tamil?"உங்க பெயரை இந்த இடத்தில் நிரப்புங்க. எந்த மொழியில் அல்லது எந்த வரிசையில் எழுதணும்னு படிவத்தில் பார்த்து, ஆவணத்தில் உள்ள எழுத்துகளைச் சரிபாருங்க.":"Write your name here. Check the form's language and order, then compare the spelling with your document.";break;
      case "gender":main=tamil?"இந்தப் பகுதியில் உள்ள தேர்வுகளைப் பார்த்து, உங்களுக்குப் பொருந்தும் ஒன்றை மட்டும் குறிக்குங்க.":"Look at the choices in this section and mark the one that applies to you.";break;
      case "signature":main=tamil?"இந்தப் பகுதியில் யார் கையொப்பமிட வேண்டும் என்று படிவத்தில் பார்த்து, சரியான இடத்தில் மட்டும் கையொப்பமிடுங்க.":"Check who this form asks to sign, then sign only in the requested place.";break;
      default:main=tamil?"முகவரிக்கான அஞ்சல் குறியீட்டை இங்கே நிரப்புங்க. எண்ணைச் சரிபாருங்க.":"Write the PIN code for the requested address here. Check every digit.";
    }
    if(field.optional)main+=tamil?" படிவத்தில் இது விருப்பமானது என்று இருந்தால், தகவல் இல்லாதபோது காலியாக விடலாம்.":" If this form marks it optional, you may leave it blank when you do not have that information.";
    if(field.conditional)main+=tamil?" இது உங்களுக்குப் பொருந்தினால் மட்டும் நிரப்புங்க.":" Fill this only if the printed condition applies to you.";
    return main;
  }
}
