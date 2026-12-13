package com.example.vestra;

import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.Surface;
import android.view.SurfaceView;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.filament.gltfio.MaterialProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.android.filament.Camera;
import com.google.android.filament.Engine;
import com.google.android.filament.EntityManager;
import com.google.android.filament.IndirectLight;
import com.google.android.filament.LightManager;
import com.google.android.filament.MaterialInstance;
import com.google.android.filament.RenderableManager;
import com.google.android.filament.Renderer;
import com.google.android.filament.Scene;
import com.google.android.filament.Skybox;
import com.google.android.filament.SwapChain;
import com.google.android.filament.Viewport;
import com.google.android.filament.android.UiHelper;
import com.google.android.filament.gltfio.AssetLoader;
import com.google.android.filament.gltfio.FilamentAsset;
import com.google.android.filament.gltfio.ResourceLoader;
import com.google.android.filament.gltfio.UbershaderProvider;
import com.google.android.filament.utils.Utils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;

public class Filament3DActivity extends AppCompatActivity {

    private static final String TAG = "Filament3D";

    private SurfaceView surfaceView;
    private UiHelper uiHelper;
    private Engine engine;
    private Renderer renderer;
    private Scene scene;
    private com.google.android.filament.View filamentView;
    private Camera camera;
    private int cameraEntity;
    private int lightEntity;
    private SwapChain swapChain;

    private Choreographer choreographer;
    private AssetLoader assetLoader;
    private ResourceLoader resourceLoader;
    private FilamentAsset filamentAsset;

    private float cameraDistance = 3.5f;
    private float cameraAngleX = 0f;
    private float cameraAngleY = 0f;
    private float previousX, previousY;
    private ScaleGestureDetector scaleDetector;

    // Active Category Selection ("top", "bottom", "shoes", "skin", "wardrobe")
    private String activeCategory = "top";

    // Current Active Colors (RGB array: [r, g, b])
    private float[] currentTopColor = new float[]{0.35f, 0.42f, 0.33f};       // Sage Green
    private float[] currentBottomColor = new float[]{0.20f, 0.22f, 0.25f};    // Charcoal
    private float[] currentShoesColor = new float[]{0.95f, 0.95f, 0.95f};     // White
    private float[] currentSkinColor = new float[]{1.0f, 1.0f, 1.0f};         // Default
    private float[] currentHairColor = new float[]{1.0f, 1.0f, 1.0f};         // Default

    private final int SAGE = Color.parseColor("#596B53");
    private final int BEIGE = Color.parseColor("#EAE3D9");
    private final int CHARCOAL = Color.parseColor("#343832");

