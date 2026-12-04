# Five-form field audit and Tamil guidance reference

**Status:** First human-readable pass, 3 December 2026. This is a transcription and interpretation of the five PDFs in `test forms/`, not an accuracy score or a reviewed eligibility decision. The wording and document rules need review by a Tamil speaker and a person familiar with each form before release. A source form may change; its printed instructions prevail. No personal document was uploaded or stored for this audit.

| Supplied test PDF | SHA-256 prefix | Pages |
|---|---|---:|
| Form_6_Voter ID.pdf | `2D89E57E2E530989` | 2 |
| Voter ID Correction.pdf | `0D13376771469C66` | 2 |
| Form-93 New PAN.pdf | `3D49EB78AE8C26D1` | 5 |
| Indira Gandhi National Old Age Pension.pdf | `766F5362B14F8857` | 2 |
| Agricultural Labour Pension form.pdf | `C2D1F3CF301FF124` | 2 |

## What the current app misses

The current catalog covers only 9 broad fields in Form 6 and 9 in Form 8. It does not catalog the new PAN Form 93 or either Malayalam pension form. The English-only ML Kit recognizer and Latin-only normalization cannot reliably match Malayalam form labels. EmbeddingGemma cannot recover a field absent from the catalog, decide legal eligibility, or compose a safe instruction. A claim of 100% end-to-end accuracy on these five PDFs is **not yet supported**. For each form, use a versioned, human-reviewed field map and conditional rules; OCR and embeddings should only locate printed labels and flag uncertainty. A missing label must remain visible in a coverage review, never be silently skipped.

The reproducible catalog baseline (`python tools/five_form_catalog_baseline.py`) finds **9/9 existing broad aliases** somewhere in the extracted Form 6 PDF text and **9/9** for Form 8. That is **not** field coverage: the missing email, separate numbered subfields, declarations, and conditional sections are absent from the catalog. PAN Form 93 and both pension forms return unsupported. This check uses text extracted from the PDFs, not ML Kit or a camera, so it is not an OCR accuracy measure.

**Notation:** `A` always ask/guide; `C` conditional on the user's answer; `O` optional; `X` office-only or printed instruction, do not ask user to fill. A document named below is a source of personal facts or a proof option **only when the PDF says so**. Do not imply that the user must have all options.

## 1. Form 6 — new voter (`Form_6_Voter ID.pdf`, 2 pages)

### Page 1

| Printed field / section | Rule | Ask the person; spoken Tamil draft | Source or proof |
|---|---|---|---|
| Office form number | X | “இது அலுவலகம் எழுத வேண்டிய இடம்; நீங்க எழுத வேண்டாம்.” | None |
| Assembly or Parliamentary constituency number and name | A, with Parliamentary alternative only for applicable UT | “நீங்க வசிக்கும் தொகுதியின் பெயரும் எண்ணும் தெரியுமா? தெரியலைன்னா தேர்தல் அலுவலகத்துல சரிபார்க்கலாம்; ஊகிக்க வேண்டாம்.” | Official constituency information; not Aadhaar |
| 1(a) first and middle name, state official language | A | “உங்க பெயரை இந்த மாநில மொழியில் இங்கே எழுதுங்க. அடையாள ஆவணத்துல இருக்கும் எழுத்தை சரிபார்த்துக்கோங்க.” | Identity document for spelling |
| 1(a) surname, if any | C | “குடும்பப் பெயர் இருந்தா இங்கே எழுதுங்க; இல்லாட்டி புதுசா ஒன்றை உருவாக்க வேண்டாம்.” | Identity document |
| 1(b) first and middle name, English block letters | A | “அதே பெயரை ஆங்கில பெரிய எழுத்தில் இங்கே எழுதுங்க. இரண்டு இடத்திலும் ஒரே நபரின் பெயர் வருதானு பாருங்க.” | Identity document / known English spelling |
| 1(b) surname, if any | C | “குடும்பப் பெயர் இருந்தா ஆங்கிலத்தில் இங்கே எழுதுங்க.” | Identity document |
| Recent unsigned colour photo | A | “வெள்ளைப் பின்னணியில எடுத்த சமீபத்திய நிறப் புகைப்படத்தை இங்கே ஒட்டுங்க; படத்தில கையெழுத்து போடாதீங்க.” | Passport-size photo, printed size 4.5 × 3.5 cm |
| 2(a) relative relationship choice and relative name in state language | A | “அப்பா, அம்மா, கணவர், மனைவி அல்லது படிவத்தில் பொருந்தும் உறவை முதலில் தேர்வு பண்ணுங்க. பிறகு அந்த நபரின் பெயரை மாநில மொழியில் எழுதுங்க.” | Relative's correct name; relationship-specific |
| 2(b) same relative name in English | A | “மேலே சொன்ன அதே உறவினரின் பெயரை ஆங்கில பெரிய எழுத்தில் எழுதுங்க.” | Same relative as 2(a) |
| 3 mobile: self or named relative | O | “உங்க மொபைல் எண் இருந்தா கொடுங்க; இல்லாட்டி மேலே குறிப்பிட்ட உறவினரின் எண்ணைத் தேர்வு செய்யலாம். யாருடைய எண் என்று சரியாகக் குறிக்கவும்.” | Phone number; no document required |
| 4 email: self or named relative | O | “மின்னஞ்சல் முகவரி இருந்தா உங்களுடையதா, உறவினருடையதா என்று தேர்வு செய்து எழுதுங்க. இல்லாவிட்டால் கட்டாயம் போல நிரப்ப வேண்டாம்.” | Email address |
| 5(a) Aadhaar number / 5(b) no Aadhaar | A, mutually exclusive | “ஆதார் இருந்தா அட்டையில உள்ள எண்ணை இங்கே எழுதுங்க. ஆதார் இல்லன்னா ‘என்னிடம் ஆதார் இல்லை’ என்ற பெட்டியை குறிக்கவும். இரண்டையும் ஒன்றாகத் தேர்வு செய்யாதீங்க.” | Aadhaar card if possessed |
| 6 gender | A | “உங்களுக்குப் பொருந்துற ஒரு பாலினத் தேர்வை மட்டும் குறிக்கவும்.” | Self report |
| 7(a) date of birth | A | “உங்க பிறந்த தேதியை நாள், மாதம், வருடம் வரிசையில எழுதுங்க. கொடுக்கப் போற வயதுச் சான்றோட ஒத்திருக்கானு பாருங்க.” | Birth proof chosen below |
| 7(b)(i) listed age proof | A if a listed document is available | “உங்க பிறந்த தேதி இருக்குற **ஒரு** சான்றைத் தேர்வு பண்ணுங்க; அதன் சுய கையொப்பமிட்ட நகலை இணைக்கவும்.” | Birth certificate; Aadhaar; PAN; driving licence; Class X/XII certificate with DOB; Indian passport |
| 7(b)(ii) other age proof | C, only if no listed proof | “மேலே உள்ள சான்றுகள் எதுவும் இல்லனா, உங்களிடம் இருக்கும் வேறு வயதுச் சான்றின் பெயரை இங்கே எழுதுங்க. சரிபார்ப்பு தேவைப்படலாம்.” | Other document named by applicant; acceptance not guaranteed |
| 8(a) house/building number, street/locality, town/village, post office, PIN, tehsil, district, state | A, eight distinct address components | “இப்போ வழக்கமா வசிக்கிற முகவரியை ஒவ்வொரு சிறிய பெட்டியிலும் தனித்தனியா எழுதுங்க. ஆதார் அல்லது வேறு முகவரி சான்றில இருப்பதோட ஒப்பிட்டு, **இப்போது வசிக்கும்** முகவரி சரியா என்று பாருங்க.” | Current address and chosen address proof; Aadhaar is one possible proof, not a universal source |

