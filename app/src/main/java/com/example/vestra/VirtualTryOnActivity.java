package com.example.vestra;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class VirtualTryOnActivity extends AppCompatActivity {

    private ImageView modelImage;
    private TextView tvAdvice, tvScore, tvSubtitle;
    private TextView tabMale, tabFemale;
    private LinearLayout itemsContainer;

    private boolean female = true;

    private final int SAGE = Color.parseColor("#596B53");
    private final int BEIGE = Color.parseColor("#EAE3D9");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_virtual_try_on);

        modelImage = findViewById(R.id.modelImage);
        tvAdvice = findViewById(R.id.tvAdvice);
        tvScore = findViewById(R.id.tvScore);
        tvSubtitle = findViewById(R.id.tvSubtitle);

        tabMale = findViewById(R.id.tabMale);
        tabFemale = findViewById(R.id.tabFemale);

        itemsContainer = findViewById(R.id.itemsContainer);

        String occasion = extra("occasion");
        String season = extra("season");

        int score = getIntent().getIntExtra("score", 0);

        tvSubtitle.setText(occasion + " · " + season);

        tvScore.setText(score + "/100 Style Match");

        tabFemale.setOnClickListener(v -> {
            female = true;
            updateModel();
        });

        tabMale.setOnClickListener(v -> {
            female = false;
            updateModel();
        });

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        findViewById(R.id.btnDone)
                .setOnClickListener(v -> finish());

        updateModel();
        showClothes();
        showAdvice();
    }

    private void updateModel() {

        String imageName = female
                ? "female_style"
                : "male_style";

        int resource = getResources().getIdentifier(
                imageName,
                "drawable",
                getPackageName()
        );

        if (resource != 0) {
            modelImage.setImageResource(resource);
        } else {
            modelImage.setImageResource(
                    R.drawable.onboarding_style
            );
        }

        tabFemale.setBackgroundColor(
                female ? Color.WHITE : BEIGE
        );

        tabMale.setBackgroundColor(
                female ? BEIGE : Color.WHITE
        );

        tabFemale.setTextColor(SAGE);
        tabMale.setTextColor(SAGE);
    }

    private void showClothes() {

        itemsContainer.removeAllViews();

        addClothing("top");
        addClothing("bottom");
        addClothing("shoes");
        addClothing("accessory");
    }

    private void addClothing(String slot) {

        if (!getIntent().getBooleanExtra(
                slot + "Present", false)) {
            return;
        }

        String name = extra(slot + "Name");
        String color = extra(slot + "Color");
        String path = extra(slot + "ImagePath");

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(android.view.Gravity.CENTER);
        card.setPadding(dp(5), dp(5), dp(5), dp(5));

        ImageView image = new ImageView(this);

        image.setScaleType(
                ImageView.ScaleType.CENTER_CROP
        );

        BitmapFactory.Options options =
                new BitmapFactory.Options();

        options.inSampleSize = 4;

        Bitmap bitmap = BitmapFactory.decodeFile(
                path, options
        );

        if (bitmap != null) {
            image.setImageBitmap(bitmap);
        } else {
            image.setImageResource(
                    android.R.drawable.ic_menu_gallery
            );
        }

        card.addView(image,
                new LinearLayout.LayoutParams(
                        -1, dp(85)
                ));

        TextView title = new TextView(this);

        title.setText(name);
        title.setTextSize(11);
        title.setTextColor(Color.parseColor("#343832"));
        title.setGravity(android.view.Gravity.CENTER);
        title.setMaxLines(2);

        card.addView(title);

        TextView shade = new TextView(this);

        shade.setText(color);
        shade.setTextSize(10);
        shade.setTextColor(SAGE);
        shade.setGravity(android.view.Gravity.CENTER);

        card.addView(shade);

        itemsContainer.addView(card,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                ));
    }

    private void showAdvice() {

        String top = extra("topName");
        String bottom = extra("bottomName");
        String season = extra("season");
        String occasion = extra("occasion");

        String advice = "Style your " + top;

        if (getIntent().getBooleanExtra(
                "bottomPresent", false)) {

            advice += " with " + bottom;
        }

        advice += " for a coordinated "
                + occasion.toLowerCase()
                + " look.";

        if (season.equalsIgnoreCase("Summer")) {

            advice += "\n\nChoose breathable fabrics "
                    + "and comfortable footwear.";

        } else if (season.equalsIgnoreCase("Winter")) {

            advice += "\n\nConsider adding a warm "
                    + "jacket or layered outerwear.";

        } else {

            advice += "\n\nKeep your layers comfortable "
                    + "and suitable for the weather.";
        }

        if (getIntent().getBooleanExtra(
                "accessoryPresent", false)) {

            advice += "\n\nComplete your look with "
                    + extra("accessoryName") + ".";
        }

        tvAdvice.setText(advice);
    }

    private String extra(String key) {

        String value = getIntent().getStringExtra(key);

        return value == null ? "" : value;
    }

    private int dp(int value) {

        return Math.round(value * getResources()
                .getDisplayMetrics().density);
    }
}