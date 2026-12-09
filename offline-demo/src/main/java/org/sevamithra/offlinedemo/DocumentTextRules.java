package org.sevamithra.offlinedemo;

import java.util.ArrayList;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conservative candidate extraction. Format checks do not establish document authenticity. */
final class DocumentTextRules {
  static final String AADHAAR="aadhaar_card", PAN="pan_card", DL="driving_licence", VOTER="voter_id_card";
  static final class Candidate {
    final String field,value;
    final int line;
    Candidate(String field,String value,int line){this.field=field;this.value=value;this.line=line;}
  }
  static final class LocatedLine {
    final String text;
    final int left,top,right,bottom,page;
    LocatedLine(String text,int left,int top,int right,int bottom,int page){
      this.text=text;this.left=left;this.top=top;this.right=right;this.bottom=bottom;this.page=page;
    }
  }
  static final class Result {
    final String type,status;
    final Map<String,Candidate> values;
    Result(String type,String status,Map<String,Candidate> values){this.type=type;this.status=status;this.values=Collections.unmodifiableMap(values);}
  }
  private static final Pattern PAN_NUMBER=Pattern.compile("(?<![A-Z0-9])[A-Z]{5}[0-9]{4}[A-Z](?![A-Z0-9])");
  private static final Pattern AADHAAR_NUMBER=Pattern.compile("(?<![0-9])(?:[0-9]{4}[ -]?){2}[0-9]{4}(?![0-9])");
  private static final Pattern VIRTUAL_ID=Pattern.compile("(?<![0-9])(?:[0-9]{4}[ -]?){3}[0-9]{4}(?![0-9])");
  private static final Pattern DL_NUMBER=Pattern.compile("(?<![A-Z0-9])[A-Z]{2}[ -]?[0-9]{2}[ -]?[0-9]{4}[ -]?[0-9]{7}(?![A-Z0-9])");
  private static final Pattern EPIC_NUMBER=Pattern.compile("(?<![A-Z0-9])[A-Z]{3}[0-9]{7}(?![A-Z0-9])");
  private static final Pattern NAME=Pattern.compile("^(?:NAME|NAME OF (?:HOLDER|ELECTOR|APPLICANT)|HOLDER.?S NAME)[ :.-]+(.+)$");
  private static final Pattern DATE=Pattern.compile("(?<![0-9])(?:[0-3]?[0-9])[/.-](?:[01]?[0-9])[/.-](?:19|20)[0-9]{2}(?![0-9])");
  private DocumentTextRules(){}
  static boolean validDateOfBirth(String value){
    if(value==null||!DATE.matcher(value).matches())return false;
    String[] parts=value.split("[/.-]");
    try { LocalDate date=LocalDate.of(Integer.parseInt(parts[2]),Integer.parseInt(parts[1]),Integer.parseInt(parts[0]));return !date.isAfter(LocalDate.now()); }
    catch(Exception ignored){return false;}
  }

  static String numberKey(String type){
    if(AADHAAR.equals(type))return "aadhaar_number";
    if(PAN.equals(type))return "pan_number";
    if(DL.equals(type))return "driving_licence_number";
    if(VOTER.equals(type))return "epic_number";
    return "";
  }
  static boolean validNumber(String type,String value){
    if(value==null)return false;
    String compact=value.toUpperCase(Locale.ROOT).replaceAll("[ -]","");
    if(AADHAAR.equals(type))return compact.matches("[0-9]{12}");
    if(PAN.equals(type))return compact.matches("[A-Z]{5}[0-9]{4}[A-Z]");
    // Older state-issued cards can use other formats; their number remains user-reviewed.
    if(DL.equals(type)||VOTER.equals(type))return compact.matches("[A-Z0-9]{6,20}")&&compact.matches(".*[A-Z].*")&&compact.matches(".*[0-9].*");
    return false;
  }
  private static boolean evidence(String type,String text){
    if(AADHAAR.equals(type))return text.contains("UIDAI")||text.contains("UNIQUE IDENTIFICATION AUTHORITY")||
      (text.contains("AADHAAR")&&(text.contains("GOVERNMENT OF INDIA")||text.contains("DIGILOCKER")||text.contains("भारत सरकार")));
    if(PAN.equals(type))return text.contains("INCOME TAX")&&(text.contains("PERMANENT ACCOUNT NUMBER")||text.contains("PAN CARD"));
    if(DL.equals(type))return (text.contains("DRIVING LICENCE")||text.contains("DRIVING LICENSE"))&&
      (text.contains("DL NO")||text.contains("LICENCE NO")||text.contains("LICENSE NO")||text.contains("GOVERNMENT OF"));
    if(VOTER.equals(type))return text.contains("ELECTOR PHOTO IDENTITY CARD")||
      (text.contains("EPIC NO")&&text.contains("ELECTION COMMISSION"));
    return false;
  }

