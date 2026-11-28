# PAN Form 49A — matched field and draft guidance

**Status:** Draft for testing. The text has not been reviewed against official instructions. No supporting-document templates are used.

The model selected a field ID; the English guidance below was retrieved from the local draft bundle. EmbeddingGemma did not write these sentences.

## Full Name

- **OCR text:** Full Name (Full expanded name to be mentioned as appearing in proof of identity/date of birthladdress documents: initials are not permitted)
- **Model match:** `full_name` (rank 1)
- **Draft spoken guidance:** Write your full name here as it appears on the identity or date-of-birth document you will use. Use the separate surname, first-name, and middle-name lines below this heading. The form says initials are not permitted here.

## Pan Card Name

- **OCR text:** 2 Abbreviations of the above name, as you would like it, to be printed on the PAN card
- **Model match:** `pan_card_name` (rank 1)
- **Draft spoken guidance:** This asks how you want your name printed on the PAN card. Look at the full name you entered above, then write the shorter printed version you want in this line. Check the form's accompanying instructions before using initials or abbreviations.

## Other Name

- **OCR text:** 3 Have you ever been known by any other name?
- **Model match:** `other_name` (rank 1)
- **Draft spoken guidance:** Have you used another name before? Choose Yes or No. If you choose Yes, enter that other name in the lines just below this question.

## Gender

- **OCR text:** 4 Gender (for Individual applicants only)
- **Model match:** `gender` (rank 1)
- **Draft spoken guidance:** Choose the gender option that applies to you in this section. Mark one option on the form.

## Date Of Birth

- **OCR text:** Date of Birth/Incorporation/Agreement/Partnership or Trust Deed/ Formation of Body of individuals or Association of Persons
- **Model match:** `date_of_birth` (rank 1)
- **Draft spoken guidance:** For an individual, enter your date of birth in the day, month, and year boxes. Other applicant types should use the date that this form asks for them, such as incorporation or formation. Check which type of applicant you selected.

## Father Name

- **OCR text:** Father's Name (Mandatory except where mother is a single parent and PAN is applied by furnishing the name of mother only)
- **Model match:** `father_name` (rank 1)
- **Draft spoken guidance:** Enter your father's full name in the surname, first-name, and middle-name lines below. This form states an exception when the mother is a single parent and the PAN application is made using her name only; check that choice in the parent section.

## Mother Name

- **OCR text:** Mother's Name (optional except where mother is a single parent and PAN is applied by furnishing the name of mother only)
- **Model match:** `mother_name` (rank 1)
- **Draft spoken guidance:** Enter your mother's full name in the lines below when this section applies. The form says this is optional except when the mother is a single parent and the application is made using her name only.

## Residence Address

- **OCR text:** Residence Address
- **Model match:** `residence_address` (rank 1)
- **Draft spoken guidance:** Enter the address where you live. Follow the separate lines for flat or door number, building or village, street, area, town, state, PIN code, and country as applicable.

## Office Address

- **OCR text:** Ofice Address
- **Model match:** `office_address` (rank 1)
- **Draft spoken guidance:** Enter your office address here if this section applies to you. Use each printed address line for the corresponding part of the address.

## Contact

- **OCR text:** 9 Telephone Number & Email ID details
- **Model match:** `contact` (rank 1)
- **Draft spoken guidance:** Enter your telephone or mobile number and email address in the printed contact fields. Read the country-code and area-code labels before filling those smaller boxes.

## Applicant Status

- **OCR text:** 10 Status of applicant
- **Model match:** `applicant_status` (rank 1)
- **Draft spoken guidance:** Choose the applicant category that applies to this PAN application, such as Individual or Company. Mark the matching option shown on the form. If you are unsure of the legal category, check the form instructions before continuing.

## Registration Number

- **OCR text:** 11 Registration Number (for company, firms, LLPs etc.)
- **Model match:** `registration_number` (rank 1)
- **Draft spoken guidance:** If you are applying for an entity such as a company, firm, or LLP and this field applies, enter its registration number here. An individual applicant should check the instructions rather than invent a number.

## Aadhaar Number

- **OCR text:** Please mention your AADHAAR number (if allotted)
- **Model match:** `aadhaar_number` (rank 1)
- **Draft spoken guidance:** This line asks for your Aadhaar number if one has been allotted to you. The next line asks for an Aadhaar enrolment ID when a number has not been allotted. Follow the option that matches your situation and the instructions for this form version.

## Aadhaar Name

- **OCR text:** Name as per AADHAAR letter or card or as per the Enrolment ID of Aadhaar application form
- **Model match:** `aadhaar_name` (rank 1)
- **Draft spoken guidance:** Enter your name as it appears on the Aadhaar letter or card, or use the name connected to the Aadhaar enrolment ID if that is the route you are using. Copy the name carefully.

## Income Source

- **OCR text:** Source of Income
- **Model match:** `income_source` (rank 1)
- **Draft spoken guidance:** Choose the source-of-income option or options that apply to you from the choices printed below this heading. Read all of the choices, including No income, before marking the form.

## Representative Assessee

- **OCR text:** 14 Representative Assessee (RA)
- **Model match:** `representative_assessee` (rank 1)
- **Draft spoken guidance:** This section is for a representative assessee, when someone is applying in that capacity for the person named earlier in the form. If it applies, enter the representative's full name and address in the lines below. If unsure, check the official instructions.

## Proof Documents

- **OCR text:** 15 Documents submitted as Proof of ldentity (POI), Proof of Address (POA) and Proof of Date of Birth (POB)
- **Model match:** `proof_documents` (rank 1)
- **Draft spoken guidance:** This section asks you to name the documents enclosed as proof of identity, proof of address, and proof of date of birth. They are three separate purposes. Use the official instructions for this exact form and your applicant type to check which documents are accepted before writing their names here. This draft guide does not contain an accepted-document list.
