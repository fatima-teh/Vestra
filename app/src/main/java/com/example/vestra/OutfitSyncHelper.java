package com.example.vestra;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class OutfitSyncHelper {

    private static final String TAG = "OutfitSyncHelper";
    private static final String DELETED_OUTFITS_KEY = "deletedOutfitIds";
    private static boolean syncInProgress = false;

    public interface SyncCallback {
        void onSyncResult(boolean success, String message);
    }

    public static void syncOutfitToFirestore(String uid, JSONObject outfit) {
        if (uid == null || uid.trim().isEmpty() || outfit == null) return;
        String id = outfit.optString("id");
        if (id.isEmpty() || id.contains("/")) return;

        try {
            long now = System.currentTimeMillis();
            if (!outfit.has("updatedAtMillis") || outfit.optLong("updatedAtMillis") <= 0) {
                outfit.put("updatedAtMillis", now);
            }

            Map<String, Object> data = new HashMap<>();
            data.put("id", id);
            data.put("name", outfit.optString("name", "Saved Outfit"));
            data.put("occasion", outfit.optString("occasion", "Casual"));
            data.put("season", outfit.optString("season", "All Seasons"));
            data.put("score", outfit.optInt("score", 0));
            data.put("favorite", outfit.optBoolean("favorite", false));
            data.put("plannedDate", outfit.optString("plannedDate", ""));
            data.put("createdAt", outfit.optLong("createdAt", now));
            data.put("updatedAtMillis", outfit.optLong("updatedAtMillis", now));
            data.put("updatedAt", FieldValue.serverTimestamp());

            List<String> clothingIds = new ArrayList<>();
            JSONArray idsArray = outfit.optJSONArray("clothingIds");
            if (idsArray != null) {
                for (int i = 0; i < idsArray.length(); i++) {
                    clothingIds.add(idsArray.optString(i));
                }
            }
            data.put("clothingIds", clothingIds);

            FirebaseFirestore.getInstance()
                    .collection("users").document(uid)
                    .collection("outfits").document(id)
                    .set(data, SetOptions.merge())
                    .addOnFailureListener(e -> Log.e(TAG, "Outfit sync to Firestore failed for id: " + id, e));
        } catch (Exception e) {
            Log.e(TAG, "Error building outfit data for Firestore", e);
        }
    }

    public static void updateOutfitInFirestore(String uid, String outfitId, String fieldKey, Object value) {
        if (uid == null || uid.trim().isEmpty() || outfitId == null || outfitId.isEmpty()) return;

        try {
            long now = System.currentTimeMillis();
            Map<String, Object> updates = new HashMap<>();
            updates.put(fieldKey, value);
            updates.put("updatedAtMillis", now);
            updates.put("updatedAt", FieldValue.serverTimestamp());

            FirebaseFirestore.getInstance()
                    .collection("users").document(uid)
                    .collection("outfits").document(outfitId)
                    .set(updates, SetOptions.merge())
                    .addOnFailureListener(e -> Log.e(TAG, "Failed to update outfit field " + fieldKey + " in Firestore", e));
        } catch (Exception e) {
            Log.e(TAG, "Error updating outfit field in Firestore", e);
        }
    }

    public static void deleteOutfitFromFirestore(Context context, String uid, String outfitId) {
        if (uid == null || uid.trim().isEmpty() || outfitId == null || outfitId.isEmpty()) return;

        markOutfitDeletedLocally(context, uid, outfitId);

        FirebaseFirestore.getInstance()
                .collection("users").document(uid)
                .collection("outfits").document(outfitId)
                .delete()
                .addOnFailureListener(e -> Log.e(TAG, "Failed to delete outfit from Firestore: " + outfitId, e));
    }

    public static synchronized void syncOutfits(Context context, String uid, SyncCallback callback) {
        if (context == null || uid == null || uid.trim().isEmpty()) {
            if (callback != null) callback.onSyncResult(false, "Unauthenticated session");
            return;
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null || !uid.equals(currentUser.getUid())) {
            if (callback != null) callback.onSyncResult(false, "User authentication changed");
            return;
        }

        if (syncInProgress) {
            if (callback != null) callback.onSyncResult(false, "Sync already in progress");
            return;
        }

        syncInProgress = true;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        CollectionReference ref = db.collection("users").document(uid).collection("outfits");

        SharedPreferences prefs = context.getSharedPreferences(UserStorageManager.getOutfitsPrefName(uid), Context.MODE_PRIVATE);
        Set<String> deletedIds = getDeletedOutfitIds(context, uid);

        try {
            ref.get().addOnCompleteListener(task -> {
                try {
                    FirebaseUser callbackUser = FirebaseAuth.getInstance().getCurrentUser();
                    if (callbackUser == null || !uid.equals(callbackUser.getUid())) {
                        Log.w(TAG, "Session changed during async outfit sync callback. Aborting.");
                        syncInProgress = false;
                        if (callback != null) callback.onSyncResult(false, "Session changed during sync");
                        return;
                    }

                    if (!task.isSuccessful() || task.getResult() == null) {
                        syncInProgress = false;
                        Exception error = task.getException();
                        String errorMsg = error != null ? error.getMessage() : "Network error";
                        Log.e(TAG, "Firestore outfit fetch failed: " + errorMsg);
                        if (callback != null) callback.onSyncResult(false, "Outfit sync failed: " + errorMsg);
                        return;
                    }

                    String latestLocalJsonStr = prefs.getString("savedOutfits", "[]");
                    JSONArray latestLocalArray = new JSONArray(latestLocalJsonStr);
                    LinkedHashMap<String, JSONObject> mergedMap = new LinkedHashMap<>();

                    for (int i = 0; i < latestLocalArray.length(); i++) {
                        JSONObject item = latestLocalArray.optJSONObject(i);
                        if (item != null) {
                            String id = item.optString("id");
                            if (!id.isEmpty() && !deletedIds.contains(id)) {
                                mergedMap.put(id, item);
                            }
                        }
                    }

                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        String docId = doc.getId();

                        if (deletedIds.contains(docId)) {
                            ref.document(docId).delete();
                            mergedMap.remove(docId);
                            continue;
                        }

                        JSONObject localOutfit = mergedMap.get(docId);
                        Long remoteUpdated = doc.getLong("updatedAtMillis");
                        long remoteUpdatedAt = remoteUpdated != null ? remoteUpdated : 0L;
                        long localUpdatedAt = localOutfit != null ? localOutfit.optLong("updatedAtMillis", 0L) : 0L;

                        if (localOutfit != null && localUpdatedAt > remoteUpdatedAt) {
                            syncOutfitToFirestore(uid, localOutfit);
                        } else {
                            JSONObject updatedOutfit = parseDocumentToOutfit(doc, localOutfit);
                            mergedMap.put(docId, updatedOutfit);
                        }
                    }

                    for (Map.Entry<String, JSONObject> entry : mergedMap.entrySet()) {
                        String id = entry.getKey();
                        JSONObject outfit = entry.getValue();
                        boolean foundInRemote = false;
                        for (QueryDocumentSnapshot doc : task.getResult()) {
                            if (doc.getId().equals(id)) {
                                foundInRemote = true;
                                break;
                            }
                        }
                        if (!foundInRemote) {
                            syncOutfitToFirestore(uid, outfit);
                        }
                    }

                    JSONArray finalArray = new JSONArray();
                    for (JSONObject item : mergedMap.values()) {
                        finalArray.put(item);
                    }

                    boolean committed = prefs.edit().putString("savedOutfits", finalArray.toString()).commit();
                    syncInProgress = false;

                    if (committed) {
                        if (callback != null) callback.onSyncResult(true, "Outfit sync successful");
                    } else {
                        if (callback != null) callback.onSyncResult(false, "Failed to save synced outfits locally");
                    }

                } catch (Exception e) {
                    syncInProgress = false;
                    Log.e(TAG, "Error processing outfit sync response", e);
                    if (callback != null) callback.onSyncResult(false, "Sync failed: " + e.getMessage());
                }
            });

        } catch (Exception e) {
            syncInProgress = false;
            Log.e(TAG, "Error initiating outfit sync", e);
            if (callback != null) callback.onSyncResult(false, "Unable to start outfit sync");
        }
    }

    private static JSONObject parseDocumentToOutfit(DocumentSnapshot doc, JSONObject existingLocal) throws Exception {
        JSONObject outfit = existingLocal != null ? existingLocal : new JSONObject();
        outfit.put("id", doc.getId());

        if (doc.contains("name") && doc.getString("name") != null) {
            outfit.put("name", doc.getString("name"));
        }
        if (doc.contains("occasion") && doc.getString("occasion") != null) {
            outfit.put("occasion", doc.getString("occasion"));
        }
        if (doc.contains("season") && doc.getString("season") != null) {
            outfit.put("season", doc.getString("season"));
        }
        Long scoreVal = doc.getLong("score");
        if (scoreVal != null) {
            outfit.put("score", scoreVal.intValue());
        }
        if (doc.contains("favorite") && doc.getBoolean("favorite") != null) {
            outfit.put("favorite", doc.getBoolean("favorite"));
        }
        if (doc.contains("plannedDate") && doc.getString("plannedDate") != null) {
            outfit.put("plannedDate", doc.getString("plannedDate"));
        }
        Long createdAtVal = doc.getLong("createdAt");
        if (createdAtVal != null) {
            outfit.put("createdAt", createdAtVal);
        }
        Long updatedAtVal = doc.getLong("updatedAtMillis");
        if (updatedAtVal != null) {
            outfit.put("updatedAtMillis", updatedAtVal);
        } else {
            outfit.put("updatedAtMillis", System.currentTimeMillis());
        }

        List<?> clothingIdsList = (List<?>) doc.get("clothingIds");
        if (clothingIdsList != null) {
            JSONArray idsArray = new JSONArray();
            for (Object obj : clothingIdsList) {
                if (obj != null) idsArray.put(obj.toString());
            }
            outfit.put("clothingIds", idsArray);
        } else if (!outfit.has("clothingIds")) {
            outfit.put("clothingIds", new JSONArray());
        }

        return outfit;
    }

    private static Set<String> getDeletedOutfitIds(Context context, String uid) {
        SharedPreferences prefs = context.getSharedPreferences(UserStorageManager.getOutfitsPrefName(uid), Context.MODE_PRIVATE);
        return prefs.getStringSet(DELETED_OUTFITS_KEY, new HashSet<>());
    }

    private static synchronized void markOutfitDeletedLocally(Context context, String uid, String outfitId) {
        SharedPreferences prefs = context.getSharedPreferences(UserStorageManager.getOutfitsPrefName(uid), Context.MODE_PRIVATE);
        Set<String> set = new HashSet<>(prefs.getStringSet(DELETED_OUTFITS_KEY, new HashSet<>()));
        set.add(outfitId);
        prefs.edit().putStringSet(DELETED_OUTFITS_KEY, set).commit();
    }
}
