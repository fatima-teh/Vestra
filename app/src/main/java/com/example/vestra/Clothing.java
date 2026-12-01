
package com.example.vestra;

import org.json.JSONObject;

public class Clothing {

    public String id;
    public String name;
    public String category;
    public String color;
    public String season;
    public String occasion;
    public String imagePath;
    public String notes;

    public Clothing(JSONObject item) {

        id = item.optString("id");

        name = item.optString("name");

        category = item.optString("category");

        color = item.optString("color");

        season = item.optString("season");

        occasion = item.optString("occasion");

        imagePath = item.optString("imagePath");

        notes = item.optString("notes");
    }

    @Override
    public String toString() {

        return name;
    }
}
