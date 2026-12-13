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

import com.google.android.filament.Box;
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
import com.google.android.filament.gltfio.Animator;
import com.google.android.filament.gltfio.AssetLoader;
import com.google.android.filament.gltfio.FilamentAsset;
import com.google.android.filament.gltfio.MaterialProvider;
import com.google.android.filament.gltfio.ResourceLoader;
import com.google.android.filament.gltfio.UbershaderProvider;
import com.google.android.filament.utils.Utils;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.util.Locale;

public class SmartDressingRoomActivity extends AppCompatActivity {

    private static final String TAG = "SmartDressingRoom";

    private SurfaceView surfaceView;
    private UiHelper uiHelper;
    private Engine engine;
    private Renderer renderer;
    private Scene scene;
    private com.google.android.filament.View filamentView;
    private Camera camera;
    private int cameraEntity;

    private int keyLightEntity = 0;
    private int fillLightEntity = 0;
    private IndirectLight indirectLight = null;
    private Skybox skybox = null;
    private SwapChain swapChain = null;

    private Choreographer choreographer;
    private AssetLoader assetLoader;
    private ResourceLoader resourceLoader;
    private FilamentAsset filamentAsset;

    private float[] modelCenter = new float[]{0f, 1f, 0f};
    private float modelRadius = 1f;
    private float cameraDistance = 3.5f;
    private float minCameraDistance = 0.5f;
    private float maxCameraDistance = 10.0f;
    private float cameraAngleX = 0f;
    private float cameraAngleY = 0f;
    private float previousX, previousY;
    private ScaleGestureDetector scaleDetector;

    private int viewWidth = 1080;
    private int viewHeight = 1920;

    private String activeCategory = "top";

    private float[] currentTopColor = new float[]{0.35f, 0.42f, 0.33f};
    private float[] currentBottomColor = new float[]{0.20f, 0.22f, 0.25f};
    private float[] currentShoesColor = new float[]{0.95f, 0.95f, 0.95f};
    private float[] currentSkinColor = new float[]{0.85f, 0.72f, 0.62f};
    private float[] currentHairColor = new float[]{0.15f, 0.12f, 0.10f};

    private final int SAGE = Color.parseColor("#596B53");
    private final int BEIGE = Color.parseColor("#EAE3D9");
    private final int CHARCOAL = Color.parseColor("#343832");