### Page 2

| Printed field / section | Rule | Ask the person; spoken Tamil draft | Source or proof |
|---|---|---|---|
| 8(b)(i) listed residence proof | A if listed proof available | “மேலே எழுதின முகவரிக்கு பொருந்துற ஒரு சான்றைத் தேர்வு பண்ணி, சுய கையொப்பமிட்ட நகலை இணைக்கவும். சான்று உங்க பெயரிலோ, அதே முகவரியில் வாக்காளராக உள்ள பெற்றோர்/துணைவர்/வயதுவந்த பிள்ளை பெயரிலோ இருக்கலாம் என்று படிவம் சொல்கிறது.” | ≥1-year water/electricity/gas bill; Aadhaar; current scheduled/nationalized bank or post-office passbook; Indian passport; land record; registered rent lease if tenant; registered sale deed if owner |
| 8(b)(ii) other residence proof | C, when no listed proof | “பட்டியலில் உள்ள ஆவணம் எதுவும் இல்லனா, உங்ககிட்ட இருக்குற வேறு முகவரி சான்றின் பெயரை இங்கே எழுதுங்க. இதற்கு களச் சரிபார்ப்பு தேவைப்படும் என்று படிவம் குறிப்பிடுகிறது.” | Other document; official field verification |
| 9 disability category, description, percentage, certificate yes/no | O | “மாற்றுத்திறன் விவரம் உங்களுக்கு பொருந்தினா வகை, சதவீதம், சான்றிதழ் இணைத்திருக்கீங்களா என்பதைக் குறிப்பிடுங்க. இல்லனா இந்த விருப்பப் பகுதியைத் தவிர்க்கலாம்.” | Disability certificate if supplied |
| 10 family member name, relationship, EPIC number | C if family member already enrolled at same address | “இதே முகவரியில் ஏற்கெனவே வாக்காளராக உள்ள குடும்ப உறுப்பினர் இருந்தா அவரின் பெயர், உறவு, வாக்காளர் அட்டை எண்ணை எழுதுங்க.” | Family member's EPIC |
| Declaration birthplace village/town, district, state | A | “நீங்க பிறந்த ஊர், மாவட்டம், மாநிலத்தை இங்கே எழுதுங்க; இதை தற்போதைய முகவரியோட குழப்பாதீங்க.” | Applicant's knowledge / birth record |
| Declaration residence since month/year | A | “இந்த முகவரியில் எந்த மாதம், எந்த வருடம் முதல் வசிக்கிறீங்க?” | Applicant's knowledge |
| Declaration first-time voter and citizenship | A, must be truthful | “நீங்க இந்திய குடிமகனா, முதல் முறையா வாக்காளர் பட்டியலில் சேர்கிறீங்களா என்று உறுதி செய்யுங்க. ஏற்கெனவே பதிவு இருந்தா இந்தப் படிவத்தை அப்படியே சமர்ப்பிக்க வேண்டாம்.” | Applicant confirmation |
| Declaration other age document | C if using 7(b)(ii) | “வேறு வயதுச் சான்று கொடுத்திருந்தா அதன் பெயரை இங்கும் எழுதுங்க; இல்லனா படிவம் சொல்வது போல பொருந்தாத பகுதியைக் கோடிடுங்க.” | Same document as 7(b)(ii) |
| Date, place, signature or thumb impression | A | “இன்றைய தேதி, கையெழுத்திடும் இடம், உங்க கையெழுத்து அல்லது இடது கை பெருவிரல் ரேகையைச் சேர்க்கவும்.” | Applicant; guardian rule printed for specified disabilities |
| Acknowledgement number/date/ERO signature | X | “இது விண்ணப்பம் பெற்ற அலுவலகம் நிரப்ப வேண்டிய ரசீது பகுதி.” | None |