  static Result analyze(String expected,List<String> rawLines){return analyzeCore(expected,rawLines,null);}
  static Result analyzeLocated(String expected,List<LocatedLine> located){
    List<String> text=new ArrayList<>();if(located!=null)for(LocatedLine line:located)text.add(line.text);
    return analyzeCore(expected,text,located);
  }
  private static Result analyzeCore(String expected,List<String> rawLines,List<LocatedLine> located){
    if(numberKey(expected).isEmpty())return new Result(expected,"unsupported_type",new LinkedHashMap<>());
    if(rawLines==null||rawLines.isEmpty())return new Result(expected,"unreadable",new LinkedHashMap<>());
    List<String> lines=new ArrayList<>();StringBuilder all=new StringBuilder();
    for(String line:rawLines){String upper=Normalizer.normalize(line==null?"":line,Normalizer.Form.NFKC).replace('\u00a0',' ').toUpperCase(Locale.ROOT);lines.add(upper);all.append(upper).append('\n');}
    String full=all.toString();
    boolean identified=evidence(expected,full);
    if(!identified)for(String other:new String[]{AADHAAR,PAN,DL,VOTER})
      if(!other.equals(expected)&&evidence(other,full))return new Result(expected,"wrong_type_or_unreadable",new LinkedHashMap<>());
    String field=numberKey(expected);
    Pattern pattern=AADHAAR.equals(expected)?AADHAAR_NUMBER:PAN.equals(expected)?PAN_NUMBER:DL.equals(expected)?DL_NUMBER:EPIC_NUMBER;
    List<Candidate> found=new ArrayList<>();
    for(int i=0;i<lines.size();i++){
      // A 16-digit virtual ID must never be mistaken for a 12-digit Aadhaar number.
      if(AADHAAR.equals(expected)&&(lines.get(i).contains("VID")||lines.get(i).contains("VIRTUAL ID")||VIRTUAL_ID.matcher(lines.get(i)).find()))continue;
      Matcher m=pattern.matcher(lines.get(i));
      while(m.find()){
        String value=m.group().replaceAll("[ -]","");
        if(AADHAAR.equals(expected)&&m.end()<lines.get(i).length()&&lines.get(i).substring(m.end()).matches("[ -]+[0-9]{4}.*"))continue;
        if(validNumber(expected,value)&&found.stream().noneMatch(c->c.value.equals(value)))found.add(new Candidate(field,value,i));
      }
    }
    Map<String,Candidate> values=new LinkedHashMap<>();if(found.size()==1)values.put(field,found.get(0));
    // DOB is accepted only when its own OCR line names it. An issue/print date is not a DOB.
    List<Candidate> dates=new ArrayList<>();
    for(int i=0;i<lines.size();i++){
      String line=lines.get(i);
      if(!(line.contains("DATE OF BIRTH")||line.matches(".*\\bD\\.?O\\.?B\\.?\\b.*")))continue;
      for(int j=i;j<=Math.min(i+1,lines.size()-1);j++){
        if(!adjacentCompatible(located,i,j))continue;
        Matcher m=DATE.matcher(lines.get(j));
        while(m.find())if(validDateOfBirth(m.group())&&!competingDateLabel(lines,located,i,j)&&dates.stream().noneMatch(c->c.value.equals(m.group())))dates.add(new Candidate("date_of_birth",m.group(),j));
      }
    }
    if(dates.size()==1)values.put("date_of_birth",dates.get(0));
    List<Candidate> names=new ArrayList<>();
    for(int i=0;i<lines.size();i++){
      Matcher m=NAME.matcher(lines.get(i));
      if(m.matches()){
        String name=m.group(1).trim();
        if(plausibleName(name)&&names.stream().noneMatch(c->c.value.equals(name)))names.add(new Candidate("full_name",name,i));
      }else if(lines.get(i).matches("NAME[: .-]*")&&i+1<lines.size()&&adjacentCompatible(located,i,i+1)){
        String name=lines.get(i+1).trim();
        if(plausibleName(name)&&names.stream().noneMatch(c->c.value.equals(name)))names.add(new Candidate("full_name",name,i+1));
      }
    }
    if(names.size()==1)values.put("full_name",names.get(0));
    // OCR may put a printed label and its answer in separate spatial regions.
    // Only use a nearby value on the same page, and abstain on equal candidates.
    if(located!=null&&located.size()==lines.size()){
      if(!values.containsKey("date_of_birth")){
        Candidate near=nearLabel(lines,located,true);
        if(near!=null)values.put("date_of_birth",near);
      }
      if(!values.containsKey("full_name")){
        Candidate near=nearLabel(lines,located,false);
        if(near!=null)values.put("full_name",near);
      }
    }
    boolean masked=AADHAAR.equals(expected)&&found.isEmpty()&&
      (full.contains("MASKED AADHAAR")||full.matches("(?s).*[X*•]{4}[ -]*[X*•]{4}[ -]*[0-9]{4}.*"));
    String status=!identified?"type_unverified":found.isEmpty()?(masked?"number_masked":"number_missing"):found.size()>1?"ambiguous_numbers":"needs_user_review";
    return new Result(expected,status,values);
  }
  private static Candidate nearLabel(List<String> lines,List<LocatedLine> placed,boolean date){
    Candidate best=null;double bestScore=Double.POSITIVE_INFINITY,second=Double.POSITIVE_INFINITY;
    for(int i=0;i<lines.size();i++){
      String label=lines.get(i).trim();
      boolean labelMatch=date?(label.contains("DATE OF BIRTH")||label.matches(".*\\bD\\.?O\\.?B\\.?\\b.*")):
        (label.equals("NAME")||label.equals("NAME:")||label.equals("APPLICANT NAME")||label.equals("HOLDER NAME")||label.equals("NAME OF HOLDER")||label.equals("NAME OF APPLICANT"));
      if(!labelMatch)continue;
      LocatedLine anchor=placed.get(i);if(anchor.right<=anchor.left||anchor.bottom<=anchor.top)continue;
      for(int j=0;j<lines.size();j++){
        if(i==j)continue;
        LocatedLine value=placed.get(j);if(value.page!=anchor.page||value.right<=value.left||value.bottom<=value.top)continue;
        String text=lines.get(j).trim();String candidateText;
        if(date){
          if(text.contains("ISSUE")||text.contains("VALID")||text.contains("EXPIR")||text.contains("PRINT"))continue;
          Matcher m=DATE.matcher(text);if(!m.find()||!validDateOfBirth(m.group())||competingDateLabel(lines,placed,i,j))continue;
          candidateText=m.group();
        }else{
          if(!plausibleName(text))continue;
          candidateText=text;
        }
        int height=Math.max(12,anchor.bottom-anchor.top);
        boolean sameRow=Math.abs(value.top-anchor.top)<=height&&value.left>=anchor.left;
        boolean below=value.top>=anchor.bottom&&value.top-anchor.bottom<=height*4&&Math.abs(value.left-anchor.left)<=height*10;
        if(!sameRow&&!below)continue;
        double score=sameRow?Math.abs(value.top-anchor.top)*2+Math.max(0,value.left-anchor.right):
          (value.top-anchor.bottom)*3+Math.abs(value.left-anchor.left);
        if(score<bestScore){second=bestScore;bestScore=score;best=new Candidate(date?"date_of_birth":"full_name",candidateText,j);}
        else if(score<second)second=score;
      }
    }
    return best!=null&&(second==Double.POSITIVE_INFINITY||second-bestScore>Math.max(12,bestScore*0.15))?best:null;
  }
  private static boolean plausibleName(String text){
    return text.length()>=2&&text.length()<=60&&text.matches("[\\p{L} .'-]+")&&
      !text.matches(".*\\b(?:FATHER|MOTHER|SPOUSE|ADDRESS|GENDER|BIRTH|INDIA|LICENCE|LICENSE|AUTHORITY|GOVERNMENT|MALE|FEMALE|NAME|DATE|ISSUE|VALID|DIGILOCKER|UIDAI)\\b.*");
  }
  private static boolean adjacentCompatible(List<LocatedLine> placed,int label,int value){
    if(placed==null||label==value)return true;
    LocatedLine a=placed.get(label),b=placed.get(value);
    if(a.page!=b.page)return false;
    if(a.bottom<=a.top||b.bottom<=b.top)return true;
    int height=Math.max(12,a.bottom-a.top);
    return Math.abs(b.top-a.top)<=height||(b.top>=a.bottom&&b.top-a.bottom<=height*4);
  }
  private static boolean competingDateLabel(List<String> lines,List<LocatedLine> placed,int birthLabel,int value){
    if(placed==null)return false;
    LocatedLine candidate=placed.get(value),birth=placed.get(birthLabel);
    for(int k=0;k<lines.size();k++){
      if(k==birthLabel||placed.get(k).page!=candidate.page)continue;
      String text=lines.get(k);
      if(!(text.contains("DATE OF ISSUE")||text.contains("ISSUE DATE")||text.contains("D.O.I")||text.contains("VALID")||text.contains("EXPIR")||text.contains("PRINT DATE")))continue;
      LocatedLine other=placed.get(k);
      if(Math.abs(other.top-candidate.top)<Math.abs(birth.top-candidate.top)&&other.left<=candidate.left)return true;
    }
    return false;
  }
}
