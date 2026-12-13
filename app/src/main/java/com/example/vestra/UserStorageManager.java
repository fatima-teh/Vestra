package com.example.vestra;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class UserStorageManager {

    private static final String TAG = "UserStorageManager";

    public static String getWardrobePrefName(String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            throw new IllegalArgumentException("Authenticated user UID is required to access wardrobe storage.");
        }
        return "VestraWardrobe_" + uid;
    }

    public static String getOutfitsPrefName(String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            throw new IllegalArgumentException("Authenticated user UID is required to access outfits storage.");
        }
        return "VestraOutfits_" + uid;
    }

    public static File getUserImageFolder(Context context, String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            throw new IllegalArgumentException("Authenticated user UID is required to access image folder.");
        }
        File userDir = new File(context.getFilesDir(), "wardrobe_images_" + uid);
        if (!userDir.exists()) {
            boolean created = userDir.mkdirs();
            if (!created && !userDir.exists()) {
                Log.e(TAG, "Unable to create user image directory: " + userDir.getAbsolutePath());
            }
        }
        return userDir;
    }

    public static synchronized void ensureUserStorageAndMigrate(Context context, String currentUid) {
        if (context == null || currentUid == null || currentUid.trim().isEmpty()) {
            return;
        }

        SharedPreferences ownerPrefs = context.getSharedPreferences("VestraLocalOwner", Context.MODE_PRIVATE);
        String legacyOwnerUid = ownerPrefs.getString("uid", "");

        if (legacyOwnerUid.trim().isEmpty()) {
            return;
        }

        if (!currentUid.equals(legacyOwnerUid)) {
            return;
        }

        boolean migrationCompleted = ownerPrefs.getBoolean("migrationCompleted_" + currentUid, false);
        if (migrationCompleted) {
            return;
        }

        SharedPreferences userWardrobe = context.getSharedPreferences(getWardrobePrefName(currentUid), Context.MODE_PRIVATE);
        SharedPreferences userOutfits = context.getSharedPreferences(getOutfitsPrefName(currentUid), Context.MODE_PRIVATE);

        String existingUserWardrobe = userWardrobe.getString("clothingItems", null);
        String existingUserOutfits = userOutfits.getString("savedOutfits", null);
        boolean userAlreadyHasData = (existingUserWardrobe != null && !existingUserWardrobe.equals("[]"))
                || (existingUserOutfits != null && !existingUserOutfits.equals("[]"));

        if (userAlreadyHasData) {
            ownerPrefs.edit().putBoolean("migrationCompleted_" + currentUid, true).commit();
            Log.d(TAG, "User-scoped storage already populated. Marking migration complete without overwriting.");
            return;
        }

        SharedPreferences legacyWardrobe = context.getSharedPreferences("VestraWardrobe", Context.MODE_PRIVATE);
        SharedPreferences legacyOutfits = context.getSharedPreferences("VestraOutfits", Context.MODE_PRIVATE);

        String wardrobeJsonStr = legacyWardrobe.getString("clothingItems", null);
        String outfitsJsonStr = legacyOutfits.getString("savedOutfits", null);

        boolean hasLegacyWardrobe = wardrobeJsonStr != null && !wardrobeJsonStr.equals("[]");
        boolean hasLegacyOutfits = outfitsJsonStr != null && !outfitsJsonStr.equals("[]");

        if (!hasLegacyWardrobe && !hasLegacyOutfits) {
            ownerPrefs.edit().putBoolean("migrationCompleted_" + currentUid, true).commit();
            return;
        }

        migrateLegacyDataForOwner(context, currentUid, wardrobeJsonStr, outfitsJsonStr, userWardrobe, userOutfits, ownerPrefs);
    }

    private static void migrateLegacyDataForOwner(Context context, String uid,
                                                   String wardrobeJsonStr, String outfitsJsonStr,
                                                   SharedPreferences userWardrobe, SharedPreferences userOutfits,
                                                   SharedPreferences ownerPrefs) {
        try {
            File newImageDir = getUserImageFolder(context, uid);
            JSONArray updatedClothingArray = new JSONArray();

            if (wardrobeJsonStr != null && !wardrobeJsonStr.equals("[]")) {
                JSONArray clothingArray = new JSONArray(wardrobeJsonStr);
                for (int i = 0; i < clothingArray.length(); i++) {
                    JSONObject item = clothingArray.getJSONObject(i);
                    String oldPath = item.optString("imagePath", "");
                    if (!oldPath.isEmpty()) {
                        File oldFile = new File(oldPath);
                        if (oldFile.exists() && oldFile.isFile()) {
                            File newFile = new File(newImageDir, oldFile.getName());
                            if (!newFile.exists() || newFile.length() != oldFile.length()) {
                                copyFile(oldFile, newFile);
                            }
                            if (!newFile.exists() || newFile.length() != oldFile.length()) {
                                throw new IOException("Image copy verification failed for: " + oldFile.getName());
                            }
                            item.put("imagePath", newFile.getAbsolutePath());
                        }
                    }
                    updatedClothingArray.put(item);
                }
            }

            String finalWardrobeStr = updatedClothingArray.length() > 0 ? updatedClothingArray.toString() : "[]";
            String finalOutfitsStr = outfitsJsonStr != null ? outfitsJsonStr : "[]";

            boolean wardrobeSaved = userWardrobe.edit().putString("clothingItems", finalWardrobeStr).commit();
            boolean outfitsSaved = userOutfits.edit().putString("savedOutfits", finalOutfitsStr).commit();

            if (wardrobeSaved && outfitsSaved) {
                ownerPrefs.edit().putBoolean("migrationCompleted_" + uid, true).commit();
                Log.d(TAG, "Legacy data successfully migrated for user: " + uid);
            } else {
                Log.e(TAG, "Failed to commit migrated preferences for user: " + uid);
            }
        } catch (Exception e) {
            Log.e(TAG, "Migration failed for user: " + uid, e);
        }
    }

    private static void copyFile(File src, File dst) throws IOException {
        try (InputStream in = new FileInputStream(src);
             OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
        }
    }
}
