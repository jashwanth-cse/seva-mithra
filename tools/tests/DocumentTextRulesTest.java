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
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("INCOME TAX DEPARTMENT","PERMANENT ACCOUNT NUMBER","ABCDE1234F")).status.equals("wrong_type_or_unreadable"));
    DocumentTextRules.Result aadhaar=DocumentTextRules.analyze("aadhaar_card",Arrays.asList("UIDAI AADHAAR","0000 1234 5678"));
    check(aadhaar.values.get("aadhaar_number").value.equals("000012345678"));
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("AADHAAR","XXXX XXXX 5678")).status.equals("type_unverified"));
    check(DocumentTextRules.analyze("pan_card",Arrays.asList("INCOME TAX DEPARTMENT","PERMANENT ACCOUNT NUMBER","ABCDE1234F","ABCDE1234G")).status.equals("ambiguous_numbers"));
    check(DocumentTextRules.analyze("pan_card",Arrays.asList("INCOME TAX DEPARTMENT","Date of Issue 01/02/1980","ABCDE1234F")).values.get("date_of_birth")==null);
    DocumentTextRules.Result digilocker=DocumentTextRules.analyze("aadhaar_card",Arrays.asList(
      "DigiLocker Issued Document","Unique Identification Authority of India","Aadhaar No. 1234 5678 9012","Name: Ravi Kumar","DOB","01/02/1980"));
    check(digilocker.status.equals("needs_user_review"));
    check(digilocker.values.get("aadhaar_number").value.equals("123456789012"));
    check(digilocker.values.get("date_of_birth").value.equals("01/02/1980"));
    check(digilocker.values.get("full_name").value.equals("RAVI KUMAR"));
    DocumentTextRules.Result masked=DocumentTextRules.analyze("aadhaar_card",Arrays.asList("UIDAI","Masked Aadhaar XXXX XXXX 1234","DOB: 01/02/1980"));
    check(masked.status.equals("number_missing")&&masked.values.get("date_of_birth")!=null);
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("UIDAI","VID: 1234 5678 9012 3456")).values.get("aadhaar_number")==null);
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("1234 5678 9012")).status.equals("type_unverified"));
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("DRIVING LICENCE","DL No: TN0120201234567")).status.equals("wrong_type_or_unreadable"));
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("Form 6","Aadhaar Number","Date of Birth")).status.equals("type_unverified"));
    DocumentTextRules.Result dl=DocumentTextRules.analyze("driving_licence",Arrays.asList("DRIVING LICENCE","DL No: TN 01 2020 1234567","Date of Birth: 01/02/1980"));
    check(dl.values.get("driving_licence_number").value.equals("TN0120201234567"));
    check(dl.values.get("date_of_birth")!=null);
    DocumentTextRules.Result voter=DocumentTextRules.analyze("voter_id_card",Arrays.asList("ELECTOR PHOTO IDENTITY CARD","EPIC No: ABC1234567","Name: Ravi Kumar"));
    check(voter.values.get("epic_number").value.equals("ABC1234567"));
    check(voter.values.get("full_name").value.equals("RAVI KUMAR"));
    check(DocumentTextRules.analyze("aadhaar_card",Arrays.asList("UIDAI","Name","Ravi Kumar","1234 5678 9012")).values.get("full_name").value.equals("RAVI KUMAR"));
    check(DocumentTextRules.validDateOfBirth("29/02/2000"));
    check(!DocumentTextRules.validDateOfBirth("31/02/2000"));
    check(!DocumentTextRules.validDateOfBirth("01/01/2099"));
    System.out.println("Conservative document extraction: PASS");
  }
}
