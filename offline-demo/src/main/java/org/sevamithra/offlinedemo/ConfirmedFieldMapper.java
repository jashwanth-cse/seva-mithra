package org.sevamithra.offlinedemo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Maps user-confirmed semantic values only. It never resolves conflicting documents by guessing. */
final class ConfirmedFieldMapper {
  static final class Value {
    final String text,sourceDocument;
    final int sourceLine;
    final boolean userCorrected;
    Value(String text,String sourceDocument,int sourceLine,boolean userCorrected){this.text=text;this.sourceDocument=sourceDocument;this.sourceLine=sourceLine;this.userCorrected=userCorrected;}
  }
  static final class Rule {
    final String fieldId,semantic;
    final List<String> sources;
    Rule(String fieldId,String semantic,List<String> sources){this.fieldId=fieldId;this.semantic=semantic;this.sources=sources;}
  }
  static final class Result {
    final Map<String,Value> ready;
    final List<String> conflicts;
    Result(Map<String,Value> ready,List<String> conflicts){this.ready=Collections.unmodifiableMap(ready);this.conflicts=Collections.unmodifiableList(conflicts);}
  }
  static Result map(List<Rule> rules,Map<String,Map<String,Value>> confirmed){
    Map<String,Value> ready=new LinkedHashMap<>();List<String> conflicts=new ArrayList<>();
    for(Rule rule:rules){
      Map<String,Value> distinct=new LinkedHashMap<>();
      for(String source:rule.sources){
        Map<String,Value> fields=confirmed.get(source);if(fields==null)continue;
        Value candidate=fields.get(rule.semantic);if(candidate==null||candidate.text==null||candidate.text.trim().isEmpty())continue;
        // Only values tied to the reviewed source document are eligible.
        if(!source.equals(candidate.sourceDocument))continue;
        distinct.putIfAbsent(candidate.text.trim(),candidate);
      }
      if(distinct.size()==1)ready.put(rule.fieldId,distinct.values().iterator().next());
      else if(distinct.size()>1)conflicts.add(rule.fieldId);
    }
    return new Result(ready,conflicts);
  }
}
