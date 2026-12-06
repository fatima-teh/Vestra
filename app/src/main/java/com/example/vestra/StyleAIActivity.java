
package com.example.vestra;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class StyleAIActivity extends AppCompatActivity implements SensorEventListener {

    private final int IVORY = Color.parseColor("#F7F4EE");
    private final int BEIGE = Color.parseColor("#DED5C7");
    private final int SAGE = Color.parseColor("#596B53");
    private final int LIGHT_SAGE = Color.parseColor("#E8EDE5");
    private final int CHARCOAL = Color.parseColor("#343832");
    private final int MUTED = Color.parseColor("#6E746B");
    private final int TERRACOTTA = Color.parseColor("#B98268");
    private final int WHITE = Color.WHITE;

    private LinearLayout dynamicContent;
    private LinearLayout resultContainer;

    private TextView tabAI;
    private TextView tabManual;
    private TextView btnGenerate;

    private ScrollView styleScroll;

    private boolean manualMode = false;

    private String selectedOccasion = "University";
    private String selectedSeason = "Summer";

    private final List<Clothing> wardrobe = new ArrayList<>();

    private Clothing selectedTop;
    private Clothing selectedBottom;
    private Clothing selectedShoes;
    private Clothing selectedAccessory;

    private final String[] occasions = {
            "University", "Casual", "Office",
            "Formal", "Party", "Traditional"
    };

    private final String[] occasionIcons = {
            "♧", "☕", "▣", "◇", "✦", "❀"
    };

    private final String[] seasons = {
            "Summer", "Winter", "Spring", "Autumn"
    };

    private final String[] seasonIcons = {
            "☀", "❄", "❀", "♧"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_style_ai);

        dynamicContent = findViewById(R.id.dynamicContent);
        resultContainer = findViewById(R.id.resultContainer);

        tabAI = findViewById(R.id.tabAI);
        tabManual = findViewById(R.id.tabManual);
        btnGenerate = findViewById(R.id.btnGenerate);

        styleScroll = findViewById(R.id.styleScroll);

        manualMode = getIntent()
                .getBooleanExtra("manualMode", false);

        setupAppearance();
        loadWardrobe();

        if (savedInstanceState != null) {

            selectedOccasion = savedInstanceState.getString(
                    "occasion", "University"
            );

            selectedSeason = savedInstanceState.getString(
                    "season", "Summer"
            );

            manualMode = savedInstanceState.getBoolean(
                    "manualMode", false
            );

            selectedTop = findClothing(
                    savedInstanceState.getString("top")
            );

            selectedBottom = findClothing(
                    savedInstanceState.getString("bottom")
            );

            selectedShoes = findClothing(
                    savedInstanceState.getString("shoes")
            );

            selectedAccessory = findClothing(
                    savedInstanceState.getString("accessory")
            );
        }

        setupListeners();
        showMode();
    }

    // ORIGINAL VESTRA DESIGN

    private void setupAppearance() {

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.styleRoot),
                (view, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return WindowInsetsCompat.CONSUMED;
                }
        );

        View banner = findViewById(R.id.styleBanner);

        banner.setBackground(rounded(BEIGE, 18));
        banner.setClipToOutline(true);

        findViewById(R.id.modeContainer)
                .setBackground(rounded(BEIGE, 14));

        findViewById(R.id.tvSparkle)
                .setBackground(rounded(LIGHT_SAGE, 12));

        btnGenerate.setBackground(rounded(SAGE, 14));
        btnGenerate.setTextColor(WHITE);
        btnGenerate.setEnabled(true);
        btnGenerate.setClickable(true);
        btnGenerate.setFocusable(true);
    }

    // BUTTON LISTENERS

    private void setupListeners() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        tabAI.setOnClickListener(v -> {

            manualMode = false;
            showMode();
        });

        tabManual.setOnClickListener(v -> {

            manualMode = true;
            showMode();
        });

        btnGenerate.setOnClickListener(v -> {

            if (manualMode) {

                saveManualOutfit();

            } else {

                generateRecommendations();
            }
        });
    }

    // LOAD REAL WARDROBE

    private boolean loadWardrobe() {

        wardrobe.clear();

        try {

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) {
                showError("Session Error", "Please sign in.");
                return false;
            }
            String uid = user.getUid();
            UserStorageManager.ensureUserStorageAndMigrate(this, uid);

            SharedPreferences preferences =
                    getSharedPreferences(
                            UserStorageManager.getWardrobePrefName(uid),
                            MODE_PRIVATE
                    );

            JSONArray items = new JSONArray(
                    preferences.getString(
                            "clothingItems", "[]"
                    )
            );

            for (int i = 0; i < items.length(); i++) {

                JSONObject item = items.optJSONObject(i);

                if (item != null) {

                    wardrobe.add(new Clothing(item));
                }
            }

            return true;

        } catch (Exception e) {

            showError(
                    "Wardrobe Error",
                    "Unable to load your clothes."
            );

            return false;
        }
    }

    // SWITCH BETWEEN BOTH MODES

    private void showMode() {

        dynamicContent.removeAllViews();
        resultContainer.removeAllViews();

        tabAI.setBackground(
                rounded(manualMode ? BEIGE : WHITE, 10)
        );

        tabManual.setBackground(
                rounded(manualMode ? WHITE : BEIGE, 10)
        );

        tabAI.setTextColor(manualMode ? MUTED : SAGE);
        tabManual.setTextColor(manualMode ? SAGE : MUTED);

        if (manualMode) {

            btnGenerate.setText("Save My Outfit  →");
            buildManualScreen();

        } else {

            btnGenerate.setText("✦  Generate My Outfit  →");
            buildAIScreen();
        }

        btnGenerate.setEnabled(true);
    }

    // BUILD AI STYLIST SCREEN

    private void buildAIScreen() {

        dynamicContent.addView(
                heading("What's the occasion?", 21)
        );

        space(dynamicContent, 8);

        for (int r = 0; r < 2; r++) {

            LinearLayout row = horizontal();

            for (int c = 0; c < 3; c++) {

                int index = r * 3 + c;

                String occasion = occasions[index];

                LinearLayout card = selectionCard(
                        occasionIcons[index],
                        occasion,
                        occasion.equals(selectedOccasion),
                        68
                );

                card.setOnClickListener(v -> {

                    selectedOccasion = occasion;
                    showMode();
                });

                row.addView(card, weighted());
            }

            dynamicContent.addView(row);

            space(dynamicContent, 7);
        }

        space(dynamicContent, 7);

        dynamicContent.addView(
                heading("Choose season", 21)
        );

        space(dynamicContent, 8);

        LinearLayout seasonRow = horizontal();

        for (int i = 0; i < seasons.length; i++) {

            String season = seasons[i];

            LinearLayout card = selectionCard(
                    seasonIcons[i],
                    season,
                    season.equals(selectedSeason),
                    58
            );

            card.setOnClickListener(v -> {

                selectedSeason = season;
                showMode();
            });

            seasonRow.addView(card, weighted());
        }

        dynamicContent.addView(seasonRow);

        space(dynamicContent, 12);

        TextView count = text(
                "✦ Personalized using "
                        + wardrobe.size()
                        + " wardrobe items",
                12, MUTED, false
        );

        count.setGravity(Gravity.CENTER);

        dynamicContent.addView(count);

        space(dynamicContent, 12);

        LinearLayout info = vertical();

        info.setPadding(
                dp(12), dp(12),
                dp(12), dp(12)
        );

        info.setBackground(rounded(BEIGE, 14));

        info.addView(
                text(
                        "✦ Virtual Dressing Room",
                        14, SAGE, true
                )
        );

        space(info, 5);

        info.addView(
                text(
                        "See your recommended outfit on a male "
                                + "or female virtual mannequin.",
                        12, CHARCOAL, false
                )
        );

        TextView btn3D = button("✦ Open 3D Dressing Room Prototype", SAGE, WHITE);
        btn3D.setOnClickListener(v -> {
            Intent intent = new Intent(StyleAIActivity.this, SmartDressingRoomActivity.class);
            startActivity(intent);
        });
        dynamicContent.addView(btn3D);
        space(dynamicContent, 12);

        LinearLayout shakeCard = vertical();
        shakeCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        shakeCard.setBackground(rounded(LIGHT_SAGE, 16));
        shakeCard.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout row = horizontal();
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView phoneIcon = text("📳", 26, SAGE, false);
        row.addView(phoneIcon);

        LinearLayout details = vertical();
        details.setPadding(dp(10), 0, 0, 0);
        details.addView(text("Shake to Style", 14, CHARCOAL, true));
        space(details, 3);
        details.addView(text("Shake your phone or tap here to discover a new look.", 12, MUTED, false));
        row.addView(details, new LinearLayout.LayoutParams(0, -2, 1));

        shakeCard.addView(row);
        shakeCard.setOnClickListener(v -> shakeToStyle());
        dynamicContent.addView(shakeCard);

        space(dynamicContent, 12);

        dynamicContent.addView(info);
    }

    // SELECTION CARDS

    private LinearLayout selectionCard(
            String icon,
            String title,
            boolean selected,
            int height) {

        LinearLayout card = vertical();

        card.setGravity(Gravity.CENTER);

        card.setMinimumHeight(dp(height));

        card.setPadding(
                dp(3), dp(6),
                dp(3), dp(6)
        );

        card.setBackground(
                bordered(
                        selected ? LIGHT_SAGE : WHITE,
                        selected ? SAGE : BEIGE,
                        12
                )
        );

        TextView symbol = text(
                icon, 22,
                selected ? SAGE : TERRACOTTA,
                false
        );

        symbol.setGravity(Gravity.CENTER);

        card.addView(symbol);

        space(card, 3);

        TextView label = text(
                title + (selected ? " ✓" : ""),
                11, CHARCOAL, selected
        );

        label.setGravity(Gravity.CENTER);

        card.addView(label);

        card.setSelected(selected);

        card.setElevation(dp(1));

        return card;
    }

    // =====================================
    // GENERATE AI OUTFIT
    // =====================================

    private void generateRecommendations() {

        btnGenerate.setEnabled(false);

        btnGenerate.setText("Creating your look...");

        resultContainer.removeAllViews();

        try {

            if (!loadWardrobe()) {
                return;
            }

            if (wardrobe.isEmpty()) {

                showWardrobeMessage(
                        "Your wardrobe is empty",
                        "Please add clothing items first."
                );

                return;
            }

            List<Outfit> outfits =
                    RecommendationEngine.generateOutfits(
                            wardrobe,
                            selectedOccasion,
                            selectedSeason
                    );

            if (outfits == null || outfits.isEmpty()) {

                showWardrobeMessage(
                        "More clothing needed",
                        "Add at least one Top and one Bottom, "
                                + "or a complete Dress / Traditional outfit."
                );

                return;
            }

            space(resultContainer, 16);

            resultContainer.addView(
                    heading("Your AI Generated Looks", 24)
            );

            space(resultContainer, 6);

            resultContainer.addView(
                    text(
                            outfits.size()
                                    + " personalized recommendations",
                            12, MUTED, false
                    )
            );

            for (int i = 0; i < outfits.size(); i++) {

                space(resultContainer, 12);

                resultContainer.addView(
                        outfitCard(outfits.get(i), i + 1)
                );
            }

            // NEW: AUTOMATICALLY OPEN BEST OUTFIT
            // ON THE VIRTUAL MANNEQUIN

            openVirtualTryOn(outfits.get(0));

            scrollToResults();

        } catch (Exception e) {

            Log.e(
                    "VestraAI",
                    "Generation failed",
                    e
            );

            showError(
                    "Generation Error",
                    e.getClass().getSimpleName()
                            + ": " + e.getMessage()
            );

        } finally {

            btnGenerate.setEnabled(true);

            btnGenerate.setText(
                    "✦ Generate My Outfit  →"
            );
        }
    }

    // =====================================
    // CONNECT AI TO VIRTUAL TRY-ON
    // =====================================

    private void openVirtualTryOn(Outfit outfit) {

        Intent intent = new Intent(
                StyleAIActivity.this,
                VirtualTryOnActivity.class
        );

        intent.putExtra("occasion", outfit.occasion);

        intent.putExtra("season", outfit.season);

        intent.putExtra("score", outfit.score);

        passClothing(intent, "top", outfit.top);

        passClothing(intent, "bottom", outfit.bottom);

        passClothing(intent, "shoes", outfit.shoes);

        passClothing(intent, "accessory", outfit.accessory);

        startActivity(intent);
    }

    // PASS ACTUAL CLOTHING DATA

    private void passClothing(
            Intent intent,
            String prefix,
            Clothing item) {

        intent.putExtra(
                prefix + "Name",
                item == null ? "Not selected" : item.name
        );

        intent.putExtra(
                prefix + "Color",
                item == null ? "" : item.color
        );

        intent.putExtra(
                prefix + "Category",
                item == null ? "" : item.category
        );

        intent.putExtra(
                prefix + "ImagePath",
                item == null ? "" : item.imagePath
        );

        intent.putExtra(
                prefix + "Id",
                item == null ? "" : item.id
        );

        intent.putExtra(
                prefix + "Present",
                item != null
        );
    }

    // =====================================
    // AI OUTFIT RESULT CARD
    // =====================================

    private LinearLayout outfitCard(
            Outfit outfit,
            int rank) {

        LinearLayout card = vertical();

        card.setPadding(
                dp(12), dp(12),
                dp(12), dp(12)
        );

        card.setBackground(
                bordered(WHITE, BEIGE, 18)
        );

        card.setElevation(dp(1));

        card.addView(
                text(
                        rank == 1
                                ? "✦ BEST MATCH"
                                : "RECOMMENDED LOOK",
                        10, TERRACOTTA, true
                )
        );

        space(card, 6);

        card.addView(
                heading(
                        "Look 0" + rank
                                + " — " + outfit.occasion,
                        21
                )
        );

        space(card, 7);

        card.addView(
                text(
                        outfit.score + "/100 Style Match",
                        14, SAGE, true
                )
        );

        space(card, 12);

        // VIEW THE OUTFIT ON MANNEQUIN

        TextView preview = button(
                "✦ View on Model  →",
                SAGE,
                WHITE
        );

        preview.setOnClickListener(
                v -> openVirtualTryOn(outfit)
        );

        card.addView(preview);

        space(card, 12);

        // ACTUAL WARDROBE IMAGES

        List<Clothing> items = outfit.getItems();

        for (int i = 0; i < items.size(); i += 2) {

            LinearLayout row = horizontal();

            row.addView(
                    clothingTile(items.get(i)),
                    weighted()
            );

            if (i + 1 < items.size()) {

                row.addView(
                        clothingTile(items.get(i + 1)),
                        weighted()
                );

            } else {

                row.addView(
                        new View(this),
                        weighted()
                );
            }

            card.addView(row);

            space(card, 8);
        }

        card.addView(
                text(
                        "Matched using color harmony, "
                                + "occasion, season and completeness.",
                        11, MUTED, false
                )
        );

        space(card, 10);

        TextView save = button(
                "♡ Save This Outfit",
                LIGHT_SAGE,
                SAGE
        );

        save.setOnClickListener(
                v -> showSaveDialog(outfit)
        );

        card.addView(save);

        return card;
    }

    // CLOTHING TILE

    private LinearLayout clothingTile(Clothing item) {

        LinearLayout tile = vertical();

        tile.setBackground(rounded(IVORY, 12));

        tile.setClipToOutline(true);

        ImageView image = new ImageView(this);

        image.setScaleType(
                ImageView.ScaleType.CENTER_CROP
        );

        loadImage(image, item.imagePath);

        tile.addView(
                image,
                new LinearLayout.LayoutParams(
                        -1, dp(100)
                )
        );

        TextView name = text(
                item.name, 12,
                CHARCOAL, true
        );

        name.setGravity(Gravity.CENTER);

        name.setMaxLines(2);

        name.setPadding(
                dp(5), dp(6),
                dp(5), dp(3)
        );

        tile.addView(name);

        TextView color = text(
                item.color, 11,
                MUTED, false
        );

        color.setGravity(Gravity.CENTER);

        color.setPadding(0, 0, 0, dp(7));

        tile.addView(color);

        return tile;
    }

    // =====================================
    // MANUAL OUTFIT BUILDER
    // =====================================

    private void buildManualScreen() {

        dynamicContent.addView(
                heading("Create your signature look", 22)
        );

        space(dynamicContent, 5);

        dynamicContent.addView(
                text(
                        "Mix and match your favorite pieces.",
                        12, MUTED, false
                )
        );

        space(dynamicContent, 12);

        LinearLayout firstRow = horizontal();

        firstRow.addView(
                manualCard(
                        "Top / Dress",
                        "Tops",
                        selectedTop
                ),
                weighted()
        );

        firstRow.addView(
                manualCard(
                        "Bottom",
                        "Bottoms",
                        selectedBottom
                ),
                weighted()
        );

        dynamicContent.addView(firstRow);

        space(dynamicContent, 10);

        LinearLayout secondRow = horizontal();

        secondRow.addView(
                manualCard(
                        "Shoes",
                        "Shoes",
                        selectedShoes
                ),
                weighted()
        );

        secondRow.addView(
                manualCard(
                        "Accessory",
                        "Accessories",
                        selectedAccessory
                ),
                weighted()
        );

        dynamicContent.addView(secondRow);

        space(dynamicContent, 12);

        TextView preferences = button(
                selectedOccasion
                        + " · "
                        + selectedSeason
                        + "  ›",
                LIGHT_SAGE,
                SAGE
        );

        preferences.setOnClickListener(
                v -> choosePreferences()
        );

        dynamicContent.addView(preferences);

        space(dynamicContent, 8);

        // MANUAL VIRTUAL PREVIEW

        TextView preview = button(
                "✦ Preview on Model",
                SAGE,
                WHITE
        );

        preview.setOnClickListener(v -> {

            Outfit outfit = createManualOutfit();

            if (outfit != null) {

                openVirtualTryOn(outfit);
            }
        });

        dynamicContent.addView(preview);

        space(dynamicContent, 8);

        TextView reset = button(
                "Reset Selection",
                BEIGE,
                CHARCOAL
        );

        reset.setOnClickListener(v -> {

            selectedTop = null;
            selectedBottom = null;
            selectedShoes = null;
            selectedAccessory = null;

            showMode();
        });

        dynamicContent.addView(reset);
    }

    private LinearLayout manualCard(
            String title,
            String category,
            Clothing selected) {

        LinearLayout card = vertical();

        card.setGravity(Gravity.CENTER);

        card.setMinimumHeight(dp(136));

        card.setPadding(
                dp(8), dp(10),
                dp(8), dp(10)
        );

        card.setBackground(
                bordered(
                        WHITE,
                        selected == null ? BEIGE : SAGE,
                        15
                )
        );

        if (selected == null) {

            TextView plus = text(
                    "+", 30, SAGE, false
            );

            plus.setGravity(Gravity.CENTER);

            plus.setBackground(rounded(BEIGE, 12));

            card.addView(
                    plus,
                    new LinearLayout.LayoutParams(
                            dp(52), dp(52)
                    )
            );

        } else {

            ImageView image = new ImageView(this);

            image.setScaleType(
                    ImageView.ScaleType.CENTER_CROP
            );

            loadImage(image, selected.imagePath);

            card.addView(
                    image,
                    new LinearLayout.LayoutParams(
                            -1, dp(80)
                    )
            );
        }

        space(card, 8);

        TextView label = text(
                title, 13, CHARCOAL, true
        );

        label.setGravity(Gravity.CENTER);

        card.addView(label);

        space(card, 4);

        TextView detail = text(
                selected == null
                        ? "Select item"
                        : selected.name,
                11, MUTED, false
        );

        detail.setGravity(Gravity.CENTER);

        card.addView(detail);

        card.setOnClickListener(
                v -> selectClothing(category)
        );

        return card;
    }

    // SELECT WARDROBE ITEMS

    private void selectClothing(String category) {

        List<Clothing> available = new ArrayList<>();

        for (Clothing item : wardrobe) {

            boolean matches =
                    category.equals(item.category);

            if ("Tops".equals(category)) {

                matches = matches || isOnePiece(item);
            }

            if (matches) {

                available.add(item);
            }
        }

        String[] names =
                new String[available.size() + 1];

        names[0] = "None / Remove selection";

        for (int i = 0; i < available.size(); i++) {

            names[i + 1] =
                    available.get(i).name
                            + " · "
                            + available.get(i).color;
        }

        new AlertDialog.Builder(this)

                .setTitle(
                        available.isEmpty()
                                ? "No matching items"
                                : "Choose " + category
                )

                .setItems(names, (dialog, which) -> {

                    Clothing item = which == 0
                            ? null
                            : available.get(which - 1);

                    switch (category) {

                        case "Tops":

                            selectedTop = item;

                            if (isOnePiece(item)) {

                                selectedBottom = null;
                            }

                            break;

                        case "Bottoms":

                            if (isOnePiece(selectedTop)
                                    && item != null) {

                                message(
                                        "This outfit does not need "
                                                + "a separate bottom."
                                );

                                return;
                            }

                            selectedBottom = item;

                            break;

                        case "Shoes":

                            selectedShoes = item;

                            break;

                        case "Accessories":

                            selectedAccessory = item;

                            break;
                    }

                    showMode();
                })

                .setNegativeButton("Cancel", null)

                .show();
    }

    private boolean isOnePiece(Clothing item) {

        return item != null && (
                "Dresses".equals(item.category)
                        || "Traditional".equals(item.category)
        );
    }

    private void choosePreferences() {

        new AlertDialog.Builder(this)

                .setTitle("Choose occasion")

                .setItems(occasions, (dialog, which) -> {

                    selectedOccasion = occasions[which];

                    new AlertDialog.Builder(this)

                            .setTitle("Choose season")

                            .setItems(seasons, (d, i) -> {

                                selectedSeason = seasons[i];

                                showMode();
                            })

                            .setNegativeButton(
                                    "Cancel",
                                    (d, w) -> showMode()
                            )

                            .show();
                })

                .setNegativeButton("Cancel", null)

                .show();
    }

    // CREATE MANUAL OUTFIT

    private Outfit createManualOutfit() {

        if (selectedTop == null) {

            showError(
                    "Incomplete Outfit",
                    "Please select a top or dress."
            );

            return null;
        }

        if (selectedBottom == null
                && !isOnePiece(selectedTop)) {

            showError(
                    "Incomplete Outfit",
                    "Please select a bottom."
            );

            return null;
        }

        Outfit outfit = new Outfit(
                selectedTop,
                selectedBottom,
                selectedShoes,
                selectedAccessory,
                0,
                selectedOccasion,
                selectedSeason
        );

        outfit.score =
                RecommendationEngine.calculateScore(outfit);

        return outfit;
    }

    private void saveManualOutfit() {

        Outfit outfit = createManualOutfit();

        if (outfit != null) {

            showSaveDialog(outfit);
        }
    }

    // =====================================
    // SAVE OUTFIT
    // =====================================

    private void showSaveDialog(Outfit outfit) {

        EditText input = new EditText(this);

        input.setSingleLine(true);

        input.setHint("Outfit name");

        input.setText(outfit.occasion + " Look");

        LinearLayout wrapper = vertical();

        wrapper.setPadding(
                dp(20), dp(8),
                dp(20), dp(8)
        );

        wrapper.addView(input);

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle("Save Your Outfit")

                        .setView(wrapper)

                        .setNegativeButton("Cancel", null)

                        .setPositiveButton("Save", null)

                        .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                String name = input.getText()
                        .toString().trim();

                if (name.isEmpty()) {

                    input.setError("Enter an outfit name");

                    return;
                }

                if (saveOutfit(outfit, name)) {

                    dialog.dismiss();
                }
            });
        });

        dialog.show();
    }

    private boolean saveOutfit(
            Outfit outfit,
            String name) {

        try {

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) {
                showError("Save Error", "Please sign in.");
                return false;
            }
            String uid = user.getUid();

            SharedPreferences preferences =
                    getSharedPreferences(
                            UserStorageManager.getOutfitsPrefName(uid),
                            MODE_PRIVATE
                    );

            JSONArray outfits = new JSONArray(
                    preferences.getString(
                            "savedOutfits", "[]"
                    )
            );

            JSONObject object = new JSONObject();

            object.put(
                    "id",
                    UUID.randomUUID().toString()
            );

            object.put("name", name);
            object.put("occasion", outfit.occasion);
            object.put("season", outfit.season);
            object.put("score", outfit.score);
            object.put("favorite", false);

            object.put(
                    "createdAt",
                    System.currentTimeMillis()
            );

            JSONArray ids = new JSONArray();

            for (Clothing item : outfit.getItems()) {

                ids.put(item.id);
            }

            object.put("clothingIds", ids);

            outfits.put(object);

            boolean saved = preferences.edit()

                    .putString(
                            "savedOutfits",
                            outfits.toString()
                    )

                    .commit();

            if (saved) {

                message("Outfit saved successfully!");

                OutfitSyncHelper.syncOutfitToFirestore(uid, object);

                return true;
            }

            showError(
                    "Save Error",
                    "Unable to save outfit."
            );

        } catch (Exception e) {

            showError(
                    "Save Error",
                    e.getMessage()
            );
        }

        return false;
    }

    // ERROR HANDLING

    private void showError(
            String title,
            String description) {

        new AlertDialog.Builder(this)

                .setTitle(title)

                .setMessage(description)

                .setPositiveButton("OK", null)

                .show();
    }

    private void showWardrobeMessage(
            String title,
            String description) {

        new AlertDialog.Builder(this)

                .setTitle(title)

                .setMessage(description)

                .setNegativeButton("Cancel", null)

                .setPositiveButton(
                        "Open Wardrobe",
                        (dialog, which) -> {

                            Intent result = new Intent();

                            result.putExtra(
                                    "openWardrobe", true
                            );

                            setResult(RESULT_OK, result);

                            finish();
                        }
                )

                .show();
    }

    private void scrollToResults() {

        styleScroll.post(() -> {

            Rect rect =
                    new Rect();

            resultContainer.getDrawingRect(rect);

            styleScroll.offsetDescendantRectToMyCoords(
                    resultContainer, rect
            );

            styleScroll.smoothScrollTo(
                    0, Math.max(0, rect.top)
            );
        });
    }

    // LOAD ACTUAL CLOTHING IMAGES

    private void loadImage(
            ImageView image,
            String path) {

        try {

            if (path == null || path.isEmpty()) {

                image.setImageResource(
                        android.R.drawable.ic_menu_gallery
                );

                return;
            }

            BitmapFactory.Options options =
                    new BitmapFactory.Options();

            options.inJustDecodeBounds = true;

            BitmapFactory.decodeFile(path, options);

            int sample = 1;

            while (options.outWidth / sample > 600
                    || options.outHeight / sample > 600) {

                sample *= 2;
            }

            options.inSampleSize = sample;

            options.inJustDecodeBounds = false;

            Bitmap bitmap =
                    BitmapFactory.decodeFile(
                            path, options
                    );

            if (bitmap != null) {

                image.setImageBitmap(bitmap);

            } else {

                image.setImageResource(
                        android.R.drawable.ic_menu_gallery
                );
            }

        } catch (Exception e) {

            image.setImageResource(
                    android.R.drawable.ic_menu_gallery
            );
        }
    }

    // REUSABLE DESIGN METHODS

    private TextView text(
            String value,
            float size,
            int color,
            boolean bold) {

        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        view.setTypeface(
                Typeface.create(
                        bold
                                ? "sans-serif-medium"
                                : "sans-serif",
                        Typeface.NORMAL
                )
        );

        return view;
    }

    private TextView heading(
            String value,
            float size) {

        TextView view = text(
                value, size, CHARCOAL, false
        );

        view.setTypeface(Typeface.SERIF);

        return view;
    }

    private TextView button(
            String value,
            int background,
            int foreground) {

        TextView view = text(
                value, 13, foreground, true
        );

        view.setGravity(Gravity.CENTER);

        view.setMinHeight(dp(48));

        view.setBackground(
                rounded(background, 12)
        );

        view.setPadding(
                dp(8), dp(8),
                dp(8), dp(8)
        );

        return view;
    }

    private LinearLayout vertical() {

        LinearLayout view = new LinearLayout(this);

        view.setOrientation(LinearLayout.VERTICAL);

        view.setLayoutParams(
                new LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        return view;
    }

    private LinearLayout horizontal() {

        LinearLayout view = new LinearLayout(this);

        view.setOrientation(LinearLayout.HORIZONTAL);

        view.setBaselineAligned(false);

        view.setLayoutParams(
                new LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        return view;
    }

    private GradientDrawable rounded(
            int color,
            int radius) {

        GradientDrawable shape =
                new GradientDrawable();

        shape.setColor(color);

        shape.setCornerRadius(dp(radius));

        return shape;
    }

    private GradientDrawable bordered(
            int color,
            int border,
            int radius) {

        GradientDrawable shape =
                rounded(color, radius);

        shape.setStroke(dp(1), border);

        return shape;
    }

    private LinearLayout.LayoutParams weighted() {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0, -2, 1
                );

        params.setMargins(
                dp(3), 0,
                dp(3), 0
        );

        return params;
    }

    private void space(
            LinearLayout parent,
            int height) {

        parent.addView(
                new View(this),
                new LinearLayout.LayoutParams(
                        1, dp(height)
                )
        );
    }

    private int dp(float value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    private void message(String value) {

        Toast.makeText(
                this, value, Toast.LENGTH_SHORT
        ).show();
    }

    private Clothing findClothing(String id) {

        if (id == null) return null;

        for (Clothing item : wardrobe) {

            if (id.equals(item.id)) {

                return item;
            }
        }

        return null;
    }

    // =====================================
    // SHAKE TO STYLE SENSOR LISTENER
    // =====================================

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private long lastShakeTime = 0;
    private float lastX = 0, lastY = 0, lastZ = 0;
    private boolean sensorInitialized = false;
    private int currentOutfitIndex = 0;

    @Override
    protected void onResume() {
        super.onResume();
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            if (!sensorInitialized) {
                lastX = x;
                lastY = y;
                lastZ = z;
                sensorInitialized = true;
            } else {
                float deltaX = Math.abs(lastX - x);
                float deltaY = Math.abs(lastY - y);
                float deltaZ = Math.abs(lastZ - z);

                if ((deltaX > 4.0f && deltaY > 4.0f) || (deltaX > 4.0f && deltaZ > 4.0f) || (deltaY > 4.0f && deltaZ > 4.0f)) {
                    long now = System.currentTimeMillis();
                    if (now - lastShakeTime > 2000) { // 2-second cooldown
                        lastShakeTime = now;
                        shakeToStyle();
                    }
                }
                lastX = x;
                lastY = y;
                lastZ = z;
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void shakeToStyle() {
        if (!manualMode) {
            if (!loadWardrobe()) return;
            if (wardrobe.isEmpty()) {
                showWardrobeMessage("Your wardrobe is empty", "Please add clothing items first.");
                return;
            }

            List<Outfit> outfits = RecommendationEngine.generateOutfits(
                    wardrobe, selectedOccasion, selectedSeason
            );

            if (outfits == null || outfits.isEmpty()) {
                showWardrobeMessage("More clothing needed", "Add at least one Top and one Bottom, or a complete Dress / Traditional outfit.");
                return;
            }

            try {
                Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (v != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE));
                    } else {
                        v.vibrate(60);
                    }
                }
            } catch (Exception ignored) {}

            if (outfits.size() > 1) {
                currentOutfitIndex = (currentOutfitIndex + 1) % outfits.size();
            } else {
                currentOutfitIndex = 0;
            }

            Outfit selectedOutfit = outfits.get(currentOutfitIndex);

            resultContainer.animate().alpha(0f).setDuration(150).withEndAction(() -> {
                resultContainer.removeAllViews();
                space(resultContainer, 16);
                resultContainer.addView(heading("✦ Shake to Style Match", 24));
                space(resultContainer, 6);
                resultContainer.addView(text("New look discovered for " + selectedOccasion, 12, MUTED, false));
                space(resultContainer, 12);
                resultContainer.addView(outfitCard(selectedOutfit, 1));
                scrollToResults();
                resultContainer.setAlpha(0f);
                resultContainer.animate().alpha(1f).setDuration(250).start();
            }).start();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        outState.putString(
                "occasion", selectedOccasion
        );

        outState.putString(
                "season", selectedSeason
        );

        outState.putBoolean(
                "manualMode", manualMode
        );

        if (selectedTop != null) {

            outState.putString(
                    "top", selectedTop.id
            );
        }

        if (selectedBottom != null) {

            outState.putString(
                    "bottom", selectedBottom.id
            );
        }

        if (selectedShoes != null) {

            outState.putString(
                    "shoes", selectedShoes.id
            );
        }

        if (selectedAccessory != null) {

            outState.putString(
                    "accessory", selectedAccessory.id
            );
        }

        super.onSaveInstanceState(outState);
    }
}