    private TextView tabCategoryTop, tabCategoryBottom, tabCategoryShoes, tabCategorySkin, tabCategoryHair, tabCategoryWardrobe;
    private TextView tabMaleAvatar, tabFemaleAvatar;
    private boolean isFemale = false;
    private TextView tvSectionTitle;
    private HorizontalScrollView scrollColors, scrollWardrobe;
    private LinearLayout colorRow, wardrobeRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_smart_dressing_room);

        Utils.INSTANCE.init();

        surfaceView = findViewById(R.id.surfaceView);
        surfaceView.setZOrderMediaOverlay(false);

        tabCategoryTop = findViewById(R.id.tabCategoryTop);
        tabCategoryBottom = findViewById(R.id.tabCategoryBottom);
        tabCategoryShoes = findViewById(R.id.tabCategoryShoes);
        tabCategorySkin = findViewById(R.id.tabCategorySkin);
        tabCategoryHair = findViewById(R.id.tabCategoryHair);
        tabCategoryWardrobe = findViewById(R.id.tabCategoryWardrobe);
        tabMaleAvatar = findViewById(R.id.tabMaleAvatar);
        tabFemaleAvatar = findViewById(R.id.tabFemaleAvatar);

        tabMaleAvatar.setOnClickListener(v -> {
            if (isFemale) {
                isFemale = false;
                loadAvatarModel();
                updateAvatarSelectionUI();
                selectCategory(activeCategory);
            }
        });

        tabFemaleAvatar.setOnClickListener(v -> {
            if (!isFemale) {
                isFemale = true;
                loadAvatarModel();
                updateAvatarSelectionUI();
                selectCategory(activeCategory);
            }
        });

        updateAvatarSelectionUI();

        tvSectionTitle = findViewById(R.id.tvSectionTitle);
        scrollColors = findViewById(R.id.scrollColors);
        scrollWardrobe = findViewById(R.id.scrollWardrobe);
        colorRow = findViewById(R.id.colorRow);
        wardrobeRow = findViewById(R.id.wardrobeRow);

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
        tabCategoryHair.setOnClickListener(v -> selectCategory("hair"));
        tabCategoryWardrobe.setOnClickListener(v -> selectCategory("wardrobe"));

        selectCategory("top");
    }

    private void setupLighting() {
        try {
            skybox = new Skybox.Builder().color(0.96f, 0.95f, 0.93f, 1.0f).build(engine);
            scene.setSkybox(skybox);

            float[] sh = new float[]{
                    0.85f, 0.85f, 0.85f,
                    0.0f, 0.0f, 0.0f,
                    0.0f, 0.0f, 0.0f,
                    0.0f, 0.0f, 0.0f,
                    0.0f, 0.0f, 0.0f,
                    0.0f, 0.0f, 0.0f,
                    0.0f, 0.0f, 0.0f,
                    0.0f, 0.0f, 0.0f,
                    0.0f, 0.0f, 0.0f
            };
            indirectLight = new IndirectLight.Builder()
                    .radiance(3, sh)
                    .intensity(40000.0f)
                    .build(engine);
            scene.setIndirectLight(indirectLight);

            keyLightEntity = EntityManager.get().create();
            new LightManager.Builder(LightManager.Type.DIRECTIONAL)
                    .color(1.0f, 0.98f, 0.95f)
                    .intensity(120000.0f)
                    .direction(0.2f, -0.8f, -1.0f)
                    .build(engine, keyLightEntity);
            scene.addEntity(keyLightEntity);

            fillLightEntity = EntityManager.get().create();
            new LightManager.Builder(LightManager.Type.DIRECTIONAL)
                    .color(0.95f, 0.96f, 1.0f)
                    .intensity(60000.0f)
                    .direction(-0.4f, 0.2f, -1.0f)
                    .build(engine, fillLightEntity);
            scene.addEntity(fillLightEntity);

            Log.d(TAG, "Filament lighting setup complete (Skybox, SH IndirectLight, Key & Fill Directional Lights).");
        } catch (Exception e) {
            Log.e(TAG, "Failed to setup lighting", e);
        }
    }

    private void loadAvatarModel() {
        String assetName = isFemale ? "female_avatar.glb" : "avatar.glb";
        try {
            if (filamentAsset != null && assetLoader != null) {
                scene.removeEntities(filamentAsset.getEntities());
                assetLoader.destroyAsset(filamentAsset);
                filamentAsset = null;
            }

            Log.d(TAG, "Opening asset " + assetName + "...");
            AssetManager assets = getAssets();
            InputStream is = assets.open(assetName);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[32768];
            int readBytes;
            while ((readBytes = is.read(buf)) != -1) {
                baos.write(buf, 0, readBytes);
            }
            is.close();
            byte[] bytes = baos.toByteArray();

            ByteBuffer buffer = ByteBuffer.allocateDirect(bytes.length);
            buffer.order(ByteOrder.LITTLE_ENDIAN);
            buffer.put(bytes);
            buffer.flip();

            if (buffer.remaining() < 12) {
                Log.e(TAG, "Invalid GLB file size: " + buffer.remaining());
                return;
            }

            int magic = buffer.getInt(0);
            int length = buffer.getInt(8);
            if (magic != 0x46546C67) {
                Log.e(TAG, "Invalid GLB magic header: 0x" + Integer.toHexString(magic));
                return;
            }
            Log.d(TAG, "GLB header verified for " + assetName + ". Total size: " + length + " bytes.");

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

                int[] entities = filamentAsset.getEntities();
                scene.addEntities(entities);

                int renderableCount = filamentAsset.getRenderableEntities().length;
                Log.d(TAG, "Successfully loaded " + assetName + " with " + entities.length + " total entities and " + renderableCount + " renderable entities.");

                try {
                    Animator animator = filamentAsset.getInstance().getAnimator();
                    if (animator != null) {
                        if (animator.getAnimationCount() > 0) {
                            animator.applyAnimation(0, 0.0f);
                        }
                        animator.updateBoneMatrices();
                        Log.d(TAG, "Skeletal bone matrices updated (Animations count: " + animator.getAnimationCount() + ")");
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Skeletal animator update skipped: " + e.getMessage());
                }

                Box box = filamentAsset.getBoundingBox();
                float[] center = box.getCenter();
                float[] halfExtent = box.getHalfExtent();

                float minX = center[0] - halfExtent[0];
                float maxX = center[0] + halfExtent[0];
                float minY = center[1] - halfExtent[1];
                float maxY = center[1] + halfExtent[1];
                float minZ = center[2] - halfExtent[2];
                float maxZ = center[2] + halfExtent[2];

                Log.d(TAG, String.format("Avatar Bounding Box Center: [%.3f, %.3f, %.3f], HalfExtent: [%.3f, %.3f, %.3f]",
                        center[0], center[1], center[2], halfExtent[0], halfExtent[1], halfExtent[2]));
                Log.d(TAG, String.format("Avatar Bounds Min: [%.3f, %.3f, %.3f], Max: [%.3f, %.3f, %.3f]",
                        minX, minY, minZ, maxX, maxY, maxZ));

                modelCenter[0] = center[0];
                modelCenter[1] = center[1];
                modelCenter[2] = center[2];

                float maxExtent = Math.max(halfExtent[0], Math.max(halfExtent[1], halfExtent[2]));
                if (maxExtent > 0.01f) {
                    modelRadius = maxExtent;
                    cameraDistance = maxExtent * 2.5f;
                    minCameraDistance = maxExtent * 0.5f;
                    maxCameraDistance = maxExtent * 6.0f;
                }

                logMaterialNames();
                updateCameraTransform();
            } else {
                Log.e(TAG, "assetLoader.createAsset returned NULL for " + assetName);
                if (isFemale) {
                    isFemale = false;
                    Toast.makeText(this, "Female avatar failed to load, falling back to male avatar.", Toast.LENGTH_LONG).show();
                    updateAvatarSelectionUI();
                    loadAvatarModel();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to load " + assetName, e);
            if (isFemale) {
                isFemale = false;
                Toast.makeText(this, "Female avatar error, falling back to male avatar.", Toast.LENGTH_LONG).show();
                updateAvatarSelectionUI();
                loadAvatarModel();
            }
        }
    }

    private void updateAvatarSelectionUI() {
        if (isFemale) {
            tabFemaleAvatar.setBackgroundColor(SAGE);
            tabFemaleAvatar.setTextColor(Color.WHITE);
            tabMaleAvatar.setBackgroundColor(BEIGE);
            tabMaleAvatar.setTextColor(CHARCOAL);
        } else {
            tabMaleAvatar.setBackgroundColor(SAGE);
            tabMaleAvatar.setTextColor(Color.WHITE);
            tabFemaleAvatar.setBackgroundColor(BEIGE);
            tabFemaleAvatar.setTextColor(CHARCOAL);
        }
    }

    private void logMaterialNames() {
        if (filamentAsset == null || engine == null) return;
        try {
            RenderableManager rm = engine.getRenderableManager();
            int[] entities = filamentAsset.getEntities();
            if (entities != null) {
                Log.d(TAG, "--- Material Inspection for loaded GLB ---");
                for (int entity : entities) {
                    int instance = rm.getInstance(entity);
                    if (instance != 0) {
                        int count = rm.getPrimitiveCount(instance);
                        for (int i = 0; i < count; i++) {
                            MaterialInstance mi = rm.getMaterialInstanceAt(instance, i);
                            if (mi != null) {
                                Log.d(TAG, "Entity " + entity + " Primitive " + i + " Material: " + mi.getName());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Error logging material names: " + e.getMessage());
        }
    }

    private void updateCameraTransform() {
        if (camera == null) return;
        double radX = Math.toRadians(cameraAngleX);
        double radY = Math.toRadians(cameraAngleY);

        double cx = cameraDistance * Math.sin(radX) * Math.cos(radY);
        double cy = cameraDistance * Math.sin(radY);
        double cz = cameraDistance * Math.cos(radX) * Math.cos(radY);

        camera.lookAt(
                cx + modelCenter[0], cy + modelCenter[1], cz + modelCenter[2],
                modelCenter[0], modelCenter[1], modelCenter[2],
                0.0, 1.0, 0.0
        );

        double aspect = (double) viewWidth / Math.max(1, viewHeight);
        float nearPlane = Math.max(0.01f, modelRadius * 0.005f);
        float farPlane = Math.max(50.0f, modelRadius * 50.0f);
        camera.setProjection(45.0, aspect, nearPlane, farPlane, Camera.Fov.VERTICAL);
    }

    private float[] getActiveCategoryColor() {
        switch (activeCategory) {
            case "bottom": return currentBottomColor;
            case "shoes": return currentShoesColor;
            case "skin": return currentSkinColor;
            default: return currentTopColor;
        }
    }

    private void applyColorToGarment(String category, float r, float g, float b) {
        if (filamentAsset == null || engine == null) return;
        try {
            RenderableManager rm = engine.getRenderableManager();
            int[] entities = filamentAsset.getEntities();
            if (entities != null) {
                int updatedCount = 0;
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
                                        match = name.contains("female_shirt") || name.contains("shirt_material")
                                                || name.contains("shirt") || name.contains("teal cotton")
                                                || name.contains("top") || name.contains("jacket");
                                        break;
                                    case "bottom":
                                        match = name.contains("female_trousers") || name.contains("trousers_material")
                                                || name.contains("trousers") || name.contains("pants")
                                                || name.contains("bottom")
                                                || (name.contains("female_casualsuit01") && !name.contains("female_shirt") && !name.contains("teal cotton"));
                                        break;
                                    case "shoes":
                                        match = name.contains("shoes_material") || name.contains("shoes")
                                                || name.contains("shoes05") || name.contains("female_shoes")
                                                || name.contains("shoes01") || name.contains("footwear");
                                        break;
                                    case "skin":
                                        match = name.equals("skin_material") || name.contains("female_skin")
                                                || name.contains("skin") || name.endsWith(".body")
                                                || name.contains("body.body") || name.contains("jartur");
                                        break;
                                    case "hair":
                                        match = name.contains("hair") || name.contains("female_hair")
                                                || name.contains("bob01") || name.contains("short04")
                                                || name.contains("scalp") || name.contains("roots");
                                        break;
                                }
                                if (match) {
                                    mi.setParameter("baseColorFactor", r, g, b, 1.0f);
                                    updatedCount++;
                                    Log.d(TAG, "Matched material '" + mi.getName() + "' for category '" + category + "' -> set RGB(" + r + ", " + g + ", " + b + ")");
                                }
                            }
                        }
                    }
                }
                if (updatedCount > 0) {
                    Toast.makeText(this, category.substring(0, 1).toUpperCase() + category.substring(1) + " color updated", Toast.LENGTH_SHORT).show();
                } else {
                    Log.w(TAG, "No material matched category: " + category);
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
                tvSectionTitle.setText("Top Shirt Color");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("top");
                break;
            case "bottom":
                tabCategoryBottom.setBackgroundColor(SAGE);
                tabCategoryBottom.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Bottom Trousers Color");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("bottom");
                break;
            case "shoes":
                tabCategoryShoes.setBackgroundColor(SAGE);
                tabCategoryShoes.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Footwear Color");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("shoes");
                break;
            case "skin":
                tabCategorySkin.setBackgroundColor(SAGE);
                tabCategorySkin.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Skin Tone Color");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("skin");
                break;
            case "hair":
                tabCategoryHair.setBackgroundColor(SAGE);
                tabCategoryHair.setTextColor(Color.WHITE);
                tvSectionTitle.setText("Hair Color");
                scrollColors.setVisibility(View.VISIBLE);
                scrollWardrobe.setVisibility(View.GONE);
                showColorsForCategory("hair");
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
        TextView[] tabs = new TextView[]{tabCategoryTop, tabCategoryBottom, tabCategoryShoes, tabCategorySkin, tabCategoryHair, tabCategoryWardrobe};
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
                    Color.parseColor("#E53E3E"),
                    Color.parseColor("#3182CE"),
                    Color.parseColor("#38A169"),
                    Color.parseColor("#FFFFFF"),
                    Color.parseColor("#1A202C"),
                    Color.parseColor("#ED64A6"),
                    Color.parseColor("#596B53"),
                    Color.parseColor("#B98268"),
                    Color.parseColor("#2B3E50"),
                    Color.parseColor("#722F37"),
                    Color.parseColor("#C19A6B"),
                    Color.parseColor("#4A5568")
            };
        } else if (category.equals("shoes")) {
            palette = new int[]{
                    Color.parseColor("#FFFFFF"),
                    Color.parseColor("#1A202C"),
                    Color.parseColor("#5C4033"),
                    Color.parseColor("#966F33"),
                    Color.parseColor("#2B3E50"),
                    Color.parseColor("#E53E3E")
            };
        } else if (category.equals("skin")) {
            palette = new int[]{
                    Color.parseColor("#FDF2E9"),
                    Color.parseColor("#F5E0D3"),
                    Color.parseColor("#E8C5AB"),
                    Color.parseColor("#D8B296"),
                    Color.parseColor("#B8865B"),
                    Color.parseColor("#8C5B3E"),
                    Color.parseColor("#5C3A21")
            };
        } else if (category.equals("hair")) {
            palette = new int[]{
                    Color.parseColor("#1C1D21"),
                    Color.parseColor("#2C221E"),
                    Color.parseColor("#4A3728"),
                    Color.parseColor("#8B5A2B"),
                    Color.parseColor("#B8860B"),
                    Color.parseColor("#D4AF37"),
                    Color.parseColor("#A52A2A"),
                    Color.parseColor("#CCCCCC")
            };
        } else {
            palette = new int[]{
                    Color.parseColor("#F5E0D3"),
                    Color.parseColor("#D8B296"),
                    Color.parseColor("#8C5B3E"),
                    Color.parseColor("#4A2E1B")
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
                } else if (category.equals("bottom")) {
                    currentBottomColor = new float[]{r, g, b};
                    applyColorToGarment("bottom", r, g, b);
                } else if (category.equals("shoes")) {
                    currentShoesColor = new float[]{r, g, b};
                    applyColorToGarment("shoes", r, g, b);
                } else if (category.equals("skin")) {
                    currentSkinColor = new float[]{r, g, b};
                    applyColorToGarment("skin", r, g, b);
                } else if (category.equals("hair")) {
                    currentHairColor = new float[]{r, g, b};
                    applyColorToGarment("hair", r, g, b);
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
                boolean isLongGarment = clothing.category != null && (
                        "Bottoms".equalsIgnoreCase(clothing.category) ||
                        "Skirts".equalsIgnoreCase(clothing.category) ||
                        "Dresses".equalsIgnoreCase(clothing.category) ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("skirt") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("pant") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("trouser") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("bottom") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("jean") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("dress") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("coat") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("suit") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("maxi") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("midi") ||
                        clothing.name.toLowerCase(Locale.ROOT).contains("gown")
                );
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setAdjustViewBounds(true);
                if (clothing.imagePath != null && new File(clothing.imagePath).exists()) {
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inSampleSize = 4;
                    Bitmap bmp = BitmapFactory.decodeFile(clothing.imagePath, opts);
                    iv.setImageBitmap(bmp);
                } else {
                    iv.setImageResource(android.R.drawable.ic_menu_gallery);
                }
                card.addView(iv, new LinearLayout.LayoutParams(dp(84), isLongGarment ? dp(85) : dp(75)));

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
        } else if (cat.contains("bottom")) {
            currentBottomColor = new float[]{r, g, b};
            applyColorToGarment("bottom", r, g, b);
        } else if (cat.contains("shoe")) {
            currentShoesColor = new float[]{r, g, b};
            applyColorToGarment("shoes", r, g, b);
        } else {
            currentTopColor = new float[]{r, g, b};
            applyColorToGarment("top", r, g, b);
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
        currentTopColor = new float[]{0.35f, 0.42f, 0.33f};
        currentBottomColor = new float[]{0.20f, 0.22f, 0.25f};
        currentShoesColor = new float[]{0.95f, 0.95f, 0.95f};
        currentSkinColor = new float[]{0.85f, 0.72f, 0.62f};
        currentHairColor = new float[]{0.15f, 0.12f, 0.10f};

        applyColorToGarment("top", currentTopColor[0], currentTopColor[1], currentTopColor[2]);
        applyColorToGarment("bottom", currentBottomColor[0], currentBottomColor[1], currentBottomColor[2]);
        applyColorToGarment("shoes", currentShoesColor[0], currentShoesColor[1], currentShoesColor[2]);
        applyColorToGarment("skin", currentSkinColor[0], currentSkinColor[1], currentSkinColor[2]);
        applyColorToGarment("hair", currentHairColor[0], currentHairColor[1], currentHairColor[2]);

        selectCategory("top");
        Toast.makeText(this, "Smart Dressing Room Reset", Toast.LENGTH_SHORT).show();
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
            cameraDistance = Math.max(minCameraDistance, Math.min(maxCameraDistance, cameraDistance / detector.getScaleFactor()));
            updateCameraTransform();
            return true;
        }
    }

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (choreographer != null) {
                choreographer.postFrameCallback(this);
            }
            if (swapChain != null && renderer != null && filamentView != null) {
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
            Log.d(TAG, "Filament SwapChain created onNativeWindowChanged.");
        }

        @Override
        public void onDetachedFromSurface() {
            if (swapChain != null) {
                engine.destroySwapChain(swapChain);
                swapChain = null;
            }
            Log.d(TAG, "Filament SwapChain destroyed onDetachedFromSurface.");
        }

        @Override
        public void onResized(int width, int height) {
            viewWidth = width;
            viewHeight = height;
            if (filamentView != null) {
                filamentView.setViewport(new Viewport(0, 0, width, height));
            }
            updateCameraTransform();
            Log.d(TAG, "Filament view resized: " + width + "x" + height);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (choreographer != null) {
            choreographer.removeFrameCallback(frameCallback);
            choreographer.postFrameCallback(frameCallback);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (choreographer != null) {
            choreographer.removeFrameCallback(frameCallback);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (choreographer != null) {
            choreographer.removeFrameCallback(frameCallback);
        }
        if (filamentAsset != null && assetLoader != null) {
            scene.removeEntities(filamentAsset.getEntities());
            assetLoader.destroyAsset(filamentAsset);
            assetLoader.destroy();
        }
        if (keyLightEntity != 0) {
            engine.destroyEntity(keyLightEntity);
            EntityManager.get().destroy(keyLightEntity);
        }
        if (fillLightEntity != 0) {
            engine.destroyEntity(fillLightEntity);
            EntityManager.get().destroy(fillLightEntity);
        }
        if (indirectLight != null) {
            engine.destroyIndirectLight(indirectLight);
        }
        if (skybox != null) {
            engine.destroySkybox(skybox);
        }
        if (uiHelper != null) {
            uiHelper.detach();
        }
        if (renderer != null) engine.destroyRenderer(renderer);
        if (filamentView != null) engine.destroyView(filamentView);
        if (scene != null) engine.destroyScene(scene);
        if (cameraEntity != 0) {
            engine.destroyCameraComponent(cameraEntity);
            EntityManager.get().destroy(cameraEntity);
        }
        if (engine != null) engine.destroy();
        Log.d(TAG, "SmartDressingRoomActivity destroyed and Filament resources released.");
    }

    private int dp(float val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}