**Ask for:** exact names in both scripts; relative and relationship; optional phone/email; Aadhaar or no-Aadhaar answer; gender; DOB and one age proof; complete current address and one matching residence proof; optional disability details/certificate; optional co-resident family EPIC; birthplace; residence start month/year; first-time voter/citizenship confirmation; photo and signature. Do not demand every listed proof.

## 2. Form 8 — voter correction, relocation, replacement or PwD marking (`Voter ID Correction.pdf`, 2 pages)

| Printed field / section | Rule | Ask the person; spoken Tamil draft | Source or proof |
|---|---|---|---|
| Office form number; ERO/constituency header | X for form number; constituency needs confirmation | “அலுவலக எண் நீங்க எழுத வேண்டாம். உங்க தொகுதி விவரத்தை மட்டும் உறுதிப்படுத்தலாம்.” | Official constituency information |
| I applicant name and EPIC | A | “உங்க வாக்காளர் அட்டையில இருக்கிற மாதிரி பெயரும் EPIC எண்ணும் இங்கே எழுதுங்க.” | Existing voter card |
| Aadhaar number or no-Aadhaar option | A, one choice | “ஆதார் இருந்தா எண் எழுதுங்க; இல்லனா ‘ஆதார் இல்லை’ தேர்வை குறிக்கவும்.” | Aadhaar if possessed |
| Self or relative mobile and email | O | “தொடர்பு எண், மின்னஞ்சல் இருந்தா யாருடையது என்று தேர்வு செய்து எழுதுங்க.” | Contact details |
| II application purpose: shifting, correction, replacement, PwD | A, exactly one | “நீங்க என்ன மாற்றம் செய்யணும்? முகவரி மாற்றமா, விவரத் திருத்தமா, அட்டை மாற்றமா, மாற்றுத்திறன் குறியீடா? **ஒன்றை மட்டும்** தேர்வு பண்ணுங்க. பிறகு அந்தப் பகுதியை மட்டும் நிரப்பலாம்.” | Applicant's intended request |
| 1 new ordinary address: house, street, town, post office, PIN, tehsil, district, state | C, shifting only | “இப்போ குடியிருக்கும் புதிய முகவரியைப் பகுதிகளாக எழுதுங்க. பழைய முகவரி இங்கே வேண்டாம்.” | New-address proof |
| 1 address proof selection / other | C, shifting only | “புதிய முகவரியைக் காட்டும் ஒரு சுய கையொப்பமிட்ட சான்றை இணைக்கவும்; உங்க பெயரிலோ, அதே முகவரியில் வாக்காளராக உள்ள குடும்ப உறவினர் பெயரிலோ இருக்கலாம்.” | Form's seven listed residence-proof types, as in Form 6; other proof needs review |
| 2 correction choices: name, gender, DOB/age, relation type/name, address, mobile, photo | C, correction only; maximum four | “எந்த விவரங்கள் தவறா இருக்குனு அதிகபட்சம் நான்கு பெட்டிகளைத் தேர்வு பண்ணுங்க.” | Old EPIC/record, supporting proof of each claim |
| 2 correct particulars | C, correction only | “தவறான விவரத்துக்குப் பதில் வரவேண்டிய சரியான விவரத்தை இங்கே தெளிவா எழுதுங்க.” | Supporting document showing corrected value |
| 2 document name and self-attested copy | C, correction only | “இந்தத் திருத்தத்தைக் காட்டும் ஆவணத்தின் பெயரை எழுதுங்க; சுய கையொப்பமிட்ட நகலை இணைக்கவும்.” | Relevant proof; depends on corrected field |
| 2 new photo | C, only if photo changed | “புகைப்படம் மாற்றணும்னா மட்டும் புதிய படத்தை ஒட்டுங்க.” | Recent unsigned colour photo 4.5 × 3.5 cm |
| 3 lost/destroyed/mutilated EPIC choice | C, replacement only | “அட்டை தொலைந்ததா, அழிந்ததா, சேதமடைந்ததா என்று உண்மையான காரணத்தைத் தேர்வு பண்ணுங்க.” | Old EPIC if available; police report for lost EPIC as printed |
| 3 return old EPIC or police report | C, replacement only | “பழைய அட்டை இருந்தா திருப்பிக் கொடுக்கவும்; தொலைந்திருந்தா படிவம் கேட்கிற FIR/காவல் அறிக்கை நகலை இணைக்கவும்.” | EPIC or FIR/police report |
| 4 disability category, description, percentage, certificate yes/no | C, PwD request only | “மாற்றுத்திறன் வகை, சதவீதம், சான்றிதழ் இருக்கா என்பதைக் குறிப்பிடுங்க.” | Certificate if attached |
| Declaration, date, place, signature/thumb | A | “விவரங்கள் உண்மைன்னு உறுதிப்படுத்தி தேதி, இடம், கையெழுத்து அல்லது பெருவிரல் ரேகை இடுங்க.” | Applicant or permitted guardian |
| Receipt/acknowledgement | X | “இது அலுவலகம் நிரப்ப வேண்டிய பகுதி.” | None |

