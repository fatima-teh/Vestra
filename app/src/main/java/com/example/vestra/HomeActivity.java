package com.example.vestra;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Source;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class HomeActivity extends AppCompatActivity {

    // ORIGINAL VESTRA COLORS

    private final int IVORY = Color.parseColor("#F7F4EE");
    private final int BEIGE = Color.parseColor("#EAE3D9");
    private final int SAGE = Color.parseColor("#596B53");
    private final int LIGHT_SAGE = Color.parseColor("#E8EDE5");
    private final int CHARCOAL = Color.parseColor("#343832");
    private final int MUTED = Color.parseColor("#6E746B");
    private final int TERRACOTTA = Color.parseColor("#B98268");
    private final int WHITE = Color.WHITE;
    private final int BORDER = Color.parseColor("#D8D2C8");

    private LinearLayout contentContainer;
    private LinearLayout bottomNavigation;
    private LinearLayout wardrobeGrid;
    private LinearLayout categoryRow;

    private ScrollView mainScroll;
    private TextView itemCount;

    private int selectedTab = 0;

    private String selectedCategory = "All";
    private String searchQuery = "";

    private JSONArray clothingItems = new JSONArray();
    private JSONArray savedOutfits = new JSONArray();

    private final String[] navLabels = {
            "Home",
            "Wardrobe",
            "Style AI",
            "Collection",
            "Profile"
    };

    private final String[] navIcons = {
            "⌂", "▤", "✦", "♡", "◎"
    };

    private final String[] categories = {
            "All",
            "Tops",
            "Bottoms",
            "Dresses",
            "Outerwear",
            "Shoes",
            "Accessories",
            "Traditional"
    };

    // STYLE AI ACTIVITY RESULT

    private final ActivityResultLauncher<Intent> styleLauncher =
            registerForActivityResult(
                    new ActivityResultContracts
                            .StartActivityForResult(),
                    result -> {

                        loadData();

                        if (result.getResultCode() == RESULT_OK
                                && result.getData() != null
                                && result.getData().getBooleanExtra(
                                "openWardrobe", false)) {

                            showScreen(1);
                        } else {

                            showScreen(selectedTab);
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!checkAccount()) return;

        setContentView(R.layout.activity_home);

        contentContainer =
                findViewById(R.id.contentContainer);

        bottomNavigation =
                findViewById(R.id.bottomNavigation);

        mainScroll =
                findViewById(R.id.mainScroll);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.homeRoot),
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

        if (savedInstanceState != null) {

            selectedTab = savedInstanceState.getInt(
                    "selectedTab", 0
            );

            selectedCategory =
                    savedInstanceState.getString(
                            "category", "All"
                    );

            searchQuery =
                    savedInstanceState.getString(
                            "search", ""
                    );
        }

        if (selectedTab == 2) {

            selectedTab = 0;
        }

        loadData();

        showScreen(selectedTab);

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {

                    @Override
                    public void handleOnBackPressed() {

                        if (selectedTab != 0) {

                            showScreen(0);

                        } else {

                            finish();
                        }
                    }
                }
        );
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (isFinishing() || !checkAccount()) return;
        loadData();

        if (contentContainer != null) {

            showScreen(selectedTab);
        }
    }

    // ==========================================
    // LOAD WARDROBE AND SAVED OUTFITS
    // ==========================================

    private void loadData() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            clothingItems = new JSONArray();
            savedOutfits = new JSONArray();
            return;
        }
        String uid = user.getUid();
        UserStorageManager.ensureUserStorageAndMigrate(this, uid);

        clothingItems = readArray(
                UserStorageManager.getWardrobePrefName(uid),
                "clothingItems"
        );

        savedOutfits = readArray(
                UserStorageManager.getOutfitsPrefName(uid),
                "savedOutfits"
        );
    }

    private JSONArray readArray(
            String preferenceName,
            String key) {

        try {

            SharedPreferences preferences =
                    getSharedPreferences(
                            preferenceName,
                            MODE_PRIVATE
                    );

            return new JSONArray(
                    preferences.getString(key, "[]")
            );

        } catch (Exception e) {

            message("Unable to load saved data");

            return new JSONArray();
        }
    }

    // Explicit, non-destructive import and refresh for the original local owner.
    private boolean wardrobeSyncRunning = false;

    private void syncWardrobe() {
        if (wardrobeSyncRunning) { message("Cloud sync already running"); return; }
        if (!checkAccount()) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        CollectionReference ref = db.collection("users")
                .document(uid).collection("wardrobe");
        SharedPreferences prefs = getSharedPreferences(
                UserStorageManager.getWardrobePrefName(uid),
                MODE_PRIVATE
        );
        final String original = prefs.getString("clothingItems", "[]");
        final JSONArray local;
        try { local = new JSONArray(original); }
        catch (Exception e) { message("Unable to read local wardrobe"); return; }
        AlertDialog progress = new AlertDialog.Builder(this)
                .setTitle("Syncing wardrobe")
                .setMessage("Connecting to Firestore. Your local photos will be kept.")
                .setCancelable(false).create();
        progress.setButton(AlertDialog.BUTTON_NEGATIVE, "Close", (d, w) -> {});
        progress.show();
        wardrobeSyncRunning = true;
        ArrayList<Task<?>> writes = new ArrayList<>();
        for (int i = 0; i < local.length(); i++) {
            JSONObject item = local.optJSONObject(i);
            if (item == null) continue;
            String id = item.optString("id");
            if (id.isEmpty() || id.contains("/")) continue;
            Map<String, Object> data = new HashMap<>();
            for (String key : new String[]{"id", "name", "category", "color", "season", "occasion", "notes"}) {
                data.put(key, item.optString(key));
            }
            data.put("updatedAt", FieldValue.serverTimestamp());
            DocumentReference doc = ref.document(id);
            writes.add(db.runTransaction(transaction -> {
                if (!transaction.get(doc).exists()) transaction.set(doc, data);
                return null;
            }));
        }
        Tasks.whenAll(writes)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    return ref.get(Source.SERVER);
                }).addOnCompleteListener(task -> {
                    wardrobeSyncRunning = false;
                    if (isFinishing() || isDestroyed()) return;
                    boolean stillOpen = progress.isShowing();
                    progress.dismiss();
                    FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
                    if (!stillOpen || current == null || !uid.equals(current.getUid())) return;
                    if (!task.isSuccessful()) { message("Cloud sync failed. Local wardrobe kept."); return; }
                    if (!original.equals(prefs.getString("clothingItems", "[]"))) {
                        message("Wardrobe changed during sync. Please sync again."); return;
                    }
                    try {
                        LinkedHashMap<String, JSONObject> merged = new LinkedHashMap<>();
                        for (int i = 0; i < local.length(); i++) {
                            JSONObject item = local.optJSONObject(i);
                            if (item != null) merged.put(item.optString("id"), item);
                        }
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            JSONObject item = merged.get(doc.getId());
                            if (item == null) item = new JSONObject();
                            item.put("id", doc.getId());
                            for (String key : new String[]{"name", "category", "color", "season", "occasion", "notes"}) {
                                String value = doc.getString(key);
                                if (value != null) item.put(key, value);
                            }
                            if (!item.has("imagePath")) item.put("imagePath", "");
                            merged.put(doc.getId(), item);
                        }
                        JSONArray result = new JSONArray();
                        for (JSONObject item : merged.values()) result.put(item);
                        if (!prefs.edit().putString("clothingItems", result.toString()).commit()) {
                            message("Unable to save cloud wardrobe locally"); return;
                        }
                        OutfitSyncHelper.syncOutfits(HomeActivity.this, uid, (success, msg) -> {
                            loadData();
                            showScreen(selectedTab);
                            if (success) {
                                message("Wardrobe & Outfits synced with Firestore");
                            } else {
                                message("Wardrobe synced, but outfit sync failed: " + msg);
                            }
                        });
                    } catch (Exception e) {
                        Log.e("VestraFirestore", "Wardrobe import failed", e);
                        message("Unable to import cloud wardrobe. Local data kept.");
                    }
                });
    }

    private int getFavoriteCount() {

        int count = 0;

        for (int i = 0; i < savedOutfits.length(); i++) {

            JSONObject outfit =
                    savedOutfits.optJSONObject(i);

            if (outfit != null
                    && outfit.optBoolean("favorite", false)) {

                count++;
            }
        }

        return count;
    }

    // ==========================================
    // SCREEN NAVIGATION
    // ==========================================

    private void showScreen(int screen) {

        // Style AI opens as a separate Activity.

        if (screen == 2) {

            openStyleAI(false);

            return;
        }

        selectedTab = screen;

        contentContainer.removeAllViews();

        switch (screen) {

            case 0:

                buildDashboard();

                break;

            case 1:

                buildWardrobe();

                break;

            case 3:

                buildCollectionPreview();

                break;

            case 5:
                buildCalendarPlanner();
                break;

            case 4:

                buildProfile();

                break;

            default:

                selectedTab = 0;

                buildDashboard();
        }

        buildNavigation();

        mainScroll.post(() ->
                mainScroll.scrollTo(0, 0)
        );

        contentContainer.animate().cancel();

        contentContainer.setAlpha(0.75f);

        contentContainer.animate()
                .alpha(1f)
                .setDuration(180)
                .start();
    }

    // OPEN STYLE STUDIO

    private void openStyleAI(boolean manualMode) {

        Intent intent = new Intent(
                HomeActivity.this,
                StyleAIActivity.class
        );

        intent.putExtra(
                "manualMode",
                manualMode
        );

        styleLauncher.launch(intent);
    }

    // OPEN ADD / EDIT CLOTHING

    private void openAddClothing(String itemId) {

        selectedTab = 1;

        Intent intent = new Intent(
                HomeActivity.this,
                AddClothingActivity.class
        );

        if (itemId != null) {

            intent.putExtra("itemId", itemId);
        }

        startActivity(intent);
    }

    // ==========================================
    // COMPACT HOME DASHBOARD
    // ==========================================

    private void buildDashboard() {

        buildHeader();

        space(contentContainer, 14);

        contentContainer.addView(
                heading(
                        "Hello, Style Lover.",
                        27,
                        CHARCOAL
                )
        );

        TextView subtitle = heading(
                "What will you wear today?",
                18,
                SAGE
        );

        subtitle.setTypeface(
                Typeface.SERIF,
                Typeface.ITALIC
        );

        contentContainer.addView(subtitle);

        space(contentContainer, 16);

        buildHeroBanner();

        space(contentContainer, 14);

        buildStatistics();

        space(contentContainer, 16);

        buildQuickActions();

        space(contentContainer, 14);

        buildPlanner();
    }

    // PREMIUM HEADER

    private void buildHeader() {

        LinearLayout row = horizontal();

        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView logo = new ImageView(this);

        logo.setImageResource(
                R.drawable.ic_vestra_logo
        );

        logo.setContentDescription("Vestra logo");

        row.addView(
                logo,
                new LinearLayout.LayoutParams(
                        dp(34), dp(34)
                )
        );

        TextView brand = heading(
                "VESTRA", 25, CHARCOAL
        );

        brand.setLetterSpacing(0.14f);

        brand.setPadding(dp(8), 0, 0, 0);

        row.addView(
                brand,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        TextView profile = text(
                "V", 20, SAGE, true
        );

        profile.setGravity(Gravity.CENTER);

        profile.setBackground(
                ripple(LIGHT_SAGE, 22)
        );

        profile.setContentDescription("Open profile");

        profile.setOnClickListener(
                view -> showScreen(4)
        );

        row.addView(
                profile,
                new LinearLayout.LayoutParams(
                        dp(44), dp(44)
                )
        );

        contentContainer.addView(row);
    }

    // COMPACT STYLE AI BANNER

    private void buildHeroBanner() {

        LinearLayout card = horizontal();

        card.setBackground(
                rounded(BEIGE, 20)
        );

        card.setClipToOutline(true);

        LinearLayout details = vertical();

        details.setPadding(
                dp(14), dp(12),
                dp(10), dp(12)
        );

        details.addView(
                text(
                        "YOUR STYLE AI",
                        10,
                        SAGE,
                        true
                )
        );

        space(details, 7);

        details.addView(
                heading(
                        "Discover your\nnext look.",
                        22,
                        CHARCOAL
                )
        );

        space(details, 5);

        details.addView(
                text(
                        "Smart outfit ideas.",
                        12,
                        MUTED,
                        false
                )
        );

        space(details, 9);

        TextView styleButton = button(
                "Style Me  →",
                SAGE,
                WHITE
        );

        styleButton.setOnClickListener(
                view -> openStyleAI(false)
        );

        details.addView(styleButton);

        card.addView(
                details,
                new LinearLayout.LayoutParams(
                        0, -2, 1.3f
                )
        );

        ImageView image = new ImageView(this);

        image.setImageResource(
                R.drawable.onboarding_style
        );

        image.setScaleType(
                ImageView.ScaleType.CENTER_CROP
        );

        image.setContentDescription(
                "Fashion outfit inspiration"
        );

        card.addView(
                image,
                new LinearLayout.LayoutParams(
                        0, -1, 1
                )
        );

        contentContainer.addView(card);
    }

    // ACTUAL DASHBOARD STATISTICS

    private void buildStatistics() {

        LinearLayout titleRow = horizontal();

        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        titleRow.addView(
                heading(
                        "Your Wardrobe",
                        21,
                        CHARCOAL
                ),
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        TextView viewAll = text(
                "View all ›",
                12,
                SAGE,
                true
        );

        viewAll.setMinHeight(dp(44));

        viewAll.setGravity(Gravity.CENTER);

        viewAll.setOnClickListener(
                view -> showScreen(1)
        );

        titleRow.addView(viewAll);

        contentContainer.addView(titleRow);

        LinearLayout row = horizontal();

        row.addView(
                statCard(
                        "Clothes",
                        clothingItems.length(),
                        SAGE,
                        1
                ),
                weighted(0, 4)
        );

        row.addView(
                statCard(
                        "Outfits",
                        savedOutfits.length(),
                        SAGE,
                        3
                ),
                weighted(4, 4)
        );

        row.addView(
                statCard(
                        "Favorites",
                        getFavoriteCount(),
                        TERRACOTTA,
                        3
                ),
                weighted(4, 0)
        );

        contentContainer.addView(row);
    }

    private LinearLayout statCard(
            String title,
            int count,
            int accent,
            int destination) {

        LinearLayout card = vertical();

        card.setGravity(Gravity.CENTER);

        card.setMinimumHeight(dp(76));

        card.setPadding(
                dp(5), dp(8),
                dp(5), dp(8)
        );

        card.setBackground(
                ripple(WHITE, 14)
        );

        card.setElevation(dp(1));

        card.addView(
                heading(
                        String.valueOf(count),
                        28,
                        accent
                )
        );

        card.addView(
                text(title, 12, MUTED, false)
        );

        card.setOnClickListener(
                view -> showScreen(destination)
        );

        return card;
    }

    // QUICK ACTIONS

    private void buildQuickActions() {

        contentContainer.addView(
                heading(
                        "Quick Actions",
                        21,
                        CHARCOAL
                )
        );

        space(contentContainer, 10);

        LinearLayout row1 = horizontal();

        row1.addView(
                actionCard(
                        "+",
                        "Add Clothing",
                        LIGHT_SAGE,
                        () -> openAddClothing(null)
                ),
                weighted(0, 5)
        );

        row1.addView(
                actionCard(
                        "◇",
                        "Build Outfit",
                        BEIGE,
                        () -> openStyleAI(true)
                ),
                weighted(5, 0)
        );

        contentContainer.addView(row1);

        space(contentContainer, 9);

        LinearLayout row2 = horizontal();

        row2.addView(
                actionCard(
                        "✦",
                        "Style AI",
                        BEIGE,
                        () -> openStyleAI(false)
                ),
                weighted(0, 5)
        );

        row2.addView(
                actionCard(
                        "▦",
                        "Plan Outfit",
                        LIGHT_SAGE,
                        () -> showScreen(5)
                ),
                weighted(5, 0)
        );

        contentContainer.addView(row2);
    }

    private LinearLayout actionCard(
            String symbol,
            String title,
            int background,
            Runnable action) {

        LinearLayout card = horizontal();

        card.setGravity(Gravity.CENTER_VERTICAL);

        card.setMinimumHeight(dp(62));

        card.setPadding(
                dp(10), dp(10),
                dp(8), dp(10)
        );

        card.setBackground(
                ripple(background, 14)
        );

        TextView icon = text(
                symbol, 23, SAGE, false
        );

        icon.setGravity(Gravity.CENTER);

        icon.setBackground(
                rounded(WHITE, 10)
        );

        card.addView(
                icon,
                new LinearLayout.LayoutParams(
                        dp(34), dp(34)
                )
        );

        TextView label = text(
                title, 13, CHARCOAL, true
        );

        label.setPadding(dp(8), 0, 0, 0);

        card.addView(
                label,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        card.setOnClickListener(
                view -> action.run()
        );

        return card;
    }

    // UPCOMING OUTFIT CARD

    private void buildPlanner() {

        LinearLayout card = horizontal();

        card.setGravity(Gravity.CENTER_VERTICAL);

        card.setPadding(
                dp(12), dp(12),
                dp(12), dp(12)
        );

        card.setBackground(
                ripple(WHITE, 16)
        );

        TextView icon = text(
                "▦", 28, TERRACOTTA, false
        );

        card.addView(icon);

        LinearLayout details = vertical();

        details.setPadding(
                dp(12), 0, dp(6), 0
        );

        details.addView(
                text(
                        "Upcoming Outfit",
                        14,
                        CHARCOAL,
                        true
                )
        );

        space(details, 4);

        details.addView(
                text(
                        upcomingPlanText(),
                        12,
                        MUTED,
                        false
                )
        );

        card.addView(
                details,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        card.addView(
                text("›", 25, SAGE, false)
        );

        card.setOnClickListener(
                view -> showScreen(5)
        );

        contentContainer.addView(card);
    }

    // ==========================================
    // MY WARDROBE
    // ==========================================

    private void buildWardrobe() {

        LinearLayout header = horizontal();

        header.setGravity(Gravity.CENTER_VERTICAL);

        header.addView(
                heading(
                        "My Wardrobe",
                        28,
                        CHARCOAL
                ),
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        TextView add = text(
                "+", 28, WHITE, false
        );

        add.setGravity(Gravity.CENTER);

        add.setBackground(
                ripple(SAGE, 14)
        );

        add.setContentDescription("Add clothing");

        add.setOnClickListener(
                view -> openAddClothing(null)
        );

        header.addView(
                add,
                new LinearLayout.LayoutParams(
                        dp(46), dp(46)
                )
        );

        contentContainer.addView(header);

        space(contentContainer, 5);

        contentContainer.addView(
                text(
                        "Your clothes. Endless combinations.",
                        13,
                        MUTED,
                        false
                )
        );

        space(contentContainer, 14);

        TextView cloudSync = button("Sync Wardrobe with Cloud", LIGHT_SAGE, SAGE);
        cloudSync.setOnClickListener(v -> syncWardrobe());
        contentContainer.addView(cloudSync);
        space(contentContainer, 12);

        // SEARCH BAR

        LinearLayout searchBox = horizontal();

        searchBox.setGravity(Gravity.CENTER_VERTICAL);

        searchBox.setPadding(
                dp(12), 0, dp(12), 0
        );

        searchBox.setBackground(
                bordered(WHITE, 14)
        );

        ImageView searchIcon = new ImageView(this);

        searchIcon.setImageResource(
                android.R.drawable.ic_menu_search
        );

        searchIcon.setColorFilter(SAGE);

        searchBox.addView(
                searchIcon,
                new LinearLayout.LayoutParams(
                        dp(22), dp(22)
                )
        );

        EditText search = new EditText(this);

        search.setHint("Search your wardrobe...");

        search.setText(searchQuery);

        search.setTextSize(13);

        search.setTextColor(CHARCOAL);

        search.setHintTextColor(MUTED);

        search.setSingleLine(true);

        search.setBackgroundColor(
                Color.TRANSPARENT
        );

        search.setPadding(dp(8), 0, 0, 0);

        searchBox.addView(
                search,
                new LinearLayout.LayoutParams(
                        0, dp(48), 1
                )
        );

        contentContainer.addView(searchBox);

        space(contentContainer, 12);

        // HORIZONTAL CATEGORY FILTERS

        HorizontalScrollView categoryScroll =
                new HorizontalScrollView(this);

        categoryScroll.setHorizontalScrollBarEnabled(
                false
        );

        categoryRow = horizontal();

        categoryScroll.addView(
                categoryRow,
                new FrameLayout.LayoutParams(
                        -2, -2
                )
        );

        contentContainer.addView(categoryScroll);

        renderCategoryFilters();

        space(contentContainer, 14);

        // COLLECTION HEADING

        LinearLayout collectionHeader = horizontal();

        collectionHeader.setGravity(
                Gravity.CENTER_VERTICAL
        );

        collectionHeader.addView(
                heading(
                        "Your Collection",
                        21,
                        CHARCOAL
                ),
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        itemCount = text(
                "0 items",
                12,
                MUTED,
                false
        );

        collectionHeader.addView(itemCount);

        contentContainer.addView(collectionHeader);

        space(contentContainer, 10);

        wardrobeGrid = vertical();

        contentContainer.addView(wardrobeGrid);

        renderWardrobe();

        // LIVE SEARCH

        search.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        searchQuery = s.toString();

                        renderWardrobe();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        contentContainer.setFocusableInTouchMode(true);

        contentContainer.requestFocus();
    }

    // CATEGORY CHIPS

    private void renderCategoryFilters() {

        categoryRow.removeAllViews();

        for (String category : categories) {

            boolean active =
                    selectedCategory.equals(category);

            TextView chip = text(
                    category,
                    12,
                    active ? WHITE : CHARCOAL,
                    active
            );

            chip.setGravity(Gravity.CENTER);

            chip.setPadding(
                    dp(16), dp(8),
                    dp(16), dp(8)
            );

            chip.setMinHeight(dp(44));

            chip.setBackground(
                    ripple(
                            active ? SAGE : BEIGE,
                            22
                    )
            );

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            -2, -2
                    );

            params.setMargins(
                    0, 0, dp(7), 0
            );

            categoryRow.addView(chip, params);

            chip.setOnClickListener(view -> {

                selectedCategory = category;

                renderCategoryFilters();

                renderWardrobe();
            });
        }
    }

    // FILTER AND DISPLAY CLOTHING

    private void renderWardrobe() {

        wardrobeGrid.removeAllViews();

        ArrayList<JSONObject> filtered =
                new ArrayList<>();

        String query = searchQuery
                .trim()
                .toLowerCase(Locale.ROOT);

        for (int i = clothingItems.length() - 1;
             i >= 0; i--) {

            JSONObject item =
                    clothingItems.optJSONObject(i);

            if (item == null) continue;

            String category =
                    item.optString("category");

            String searchable = (
                    item.optString("name") + " " +
                            category + " " +
                            item.optString("color") + " " +
                            item.optString("season") + " " +
                            item.optString("occasion")
            ).toLowerCase(Locale.ROOT);

            boolean categoryMatch =
                    selectedCategory.equals("All")
                            || selectedCategory.equals(
                            category
                    );

            if (categoryMatch
                    && searchable.contains(query)) {

                filtered.add(item);
            }
        }

        itemCount.setText(
                filtered.size()
                        + (filtered.size() == 1
                        ? " item" : " items")
        );

        if (filtered.isEmpty()) {

            buildEmptyWardrobe();

            return;
        }

        for (int i = 0;
             i < filtered.size(); i += 2) {

            LinearLayout row = horizontal();

            row.addView(
                    clothingCard(filtered.get(i)),
                    weighted(0, 5)
            );

            if (i + 1 < filtered.size()) {

                row.addView(
                        clothingCard(
                                filtered.get(i + 1)
                        ),
                        weighted(5, 0)
                );

            } else {

                row.addView(
                        new View(this),
                        weighted(5, 0)
                );
            }

            wardrobeGrid.addView(row);

            space(wardrobeGrid, 12);
        }

        TextView add = button(
                "+ Add Clothing",
                SAGE,
                WHITE
        );

        add.setOnClickListener(
                view -> openAddClothing(null)
        );

        wardrobeGrid.addView(add);
    }

    // CLOTHING CARD

    private LinearLayout clothingCard(
            JSONObject item) {

        LinearLayout card = vertical();

        card.setBackground(
                rounded(WHITE, 16)
        );

        card.setClipToOutline(true);

        card.setElevation(dp(2));

        ImageView image = new ImageView(this);

        image.setBackgroundColor(BEIGE);

        String cat = item.optString("category", "");
        String nameStr = item.optString("name", "");

        boolean isLongGarment = (cat != null && (
                "Bottoms".equalsIgnoreCase(cat) ||
                "Skirts".equalsIgnoreCase(cat) ||
                "Dresses".equalsIgnoreCase(cat)
        )) || (nameStr != null && (
                nameStr.toLowerCase(Locale.ROOT).contains("skirt") ||
                nameStr.toLowerCase(Locale.ROOT).contains("pant") ||
                nameStr.toLowerCase(Locale.ROOT).contains("trouser") ||
                nameStr.toLowerCase(Locale.ROOT).contains("bottom") ||
                nameStr.toLowerCase(Locale.ROOT).contains("jean") ||
                nameStr.toLowerCase(Locale.ROOT).contains("dress") ||
                nameStr.toLowerCase(Locale.ROOT).contains("coat") ||
                nameStr.toLowerCase(Locale.ROOT).contains("suit") ||
                nameStr.toLowerCase(Locale.ROOT).contains("maxi") ||
                nameStr.toLowerCase(Locale.ROOT).contains("midi") ||
                nameStr.toLowerCase(Locale.ROOT).contains("gown")
        ));

        image.setScaleType(
                ImageView.ScaleType.FIT_CENTER
        );

        image.setAdjustViewBounds(true);

        loadImage(
                image,
                item.optString("imagePath")
        );

        image.setContentDescription(
                item.optString("name")
        );

        card.addView(
                image,
                new LinearLayout.LayoutParams(
                        -1, isLongGarment ? dp(135) : dp(115)
                )
        );

        image.setOnClickListener(
                view -> showClothingDetails(item)
        );

        LinearLayout details = vertical();

        details.setPadding(
                dp(10), dp(10),
                dp(10), dp(5)
        );

        TextView name = text(
                item.optString("name"),
                14,
                CHARCOAL,
                true
        );

        name.setMaxLines(1);

        name.setEllipsize(
                TextUtils.TruncateAt.END
        );

        name.setOnClickListener(
                view -> showClothingDetails(item)
        );

        details.addView(name);

        space(details, 5);

        details.addView(
                text(
                        item.optString("category")
                                + " · "
                                + item.optString("color"),
                        11,
                        MUTED,
                        false
                )
        );

        space(details, 5);

        details.addView(
                text(
                        item.optString("season"),
                        11,
                        SAGE,
                        true
                )
        );

        space(details, 8);

        View divider = new View(this);

        divider.setBackgroundColor(BEIGE);

        details.addView(
                divider,
                new LinearLayout.LayoutParams(
                        -1, dp(1)
                )
        );

        LinearLayout actions = horizontal();

        TextView edit = text(
                "✎ Edit",
                12,
                SAGE,
                true
        );

        edit.setGravity(Gravity.CENTER);

        edit.setMinHeight(dp(48));

        edit.setOnClickListener(
                view -> openAddClothing(
                        item.optString("id")
                )
        );

        actions.addView(
                edit,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        TextView delete = text(
                "Delete",
                12,
                Color.parseColor("#A65342"),
                true
        );

        delete.setGravity(Gravity.CENTER);

        delete.setMinHeight(dp(48));

        delete.setOnClickListener(
                view -> confirmDelete(item)
        );

        actions.addView(
                delete,
                new LinearLayout.LayoutParams(
                        0, -2, 1
                )
        );

        details.addView(actions);

        card.addView(details);

        return card;
    }

    // EMPTY WARDROBE

    private void buildEmptyWardrobe() {

        LinearLayout card = vertical();

        card.setGravity(Gravity.CENTER);

        card.setPadding(
                dp(18), dp(18),
                dp(18), dp(18)
        );

        card.setBackground(
                rounded(WHITE, 20)
        );

        boolean empty = clothingItems.length() == 0;

        if (empty) {

            ImageView image = new ImageView(this);

            image.setImageResource(
                    R.drawable.onboarding_wardrobe
            );

            image.setScaleType(
                    ImageView.ScaleType.CENTER_CROP
            );

            image.setBackground(
                    rounded(BEIGE, 16)
            );

            image.setClipToOutline(true);

            card.addView(
                    image,
                    new LinearLayout.LayoutParams(
                            -1, dp(150)
                    )
            );

            space(card, 14);
        }

        TextView title = heading(
                empty
                        ? "Your wardrobe starts here."
                        : "No matching clothes",
                22,
                CHARCOAL
        );

        title.setGravity(Gravity.CENTER);

        card.addView(title);

        space(card, 8);

        TextView description = text(
                empty
                        ? "Add your first clothing item and discover new outfit possibilities."
                        : "Try another category or search.",
                13,
                MUTED,
                false
        );

        description.setGravity(Gravity.CENTER);

        card.addView(description);

        space(card, 14);

        TextView action = button(
                empty
                        ? "+ Add First Clothing"
                        : "Clear Filters",
                SAGE,
                WHITE
        );

        action.setOnClickListener(view -> {

            if (empty) {

                openAddClothing(null);

            } else {

                selectedCategory = "All";

                searchQuery = "";

                showScreen(1);
            }
        });

        card.addView(action);

        wardrobeGrid.addView(card);
    }

    // CLOTHING DETAILS

    private void showClothingDetails(
            JSONObject item) {

        LinearLayout layout = vertical();

        layout.setPadding(
                dp(20), dp(12),
                dp(20), dp(12)
        );

        ImageView image = new ImageView(this);

        image.setScaleType(
                ImageView.ScaleType.FIT_CENTER
        );

        image.setAdjustViewBounds(true);

        image.setBackground(
                rounded(BEIGE, 16)
        );

        loadImage(
                image,
                item.optString("imagePath")
        );

        layout.addView(
                image,
                new LinearLayout.LayoutParams(
                        -1, dp(190)
                )
        );

        space(layout, 14);

        String details =
                "Category: " + item.optString("category")
                        + "\n\nColor: " + item.optString("color")
                        + "\n\nSeason: " + item.optString("season")
                        + "\n\nOccasion: " + item.optString("occasion");

        String notes = item.optString("notes");

        if (!notes.isEmpty()) {

            details += "\n\nNotes: " + notes;
        }

        layout.addView(
                text(
                        details,
                        14,
                        CHARCOAL,
                        false
                )
        );

        ScrollView scroll = new ScrollView(this);

        scroll.addView(layout);

        new AlertDialog.Builder(this)

                .setTitle(item.optString("name"))

                .setView(scroll)

                .setNegativeButton("Close", null)

                .setPositiveButton(
                        "Edit",
                        (dialog, which) ->
                                openAddClothing(
                                        item.optString("id")
                                )
                )

                .show();
    }

    // DELETE CONFIRMATION

    private void confirmDelete(
            JSONObject item) {

        // Protect outfits that use this clothing item.

        if (isUsedInOutfit(item.optString("id"))) {

            new AlertDialog.Builder(this)

                    .setTitle("Clothing used in an outfit")

                    .setMessage(
                            "This clothing item belongs to a saved outfit. "
                                    + "It cannot be deleted until that outfit is removed."
                    )

                    .setPositiveButton("OK", null)

                    .show();

            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Delete Clothing?")

                .setMessage(
                        "Remove \""
                                + item.optString("name")
                                + "\" from your wardrobe?"
                )

                .setNegativeButton("Cancel", null)

                .setPositiveButton(
                        "Delete",
                        (dialog, which) ->
                                deleteClothing(item)
                )

                .show();
    }

    private boolean isUsedInOutfit(String clothingId) {

        for (int i = 0; i < savedOutfits.length(); i++) {

            JSONObject outfit =
                    savedOutfits.optJSONObject(i);

            if (outfit == null) continue;

            JSONArray ids =
                    outfit.optJSONArray("clothingIds");

            if (ids == null) continue;

            for (int j = 0; j < ids.length(); j++) {

                if (clothingId.equals(
                        ids.optString(j))) {

                    return true;
                }
            }
        }

        return false;
    }

    // DELETE CLOTHING

    private void deleteClothing(
            JSONObject item) {

        if (!checkAccount()) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        String id = item.optString("id");
        if (id.isEmpty() || id.contains("/")) {
            message("Invalid clothing ID");
            return;
        }
        if (isUsedInOutfit(id)) {
            message("Remove the saved outfit before deleting this clothing.");
            return;
        }

        JSONArray updated = new JSONArray();

        for (int i = 0;
             i < clothingItems.length(); i++) {

            JSONObject current =
                    clothingItems.optJSONObject(i);

            if (current != null
                    && !current.optString("id")
                    .equals(id)) {

                updated.put(current);
            }
        }

        SharedPreferences preferences =
                getSharedPreferences(
                        UserStorageManager.getWardrobePrefName(uid),
                        MODE_PRIVATE
                );

        boolean saved = preferences.edit()

                .putString(
                        "clothingItems",
                        updated.toString()
                )

                .commit();

        if (saved) {

            String path =
                    item.optString("imagePath");

            if (!path.isEmpty()) {

                new File(path).delete();
            }

            clothingItems = updated;

            renderWardrobe();

            message("Clothing deleted locally. Syncing...");
            FirebaseFirestore.getInstance().collection("users")
                    .document(uid).collection("wardrobe").document(id)
                    .delete()
                    .addOnSuccessListener(unused -> {
                        if (!isFinishing()) message("Clothing deleted from Firestore");
                    })
                    .addOnFailureListener(error -> {
                        Log.e("VestraFirestore", "Clothing deletion sync failed", error);
                        if (!isFinishing()) message("Deleted locally, but cloud deletion failed.");
                    });

        } else {

            message("Unable to delete clothing");
        }
    }

    // ==========================================
    // COLLECTION PREVIEW WITH REAL OUTFITS
    // ==========================================

    // COLLECTION & FAVORITES
    private int collectionFilter = 0;

    private void buildCollectionPreview() {
        buildHeader();
        space(contentContainer, 18);
        contentContainer.addView(heading("My Collection", 28, CHARCOAL));
        space(contentContainer, 5);
        contentContainer.addView(text("Keep your favorite looks together.", 13, MUTED, false));
        space(contentContainer, 14);

        LinearLayout filters = horizontal();
        String[] labels = {"All (" + savedOutfits.length() + ")", "Favorites (" + getFavoriteCount() + ")", "Planned"};
        for (int i = 0; i < labels.length; i++) {
            final int filter = i;
            boolean active = collectionFilter == i;
            TextView chip = button(labels[i], active ? SAGE : BEIGE, active ? WHITE : CHARCOAL);
            chip.setTextSize(11);
            filters.addView(chip, weighted(i == 0 ? 0 : 3, i == 2 ? 0 : 3));
            chip.setOnClickListener(v -> { collectionFilter = filter; showScreen(3); });
        }
        contentContainer.addView(filters);
        space(contentContainer, 10);
        TextView calendarButton = button("Open Outfit Calendar", LIGHT_SAGE, SAGE);
        calendarButton.setOnClickListener(v -> showScreen(5));
        contentContainer.addView(calendarButton);
        space(contentContainer, 14);

        int shown = 0;
        for (int i = savedOutfits.length() - 1; i >= 0; i--) {
            JSONObject outfit = savedOutfits.optJSONObject(i);
            if (outfit == null) continue;
            if (collectionFilter == 1 && !outfit.optBoolean("favorite")) continue;
            if (collectionFilter == 2 && outfit.optString("plannedDate").isEmpty()) continue;
            contentContainer.addView(savedOutfitCard(outfit));
            space(contentContainer, 12);
            shown++;
        }
        if (shown == 0) {
            LinearLayout empty = vertical();
            empty.setPadding(dp(16), dp(20), dp(16), dp(20));
            empty.setBackground(bordered(WHITE, 18));
            String title = collectionFilter == 1 ? "No favorites yet" : collectionFilter == 2 ? "No planned outfits yet" : "Your style story starts here.";
            String subtitle = collectionFilter == 1 ? "Tap the heart on a saved outfit." : collectionFilter == 2 ? "Choose Plan on a saved outfit to select a date." : "Generate or create your first outfit and save it to your collection.";
            empty.addView(heading(title, 22, CHARCOAL));
            space(empty, 8);
            empty.addView(text(subtitle, 13, MUTED, false));
            contentContainer.addView(empty);
        }
        space(contentContainer, 14);
        TextView discover = button("✦ Discover More Looks", SAGE, WHITE);
        discover.setOnClickListener(v -> openStyleAI(false));
        contentContainer.addView(discover);
    }

    private LinearLayout savedOutfitCard(JSONObject outfit) {
        LinearLayout card = vertical();
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(bordered(WHITE, 16));
        LinearLayout header = horizontal();
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout details = vertical();
        details.addView(heading(outfit.optString("name", "Saved Outfit"), 22, CHARCOAL));
        space(details, 5);
        details.addView(text(outfit.optString("occasion") + " · " + outfit.optString("season"), 12, MUTED, false));
        header.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        boolean favorite = outfit.optBoolean("favorite", false);
        TextView heart = text(favorite ? "♥" : "♡", 28, favorite ? TERRACOTTA : SAGE, false);
        heart.setGravity(Gravity.CENTER);
        heart.setBackground(ripple(BEIGE, 14));
        heart.setContentDescription(favorite ? "Remove from favorites" : "Add to favorites");
        header.addView(heart, new LinearLayout.LayoutParams(dp(48), dp(48)));
        heart.setOnClickListener(v -> updateOutfit(outfit, "favorite", !favorite, favorite ? "Removed from favorites" : "Added to favorites"));
        card.addView(header);
        space(card, 10);
        addOutfitImages(card, outfit, 94);
        space(card, 10);
        card.addView(text(outfit.optInt("score") + "/100 Style Match", 13, SAGE, true));
        String date = outfit.optString("plannedDate");
        if (!date.isEmpty()) {
            space(card, 6);
            card.addView(text("Planned · " + date, 12, TERRACOTTA, true));
        }
        space(card, 10);
        LinearLayout actions = horizontal();
        TextView view = button("Details", BEIGE, CHARCOAL);
        TextView plan = button(date.isEmpty() ? "Plan" : "Reschedule", LIGHT_SAGE, SAGE);
        TextView delete = button("Delete", BEIGE, Color.parseColor("#A65342"));
        actions.addView(view, weighted(0, 3));
        actions.addView(plan, weighted(3, 3));
        actions.addView(delete, weighted(3, 0));
        view.setOnClickListener(v -> showOutfitDetails(outfit));
        plan.setOnClickListener(v -> chooseOutfitDate(outfit));
        delete.setOnClickListener(v -> confirmDeleteOutfit(outfit));
        card.addView(actions);
        return card;
    }

    private void addOutfitImages(LinearLayout parent, JSONObject outfit, int height) {
        JSONArray ids = outfit.optJSONArray("clothingIds");
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = horizontal();
        scroll.addView(row, new FrameLayout.LayoutParams(-2, -2));
        if (ids != null) {
            for (int i = 0; i < ids.length(); i++) {
                JSONObject item = findClothing(ids.optString(i));
                if (item == null) continue;
                LinearLayout tile = vertical();
                tile.setPadding(dp(4), 0, dp(4), 0);
                ImageView image = new ImageView(this);
                image.setBackground(rounded(BEIGE, 10));
                image.setClipToOutline(true);
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                image.setAdjustViewBounds(true);
                loadImage(image, item.optString("imagePath"));
                image.setContentDescription(item.optString("name"));
                tile.addView(image, new LinearLayout.LayoutParams(-1, dp(height)));
                space(tile, 4);
                TextView name = text(item.optString("name"), 11, CHARCOAL, true);
                name.setGravity(Gravity.CENTER);
                name.setMaxLines(2);
                name.setEllipsize(TextUtils.TruncateAt.END);
                tile.addView(name);
                row.addView(tile, new LinearLayout.LayoutParams(dp(84), -2));
            }
        }
        if (row.getChildCount() == 0) parent.addView(text("No clothing images available.", 12, MUTED, false));
        else parent.addView(scroll);
    }

    private void showOutfitDetails(JSONObject outfit) {
        LinearLayout body = vertical();
        body.setPadding(dp(18), dp(12), dp(18), dp(12));
        addOutfitImages(body, outfit, 116);
        space(body, 12);
        body.addView(text("Occasion: " + outfit.optString("occasion") + "\nSeason: " + outfit.optString("season") + "\nStyle match: " + outfit.optInt("score") + "/100", 14, CHARCOAL, false));
        JSONArray ids = outfit.optJSONArray("clothingIds");
        if (ids != null) for (int i = 0; i < ids.length(); i++) {
            JSONObject item = findClothing(ids.optString(i));
            if (item == null) continue;
            space(body, 8);
            body.addView(text(item.optString("name") + " · " + item.optString("color") + " · " + item.optString("category"), 13, MUTED, false));
        }
        String date = outfit.optString("plannedDate");
        if (!date.isEmpty()) {
            space(body, 10);
            body.addView(text("Planned for: " + date, 13, SAGE, true));
            TextView remove = button("Remove planned date", BEIGE, CHARCOAL);
            body.addView(remove);
            remove.setOnClickListener(v -> {
                // Dialog is closed before the collection is refreshed.
                updateOutfit(outfit, "plannedDate", "", "Plan removed");
            });
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(outfit.optString("name", "Saved Outfit"))
                .setView(scroll).setPositiveButton("Close", null).create();
        // Dismiss the details dialog when removing the date.
        if (!date.isEmpty()) body.getChildAt(body.getChildCount() - 1).setOnClickListener(v -> {
            dialog.dismiss();
            updateOutfit(outfit, "plannedDate", "", "Plan removed");
        });
        dialog.show();
    }

    private void chooseOutfitDate(JSONObject outfit) {
        Calendar now = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    String date = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day);
                    if (selectedTab == 5) { plannerDate = date; plannerYear = year; plannerMonth = month; }
                    updateOutfit(outfit, "plannedDate", date, "Outfit planned for " + date);
                }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH));
        now.set(Calendar.HOUR_OF_DAY, 0);
        now.set(Calendar.MINUTE, 0);
        now.set(Calendar.SECOND, 0);
        now.set(Calendar.MILLISECOND, 0);
        picker.getDatePicker().setMinDate(now.getTimeInMillis());
        picker.show();
    }

    private void updateOutfit(JSONObject outfit, String key, Object value, String success) {
        String id = outfit.optString("id");
        if (id.isEmpty()) { message("Outfit ID missing"); return; }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        try {
            JSONArray current = readArray(UserStorageManager.getOutfitsPrefName(uid), "savedOutfits");
            for (int i = 0; i < current.length(); i++) {
                JSONObject item = current.optJSONObject(i);
                if (item != null && id.equals(item.optString("id"))) {
                    item.put(key, value);
                    if (persistOutfits(current)) {
                        message(success);
                        OutfitSyncHelper.updateOutfitInFirestore(uid, id, key, value);
                    }
                    return;
                }
            }
            message("Outfit not found");
        } catch (Exception e) { message("Unable to update outfit"); }
    }

    private void confirmDeleteOutfit(JSONObject outfit) {
        new AlertDialog.Builder(this).setTitle("Delete Outfit?")
                .setMessage("Remove this saved look and its planned date? Your wardrobe clothes will remain.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    String id = outfit.optString("id");
                    if (id.isEmpty()) { message("Outfit ID missing"); return; }
                    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                    if (user == null) return;
                    String uid = user.getUid();
                    JSONArray current = readArray(UserStorageManager.getOutfitsPrefName(uid), "savedOutfits");
                    JSONArray updated = new JSONArray();
                    boolean found = false;
                    for (int i = 0; i < current.length(); i++) {
                        JSONObject item = current.optJSONObject(i);
                        if (item != null && id.equals(item.optString("id"))) found = true;
                        else if (item != null) updated.put(item);
                    }
                    if (found && persistOutfits(updated)) {
                        message("Outfit deleted");
                        OutfitSyncHelper.deleteOutfitFromFirestore(this, uid, id);
                    } else if (!found) message("Outfit not found");
                }).show();
    }

    private boolean persistOutfits(JSONArray updated) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return false;
        String uid = user.getUid();
        boolean saved = getSharedPreferences(UserStorageManager.getOutfitsPrefName(uid), MODE_PRIVATE).edit()
                .putString("savedOutfits", updated.toString()).commit();
        if (saved) {
            loadData();
            showScreen(selectedTab == 5 ? 5 : 3);
        } else message("Unable to save changes");
        return saved;
    }


    // SMART OUTFIT CALENDAR — reuses existing plannedDate records.
    private String plannerDate = todayDate();
    private int plannerYear = Calendar.getInstance().get(Calendar.YEAR);
    private int plannerMonth = Calendar.getInstance().get(Calendar.MONTH);

    private String todayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private String dateKey(int year, int month, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day);
    }

    private int plansOn(String date) {
        int count = 0;
        for (int i = 0; i < savedOutfits.length(); i++) {
            JSONObject outfit = savedOutfits.optJSONObject(i);
            if (outfit != null && date.equals(outfit.optString("plannedDate"))) count++;
        }
        return count;
    }

    private String upcomingPlanText() {
        JSONObject next = null;
        String today = todayDate();
        for (int i = 0; i < savedOutfits.length(); i++) {
            JSONObject outfit = savedOutfits.optJSONObject(i);
            if (outfit == null) continue;
            String date = outfit.optString("plannedDate");
            if (date.compareTo(today) < 0) continue;
            if (next == null || date.compareTo(next.optString("plannedDate")) < 0) next = outfit;
        }
        return next == null ? "No upcoming outfits planned." : next.optString("name", "Saved Outfit") + " · " + next.optString("plannedDate");
    }

    private void changePlannerMonth(int delta) {
        Calendar month = Calendar.getInstance();
        month.clear();
        month.set(plannerYear, plannerMonth, 1);
        month.add(Calendar.MONTH, delta);
        plannerYear = month.get(Calendar.YEAR);
        plannerMonth = month.get(Calendar.MONTH);
        plannerDate = dateKey(plannerYear, plannerMonth, 1);
        showScreen(5);
    }

    private void buildCalendarPlanner() {
        buildHeader();
        space(contentContainer, 14);
        contentContainer.addView(heading("Outfit Planner", 28, CHARCOAL));
        space(contentContainer, 5);
        contentContainer.addView(text("Plan your looks, one day at a time.", 13, MUTED, false));
        space(contentContainer, 12);
        LinearLayout calendarCard = vertical();
        calendarCard.setPadding(dp(10), dp(10), dp(10), dp(10));
        calendarCard.setBackground(bordered(WHITE, 18));
        Calendar month = Calendar.getInstance();
        month.clear();
        month.set(plannerYear, plannerMonth, 1);
        LinearLayout controls = horizontal();
        controls.setGravity(Gravity.CENTER_VERTICAL);
        TextView prev = button("‹", BEIGE, SAGE);
        TextView next = button("›", BEIGE, SAGE);
        prev.setContentDescription("Previous month");
        next.setContentDescription("Next month");
        controls.addView(prev, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView title = heading(new SimpleDateFormat("MMMM yyyy", Locale.US).format(month.getTime()), 20, CHARCOAL);
        title.setGravity(Gravity.CENTER);
        controls.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        controls.addView(next, new LinearLayout.LayoutParams(dp(44), dp(44)));
        prev.setOnClickListener(v -> changePlannerMonth(-1));
        next.setOnClickListener(v -> changePlannerMonth(1));
        calendarCard.addView(controls);
        space(calendarCard, 8);
        LinearLayout weekdays = horizontal();
        for (String day : new String[]{"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"}) {
            TextView label = text(day, 11, MUTED, true);
            label.setGravity(Gravity.CENTER);
            weekdays.addView(label, new LinearLayout.LayoutParams(0, dp(28), 1));
        }
        calendarCard.addView(weekdays);
        int offset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int days = month.getActualMaximum(Calendar.DAY_OF_MONTH);
        int cells = ((offset + days + 6) / 7) * 7;
        for (int i = 0; i < cells; i += 7) {
            LinearLayout row = horizontal();
            for (int j = 0; j < 7; j++) {
                int day = i + j - offset + 1;
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(44), 1);
                params.setMargins(dp(1), dp(1), dp(1), dp(1));
                if (day < 1 || day > days) { row.addView(new View(this), params); continue; }
                String date = dateKey(plannerYear, plannerMonth, day);
                boolean active = date.equals(plannerDate);
                int count = plansOn(date);
                TextView cell = text(day + (count > 0 ? "\n•" : ""), 13, active ? WHITE : CHARCOAL, active || count > 0);
                cell.setGravity(Gravity.CENTER);
                cell.setBackground(ripple(active ? SAGE : count > 0 ? LIGHT_SAGE : date.equals(todayDate()) ? BEIGE : WHITE, 9));
                cell.setContentDescription(date + ", " + count + " planned outfits");
                cell.setOnClickListener(v -> { plannerDate = date; showScreen(5); });
                row.addView(cell, params);
            }
            calendarCard.addView(row);
        }
        space(calendarCard, 6);
        calendarCard.addView(text("• Planned outfit", 11, SAGE, true));
        contentContainer.addView(calendarCard);
        space(contentContainer, 14);
        contentContainer.addView(heading(plannerDate, 22, CHARCOAL));
        space(contentContainer, 6);
        TextView add = button("+ Plan a Saved Outfit", SAGE, WHITE);
        add.setOnClickListener(v -> pickOutfitForDay());
        contentContainer.addView(add);
        space(contentContainer, 12);
        if (plansOn(plannerDate) == 0) contentContainer.addView(text("No outfits planned for this date.", 13, MUTED, false));
        for (int i = 0; i < savedOutfits.length(); i++) {
            JSONObject outfit = savedOutfits.optJSONObject(i);
            if (outfit == null || !plannerDate.equals(outfit.optString("plannedDate"))) continue;
            LinearLayout card = vertical();
            card.setPadding(dp(12), dp(12), dp(12), dp(12));
            card.setBackground(bordered(WHITE, 16));
            card.addView(heading(outfit.optString("name", "Saved Outfit"), 20, CHARCOAL));
            space(card, 6);
            addOutfitImages(card, outfit, 85);
            space(card, 8);
            card.addView(text(outfit.optInt("score") + "/100 Style Match", 12, SAGE, true));
            LinearLayout actions = horizontal();
            TextView details = button("Details", BEIGE, CHARCOAL);
            TextView move = button("Reschedule", LIGHT_SAGE, SAGE);
            TextView cancel = button("Cancel plan", BEIGE, Color.parseColor("#A65342"));
            details.setOnClickListener(v -> showOutfitDetails(outfit));
            move.setOnClickListener(v -> chooseOutfitDate(outfit));
            cancel.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Cancel outfit plan?")
                    .setMessage("The saved outfit will stay in your collection.").setNegativeButton("Keep", null)
                    .setPositiveButton("Cancel plan", (d, w) -> updateOutfit(outfit, "plannedDate", "", "Plan removed")).show());
            actions.addView(details, weighted(0, 2));
            actions.addView(move, weighted(2, 2));
            actions.addView(cancel, weighted(2, 0));
            space(card, 8);
            card.addView(actions);
            contentContainer.addView(card);
            space(contentContainer, 10);
        }
        space(contentContainer, 10);
        TextView back = button("Back to Collection", BEIGE, CHARCOAL);
        back.setOnClickListener(v -> showScreen(3));
        contentContainer.addView(back);
    }

    private void pickOutfitForDay() {
        if (plannerDate.compareTo(todayDate()) < 0) { message("Choose today or a future date"); return; }
        ArrayList<JSONObject> options = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        for (int i = 0; i < savedOutfits.length(); i++) {
            JSONObject outfit = savedOutfits.optJSONObject(i);
            if (outfit == null) continue;
            options.add(outfit);
            String date = outfit.optString("plannedDate");
            labels.add(outfit.optString("name", "Saved Outfit") + (date.isEmpty() ? "" : " · " + date));
        }
        if (options.isEmpty()) { message("Save an outfit first"); return; }
        new AlertDialog.Builder(this).setTitle("Choose outfit for " + plannerDate)
                .setItems(labels.toArray(new String[0]), (dialog, index) -> {
                    JSONObject outfit = options.get(index);
                    String oldDate = outfit.optString("plannedDate");
                    String date = plannerDate;
                    if (!oldDate.isEmpty() && !oldDate.equals(date)) {
                        new AlertDialog.Builder(this).setTitle("Reschedule outfit?")
                                .setMessage("Move this outfit from " + oldDate + " to " + date + "?")
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Move", (d, w) -> updateOutfit(outfit, "plannedDate", date, "Outfit planned"))
                                .show();
                    } else updateOutfit(outfit, "plannedDate", date, "Outfit planned");
                }).setNegativeButton("Cancel", null).show();
    }

    private JSONObject findClothing(String id) {

        for (int i = 0; i < clothingItems.length(); i++) {

            JSONObject item =
                    clothingItems.optJSONObject(i);

            if (item != null
                    && item.optString("id").equals(id)) {

                return item;
            }
        }

        return null;
    }

    // ==========================================
    // FIXED BOTTOM NAVIGATION
    // ==========================================

    private void buildNavigation() {

        bottomNavigation.removeAllViews();

        for (int i = 0; i < navLabels.length; i++) {

            final int destination = i;

            boolean active = selectedTab == i || (selectedTab == 5 && i == 3);

            LinearLayout tab = vertical();

            tab.setGravity(Gravity.CENTER);

            tab.setBackground(
                    ripple(
                            active ? LIGHT_SAGE : WHITE,
                            12
                    )
            );

            TextView icon = text(
                    navIcons[i],
                    24,
                    active ? SAGE : MUTED,
                    false
            );

            icon.setGravity(Gravity.CENTER);

            tab.addView(icon);

            space(tab, 3);

            TextView label = text(
                    navLabels[i],
                    10,
                    active ? SAGE : MUTED,
                    active
            );

            label.setGravity(Gravity.CENTER);

            tab.addView(label);

            tab.setSelected(active);

            tab.setContentDescription(navLabels[i]);

            tab.setOnClickListener(view -> {

                if (destination == 2) {

                    openStyleAI(false);

                } else {

                    showScreen(destination);
                }
            });

            bottomNavigation.addView(
                    tab,
                    new LinearLayout.LayoutParams(
                            0, -1, 1
                    )
            );
        }
    }

    // PROFILE PREVIEW

    // Keep legacy local data attached to the first authenticated account
    // until account-specific database storage is implemented.
    private boolean checkAccount() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            returnToLogin();
            return false;
        }
        UserStorageManager.ensureUserStorageAndMigrate(this, user.getUid());
        return true;
    }

    private void returnToLogin() {
        getSharedPreferences("VestraAuthPrefs", MODE_PRIVATE).edit().putBoolean("keep_logged_in", false).apply();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Sign out of Vestra?")
                .setMessage("Your saved wardrobe and outfits will remain on this device.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log Out", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    returnToLogin();
                }).show();
    }

    private void buildProfile() {
        buildHeader();
        space(contentContainer, 16);
        contentContainer.addView(heading("My Profile", 28, CHARCOAL));
        space(contentContainer, 5);
        contentContainer.addView(text("Make Vestra uniquely yours.", 13, MUTED, false));
        space(contentContainer, 14);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { returnToLogin(); return; }
        LinearLayout profile = vertical();
        profile.setBackground(bordered(WHITE, 18));
        profile.setPadding(dp(16), dp(16), dp(16), dp(16));
        String firebaseName = user.getDisplayName();
        final String name = firebaseName == null || firebaseName.trim().isEmpty()
                ? "Style Lover" : firebaseName.trim();
        TextView avatar = heading(name.isEmpty() ? "V" : name.substring(0, 1).toUpperCase(Locale.ROOT), 30, SAGE);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(rounded(LIGHT_SAGE, 32));
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(64), dp(64));
        avatarParams.gravity = Gravity.CENTER_HORIZONTAL;
        profile.addView(avatar, avatarParams);
        space(profile, 8);
        TextView profileName = heading(name, 24, CHARCOAL);
        profileName.setGravity(Gravity.CENTER);
        profile.addView(profileName);
        TextView caption = text(user.getEmail() == null ? "Your personal style space" : user.getEmail(), 12, MUTED, false);
        caption.setGravity(Gravity.CENTER);
        profile.addView(caption);
        space(profile, 12);
        TextView edit = button("Edit Profile", BEIGE, SAGE);
        edit.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setSingleLine(true);
            input.setHint("Display name");
            input.setText(name);
            AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Edit display name")
                    .setView(input).setNegativeButton("Cancel", null).setPositiveButton("Save", null).create();
            dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w -> {
                String value = input.getText().toString().trim();
                if (value.isEmpty() || value.length() > 40) { input.setError("Enter 1–40 characters"); return; }
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                user.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(value).build())
                        .addOnCompleteListener(task -> {
                            if (isFinishing() || isDestroyed()) return;
                            if (!dialog.isShowing()) return;
                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            if (task.isSuccessful()) {
                                dialog.dismiss();
                                message("Profile updated");
                                if (selectedTab == 4) showScreen(4);
                            } else {
                                message("Unable to save profile. Please try again.");
                            }
                        });
            }));
            dialog.show();
        });
        profile.addView(edit);
        contentContainer.addView(profile);
        space(contentContainer, 16);
        contentContainer.addView(heading("Wardrobe Analytics", 22, CHARCOAL));
        space(contentContainer, 10);
        LinearLayout stats = horizontal();
        stats.addView(statCard("Clothes", clothingItems.length(), SAGE, 1), weighted(0, 4));
        stats.addView(statCard("Outfits", savedOutfits.length(), SAGE, 3), weighted(4, 4));
        stats.addView(statCard("Favorites", getFavoriteCount(), TERRACOTTA, 3), weighted(4, 0));
        contentContainer.addView(stats);
        space(contentContainer, 12);
        LinearLayout breakdown = vertical();
        breakdown.setBackground(bordered(WHITE, 16));
        breakdown.setPadding(dp(14), dp(14), dp(14), dp(14));
        breakdown.addView(heading("Clothing by category", 19, CHARCOAL));
        for (String category : categories) {
            if (category.equals("All")) continue;
            int count = 0;
            for (int i = 0; i < clothingItems.length(); i++) {
                JSONObject item = clothingItems.optJSONObject(i);
                if (item != null && category.equals(item.optString("category"))) count++;
            }
            space(breakdown, 10);
            LinearLayout row = horizontal();
            row.addView(text(category, 13, CHARCOAL, false), new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(text(String.valueOf(count), 13, SAGE, true));
            breakdown.addView(row);
            space(breakdown, 5);
            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(Math.max(1, clothingItems.length()));
            bar.setProgress(count);
            bar.setProgressTintList(ColorStateList.valueOf(SAGE));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(BEIGE));
            breakdown.addView(bar, new LinearLayout.LayoutParams(-1, dp(7)));
        }
        contentContainer.addView(breakdown);
        space(contentContainer, 12);
        int planned = 0;
        for (int i = 0; i < savedOutfits.length(); i++) {
            JSONObject outfit = savedOutfits.optJSONObject(i);
            if (outfit != null && !outfit.optString("plannedDate").isEmpty()) planned++;
        }
        contentContainer.addView(statCard("Scheduled outfits", planned, SAGE, 5));
        space(contentContainer, 14);
        TextView info = button("About Vestra", BEIGE, CHARCOAL);
        info.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("VESTRA")
                .setMessage("Smart Personal Wardrobe & Outfit Recommendation App\n\nOrganize your clothing, discover coordinated looks and plan outfits. Account authentication and display name use Firebase. Wardrobe and outfit data are currently stored locally on this device.")
                .setPositiveButton("Close", null).show());
        contentContainer.addView(info);
        space(contentContainer, 10);
        TextView logout = button("Log Out", BEIGE, Color.parseColor("#A65342"));
        logout.setOnClickListener(v -> confirmLogout());
        contentContainer.addView(logout);
    }

    private void buildPreview(
            String title,
            String subtitle,
            int resource,
            String description) {

        buildHeader();

        space(contentContainer, 18);

        contentContainer.addView(
                heading(title, 28, CHARCOAL)
        );

        space(contentContainer, 8);

        contentContainer.addView(
                text(subtitle, 13, MUTED, false)
        );

        space(contentContainer, 16);

        ImageView image = new ImageView(this);

        image.setImageResource(resource);

        image.setScaleType(
                ImageView.ScaleType.CENTER_CROP
        );

        image.setBackground(
                rounded(BEIGE, 20)
        );

        image.setClipToOutline(true);

        contentContainer.addView(
                image,
                new LinearLayout.LayoutParams(
                        -1, dp(180)
                )
        );

        space(contentContainer, 16);

        contentContainer.addView(
                text(description, 14, MUTED, false)
        );

        space(contentContainer, 16);

        TextView back = button(
                "Back to Home",
                SAGE,
                WHITE
        );

        back.setOnClickListener(
                view -> showScreen(0)
        );

        contentContainer.addView(back);
    }

    // ==========================================
    // OPTIMIZED IMAGE LOADING
    // ==========================================

    private void loadImage(
            ImageView image,
            String path) {

        if (path == null
                || path.isEmpty()
                || !new File(path).exists()) {

            image.setImageResource(
                    android.R.drawable.ic_menu_gallery
            );

            return;
        }

        BitmapFactory.Options options =
                new BitmapFactory.Options();

        options.inJustDecodeBounds = true;

        BitmapFactory.decodeFile(path, options);

        int sampleSize = 1;

        while (options.outWidth / sampleSize > 600
                || options.outHeight / sampleSize > 600) {

            sampleSize *= 2;
        }

        options.inSampleSize = sampleSize;

        options.inJustDecodeBounds = false;

        Bitmap bitmap = BitmapFactory.decodeFile(
                path,
                options
        );

        if (bitmap != null) {

            image.setImageBitmap(bitmap);

        } else {

            image.setImageResource(
                    android.R.drawable.ic_menu_gallery
            );
        }
    }

    // ==========================================
    // REUSABLE DESIGN COMPONENTS
    // ==========================================

    private TextView text(
            String value,
            float size,
            int color,
            boolean bold) {

        TextView view = new TextView(this);

        view.setText(value);

        view.setTextSize(size);

        view.setTextColor(color);

        view.setIncludeFontPadding(false);

        view.setLineSpacing(dp(2), 1f);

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
            float size,
            int color) {

        TextView view = text(
                value, size, color, false
        );

        view.setTypeface(Typeface.SERIF);

        return view;
    }

    private TextView button(
            String title,
            int background,
            int textColor) {

        TextView view = text(
                title, 13, textColor, true
        );

        view.setGravity(Gravity.CENTER);

        view.setMinHeight(dp(48));

        view.setPadding(
                dp(10), dp(8),
                dp(10), dp(8)
        );

        view.setBackground(
                ripple(background, 13)
        );

        view.setLayoutParams(
                new LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        return view;
    }

    private LinearLayout vertical() {

        LinearLayout layout =
                new LinearLayout(this);

        layout.setOrientation(
                LinearLayout.VERTICAL
        );

        layout.setLayoutParams(
                new LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        return layout;
    }

    private LinearLayout horizontal() {

        LinearLayout layout =
                new LinearLayout(this);

        layout.setOrientation(
                LinearLayout.HORIZONTAL
        );

        layout.setBaselineAligned(false);

        layout.setLayoutParams(
                new LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        return layout;
    }

    private GradientDrawable rounded(
            int background,
            int radius) {

        GradientDrawable shape =
                new GradientDrawable();

        shape.setColor(background);

        shape.setCornerRadius(dp(radius));

        return shape;
    }

    private GradientDrawable bordered(
            int background,
            int radius) {

        GradientDrawable shape =
                rounded(background, radius);

        shape.setStroke(
                dp(1), BORDER
        );

        return shape;
    }

    private RippleDrawable ripple(
            int background,
            int radius) {

        return new RippleDrawable(
                ColorStateList.valueOf(0x22596B53),
                rounded(background, radius),
                rounded(WHITE, radius)
        );
    }

    private LinearLayout.LayoutParams weighted(
            int left,
            int right) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0, -2, 1
                );

        params.setMargins(
                dp(left), 0, dp(right), 0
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
                this,
                value,
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onSaveInstanceState(
            Bundle outState) {

        outState.putInt(
                "selectedTab", selectedTab
        );

        outState.putString(
                "category", selectedCategory
        );

        outState.putString(
                "search", searchQuery
        );

        super.onSaveInstanceState(outState);
    }
}

