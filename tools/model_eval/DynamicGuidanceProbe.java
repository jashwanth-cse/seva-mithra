package org.sevamithra.offlinedemo;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/** Offline desktop probe of the app's existing unknown-form guidance. */
public final class DynamicGuidanceProbe {
  public static void main(String[] args) throws Exception {
    System.setOut(new PrintStream(System.out, true, "UTF-8"));
    BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    String row;
    while ((row = input.readLine()) != null) {
      String[] parts = row.split("\t", 2);
      String language = parts[0], label = parts.length > 1 ? parts[1] : "";
      DynamicFormGuide.Line line = new DynamicFormGuide.Line(label, 10, 10, 500, 30);
      List<DynamicFormGuide.Field> fields = DynamicFormGuide.detect(Collections.singletonList(line));
      if (fields.isEmpty()) System.out.println("NO_MATCH\t");
      else System.out.println(fields.get(0).type + "\t" + DynamicFormGuide.guidance(fields.get(0), language));
    }
  }
}
