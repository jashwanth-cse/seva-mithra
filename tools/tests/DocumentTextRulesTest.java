package org.sevamithra.offlinedemo;

import java.util.Arrays;

public final class DocumentTextRulesTest {
  static void check(boolean condition){if(!condition)throw new AssertionError();}
  public static void main(String[] args){
    DocumentTextRules.Result pan=DocumentTextRules.analyze("pan_card",Arrays.asList(
      "INCOME TAX DEPARTMENT","PERMANENT ACCOUNT NUMBER","ABCDE1234F","Date of Birth 01/02/1980"));
    check(pan.status.equals("needs_user_review"));
    check(pan.values.get("pan_number").value.equals("ABCDE1234F"));
    check(pan.values.get("date_of_birth").value.equals("01/02/1980"));
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("INCOME TAX DEPARTMENT","ABCDE1234F")).status.equals("wrong_type_or_unreadable"));
    DocumentTextRules.Result aadhaar=DocumentTextRules.analyze("aadhaar_card",Arrays.asList("UIDAI AADHAAR","0000 1234 5678"));
    check(aadhaar.values.get("aadhaar_number").value.equals("000012345678"));
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("AADHAAR","XXXX XXXX 5678")).status.equals("number_missing"));
    check(DocumentTextRules.analyze("pan_card",Arrays.asList("INCOME TAX DEPARTMENT","ABCDE1234F","ABCDE1234G")).status.equals("ambiguous_numbers"));
    check(DocumentTextRules.analyze("pan_card",Arrays.asList("INCOME TAX DEPARTMENT","Date of Issue 01/02/1980","ABCDE1234F")).values.get("date_of_birth")==null);
    check(DocumentTextRules.validDateOfBirth("29/02/2000"));
    check(!DocumentTextRules.validDateOfBirth("31/02/2000"));
    check(!DocumentTextRules.validDateOfBirth("01/01/2099"));
    System.out.println("Conservative document extraction: PASS");
  }
}
