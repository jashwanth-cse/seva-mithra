package org.sevamithra.mlkitbench;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Point;
import android.os.Debug;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.widget.TextView;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;

public final class BenchmarkActivity extends Activity {
    private static final String TAG = "SevaMlKitBench";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        TextView status = new TextView(this);
        status.setText("Running local ML Kit OCR on blank evaluation forms…");
        setContentView(status);
        new Thread(() -> {
            try {
                JSONArray results = new JSONArray();
                JSONArray manifest;
                try (InputStream input = getAssets().open("generated/manifest.json")) {
                    byte[] bytes = input.readAllBytes();
                    manifest = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
                } catch (java.io.FileNotFoundException missing) {
                    manifest = new JSONArray();
                    for (int page = 1; page <= 2; page++) manifest.put(new JSONObject().put("input", "pan-page-" + page + ".png"));
                }
                try (TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)) {
                    for (int page = 0; page < manifest.length(); page++) {
                        results.put(evaluatePage(recognizer, manifest.getJSONObject(page)));
                    }
                }
                try (java.io.FileOutputStream out = openFileOutput("benchmark.json", MODE_PRIVATE)) {
                    out.write(results.toString(2).getBytes(StandardCharsets.UTF_8));
                }
                int count=results.length();
                runOnUiThread(() -> status.setText("Finished OCR on " + count + " blank pages."));
                Log.i(TAG, "DONE");
            } catch (Exception error) {
                runOnUiThread(() -> status.setText("Benchmark failed. See logcat."));
                Log.e(TAG, "Benchmark failed", error);
            }
        }, "mlkit-benchmark").start();
    }

    private JSONObject evaluatePage(TextRecognizer recognizer, JSONObject entry) throws Exception {
        long pageStart = SystemClock.elapsedRealtime();
        Bitmap bitmap;
        String asset=entry.getString("input");
        try (InputStream input = getAssets().open(asset)) {
            bitmap = BitmapFactory.decodeStream(input);
        }
        if (bitmap == null) throw new IllegalStateException("Could not decode " + asset);
        try {
            long start = SystemClock.elapsedRealtime();
            Text text = Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)), 90, TimeUnit.SECONDS);
            long inference = SystemClock.elapsedRealtime() - start;
            JSONArray labels = new JSONArray();
            JSONArray quads = new JSONArray();
            for (Text.TextBlock block : text.getTextBlocks()) {
                for (Text.Line line : block.getLines()) {
                    labels.put(line.getText());
                    JSONArray quad = new JSONArray();
                    Point[] points = line.getCornerPoints();
                    if (points != null) {
                        for (Point point : points) { quad.put(point.x); quad.put(point.y); }
                    }
                    quads.put(quad);
                }
            }
            Debug.MemoryInfo memory=new Debug.MemoryInfo();Debug.getMemoryInfo(memory);
            JSONObject result=new JSONObject()
                .put("input", asset)
                .put("imageSize", new JSONArray().put(bitmap.getWidth()).put(bitmap.getHeight()))
                .put("inferenceMs", inference)
                .put("pageMs", SystemClock.elapsedRealtime() - pageStart)
                .put("sampledPssKb",memory.getTotalPss())
                .put("regions", new JSONObject().put("labels", labels).put("quad_boxes", quads));
            for(String key:new String[]{"formId","pdf","page","variant"})if(entry.has(key))result.put(key,entry.get(key));
            return result;
        } finally {
            bitmap.recycle();
        }
    }
}
