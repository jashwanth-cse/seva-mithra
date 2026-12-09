package org.sevamithra.offlinedemo;

import android.content.res.AssetManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Reviewed local submission rules. This class never infers rules from OCR or a language model. */
final class DocumentRequirements {
  static final class Requirement {
    final String id, kind, reason, source;
    final List<String> options;
    Requirement(JSONObject row, String source) throws Exception {
      id=row.getString("id");kind=row.getString("kind");reason=row.getString("reason");this.source=source;
      options=new ArrayList<>();JSONArray items=row.getJSONArray("options");
      for(int i=0;i<items.length();i++)options.add(items.getString(i));
    }
  }
  private final JSONArray forms;
  DocumentRequirements(AssetManager assets) throws Exception {
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    try(InputStream input=assets.open("document_requirements.json")){byte[] chunk=new byte[4096];int count;while((count=input.read(chunk))!=-1)bytes.write(chunk,0,count);}
    JSONObject data=new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8));
    if(data.getInt("schemaVersion")!=1)throw new IllegalArgumentException("Unknown requirement schema");
    forms=data.getJSONArray("forms");
  }
  List<Requirement> forForm(String formId, String purpose) {
    if(formId==null)return Collections.emptyList();
    try {
      for(int i=0;i<forms.length();i++){
        JSONObject form=forms.getJSONObject(i);JSONArray ids=form.getJSONArray("ids");
        boolean found=false;for(int j=0;j<ids.length();j++)if(formId.equals(ids.getString(j)))found=true;
        if(!found)continue;
        String source=form.getString("source");JSONArray rows=form.getJSONArray("requirements");
        ArrayList<Requirement> result=new ArrayList<>();
        for(int j=0;j<rows.length();j++){
          JSONObject row=rows.getJSONObject(j);
          if(row.has("when")&&!row.getString("when").equals(purpose))continue;
          result.add(new Requirement(row,source));
        }
        return result;
      }
    } catch(Exception ignored) { return Collections.emptyList(); }
    return Collections.emptyList();
  }
}
