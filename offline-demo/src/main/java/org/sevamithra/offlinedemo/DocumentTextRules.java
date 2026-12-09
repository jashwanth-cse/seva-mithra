package org.sevamithra.offlinedemo;

import java.util.ArrayList;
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
  static final String AADHAAR="aadhaar_card", PAN="pan_card";
  static final class Candidate {
    final String field,value;
    final int line;
    Candidate(String field,String value,int line){this.field=field;this.value=value;this.line=line;}
  }
  static final class Result {
    final String type,status;
    final Map<String,Candidate> values;
    Result(String type,String status,Map<String,Candidate> values){this.type=type;this.status=status;this.values=Collections.unmodifiableMap(values);}
  }
  private static final Pattern PAN_NUMBER=Pattern.compile("(?<![A-Z0-9])[A-Z]{5}[0-9]{4}[A-Z](?![A-Z0-9])");
  private static final Pattern AADHAAR_NUMBER=Pattern.compile("(?<![0-9])(?:[0-9]{4}[ -]?){2}[0-9]{4}(?![0-9])");
  private static final Pattern DATE=Pattern.compile("(?<![0-9])(?:[0-3]?[0-9])[/.-](?:[01]?[0-9])[/.-](?:19|20)[0-9]{2}(?![0-9])");
  private DocumentTextRules(){}
  static boolean validDateOfBirth(String value){
    if(value==null||!DATE.matcher(value).matches())return false;
    String[] parts=value.split("[/.-]");
    try { LocalDate date=LocalDate.of(Integer.parseInt(parts[2]),Integer.parseInt(parts[1]),Integer.parseInt(parts[0]));return !date.isAfter(LocalDate.now()); }
    catch(Exception ignored){return false;}
  }

  static Result analyze(String expected,List<String> rawLines){
    if(!AADHAAR.equals(expected)&&!PAN.equals(expected))return new Result(expected,"unsupported_type",new LinkedHashMap<>());
    if(rawLines==null||rawLines.isEmpty())return new Result(expected,"unreadable",new LinkedHashMap<>());
    List<String> lines=new ArrayList<>();StringBuilder all=new StringBuilder();
    for(String line:rawLines){String upper=line==null?"":line.toUpperCase(Locale.ROOT);lines.add(upper);all.append(upper).append('\n');}
    String full=all.toString();
    boolean identified=AADHAAR.equals(expected)?
      (full.contains("AADHAAR")||full.contains("UIDAI")||full.contains("आधार")):
      (full.contains("INCOME TAX")||full.contains("PERMANENT ACCOUNT NUMBER"));
    if(!identified)return new Result(expected,"wrong_type_or_unreadable",new LinkedHashMap<>());
    String field=AADHAAR.equals(expected)?"aadhaar_number":"pan_number";
    Pattern pattern=AADHAAR.equals(expected)?AADHAAR_NUMBER:PAN_NUMBER;
    List<Candidate> found=new ArrayList<>();
    for(int i=0;i<lines.size();i++){
      Matcher m=pattern.matcher(lines.get(i));
      while(m.find()){
        String value=AADHAAR.equals(expected)?m.group().replaceAll("[ -]",""):m.group();
        if(found.stream().noneMatch(c->c.value.equals(value)))found.add(new Candidate(field,value,i));
      }
    }
    if(found.size()!=1)return new Result(expected,found.isEmpty()?"number_missing":"ambiguous_numbers",new LinkedHashMap<>());
    Map<String,Candidate> values=new LinkedHashMap<>();values.put(field,found.get(0));
    // DOB is accepted only when its own OCR line names it. An issue/print date is not a DOB.
    List<Candidate> dates=new ArrayList<>();
    for(int i=0;i<lines.size();i++){
      String line=lines.get(i);
      if(!(line.contains("DATE OF BIRTH")||line.matches(".*\\bDOB\\b.*")))continue;
      Matcher m=DATE.matcher(line);
      while(m.find())dates.add(new Candidate("date_of_birth",m.group(),i));
    }
    if(dates.size()==1&&validDateOfBirth(dates.get(0).value))values.put("date_of_birth",dates.get(0));
    return new Result(expected,"needs_user_review",values);
  }
}
