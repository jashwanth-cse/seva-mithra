package org.sevamithra.offlinedemo;

import android.content.res.AssetManager;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Reviewed semantic mapping. Answer coordinates and PDF export are separate gates. */
final class VerifiedFieldMapping {
  private final JSONObject catalog;

  VerifiedFieldMapping(AssetManager assets) throws Exception {
    catalog=new JSONObject(new String(assets.open("verified_field_mapping.json").readAllBytes(),StandardCharsets.UTF_8));
    if(catalog.getInt("schemaVersion")!=1)throw new IllegalArgumentException("Unknown mapping schema");
  }

  List<ConfirmedFieldMapper.Rule> forForm(String formId) {
    if(formId==null)return Collections.emptyList();
    JSONArray forms=catalog.optJSONArray("forms");
    if(forms==null)return Collections.emptyList();
    for(int i=0;i<forms.length();i++){
      JSONObject form=forms.optJSONObject(i);
      if(form==null||!formId.equals(form.optString("id")))continue;
      JSONArray entries=form.optJSONArray("rules");
      if(entries==null)return Collections.emptyList();
      List<ConfirmedFieldMapper.Rule> rules=new ArrayList<>();
      for(int j=0;j<entries.length();j++){
        JSONObject entry=entries.optJSONObject(j);
        if(entry==null)continue;
        JSONArray input=entry.optJSONArray("sources");
        if(input==null)continue;
        List<String> sources=new ArrayList<>();
        for(int k=0;k<input.length();k++)sources.add(input.optString(k));
        rules.add(new ConfirmedFieldMapper.Rule(entry.optString("fieldId"),entry.optString("semantic"),sources));
      }
      return rules;
    }
    return Collections.emptyList();
  }
}
