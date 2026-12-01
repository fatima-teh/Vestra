
package com.example.vestra;

import java.util.ArrayList;
import java.util.List;

public class Outfit {

    public Clothing top;

    public Clothing bottom;

    public Clothing shoes;

    public Clothing accessory;

    public int score;

    public String occasion;

    public String season;

    public Outfit(
            Clothing top,
            Clothing bottom,
            Clothing shoes,
            Clothing accessory,
            int score,
            String occasion,
            String season) {

        this.top = top;

        this.bottom = bottom;

        this.shoes = shoes;

        this.accessory = accessory;

        this.score = score;

        this.occasion = occasion;

        this.season = season;
    }

    public List<Clothing> getItems() {

        List<Clothing> items =
                new ArrayList<>();

        if (top != null) {

            items.add(top);
        }

        if (bottom != null) {

            items.add(bottom);
        }

        if (shoes != null) {

            items.add(shoes);
        }

        if (accessory != null) {

            items.add(accessory);
        }

        return items;
    }
}