**Ask for:** existing EPIC and name; optional Aadhaar/contacts; one purpose. Then ask only branch-specific facts and proof. Never guide the user through all four purpose branches as if all must be filled.

## 3. PAN Form 93 (`Form-93 New PAN.pdf`, 5 pages)

Pages 1–2 contain applicant entries; pages 3–5 contain notes and examples, **not new blank application fields**. The supplied PDF says Form 93, Rule 158 and Income-tax Rules, 2026; this is different from the legacy PAN Form 49A. It must receive its own catalog/version. Do not reuse Form 49A proof lists.

| Printed field / section | Rule | Ask the person; spoken Tamil draft | Source or proof |
|---|---|---|---|
| Two photos and left-photo signature | A | “இரண்டு சமீபத்திய நிறப் புகைப்படம் தேவை. இடது படத்தில் மட்டும் கையெழுத்து/ரேகை படத்தையும் படிவத்தையும் தொட்ட மாதிரி இடுங்க; வலது படத்தைத் தெளிவாக விடுங்க.” | Two 4.5 × 3.5 cm white-background photos |
| 1(A) first, middle, last name, expanded | A | “முதற்பெயர், நடுப்பெயர், குடும்பப்பெயரை முழுசா எழுதுங்க. தொடக்க எழுத்து மட்டும் இருந்தா அதன் முழுப் பெயரை எழுதணும் என்று வழிகாட்டி சொல்கிறது.” | Full legal name, Aadhaar and supporting identity proof |
| 1(B) name exactly as on Aadhaar | A if Aadhaar held; exemption needs review | “ஆதார் அட்டையில் பெயர் எப்படி இருக்கோ அப்படியே இந்த இடத்தில் எழுதுங்க; 1(A)ல விரிவான பெயர் வேறா இருக்கலாம்.” | Aadhaar |
| 2 gender, 3 DOB, 4 Aadhaar number | A subject to printed Aadhaar exemptions | “பாலினத்தைத் தேர்வு பண்ணுங்க; பிறந்த தேதியை நாள்-மாதம்-வருடமா எழுதுங்க; ஆதார் எண் இருந்தா அட்டையிலிருந்து சரியாகப் பார்த்து எழுதுங்க.” | Aadhaar; DOB proof |
| 5 residence address: building, road, post office, locality, district, state, country, PIN | A | “வீட்டு முகவரியை ஒவ்வொரு பெட்டியில தனித்தனியா எழுதுங்க. முகவரிச் சான்றில உள்ள விவரத்தோட ஒப்பிடுங்க.” | Residence address proof |
| 6 office address, same components | C: optional except sole proprietor; proof if communication address | “அலுவலக முகவரி பொருந்தினா எழுதுங்க. தனி உரிமையாளர் என்றால் தேவை என்று வழிகாட்டி சொல்கிறது; தொடர்பு முகவரியா இதைத் தேர்வு செய்தா அலுவலக முகவரி சான்றும் தேவை.” | Office address proof when applicable |
| 7 residential status | A | “Resident, Non-Resident, Resident but Not Ordinarily Resident—உங்களுக்கு பொருந்துற ஒரு நிலையைத் தேர்வு பண்ணுங்க; தெரியலன்னா நிபுணரிடம் உறுதி செய்யணும்.” | Applicant's tax residency; cannot infer from address alone |
| 8 passport number | C for non-resident / RNOR | “மேலே non-resident வகை தேர்வு செய்திருந்தா பாஸ்போர்ட் எண்ணை எழுதுங்க.” | Passport |
| 9 foreign TIN | O if any | “வெளிநாட்டில் வரி அடையாள எண் இருந்தா மட்டும் எழுதுங்க.” | Foreign tax identification document |
| 10(i) country code and mobile; 10(ii) email; 10(iii) STD and landline | Mobile/email A; landline O | “உங்க மொபைல் எண்ணையும் நாட்டுக் குறியீட்டையும், மின்னஞ்சலையும் எழுதுங்க; வீட்டு தொலைபேசி இருந்தா STD குறியீட்டோட சேர்க்கவும்.” | Active phone/email |
| 11 income sources | A, one or more | “சம்பளம், தொழில், வீடு வாடகை, மூலதன லாபம், பிற வருமானம், வருமானம் இல்லை—உண்மையில பொருந்துறவற்றைத் தேர்வு பண்ணுங்க.” | Applicant's income facts |
| 12 single-parent question | A, definition in printed guidelines | “ஒற்றைப் பெற்றோர் நிலை உண்மையில பொருந்துதா? பெற்றோர் இறப்பு/பிரிவு மட்டும் இருந்ததால ‘ஆம்’ குறிக்கக்கூடாது என்று வழிகாட்டி சொல்கிறது.” | Family facts; review if uncertain |
| 13 father first/middle/last; 14 mother first/middle/last | A except single-parent branch | “அப்பா, அம்மா பெயரை தனித்தனியா முழுசா எழுதுங்க; திருமணமான பெண்ணும் இங்கு தந்தை பெயரைத்தான் எழுதணும் என்று படிவம் சொல்கிறது.” | Parents' names/identity records |
| 15 parent name to print | A | “PAN அட்டையில் அப்பா பெயரா அம்மா பெயரா வரணும்னு ஒன்றைத் தேர்வு பண்ணுங்க.” | Choice of parent |
| 16 AO area, type, range, number | A | “இந்த நான்கு AO குறியீடுகளை வரி அலுவலகம் அல்லது அதிகாரப்பூர்வ PAN சேவை மையத்தில் உறுதி செய்து எழுதுங்க; ஊகிக்க வேண்டாம்.” | Official AO code source |
| 17–21 Representative Assessee (RA): name, PAN or Aadhaar, full address, phone, email, optional landline | C, when representative applies (including printed minor/incapacity/non-resident cases) | “உங்களுக்குப் பிரதிநிதி நியமிக்க வேண்டிய நிலை இருந்தா மட்டும் அவருடைய பெயர், PAN இல்லன்னா Aadhaar, இந்திய முகவரி, தொடர்பு விவரம் எழுதுங்க. இந்தப் பிரிவு பொருந்துதா என்பதை முதலில் உறுதி செய்வோம்.” | RA identity, Indian address and contact proofs |
| 22 communication address choice | A | “PAN அட்டை எந்த முகவரிக்கு வரணும்? வீடு, பொருந்தினால் பிரதிநிதி அல்லது அலுவலகம்—ஒன்றைத் தேர்வு பண்ணுங்க.” | Chosen address and proof |
| 23 applicant PoI, PoA, PoDoB annexure selections | A | “உங்க அடையாளம், முகவரி, பிறந்த தேதி—ஒவ்வொன்றுக்கும் எந்தச் சான்றை இணைக்கிறீங்க என்று குறிக்கவும். **இந்த PDF-ல் அங்கீகரிக்கப்பட்ட சான்றுகளின் முழுப் பட்டியல் இல்லை**; Annexure A-1/A-2/A-3 அதிகாரப்பூர்வ பட்டியலைப் பார்க்காமல் ஒரு ஆவணத்தை ஏற்றுக்கொள்ளப்படும் என்று சொல்லக்கூடாது.” | Verified Annexure A-1, A-2, A-3 needed separately |
| 24 RA PoI and PoA | C if RA applies | “பிரதிநிதிக்கான அடையாள மற்றும் முகவரி சான்றுகளையும் தேர்வு பண்ணுங்க; அதிகாரப்பூர்வ பட்டியலைச் சரிபார்க்கவும்.” | Verified RA annexures |
| Declaration name/capacity, place, date, signature/thumb, name, designation | A; RA capacity where applicable | “விண்ணப்பம் யாருடைய பெயரிலா, நீங்களே அல்லது பிரதிநிதியா கையெழுத்திடுறீங்க, இடம்/தேதி/பெயர் என்னன்னு உறுதி செய்து நிரப்புங்க.” | Applicant or RA; thumb attestation rule in printed guidelines |

