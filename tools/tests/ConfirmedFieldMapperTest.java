package org.sevamithra.offlinedemo;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class ConfirmedFieldMapperTest {
  static void check(boolean okay){if(!okay)throw new AssertionError();}
  public static void main(String[] args){
    ConfirmedFieldMapper.Rule dob=new ConfirmedFieldMapper.Rule("eci-form-6-en-14","date_of_birth",Arrays.asList("aadhaar_card","pan_card"));
    Map<String,Map<String,ConfirmedFieldMapper.Value>> docs=new HashMap<>();
    check(ConfirmedFieldMapper.map(Arrays.asList(dob),docs).ready.isEmpty());
    Map<String,ConfirmedFieldMapper.Value> aadhaar=new HashMap<>();aadhaar.put("date_of_birth",new ConfirmedFieldMapper.Value("01/01/1990","aadhaar_card",3,false));docs.put("aadhaar_card",aadhaar);
    check(ConfirmedFieldMapper.map(Arrays.asList(dob),docs).ready.containsKey("eci-form-6-en-14"));
    Map<String,ConfirmedFieldMapper.Value> pan=new HashMap<>();pan.put("date_of_birth",new ConfirmedFieldMapper.Value("02/01/1990","pan_card",4,true));docs.put("pan_card",pan);
    ConfirmedFieldMapper.Result conflict=ConfirmedFieldMapper.map(Arrays.asList(dob),docs);
    check(conflict.ready.isEmpty()&&conflict.conflicts.contains("eci-form-6-en-14"));
    pan.put("date_of_birth",new ConfirmedFieldMapper.Value("01/01/1990","pan_card",4,true));
    check(ConfirmedFieldMapper.map(Arrays.asList(dob),docs).ready.size()==1);
    pan.put("date_of_birth",new ConfirmedFieldMapper.Value("1-1-1990","pan_card",4,true));
    check(ConfirmedFieldMapper.map(Arrays.asList(dob),docs).conflicts.isEmpty());
    pan.put("date_of_birth",new ConfirmedFieldMapper.Value("03/01/1990","unknown_source",4,true));
    check(ConfirmedFieldMapper.map(Arrays.asList(dob),docs).ready.size()==1);
    aadhaar.put("date_of_birth",new ConfirmedFieldMapper.Value("  ","aadhaar_card",3,false));
    check(ConfirmedFieldMapper.map(Arrays.asList(dob),docs).ready.isEmpty());
    System.out.println("Confirmed field mapping and conflict handling: PASS");
  }
}
