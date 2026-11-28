package org.sevamithra.mlkitbench;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Point;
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
        status.setText("Running local ML Kit OCR on the two evaluation pages…");
        setContentView(status);
        new Thread(() -> {
            try {
                JSONArray results = new JSONArray();
                try (TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)) {
                    for (int page = 1; page <= 2; page++) {
                        results.put(evaluatePage(recognizer, page));
                    }
                }
                try (java.io.FileOutputStream out = openFileOutput("benchmark.json", MODE_PRIVATE)) {
                    out.write(results.toString(2).getBytes(StandardCharsets.UTF_8));
                }
                runOnUiThread(() -> status.setText("Finished OCR on both pages."));
                Log.i(TAG, "DONE");
            } catch (Exception error) {
                runOnUiThread(() -> status.setText("Benchmark failed. See logcat."));
                Log.e(TAG, "Benchmark failed", error);
            }
        }, "mlkit-benchmark").start();
    }

    private JSONObject evaluatePage(TextRecognizer recognizer, int page) throws Exception {
        long pageStart = SystemClock.elapsedRealtime();
        Bitmap bitmap;
        try (InputStream input = getAssets().open("pan-page-" + page + ".png")) {
            bitmap = BitmapFactory.decodeStream(input);
        }
        if (bitmap == null) throw new IllegalStateException("Could not decode page " + page);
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
            return new JSONObject()
                .put("input", "pan-page-" + page + ".png")
                .put("imageSize", new JSONArray().put(bitmap.getWidth()).put(bitmap.getHeight()))
                .put("inferenceMs", inference)
                .put("pageMs", SystemClock.elapsedRealtime() - pageStart)
                .put("regions", new JSONObject().put("labels", labels).put("quad_boxes", quads));
        } finally {
            bitmap.recycle();
        }
    }
}