**Ask for:** legal and Aadhaar names, gender, DOB, Aadhaar or exemption status, residence and office address when applicable, tax-residency answer, passport/TIN if applicable, mobile/email, income sources, parent details and printed-name choice, verified AO code, RA details if applicable, chosen mailing address, one verified proof for each required proof category, photos and signature. **Do not invent the Form 93 accepted-document list from Form 49A.**

## 4. Indira Gandhi National Old Age Pension (`Indira Gandhi National Old Age Pension.pdf`, Malayalam, 2 pages)

The PDF text extraction is noisy because its Malayalam font encoding appears fragmented; the following is a semantic first pass, not a validated character-level transcription. The printed yes/no eligibility questions must be reviewed with a Malayalam reader and the issuing authority before automating decisions.

| Printed field / section | Rule | Ask the person; spoken Tamil draft | Source or proof |
|---|---|---|---|
| Passport photo; application number, pension code and date | Photo A; office numbers X | “உங்க பாஸ்போர்ட் அளவுப் புகைப்படம் தேவை. விண்ணப்ப எண், பென்ஷன் குறியீடு அலுவலகத்துக்கானது.” | Photo |
| Gender; social category (general/SC/ST/not recorded) | A | “உங்களுக்கு பொருந்துற பாலினத்தையும் சமூகப் பிரிவையும் சரிபார்த்து இந்த இடத்தில் குறிக்கவும். தெரியலனா ஊகித்து நிரப்பாதீங்க.” | Applicant / community record if needed |
| Name in English and Malayalam; C/o in both | A | “உங்க பெயரையும் பராமரிப்பாளர் பெயரையும் ஆங்கிலத்திலும் மலையாளத்திலும், ஆவணத்தோட ஒத்த மாதிரி எழுதுங்க.” | Identity document; caregiver name |
| Ward number, house number, ward name; full address, PIN, post office | A | “கேரளாவில் இப்போ வசிக்கிற வீட்டு எண், வார்டு, முழு முகவரி, பின் கோடு, தபால் நிலையத்தை முகவரி சான்றோட பார்த்து இங்கே எழுதுங்க.” | Residence record/proof |
| Mobile, electoral card, ration card, Aadhaar numbers | Mobile O; document numbers as requested | “உங்க கைபேசி எண்ணையும், கேட்டிருக்குற வாக்காளர், ரேஷன், ஆதார் அட்டை எண்களையும் அந்தந்த அட்டையில் பார்த்து தனித்தனியா இங்கே நிரப்புங்க; இல்லாத ஆவண எண்ணை உருவாக்காதீங்க.” | Respective cards |
| Income and current ward member/councillor | A | “வருமானம் எவ்வளவு? உங்கள் தற்போதைய வார்டு உறுப்பினர் அல்லது கவுன்சிலர் பெயர் தெரியுமா?” | Income certificate; local representative |
| Payment method: bank/EMO/direct home; bank IFSC, name, branch, account | A method; bank details C only if bank selected | “பென்ஷன் எப்படி பெறணும்? வங்கியா தேர்வு செய்தா பாஸ்புக்கில இருக்கும் IFSC, வங்கி, கிளை, கணக்கு எண்ணை சரிபார்த்து எழுதுங்க.” | Bank passbook if bank transfer |
| Service pension, income tax, EPF pension, family land area, years in Kerala | A eligibility questions; no automated yes/no | “வேறு அரசு அல்லது EPF பென்ஷன் வருதா, வரி கட்டுறீங்களா, குடும்ப நிலம் எவ்வளவு, கேரளாவில் எத்தனை வருடம் வசிக்கிறீங்க என்பதைக் கேட்டுள்ள இடங்களில் உண்மையா நிரப்புங்க.” | Applicant facts; relevant records |
| Other benefits/pension, destitute, beggar, destitute-home resident, dependent, BPL, married | A eligibility/background questions; BPL if available | “வேறு உதவித்தொகை, ஆதரவற்ற நிலை, BPL பதிவு, திருமண நிலை போன்ற கேள்விகளை ஒவ்வொன்றாகக் கேட்டு உங்க பதிலை மட்டும் குறிக்கிறேன்.” | Ration/BPL record if available; applicant confirmation |
| Age-proof choice: school/church/birth/electoral/Aadhaar/medical officer | A, choose available | “வயதை நிரூபிக்க உங்களிடம் எந்தச் சான்று இருக்கிறது? பட்டியலில இருப்பதை மட்டும் தேர்வு செய்வோம்.” | Listed age proofs; electoral both-side copy if chosen |
| Physical-disability medical certificate | C if applicable/required | “உடல் குறைபாட்டுக்கான மருத்துவச் சான்று இருந்தா மட்டும் அதன் விவரத்தை இங்கே நிரப்புங்க.” | Medical certificate |
| Income certificate yes/no, number, date, village office | A | “வருமானச் சான்றிதழ் இருக்கா என்று குறிக்கவும். இருந்தா சான்றைப் பார்த்து அதன் எண், தேதி, வழங்கிய வில்லேஜ் ஆபீஸை இங்கே எழுதுங்க.” | Income certificate and copy |
| Place, date, applicant signature | A | “இடம், தேதி, உங்க கையெழுத்தை முடிவில் சேர்க்கவும்.” | Applicant |

