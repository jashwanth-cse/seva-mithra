package org.sevamithra.embeddingbench;

import android.app.Activity;
import android.os.Bundle;
import android.os.Debug;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import org.tensorflow.lite.Interpreter;
import java.io.File;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class BenchActivity extends Activity {
  TextView status;
  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    status = new TextView(this);
    status.setText("Running on-device EmbeddingGemma benchmark...");
    setContentView(status);
    new Thread(this::runBench).start();
  }
  private void runBench() {
    JSONObject report = new JSONObject();
    try {
      File dir = getExternalFilesDir(null);
      File model = new File(dir, "embeddinggemma-300M_seq256_mixed-precision.tflite");
      File cases = new File(dir, "cases.json");
      report.put("modelBytes", model.length());
      report.put("device", android.os.Build.MODEL);
      report.put("sdk", android.os.Build.VERSION.SDK_INT);
      JSONArray input = new JSONArray(new String(new FileInputStream(cases).readAllBytes(), StandardCharsets.UTF_8));
      long initStart = System.nanoTime();
      try (FileInputStream stream = new FileInputStream(model); FileChannel channel = stream.getChannel()) {
        MappedByteBuffer mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size());
        Interpreter.Options options = new Interpreter.Options().setNumThreads(4);
        try (Interpreter runner = new Interpreter(mapped, options)) {
          report.put("initMs", (System.nanoTime()-initStart)/1e6);
          report.put("inputShape", new JSONArray(runner.getInputTensor(0).shape()));
          report.put("outputShape", new JSONArray(runner.getOutputTensor(0).shape()));
          JSONArray outputs = new JSONArray();
          int peakPss = 0;
          for (int i=0;i<input.length();i++) {
            JSONObject item = input.getJSONObject(i);
            int[][] tokens = new int[1][256];
            JSONArray source = item.getJSONArray("tokens");
            for (int j=0;j<256;j++) tokens[0][j] = source.getInt(j);
            float[][] vector = new float[1][768];
            long start = System.nanoTime();
            runner.run(tokens, vector);
            double ms = (System.nanoTime()-start)/1e6;
            Debug.MemoryInfo memory = new Debug.MemoryInfo();
            Debug.getMemoryInfo(memory);
            peakPss = Math.max(peakPss, memory.getTotalPss());
            JSONObject row = new JSONObject();
            row.put("kind",item.getString("kind")); row.put("id",item.getString("id"));
            row.put("text",item.getString("text")); row.put("ms",ms);
            row.put("pssKb",memory.getTotalPss());
            JSONArray values = new JSONArray();
            for (float v: vector[0]) values.put((double)v);
            row.put("vector", values);
            outputs.put(row);
          }
          report.put("peakPssKb", peakPss);
          report.put("results", outputs);
        }
      }
      report.put("status","ok");
    } catch (Throwable error) {
      try {report.put("status","error");report.put("error",error.toString());}catch(Exception ignored){}
    }
    try(FileOutputStream out = openFileOutput("benchmark.json",MODE_PRIVATE)) {
      out.write(report.toString().getBytes(StandardCharsets.UTF_8));
    }catch(Exception ignored){}
    runOnUiThread(() -> status.setText(report.optString("status") + ": " + report.optString("error", "Done")));
  }
}
