package com.example.vestra;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import java.util.HashMap;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.UUID;

public class AddClothingActivity extends AppCompatActivity {

    private EditText etClothingName;
    private EditText etNotes;

    private Spinner spCategory;
    private Spinner spColor;
    private Spinner spSeason;
    private Spinner spOccasion;

    private ImageView ivClothing;

    private LinearLayout uploadPlaceholder;

    private FrameLayout imageUploadContainer;

    private TextView btnChangeImage;
    private TextView btnBack;
    private TextView tvPageTitle;

    private Button btnSaveClothing;

    private Uri selectedImageUri;

    private String editingId = null;
    private String existingImagePath = "";

    private final String[] categories = {
            "Select category",
            "Tops",
            "Bottoms",
            "Dresses",
            "Outerwear",
            "Shoes",
            "Accessories",
            "Traditional"
    };

    private final String[] colors = {
            "Select color",
            "White",
            "Black",
            "Beige",
            "Brown",
            "Gray",
            "Blue",
            "Green",
            "Red",
            "Pink",
            "Purple",
            "Yellow",
            "Orange",
            "Multicolor"
    };

    private final String[] seasons = {
            "Select season",
            "Summer",
            "Winter",
            "Spring",
            "Autumn",
            "All Seasons"
    };

    private final String[] occasions = {
            "Select occasion",
            "Casual",
            "University",
            "Office",
            "Formal",
            "Party",
            "Traditional"
    };

    // Phone gallery image picker