**Printed attachment notes:** ration card first page and beneficiary-details page; both sides of electoral card if used; passbook if bank payment; Aadhaar copy; income-certificate copy; disability medical certificate if applicable. Confirm current submission rules with the issuing authority.

## 5. Agricultural Labour Pension (`Agricultural Labour Pension form.pdf`, Malayalam, 2 pages)

The same Malayalam extraction warning applies. This form adds agricultural-work evidence and landowner details; it is **not interchangeable** with the old-age form.

| Printed field / section | Rule | Ask the person; spoken Tamil draft | Source or proof |
|---|---|---|---|
| Photo; office application number, pension code/date | Photo A; office numbers X | “புகைப்படம் சேர்க்கலாம்; அலுவலக எண்களை நீங்க நிரப்ப வேண்டாம்.” | Passport-size photo |
| Gender, social category, names in English/Malayalam, C/o | A | “பாலினம், சமூகப் பிரிவு, பெயர், பராமரிப்பாளர் பெயரை ஆவணத்தோட சரிபார்த்து இரண்டு மொழியிலும் எழுதுங்க.” | Identity/community records |
| Ward, house, address, PIN, post office | A | “இப்போ வாழும் வார்டு, வீட்டு எண், முழு முகவரி என்ன?” | Residence record |
| Mobile, electoral, ration, Aadhaar numbers; income; ward representative | As printed | “கேட்டுள்ள ஒவ்வொரு அட்டை எண்ணையும் அந்தந்த அட்டையில் பார்த்து இங்கே தனித்தனியா எழுதுங்க. வருமானத்தையும் வார்டு உறுப்பினர் பெயரையும் உரிய இடத்தில் நிரப்புங்க.” | Respective cards, income certificate |
| Payment method; IFSC, bank/branch/account | Bank details C | “வங்கியில் பணம் வாங்கணும்னா மட்டும் பாஸ்புக்கில உள்ள கணக்கு, IFSC, கிளை விவரம் தேவை.” | Bank passbook |
| Service pension, tax, EPF pension, family land area, years in Kerala | A eligibility questions | “மற்ற பென்ஷன், வரி, குடும்ப நிலம், கேரளாவில் வாழ்ந்த காலம்—ஒவ்வொன்றையும் உண்மையாகக் கேட்டு எழுதுவோம்.” | Applicant facts/records |
| Landowner name, address, serial number, period worked as farm labourer | A for this pension type | “நீங்க வேலை செய்த நில உரிமையாளர்களின் பெயர், முகவரி, அவர்களிடம் விவசாயத் தொழிலாளியா வேலை செய்த காலத்தைப் பார்த்து இந்த இடத்தில் எழுதுங்க.” | Landowner/work history and supporting certification |
| Total agricultural-labour years; welfare-fund registration number | A / C if registered | “மொத்தம் எத்தனை ஆண்டுகள் விவசாயக் கூலி வேலை செய்தீங்க என்பதை இங்கே எழுதுங்க. நலநிதி பதிவு இருந்தா அதன் எண்ணை ஆவணத்தில் பார்த்து நிரப்புங்க.” | Welfare fund registration record if held |
| BPL and marriage yes/no | A | “BPL பட்டியலில் பெயர் இருக்கா? திருமணமானவரா? தெரிந்த உண்மையான பதிலை மட்டும் குறிக்கலாம்.” | BPL record if available |
| Age-proof choice and disability certificate | Age proof A; disability C | “வயதை நிரூபிக்க எந்தச் சான்று இருக்கிறது? உடல் குறைபாடு இருந்தா மருத்துவச் சான்றும் பார்க்கலாம்.” | Listed age proofs; medical certificate if applicable |
| Income certificate presence, number, date, village office | A | “வருமானச் சான்று இருக்கா என்று குறிக்கவும். இருந்தா சான்றைப் பார்த்து அதன் எண், தேதி, வழங்கிய அலுவலகத்தை இங்கே எழுதுங்க.” | Income certificate |
| Welfare-fund registration proof attached? Agricultural-labour certificate attached? | A to determine availability | “நலநிதி பதிவுச் சான்றும், விவசாயத் தொழிலாளி என்பதற்கான சான்றும் இருக்கா? இணைத்திருக்கீங்களா?” | Registration document; labour certificate |
| Place, date, signature | A | “இடம், தேதி, கையெழுத்து சேர்க்கவும்.” | Applicant |

