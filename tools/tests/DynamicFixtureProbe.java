package org.sevamithra.offlinedemo;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Read public blank-form OCR labels from stdin, return detected field types. */
public final class DynamicFixtureProbe {
  public static void main(String[] args)throws Exception {
    BufferedReader reader=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8));
    List<DynamicFormGuide.Line> lines=new ArrayList<>();String text;int top=0;
    while((text=reader.readLine())!=null){lines.add(new DynamicFormGuide.Line(text,20,top,500,top+15));top+=30;}
    List<DynamicFormGuide.Field> fields=DynamicFormGuide.detect(lines);
    for(DynamicFormGuide.Field field:fields)System.out.println(field.type);
  }
}
