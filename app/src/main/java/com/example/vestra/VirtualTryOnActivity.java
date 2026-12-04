package com.example.vestra;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class VirtualTryOnActivity extends AppCompatActivity {
    private ImageView modelImage;
    private TextView tvAdvice, tvScore, tvSubtitle, tabMale, tabFemale;
    private LinearLayout itemsContainer;
    private boolean female = true;
    private boolean busy = false;
    private AlertDialog loadingDialog;
    private int requestVersion = 0;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final int SAGE = Color.parseColor("#596B53");
    private final int BEIGE = Color.parseColor("#EAE3D9");

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_virtual_try_on);
        modelImage = findViewById(R.id.modelImage);
        tvAdvice = findViewById(R.id.tvAdvice);
        tvScore = findViewById(R.id.tvScore);
        tvSubtitle = findViewById(R.id.tvSubtitle);
        tabMale = findViewById(R.id.tabMale);
        tabFemale = findViewById(R.id.tabFemale);
        itemsContainer = findViewById(R.id.itemsContainer);
        tvSubtitle.setText(extra("occasion") + " · " + extra("season"));
        tvScore.setText(getIntent().getIntExtra("score", 0) + "/100 Style Match");
        tabFemale.setOnClickListener(v -> { if (!busy) { female = true; updateModel(); } });
        tabMale.setOnClickListener(v -> { if (!busy) { female = false; updateModel(); } });
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnDone).setOnClickListener(v -> finish());
        updateModel(); showClothes(); showAdvice();
        modelImage.setOnClickListener(v -> chooseGarment());
        modelImage.setContentDescription("Tap model to generate AI garment preview");
        modelImage.setOnLongClickListener(v -> { if (!busy) { getPreferences(MODE_PRIVATE).edit().remove("apiBase").apply(); toast("Server URL cleared. Tap model to configure again."); } return true; });
        tvAdvice.append("\n\nTap the model image to generate an AI garment preview.");
    }
    private int modelResource() {
        int resource = getResources().getIdentifier(female ? "female_style" : "male_style", "drawable", getPackageName());
        return resource != 0 ? resource : R.drawable.onboarding_style;
    }
    private void updateModel() {
        modelImage.setImageResource(modelResource());
        tabFemale.setBackgroundColor(female ? Color.WHITE : BEIGE);
        tabMale.setBackgroundColor(female ? BEIGE : Color.WHITE);
        tabFemale.setTextColor(SAGE); tabMale.setTextColor(SAGE);
    }
    private void chooseGarment() {
        if (busy) return;
        java.util.ArrayList<String> slots = new java.util.ArrayList<>();
        java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        for (String slot : new String[]{"top", "bottom"}) {
            if (getIntent().getBooleanExtra(slot + "Present", false) && new File(extra(slot + "ImagePath")).isFile()) {
                slots.add(slot); labels.add(extra(slot + "Name"));
            }
        }
        if (slots.isEmpty()) { toast("No supported clothing photo available."); return; }
        new AlertDialog.Builder(this).setTitle("Choose garment for AI preview")
                .setItems(labels.toArray(new String[0]), (d, i) -> { String saved = getPreferences(MODE_PRIVATE).getString("apiBase", ""); if (saved.isEmpty()) chooseEndpoint(slots.get(i)); else generate(saved, slots.get(i)); })
                .setNegativeButton("Cancel", null).show();
    }
    private void chooseEndpoint(String slot) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("https://your-api-host.example");
        input.setText(getPreferences(MODE_PRIVATE).getString("apiBase", ""));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("VESTRA API server")
                .setMessage("Enter your supported HTTPS API base URL. The selected model and clothing photo will be sent to this server.")
                .setView(input).setNegativeButton("Cancel", null).setPositiveButton("Generate", null).create();
        dialog.setOnShowListener(v -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
            String base = input.getText().toString().trim().replaceAll("/+$", "").replaceFirst("/tryon$", "");
            try { URL u = new URL(base); if (!"https".equals(u.getProtocol()) || u.getHost().isEmpty() || u.getUserInfo()!=null || u.getQuery()!=null || u.getRef()!=null) throw new Exception(); }
            catch (Exception e) { input.setError("Enter a valid HTTPS server URL"); return; }
            getPreferences(MODE_PRIVATE).edit().putString("apiBase", base).apply();
            dialog.dismiss(); generate(base, slot);
        }));
        dialog.show();
    }
    private void generate(String base, String slot) {
        if (busy) return;
        busy = true; int version = ++requestVersion;
        int resource = modelResource();
        String path = extra(slot + "ImagePath");
        String clothingCategory = extra(slot + "Category");
        String category = clothingCategory.equalsIgnoreCase("Dresses") || clothingCategory.equalsIgnoreCase("Traditional") ? "one-pieces" : slot.equals("bottom") ? "bottoms" : "tops";
        tvSubtitle.setText("Generating AI preview…");
        LinearLayout progress = new LinearLayout(this);
        progress.setPadding(dp(24), dp(20), dp(24), dp(20));
        progress.setGravity(android.view.Gravity.CENTER);
        progress.addView(new ProgressBar(this));
        loadingDialog = new AlertDialog.Builder(this).setTitle("Generating AI preview").setMessage("Processing your selected garment. Please keep this screen open.").setView(progress).setCancelable(false).create();
        loadingDialog.show();
        tabMale.setEnabled(false); tabFemale.setEnabled(false);
        worker.execute(() -> {
            Bitmap result = null; String error = null;
            try { result = requestImage(base, resource, path, category); }
            catch (Exception e) { error = e.getMessage(); }
            final Bitmap output = result; final String failure = error;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || version != requestVersion) return;
                if (loadingDialog != null) { loadingDialog.dismiss(); loadingDialog = null; }
                busy = false; tabMale.setEnabled(true); tabFemale.setEnabled(true);
                if (output != null) {
                    modelImage.setImageBitmap(output);
                    tvSubtitle.setText("AI garment preview · " + extra(slot + "Name"));
                    showAdvice(); tvAdvice.append("\n\nAI preview of one selected garment. Tap model to try another.");
                } else {
                    updateModel(); tvSubtitle.setText(extra("occasion") + " · " + extra("season"));
                    new AlertDialog.Builder(this).setTitle("AI generation failed").setMessage(failure == null ? "Unknown error" : failure).setPositiveButton("OK", null).setNeutralButton("Change server", (d, w) -> chooseEndpoint(slot)).show();
                }
            });
        });
    }
    private Bitmap requestImage(String base, int resource, String path, String category) throws Exception {
        String boundary = "Vestra" + UUID.randomUUID().toString().replace("-", "");
        HttpURLConnection conn = (HttpURLConnection) new URL(base.replaceAll("/+$", "").replaceFirst("/tryon$", "") + "/tryon").openConnection();
        try {
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(20000); conn.setReadTimeout(180000);
            conn.setRequestMethod("POST"); conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            conn.setRequestProperty("Accept", "image/png");

            try (OutputStream out = conn.getOutputStream()) {
                write(out, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"category\"\r\n\r\n" + category + "\r\n");
                write(out, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"person\"; filename=\"model.png\"\r\nContent-Type: image/png\r\n\r\n");
                Bitmap model = BitmapFactory.decodeResource(getResources(), resource);
                if (model == null || !model.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("Model image unavailable");
                model.recycle();
                write(out, "\r\n--" + boundary + "\r\nContent-Disposition: form-data; name=\"garment\"; filename=\"garment.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n");
                BitmapFactory.Options opts = new BitmapFactory.Options(); opts.inJustDecodeBounds = true; BitmapFactory.decodeFile(path, opts);
                opts.inSampleSize = 1; while (Math.max(opts.outWidth, opts.outHeight) / opts.inSampleSize > 1600) opts.inSampleSize *= 2;
                opts.inJustDecodeBounds = false;
                Bitmap garment = BitmapFactory.decodeFile(path, opts);
                if (garment == null || !garment.compress(Bitmap.CompressFormat.JPEG, 90, out)) throw new IOException("Clothing photo unavailable");
                garment.recycle();
                write(out, "\r\n--" + boundary + "--\r\n");
            }
            int status = conn.getResponseCode();
            if (status != 200) throw new IOException("HTTP " + status + " — check the API server and endpoint.");
            String type = conn.getContentType();
            if (type == null || !type.startsWith("image/")) throw new IOException("Server returned a non-image response (possibly a web page). Check your API server.");
            try (InputStream in = conn.getInputStream()) {
                Bitmap output = BitmapFactory.decodeStream(in);
                if (output == null) throw new IOException("Invalid image response");
                return output;
            }
        } finally { conn.disconnect(); }
    }
    private void write(OutputStream out, String value) throws IOException { out.write(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    private void showClothes() { itemsContainer.removeAllViews(); for (String slot : new String[]{"top","bottom","shoes","accessory"}) addClothing(slot); }
    private void addClothing(String slot) {
        if (!getIntent().getBooleanExtra(slot + "Present", false)) return;
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setGravity(android.view.Gravity.CENTER); card.setPadding(dp(5),dp(5),dp(5),dp(5));
        ImageView image = new ImageView(this); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        BitmapFactory.Options options = new BitmapFactory.Options(); options.inSampleSize = 4;
        Bitmap bitmap = BitmapFactory.decodeFile(extra(slot + "ImagePath"), options);
        if (bitmap != null) image.setImageBitmap(bitmap); else image.setImageResource(android.R.drawable.ic_menu_gallery);
        card.addView(image,new LinearLayout.LayoutParams(-1,dp(85)));
        TextView title = new TextView(this); title.setText(extra(slot + "Name")); title.setTextSize(11); title.setTextColor(Color.parseColor("#343832")); title.setGravity(android.view.Gravity.CENTER); title.setMaxLines(2); card.addView(title);
        TextView shade = new TextView(this); shade.setText(extra(slot + "Color")); shade.setTextSize(10); shade.setTextColor(SAGE); shade.setGravity(android.view.Gravity.CENTER); card.addView(shade);
        itemsContainer.addView(card,new LinearLayout.LayoutParams(0,-2,1));
    }
    private void showAdvice() {
        String season = extra("season"); String advice = "Style your " + extra("topName");
        if (getIntent().getBooleanExtra("bottomPresent", false)) advice += " with " + extra("bottomName");
        advice += " for a coordinated " + extra("occasion").toLowerCase(java.util.Locale.ROOT) + " look.";
        if (season.equalsIgnoreCase("Summer")) advice += "\n\nChoose breathable fabrics and comfortable footwear.";
        else if (season.equalsIgnoreCase("Winter")) advice += "\n\nConsider adding a warm jacket or layered outerwear.";
        else advice += "\n\nKeep your layers comfortable and suitable for the weather.";
        if (getIntent().getBooleanExtra("accessoryPresent", false)) advice += "\n\nComplete your look with " + extra("accessoryName") + ".";
        tvAdvice.setText(advice);
    }
    private String extra(String key) { String value = getIntent().getStringExtra(key); return value == null ? "" : value; }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void toast(String message) { Toast.makeText(this,message,Toast.LENGTH_LONG).show(); }
    @Override protected void onDestroy() { requestVersion++; if (loadingDialog != null) loadingDialog.dismiss(); worker.shutdownNow(); super.onDestroy(); }
}