**Printed attachment notes:** ration-card pages, electoral-card sides if used, Aadhaar copy, bank passbook for bank transfer, income certificate, medical certificate where applicable, welfare-fund registration and agricultural-labour certificate. Validate each attachment condition with the authority.

## Implementation target and acceptance gate

### Atomic field checklist for matching

The guidance tables above group related boxes so the spoken instruction remains natural. The matcher must still treat these as **separate targets**. A slash below separates distinct boxes, not alternative spellings. A checkbox group is one decision target with multiple mutually exclusive or multiple-choice options as stated in the guide.

- **Form 6 page 1:** constituency type / constituency number / constituency name; 1(a) first-middle / surname; 1(b) first-middle / surname; photo; 2(a) relative type / relative name; 2(b) relative name English; 3 self-versus-relative choice / mobile; 4 self-versus-relative choice / email; 5 Aadhaar-versus-no-Aadhaar / Aadhaar number; 6 gender; 7(a) day / month / year; 7(b)(i) listed age-proof choice; 7(b)(ii) other-proof name; 8(a) house-building / street-locality / town-village / post office / PIN / tehsil-taluqa-mandal / district / state-UT.
- **Form 6 page 2:** 8(b)(i) listed address-proof choice / 8(b)(ii) other-proof name; 9 disability type / other description / percentage / certificate yes-no; 10 family name / relationship / EPIC; declaration birthplace village-town / district / state-UT / residence since month-year / first-time-voter confirmation / other age-document name when applicable / date / place / signature-thumb. Office acknowledgement is a separately classified **skip**, never a field to request.
- **Form 8 page 1:** constituency type / number / name; applicant name / EPIC; Aadhaar-versus-no-Aadhaar / number; self-versus-relative mobile / mobile value; self-versus-relative email / email value; II purpose choice; branch 1 house-building / street-locality / town-village / post office / PIN / tehsil / district / state / address-proof choice / other-proof name.
- **Form 8 page 2:** branch 2 correction-choice group (name / gender / DOB-age / relation type / relation name / address / mobile / photo), correct particulars, evidence document name, photo if selected; branch 3 loss reason (lost / destroyed / mutilated), old EPIC return or FIR; branch 4 disability type / other description / percentage / certificate yes-no; declaration date / place / signature-thumb. Office acknowledgement is a **skip**.
- **Form 93 page 1:** left photo / right photo / left-photo signature; 1(A) first / middle / last; 1(B) Aadhaar name; 2 gender; 3 day / month / year; 4 Aadhaar; 5 residence building / road / post office / locality / district / state / country / PIN; 6 office same eight components; 7 residence status; 8 passport; 9 foreign TIN; 10 mobile country code / number / email / landline STD / number; 11 income-source checkboxes; 12 single-parent answer; 13 father first / middle / last.
- **Form 93 page 2:** 14 mother first / middle / last; 15 parent-to-print choice; 16 AO area / type / range / number; 17 RA first / middle / last; 18 RA PAN or 19 RA Aadhaar; 20 RA address same eight components; 21 RA mobile country code / number / email / landline STD / number; 22 communication-address choice; 23 applicant PoI / PoA / PoDoB annexure selections; 24 RA PoI / PoA selections; declaration name / capacity / place / date / signature-thumb / printed name / designation. Pages 3–5 are **reference material**, not entry pages.
- **Old-age pension page 1:** photo; office-only number / pension code / date; gender; social category; English name / Malayalam name / English C/o / Malayalam C/o; ward number / house number / ward name / address English / address Malayalam / PIN / post office; mobile / electoral number / ration number / Aadhaar number / income / ward representative; payment method / IFSC / bank name / branch / account; service pension yes-no / income-tax yes-no / EPF-pension yes-no / land acres / land cents / years in Kerala / other-benefits yes-no / destitute yes-no / beggar yes-no.
- **Old-age pension page 2:** destitute-home resident yes-no / dependent yes-no / BPL yes-no / married yes-no; age-proof choice / disability certificate choice / income-certificate yes-no / number / date / village office / place / date / signature. The printed attachment footnotes apply to these choices.
- **Agricultural-labour pension page 1:** same shared identity, address, contact, payment and pension-eligibility boxes as the old-age form, with its own form ID and positions; do not reuse old-age page coordinates.
- **Agricultural-labour pension page 2:** landowner table row number / landowner name / address / work period for **each populated row**; total agricultural-labour years / welfare-fund registration number / BPL yes-no / married yes-no / age-proof choice / disability certificate choice / income certificate yes-no / number / date / village office / welfare-fund proof yes-no / agricultural-labour proof yes-no / place / date / signature.