    private final ActivityResultLauncher<String[]> imagePicker =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    uri -> {

                        if (uri != null) {

                            selectedImageUri = uri;

                            try {

                                getContentResolver()
                                        .takePersistableUriPermission(
                                                uri,
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        );

                            } catch (SecurityException ignored) {
                            }

                            showSelectedImage(uri);
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            showMessage("Please sign in with your account.");
            finish();
            return;
        }
        UserStorageManager.ensureUserStorageAndMigrate(this, user.getUid());

        setContentView(R.layout.activity_add_clothing);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.addClothingRoot),
                (view, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    Insets keyboard = insets.getInsets(
                            WindowInsetsCompat.Type.ime()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            Math.max(bars.bottom, keyboard.bottom)
                    );

                    return WindowInsetsCompat.CONSUMED;
                }
        );

        initializeViews();

        setupSpinners();

        setupImageContainer();

        setupListeners();

        // Edit mode

        editingId = getIntent().getStringExtra("itemId");

        if (editingId != null) {

            loadExistingClothing();
        }

        if (savedInstanceState != null) {

            String savedUri =
                    savedInstanceState.getString("imageUri");

            if (savedUri != null) {

                selectedImageUri = Uri.parse(savedUri);

                showSelectedImage(selectedImageUri);
            }
        }
    }

    private void initializeViews() {

        etClothingName =
                findViewById(R.id.etClothingName);

        etNotes =
                findViewById(R.id.etNotes);

        spCategory =
                findViewById(R.id.spCategory);

        spColor =
                findViewById(R.id.spColor);

        spSeason =
                findViewById(R.id.spSeason);

        spOccasion =
                findViewById(R.id.spOccasion);

        ivClothing =
                findViewById(R.id.ivClothing);
        if (ivClothing != null) {
            ivClothing.setScaleType(ImageView.ScaleType.FIT_CENTER);
            ivClothing.setAdjustViewBounds(true);
        }

        uploadPlaceholder =
                findViewById(R.id.uploadPlaceholder);

        imageUploadContainer =
                findViewById(R.id.imageUploadContainer);

        btnChangeImage =
                findViewById(R.id.btnChangeImage);

        btnBack =
                findViewById(R.id.btnBack);

        tvPageTitle =
                findViewById(R.id.tvPageTitle);

        btnSaveClothing =
                findViewById(R.id.btnSaveClothing);
    }

    // DROPDOWN MENUS

    private void setupSpinners() {

        configureSpinner(spCategory, categories);

        configureSpinner(spColor, colors);

        configureSpinner(spSeason, seasons);

        configureSpinner(spOccasion, occasions);
    }

    private void configureSpinner(
            Spinner spinner,
            String[] values) {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_spinner_item,
                        values
                ) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView text = (TextView)
                                super.getView(
                                        position,
                                        convertView,
                                        parent
                                );

                        text.setTextColor(
                                Color.parseColor("#343832")
                        );

                        text.setTextSize(13);

                        return text;
                    }

                    @Override
                    public View getDropDownView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView text = (TextView)
                                super.getDropDownView(
                                        position,
                                        convertView,
                                        parent
                                );

                        text.setTextColor(
                                Color.parseColor("#343832")
                        );

                        text.setBackgroundColor(Color.WHITE);

                        return text;
                    }
                };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);

        spinner.setPopupBackgroundDrawable(
                new android.graphics.drawable.ColorDrawable(
                        Color.WHITE
                )
        );
    }

    // ROUNDED IMAGE UPLOAD AREA

    private void setupImageContainer() {

        GradientDrawable background =
                new GradientDrawable();

        background.setColor(
                Color.parseColor("#E8EDE5")
        );

        background.setCornerRadius(dp(18));

        background.setStroke(
                dp(1),
                Color.parseColor("#899582"),
                dp(6),
                dp(4)
        );

        imageUploadContainer.setBackground(background);

        imageUploadContainer.setClipToOutline(true);

        GradientDrawable buttonBackground =
                new GradientDrawable();

        buttonBackground.setColor(
                Color.parseColor("#596B53")
        );

        buttonBackground.setCornerRadius(dp(10));

        btnChangeImage.setBackground(buttonBackground);
    }

    // BUTTON INTERACTIONS

    private void setupListeners() {

        btnBack.setOnClickListener(
                view -> finish()
        );

        imageUploadContainer.setOnClickListener(
                view -> openGallery()
        );

        btnChangeImage.setOnClickListener(
                view -> openGallery()
        );

        btnSaveClothing.setOnClickListener(
                view -> saveClothing()
        );
    }

    private void openGallery() {

        imagePicker.launch(
                new String[]{"image/*"}
        );
    }

    private void showSelectedImage(Uri uri) {

        ivClothing.setImageURI(uri);

        ivClothing.setVisibility(View.VISIBLE);

        uploadPlaceholder.setVisibility(View.GONE);

        btnChangeImage.setVisibility(View.VISIBLE);
    }

    // FORM VALIDATION

    private boolean validateInputs() {

        String name =
                etClothingName.getText().toString().trim();

        if (selectedImageUri == null
                && existingImagePath.isEmpty()) {

            showMessage("Please select a clothing image");

            return false;
        }

        if (name.isEmpty()) {

            etClothingName.setError(
                    "Please enter clothing name"
            );

            etClothingName.requestFocus();

            return false;
        }

        if (spCategory.getSelectedItemPosition() == 0) {

            showMessage("Please select a category");

            return false;
        }

        if (spColor.getSelectedItemPosition() == 0) {

            showMessage("Please select a color");

            return false;
        }

        if (spSeason.getSelectedItemPosition() == 0) {

            showMessage("Please select a season");

            return false;
        }

        if (spOccasion.getSelectedItemPosition() == 0) {

            showMessage("Please select an occasion");

            return false;
        }

        return true;
    }

    // SAVE CLOTHING LOCALLY

    private void saveClothing() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            showMessage("Your session has changed. Please sign in again.");
            finish();
            return;
        }
        String uid = user.getUid();
        UserStorageManager.ensureUserStorageAndMigrate(this, uid);

        if (!validateInputs()) {

            return;
        }

        btnSaveClothing.setEnabled(false);

        String newImagePath = null;

        try {

            SharedPreferences preferences =
                    getSharedPreferences(
                            UserStorageManager.getWardrobePrefName(uid),
                            MODE_PRIVATE
                    );

            JSONArray items = new JSONArray(
                    preferences.getString(
                            "clothingItems",
                            "[]"
                    )
            );

            String id = editingId != null
                    ? editingId
                    : UUID.randomUUID().toString();

            String imagePath = existingImagePath;

            if (selectedImageUri != null) {

                newImagePath = copyImageToStorage(
                        selectedImageUri,
                        UUID.randomUUID().toString()
                );

                imagePath = newImagePath;
            }

            JSONObject item = new JSONObject();

            item.put("id", id);

            item.put(
                    "name",
                    etClothingName.getText()
                            .toString().trim()
            );

            item.put(
                    "category",
                    spCategory.getSelectedItem().toString()
            );

            item.put(
                    "color",
                    spColor.getSelectedItem().toString()
            );

            item.put(
                    "season",
                    spSeason.getSelectedItem().toString()
            );

            item.put(
                    "occasion",
                    spOccasion.getSelectedItem().toString()
            );

            item.put(
                    "notes",
                    etNotes.getText().toString().trim()
            );

            item.put("imagePath", imagePath);

            // Update existing item or add new item

            if (editingId != null) {

                boolean found = false;

                for (int i = 0; i < items.length(); i++) {

                    JSONObject oldItem =
                            items.getJSONObject(i);

                    if (oldItem.getString("id")
                            .equals(editingId)) {

                        items.put(i, item);

                        found = true;

                        break;
                    }
                }

                if (!found) {

                    throw new Exception(
                            "Clothing item not found"
                    );
                }

            } else {

                items.put(item);
            }

            boolean saved = preferences.edit()
                    .putString(
                            "clothingItems",
                            items.toString()
                    )
                    .commit();

            if (!saved) {

                throw new Exception("Unable to save clothing");
            }

            // Remove replaced image after successful save

            if (newImagePath != null
                    && !existingImagePath.isEmpty()) {

                new File(existingImagePath).delete();
            }

            showMessage(
                    editingId == null
                            ? "Clothing added successfully!"
                            : "Clothing updated successfully!"
            );

            // Keep the existing local wardrobe working while cloud integration
            // is introduced. Do not send device-specific file paths to Firestore.
            syncClothingMetadata(item);

            setResult(RESULT_OK);

            finish();

        } catch (Exception e) {

            if (newImagePath != null) {

                new File(newImagePath).delete();
            }

            showMessage(
                    "Unable to save clothing. Please try again."
            );

            btnSaveClothing.setEnabled(true);
        }
    }

    private boolean hasLocalOwnerAccess() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null;
    }

    // Phase one: mirror newly added and edited clothing metadata to Firestore.
    // Existing local data stays intact; cloud reads, deletes and photo sync
    // will be implemented separately.
    private void syncClothingMetadata(JSONObject item) {
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null || !hasLocalOwnerAccess()) {
                showMessage("Saved locally. Cloud sync requires sign-in.");
                return;
            }
            Map<String, Object> data = new HashMap<>();
            for (String key : new String[]{"id", "name", "category", "color",
                    "season", "occasion", "notes"}) {
                data.put(key, item.optString(key));
            }
            data.put("updatedAt", FieldValue.serverTimestamp());
            android.content.Context context = getApplicationContext();
            FirebaseFirestore.getInstance().collection("users")
                    .document(user.getUid()).collection("wardrobe")
                    .document(item.optString("id")).set(data)
                    .addOnSuccessListener(unused -> Toast.makeText(context,
                            "Clothing synced to Firestore", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(error -> {
                        android.util.Log.e("VestraFirestore", "Clothing sync failed", error);
                        Toast.makeText(context, "Saved locally. Cloud sync failed.",
                                Toast.LENGTH_LONG).show();
                    });
        } catch (Exception error) {
            android.util.Log.e("VestraFirestore", "Unable to start clothing sync", error);
            showMessage("Saved locally. Cloud sync unavailable.");
        }
    }

    // COPY GALLERY IMAGE TO INTERNAL STORAGE

    private String copyImageToStorage(
            Uri uri,
            String id) throws Exception {

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            throw new Exception("Sign-in required to save clothing images.");
        }
        String uid = currentUser.getUid();
        File folder = UserStorageManager.getUserImageFolder(this, uid);

        if (!folder.exists() && !folder.mkdirs()) {

            throw new Exception(
                    "Unable to create image folder"
            );
        }

        File imageFile = new File(
                folder,
                id + ".img"
        );

        try (
                InputStream input =
                        getContentResolver()
                                .openInputStream(uri);

                FileOutputStream output =
                        new FileOutputStream(imageFile)
        ) {

            if (input == null) {

                throw new Exception(
                        "Unable to open image"
                );
            }

            byte[] buffer = new byte[8192];

            int length;

            while ((length = input.read(buffer)) != -1) {

                output.write(buffer, 0, length);
            }

        } catch (Exception e) {

            imageFile.delete();

            throw e;
        }

        return imageFile.getAbsolutePath();
    }

    // LOAD EXISTING CLOTHING FOR EDITING

    private void loadExistingClothing() {

        try {

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) {
                showMessage("Please sign in to view clothing.");
                finish();
                return;
            }
            String uid = user.getUid();

            SharedPreferences preferences =
                    getSharedPreferences(
                            UserStorageManager.getWardrobePrefName(uid),
                            MODE_PRIVATE
                    );

            JSONArray items = new JSONArray(
                    preferences.getString(
                            "clothingItems",
                            "[]"
                    )
            );

            for (int i = 0; i < items.length(); i++) {

                JSONObject item =
                        items.getJSONObject(i);

                if (item.getString("id")
                        .equals(editingId)) {

                    tvPageTitle.setText(
                            "Edit Clothing"
                    );

                    btnSaveClothing.setText(
                            "Update Clothing  →"
                    );

                    etClothingName.setText(
                            item.optString("name")
                    );

                    etNotes.setText(
                            item.optString("notes")
                    );

                    selectValue(
                            spCategory,
                            item.optString("category")
                    );

                    selectValue(
                            spColor,
                            item.optString("color")
                    );

                    selectValue(
                            spSeason,
                            item.optString("season")
                    );

                    selectValue(
                            spOccasion,
                            item.optString("occasion")
                    );

                    existingImagePath =
                            item.optString("imagePath");

                    if (!existingImagePath.isEmpty()) {

                        File file =
                                new File(existingImagePath);

                        if (file.exists()) {

                            showSelectedImage(
                                    Uri.fromFile(file)
                            );

                        } else {

                            existingImagePath = "";
                        }
                    }

                    return;
                }
            }

            showMessage("Clothing item not found");

            finish();

        } catch (Exception e) {

            showMessage(
                    "Unable to load clothing details"
            );

            finish();
        }
    }

    private void selectValue(
            Spinner spinner,
            String value) {

        for (int i = 0; i < spinner.getCount(); i++) {

            if (spinner.getItemAtPosition(i)
                    .toString().equals(value)) {

                spinner.setSelection(i);

                return;
            }
        }
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    private int dp(float value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics().density
        );
    }

    @Override
    protected void onSaveInstanceState(
            Bundle outState) {

        if (selectedImageUri != null) {

            outState.putString(
                    "imageUri",
                    selectedImageUri.toString()
            );
        }

        super.onSaveInstanceState(outState);
    }
}