    private TextView tabCategoryTop, tabCategoryBottom, tabCategoryShoes, tabCategorySkin, tabCategoryWardrobe;
    private TextView tvSectionTitle;
    private HorizontalScrollView scrollColors, scrollWardrobe;
    private LinearLayout colorRow, wardrobeRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_filament_3d);

        Utils.INSTANCE.init();

        surfaceView = findViewById(R.id.surfaceView);
        surfaceView.setZOrderMediaOverlay(false);

        tabCategoryTop = findViewById(R.id.tabCategoryTop);
        tabCategoryBottom = findViewById(R.id.tabCategoryBottom);
        tabCategoryShoes = findViewById(R.id.tabCategoryShoes);
        tabCategorySkin = findViewById(R.id.tabCategorySkin);
        tabCategoryWardrobe = findViewById(R.id.tabCategoryWardrobe);

        tvSectionTitle = findViewById(R.id.tvSectionTitle);
        scrollColors = findViewById(R.id.scrollColors);
        scrollWardrobe = findViewById(R.id.scrollWardrobe);
        colorRow = findViewById(R.id.colorRow);
        wardrobeRow = findViewById(R.id.wardrobeRow);

        // Initialize Filament Engine, Renderer, Scene, View, and Camera
        engine = Engine.create();
        renderer = engine.createRenderer();
        scene = engine.createScene();
        filamentView = engine.createView();

        cameraEntity = EntityManager.get().create();
        camera = engine.createCamera(cameraEntity);

        filamentView.setCamera(camera);
        filamentView.setScene(scene);

        uiHelper = new UiHelper();
        uiHelper.setRenderCallback(new SurfaceCallback());
        uiHelper.attachTo(surfaceView);

        setupLighting();
        loadAvatarModel();

        choreographer = Choreographer.getInstance();
        scaleDetector = new ScaleGestureDetector(this, new ScaleListener());

        surfaceView.setOnTouchListener((v, event) -> {
            scaleDetector.onTouchEvent(event);
            if (!scaleDetector.isInProgress()) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        previousX = event.getX();
                        previousY = event.getY();
                        v.performClick();
                        break;
                    case MotionEvent.ACTION_MOVE:
                        float deltaX = event.getX() - previousX;
                        float deltaY = event.getY() - previousY;
                        cameraAngleX -= deltaX * 0.5f;
                        cameraAngleY = Math.max(-80f, Math.min(80f, cameraAngleY + deltaY * 0.5f));
                        previousX = event.getX();
                        previousY = event.getY();
                        updateCameraTransform();
                        break;
                }
            }
            return true;
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnReset).setOnClickListener(v -> resetToDefaults());

        tabCategoryTop.setOnClickListener(v -> selectCategory("top"));
        tabCategoryBottom.setOnClickListener(v -> selectCategory("bottom"));
        tabCategoryShoes.setOnClickListener(v -> selectCategory("shoes"));
        tabCategorySkin.setOnClickListener(v -> selectCategory("skin"));
        tabCategoryWardrobe.setOnClickListener(v -> selectCategory("wardrobe"));

        selectCategory("top");
    }

    private void setupLighting() {
        try {
            Skybox skybox = new Skybox.Builder().color(0.97f, 0.96f, 0.93f, 1.0f).build(engine);
            scene.setSkybox(skybox);

            IndirectLight indirectLight = new IndirectLight.Builder()
                    .intensity(40000.0f)
                    .build(engine);
            scene.setIndirectLight(indirectLight);

            lightEntity = EntityManager.get().create();
            new LightManager.Builder(LightManager.Type.DIRECTIONAL)
                    .color(1.0f, 0.98f, 0.95f)
                    .intensity(140000.0f)
                    .direction(0.0f, -1.0f, -1.0f)
                    .build(engine, lightEntity);
            scene.addEntity(lightEntity);
        } catch (Exception e) {
            Log.e(TAG, "Failed to setup lighting", e);
        }
    }

    private void loadAvatarModel() {
        try {
            if (filamentAsset != null && assetLoader != null) {
                scene.removeEntities(filamentAsset.getEntities());
                assetLoader.destroyAsset(filamentAsset);
                filamentAsset = null;
            }

            AssetManager assets = getAssets();
            ReadableByteChannel channel = Channels.newChannel(assets.open("avatar.glb"));
            ByteBuffer buffer = ByteBuffer.allocateDirect(28 * 1024 * 1024);
            while (channel.read(buffer) != -1) ;
            buffer.flip();

            MaterialProvider materialProvider = new UbershaderProvider(engine);
            if (assetLoader == null) {
                assetLoader = new AssetLoader(engine, materialProvider, EntityManager.get());
            }
            if (resourceLoader == null) {
                resourceLoader = new ResourceLoader(engine);
            }

            filamentAsset = assetLoader.createAsset(buffer);
            if (filamentAsset != null) {
                resourceLoader.loadResources(filamentAsset);
                filamentAsset.releaseSourceData();
                scene.addEntities(filamentAsset.getEntities());
                updateCameraTransform();

                Log.d(TAG, "Successfully loaded avatar.glb with " + filamentAsset.getEntities().length + " entities.");

                // Re-apply active garment colors
                applyColorToGarment("top", currentTopColor[0], currentTopColor[1], currentTopColor[2]);
                applyColorToGarment("bottom", currentBottomColor[0], currentBottomColor[1], currentBottomColor[2]);
                applyColorToGarment("shoes", currentShoesColor[0], currentShoesColor[1], currentShoesColor[2]);
                applyColorToGarment("skin", currentSkinColor[0], currentSkinColor[1], currentSkinColor[2]);
                applyColorToGarment("hair", currentHairColor[0], currentHairColor[1], currentHairColor[2]);
            } else {
                Log.e(TAG, "assetLoader.createAsset returned NULL for avatar.glb");
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to load avatar.glb", e);
        }
    }

    private void updateCameraTransform() {
        double radX = Math.toRadians(cameraAngleX);
        double radY = Math.toRadians(cameraAngleY);

        double cx = cameraDistance * Math.sin(radX) * Math.cos(radY);
        double cy = cameraDistance * Math.sin(radY) + 1.0;
        double cz = cameraDistance * Math.cos(radX) * Math.cos(radY);

        camera.lookAt(
                cx, cy, cz,
                0.0, 1.0, 0.0,
                0.0, 1.0, 0.0
        );
    }

    private void applyColorToGarment(String category, float r, float g, float b) {
        if (filamentAsset == null || engine == null) return;
        try {
            RenderableManager rm = engine.getRenderableManager();
            int[] entities = filamentAsset.getEntities();
            if (entities != null) {
                for (int entity : entities) {
                    int instance = rm.getInstance(entity);
                    if (instance != 0) {
                        int primitiveCount = rm.getPrimitiveCount(instance);
                        for (int i = 0; i < primitiveCount; i++) {
                            MaterialInstance mi = rm.getMaterialInstanceAt(instance, i);
                            if (mi != null) {
                                String name = mi.getName() != null ? mi.getName().toLowerCase() : "";
                                boolean match = false;
                                switch (category.toLowerCase()) {
                                    case "top":
                                        match = name.equals("shirt_material") || name.contains("shirt") || name.contains("top");
                                        break;
                                    case "bottom":
                                        match = name.equals("trousers_material") || name.contains("trousers") || name.contains("pants");
                                        break;
                                    case "shoes":
                                        match = name.equals("shoes_material") || name.contains("shoes");
                                        break;
                                    case "skin":
                                        match = name.contains("body") || name.contains("skin");
                                        break;
                                    case "hair":
                                        match = name.contains("hair") || name.contains("short04");
                                        break;
                                }
                                if (match) {
                                    mi.setParameter("baseColorFactor", r, g, b, 1.0f);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to apply color to " + category, e);
        }
    }

    private void selectCategory(String cat) {
        activeCategory = cat;
        resetTabStyles();

        switch (cat) {
            case "top":
                tabCategoryTop.setBackgroundColor(SAGE);
                tabCategoryTop.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Top Shirt / Jacket Color");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("top");
                break;
            case "bottom":
                tabCategoryBottom.setBackgroundColor(SAGE);
                tabCategoryBottom.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Bottom Trousers / Pants Color");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("bottom");
                break;
            case "shoes":
                tabCategoryShoes.setBackgroundColor(SAGE);
                tabCategoryShoes.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Footwear & Accent Color");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("shoes");
                break;
            case "skin":
                tabCategorySkin.setBackgroundColor(SAGE);
                tabCategorySkin.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Mannequin Skin & Hair Style");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("skin");
                break;
            case "wardrobe":
                tabCategoryWardrobe.setBackgroundColor(SAGE);
                tabCategoryWardrobe.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Tap Wardrobe Item to Apply to 3D Mannequin");
                scrollColors.setVisibility(View.GONE);
                scrollWardrobe.setVisibility(View.VISIBLE);
                loadWardrobeItems();
                break;
        }
    }

    private void resetTabStyles() {
        TextView[] tabs = new TextView[]{tabCategoryTop, tabCategoryBottom, tabCategoryShoes, tabCategorySkin, tabCategoryWardrobe};
        for (TextView t : tabs) {
            t.setBackgroundColor(BEIGE);
            t.setTextColor(CHARCOAL);
        }
    }

    private void showColorsForCategory(String category) {
        colorRow.removeAllViews();
        int[] palette;

        if (category.equals("top") || category.equals("bottom")) {
            palette = new int[]{
                    Color.parseColor("#E53E3E"), // Red
                    Color.parseColor("#3182CE"), // Blue
                    Color.parseColor("#38A169"), // Green
                    Color.parseColor("#FFFFFF"), // White
                    Color.parseColor("#1A202C"), // Black
                    Color.parseColor("#ED64A6"), // Pink
                    Color.parseColor("#596B53"), // Sage Green
                    Color.parseColor("#B98268"), // Terracotta
                    Color.parseColor("#2B3E50"), // Navy Blue
                    Color.parseColor("#722F37"), // Wine Red
                    Color.parseColor("#C19A6B"), // Camel
                    Color.parseColor("#4A5568")  // Slate Grey
            };
        } else if (category.equals("shoes")) {
            palette = new int[]{
                    Color.parseColor("#FFFFFF"), // Pure White
                    Color.parseColor("#1A202C"), // Black
                    Color.parseColor("#5C4033"), // Leather Brown
                    Color.parseColor("#966F33"), // Cognac Tan
                    Color.parseColor("#2B3E50"), // Navy
                    Color.parseColor("#E53E3E")  // Red Accent
            };
        } else { // Skin & Hair
            palette = new int[]{
                    Color.parseColor("#F5E0D3"), // Warm Ivory Skin
                    Color.parseColor("#D8B296"), // Sunlit Beige Skin
                    Color.parseColor("#8C5B3E"), // Golden Bronze Skin
                    Color.parseColor("#4A2E1B"), // Deep Cocoa Skin
                    Color.parseColor("#1C1D21"), // Natural Black Hair
                    Color.parseColor("#4A3728"), // Espresso Hair
                    Color.parseColor("#B8860B")  // Golden Hair
            };
        }

        for (int c : palette) {
            View colorView = new View(this);
            int size = dp(42);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMargins(dp(6), 0, dp(6), 0);
            colorView.setLayoutParams(params);

            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(c);
            shape.setStroke(dp(2), Color.WHITE);
            colorView.setBackground(shape);

            colorView.setOnClickListener(v -> {
                float r = Color.red(c) / 255f;
                float g = Color.green(c) / 255f;
                float b = Color.blue(c) / 255f;

                if (category.equals("top")) {
                    currentTopColor = new float[]{r, g, b};
                    applyColorToGarment("top", r, g, b);
                    Toast.makeText(this, "Top color updated", Toast.LENGTH_SHORT).show();
                } else if (category.equals("bottom")) {
                    currentBottomColor = new float[]{r, g, b};
                    applyColorToGarment("bottom", r, g, b);
                    Toast.makeText(this, "Bottom color updated", Toast.LENGTH_SHORT).show();
                } else if (category.equals("shoes")) {
                    currentShoesColor = new float[]{r, g, b};
                    applyColorToGarment("shoes", r, g, b);
                    Toast.makeText(this, "Shoes color updated", Toast.LENGTH_SHORT).show();
                } else { // Skin / Hair
                    if (Color.red(c) > 150 || Color.green(c) > 100) {
                        currentSkinColor = new float[]{r, g, b};
                        applyColorToGarment("skin", r, g, b);
                    } else {
                        currentHairColor = new float[]{r, g, b};
                        applyColorToGarment("hair", r, g, b);
                    }
                }
            });

            colorRow.addView(colorView);
        }
    }

    private void loadWardrobeItems() {
        wardrobeRow.removeAllViews();
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            SharedPreferences prefs;
            if (user != null && user.getUid() != null) {
                prefs = getSharedPreferences(UserStorageManager.getWardrobePrefName(user.getUid()), MODE_PRIVATE);
            } else {
                prefs = getSharedPreferences("VestraWardrobe", MODE_PRIVATE);
            }

            String jsonStr = prefs.getString("clothingItems", "[]");
            JSONArray array = new JSONArray(jsonStr);

            if (array.length() == 0) {
                TextView empty = new TextView(this);
                empty.setText("No wardrobe items saved yet. Add clothing in Wardrobe tab!");
                empty.setTextColor(CHARCOAL);
                empty.setTextSize(12);
                empty.setPadding(dp(16), dp(12), dp(16), dp(12));
                wardrobeRow.addView(empty);
                return;
            }

            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                Clothing clothing = new Clothing(obj);

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setGravity(Gravity.CENTER);
                card.setPadding(dp(8), dp(8), dp(8), dp(8));
                card.setBackground(roundedDrawable(BEIGE, 12));

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(100), LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(dp(6), 0, dp(6), 0);
                card.setLayoutParams(params);

                ImageView iv = new ImageView(this);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                if (clothing.imagePath != null && new File(clothing.imagePath).exists()) {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = 4;
                    Bitmap bmp = BitmapFactory.decodeFile(clothing.imagePath, opts);
                    iv.setImageBitmap(bmp);
                } else {
                    iv.setImageResource(android.R.drawable.ic_menu_gallery);
                }
                card.addView(iv, new LinearLayout.LayoutParams(dp(84), dp(70)));

                TextView tvName = new TextView(this);
                tvName.setText(clothing.name);
                tvName.setTextSize(11);
                tvName.setTextColor(CHARCOAL);
                tvName.setGravity(Gravity.CENTER);
                tvName.setMaxLines(1);
                card.addView(tvName);

                TextView tvCat = new TextView(this);
                tvCat.setText(clothing.category);
                tvCat.setTextSize(10);
                tvCat.setTextColor(SAGE);
                tvCat.setGravity(Gravity.CENTER);
                card.addView(tvCat);

                card.setOnClickListener(v -> applyWardrobeItem(clothing));
                wardrobeRow.addView(card);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to load wardrobe items", e);
        }
    }

    private void applyWardrobeItem(Clothing clothing) {
        String colorStr = clothing.color;
        int parsedColor = SAGE;
        try {
            if (colorStr != null && !colorStr.isEmpty()) {
                if (colorStr.startsWith("#")) {
                    parsedColor = Color.parseColor(colorStr);
                } else {
                    parsedColor = parseColorName(colorStr);
                }
            }
        } catch (Exception ignored) {}

        float r = Color.red(parsedColor) / 255f;
        float g = Color.green(parsedColor) / 255f;
        float b = Color.blue(parsedColor) / 255f;

        String cat = clothing.category != null ? clothing.category.toLowerCase() : "";
        if (cat.contains("top") || cat.contains("dress") || cat.contains("traditional")) {
            currentTopColor = new float[]{r, g, b};
            applyColorToGarment("top", r, g, b);
            Toast.makeText(this, "Applied " + clothing.name + " to 3D Top", Toast.LENGTH_SHORT).show();
        } else if (cat.contains("bottom")) {
            currentBottomColor = new float[]{r, g, b};
            applyColorToGarment("bottom", r, g, b);
            Toast.makeText(this, "Applied " + clothing.name + " to 3D Bottom", Toast.LENGTH_SHORT).show();
        } else if (cat.contains("shoe")) {
            currentShoesColor = new float[]{r, g, b};
            applyColorToGarment("shoes", r, g, b);
            Toast.makeText(this, "Applied " + clothing.name + " to 3D Shoes", Toast.LENGTH_SHORT).show();
        } else {
            currentTopColor = new float[]{r, g, b};
            applyColorToGarment("top", r, g, b);
            Toast.makeText(this, "Applied " + clothing.name + " to 3D Outfit", Toast.LENGTH_SHORT).show();
        }
    }

    private int parseColorName(String name) {
        String n = name.toLowerCase();
        if (n.contains("red")) return Color.parseColor("#E53E3E");
        if (n.contains("blue")) return Color.parseColor("#3182CE");
        if (n.contains("green") || n.contains("sage")) return Color.parseColor("#596B53");
        if (n.contains("white") || n.contains("ivory")) return Color.parseColor("#FFFFFF");
        if (n.contains("black") || n.contains("dark") || n.contains("charcoal")) return Color.parseColor("#1A202C");
        if (n.contains("pink")) return Color.parseColor("#ED64A6");
        if (n.contains("terracotta") || n.contains("rust") || n.contains("orange")) return Color.parseColor("#B98268");
        if (n.contains("navy")) return Color.parseColor("#2B3E50");
        if (n.contains("camel") || n.contains("beige") || n.contains("tan")) return Color.parseColor("#C19A6B");
        if (n.contains("grey") || n.contains("gray")) return Color.parseColor("#4A5568");
        return SAGE;
    }

    private void resetToDefaults() {
        currentTopColor = new float[]{0.35f, 0.42f, 0.33f};       // Sage Green
        currentBottomColor = new float[]{0.20f, 0.22f, 0.25f};    // Charcoal
        currentShoesColor = new float[]{0.95f, 0.95f, 0.95f};     // White
        currentSkinColor = new float[]{0.85f, 0.72f, 0.62f};      // Beige
        currentHairColor = new float[]{0.15f, 0.12f, 0.10f};      // Dark Espresso

        applyColorToGarment("top", currentTopColor[0], currentTopColor[1], currentTopColor[2]);
        applyColorToGarment("bottom", currentBottomColor[0], currentBottomColor[1], currentBottomColor[2]);
        applyColorToGarment("shoes", currentShoesColor[0], currentShoesColor[1], currentShoesColor[2]);
        applyColorToGarment("skin", currentSkinColor[0], currentSkinColor[1], currentSkinColor[2]);
        applyColorToGarment("hair", currentHairColor[0], currentHairColor[1], currentHairColor[2]);

        selectCategory("top");
        Toast.makeText(this, "3D Dressing Room Reset", Toast.LENGTH_SHORT).show();
    }

    private GradientDrawable roundedDrawable(int color, int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(radiusDp));
        shape.setColor(color);
        return shape;
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            cameraDistance = Math.max(1.5f, Math.min(6.0f, cameraDistance / detector.getScaleFactor()));
            updateCameraTransform();
            return true;
        }
    }

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            choreographer.postFrameCallback(this);
            if (swapChain != null) {
                if (renderer.beginFrame(swapChain, frameTimeNanos)) {
                    renderer.render(filamentView);
                    renderer.endFrame();
                }
            }
        }
    };

    private class SurfaceCallback implements UiHelper.RendererCallback {
        @Override
        public void onNativeWindowChanged(Surface surface) {
            if (swapChain != null) {
                engine.destroySwapChain(swapChain);
                swapChain = null;
            }
            swapChain = engine.createSwapChain(surface);
        }

        @Override
        public void onDetachedFromSurface() {
            if (swapChain != null) {
                engine.destroySwapChain(swapChain);
                swapChain = null;
            }
        }

        @Override
        public void onResized(int width, int height) {
            filamentView.setViewport(new Viewport(0, 0, width, height));
            double aspect = (double) width / height;
            camera.setProjection(45.0, aspect, 0.1, 20.0, Camera.Fov.VERTICAL);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        choreographer.postFrameCallback(frameCallback);
    }

    @Override
    protected void onPause() {
        super.onPause();
        choreographer.removeFrameCallback(frameCallback);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        choreographer.removeFrameCallback(frameCallback);
        if (filamentAsset != null && assetLoader != null) {
            scene.removeEntities(filamentAsset.getEntities());
            assetLoader.destroyAsset(filamentAsset);
            assetLoader.destroy();
        }
        if (lightEntity != 0) {
            engine.destroyEntity(lightEntity);
            EntityManager.get().destroy(lightEntity);
        }
        engine.destroyRenderer(renderer);
        engine.destroyView(filamentView);
        engine.destroyScene(scene);
        engine.destroyCameraComponent(cameraEntity);
        EntityManager.get().destroy(cameraEntity);
        engine.destroy();
    }

    private int dp(float val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}