Some PDFs print several subfields on one OCR line. The app needs separate coordinate anchors or a verified section region for those cases. A single broad highlight of “address” is not complete coverage of its eight components.

1. **Reference map:** assign a stable ID to every applicant-entered field, each choice, and each conditional branch above. Retain `X` office-only entries so the app explicitly skips them. Record PDF hash, page number and bounding rectangle in PDF coordinates. The guide must have Tamil wording and an English reviewer gloss; other languages follow after native review.
2. **Page coverage:** compare expected IDs with the app's detected IDs for every page. Show an internal missing-field report; never declare a form complete merely because the last detected field was read. The user may still proceed with a low-confidence warning, but no guessed proof list.
3. **Matching:** first align to the known template using OCR labels and page geometry. For Malayalam, use a proven on-device Malayalam OCR model or pre-annotated PDF geometry for these exact versions; English ML Kit is not enough. EmbeddingGemma may rank ambiguous OCR labels, never decide eligibility or author facts.
4. **Conditional guide:** ask branch questions (for example Form 8 purpose) and show only applicable sections. These decisions should be explicit, auditable rules based on the user's answer, not hidden LLM guesses.
5. **Testing:** use the five original PDFs and photographed versions with rotation, blur and different lighting. Score detection recall per individual field, localization overlap, branch correctness, exact proof-list fidelity, language quality, and time/RAM on the phone. Require **100% reference-ID coverage for the original five PDFs** and zero wrong/unsafe instructions in the reviewed guide before calling this fixed-form demo complete. OCR on arbitrary photographs cannot be guaranteed 100%; report misses and ask for recapture or manual selection.

## Questions for expert review

- Verify that these exact PDFs are current at their issuing portals, especially the supplied Form 93 and both Kerala pension forms.
- Confirm Form 93 Annexure A-1/A-2/A-3 accepted-document lists; this PDF refers to them but does not reproduce them.
- Confirm pension eligibility/attachment rules with the issuing Kerala authority; do not turn the yes/no questions into automated acceptance or rejection before this review.
- Have a Malayalam reader correct the noisy extraction and a Tamil speaker review every spoken draft.
