
package com.example.vestra;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
/**
 * VESTRA Smart Outfit Recommendation Engine.
 *
 * Generates personalized outfit combinations using
 * the user's existing digital wardrobe.
 *
 * Recommendations consider:
 * - Clothing category compatibility
 * - Color coordination
 * - Occasion suitability
 * - Seasonal preferences
 *
 * A rule-based scoring approach ranks suitable
 * outfits according to their compatibility.
 */

public class RecommendationEngine {

    private static final List<String> NEUTRAL_COLORS =
            Arrays.asList(
                    "White",
                    "Black",
                    "Beige",
                    "Gray",
                    "Brown"
            );

    public static List<Outfit> generateOutfits(
            List<Clothing> wardrobe,
            String occasion,
            String season) {

        List<Clothing> tops = new ArrayList<>();

        List<Clothing> bottoms = new ArrayList<>();

        List<Clothing> shoes = new ArrayList<>();

        List<Clothing> accessories =
                new ArrayList<>();

        List<Clothing> onePiece =
                new ArrayList<>();

        List<Outfit> results = new ArrayList<>();

        // CLASSIFY WARDROBE ITEMS

        for (Clothing item : wardrobe) {

            switch (item.category) {

                case "Tops":
                    tops.add(item);
                    break;

                case "Bottoms":
                    bottoms.add(item);
                    break;

                case "Shoes":
                    shoes.add(item);
                    break;

                case "Accessories":
                    accessories.add(item);
                    break;

                case "Dresses":
                case "Traditional":
                    onePiece.add(item);
                    break;
            }
        }

        // GENERATE TOP AND BOTTOM COMBINATIONS

        for (Clothing top : tops) {

            for (Clothing bottom : bottoms) {

                Clothing bestShoes = findBestItem(
                        shoes, top, bottom,
                        occasion, season
                );

                Clothing bestAccessory = findBestItem(
                        accessories, top, bottom,
                        occasion, season
                );

                Outfit outfit = new Outfit(
                        top,
                        bottom,
                        bestShoes,
                        bestAccessory,
                        0,
                        occasion,
                        season
                );

                outfit.score = calculateScore(outfit);

                results.add(outfit);
            }
        }

        // GENERATE DRESS / TRADITIONAL OUTFITS

        for (Clothing dress : onePiece) {

            Clothing bestShoes = findBestItem(
                    shoes, dress, null,
                    occasion, season
            );

            Clothing bestAccessory = findBestItem(
                    accessories, dress, null,
                    occasion, season
            );

            Outfit outfit = new Outfit(
                    dress,
                    null,
                    bestShoes,
                    bestAccessory,
                    0,
                    occasion,
                    season
            );

            outfit.score = calculateScore(outfit);

            results.add(outfit);
        }

        // SORT HIGHEST COMPATIBILITY FIRST

        Collections.sort(
                results,
                (first, second) ->
                        Integer.compare(
                                second.score,
                                first.score
                        )
        );

        // RETURN TOP THREE RESULTS

        if (results.size() > 3) {

            return new ArrayList<>(
                    results.subList(0, 3)
            );
        }

        return results;
    }

    // FIND BEST MATCHING OPTIONAL ITEM

    private static Clothing findBestItem(
            List<Clothing> items,
            Clothing top,
            Clothing bottom,
            String occasion,
            String season) {

        Clothing best = null;

        double bestScore = 0.55;

        for (Clothing item : items) {

            double colorScore =
                    colorCompatibility(
                            top.color,
                            item.color
                    );

            if (bottom != null) {

                colorScore = (
                        colorScore +
                                colorCompatibility(
                                        bottom.color,
                                        item.color
                                )
                ) / 2.0;
            }

            double score =
                    colorScore * 0.5
                            + occasionCompatibility(
                            item.occasion,
                            occasion
                    ) * 0.3
                            + seasonCompatibility(
                            item.season,
                            season
                    ) * 0.2;

            if (score > bestScore) {

                bestScore = score;

                best = item;
            }
        }

        return best;
    }

    // OUTFIT SCORING SYSTEM

    public static int calculateScore(
            Outfit outfit) {

        List<Clothing> items =
                outfit.getItems();

        if (items.isEmpty()) {

            return 0;
        }

        double colorTotal = 0;

        int pairs = 0;

        for (int i = 0; i < items.size(); i++) {

            for (int j = i + 1;
                 j < items.size(); j++) {

                colorTotal += colorCompatibility(
                        items.get(i).color,
                        items.get(j).color
                );

                pairs++;
            }
        }

        double colorScore = pairs == 0
                ? 0.75
                : colorTotal / pairs;

        double occasionScore = 0;

        double seasonScore = 0;

        for (Clothing item : items) {

            occasionScore +=
                    occasionCompatibility(
                            item.occasion,
                            outfit.occasion
                    );

            seasonScore +=
                    seasonCompatibility(
                            item.season,
                            outfit.season
                    );
        }

        occasionScore /= items.size();

        seasonScore /= items.size();

        boolean hasBase = outfit.top != null
                && (
                outfit.bottom != null
                        || outfit.top.category.equals("Dresses")
                        || outfit.top.category.equals("Traditional")
        );

        double completeness = 0;

        if (hasBase) {

            completeness += 0.7;
        }

        if (outfit.shoes != null) {

            completeness += 0.2;
        }

        if (outfit.accessory != null) {

            completeness += 0.1;
        }

        double finalScore =
                colorScore * 40
                        + occasionScore * 30
                        + seasonScore * 20
                        + completeness * 10;

        return Math.min(
                100,
                (int) Math.round(finalScore)
        );
    }

    // COLOR HARMONY RULES

    private static double colorCompatibility(
            String first,
            String second) {

        if (first.equalsIgnoreCase(second)) {

            return 0.95;
        }

        if (NEUTRAL_COLORS.contains(first)
                || NEUTRAL_COLORS.contains(second)) {

            return 1.0;
        }

        if (first.equals("Multicolor")
                || second.equals("Multicolor")) {

            return 0.6;
        }

        if (matches(first, second, "Blue", "Orange")
                || matches(first, second, "Green", "Pink")
                || matches(first, second, "Purple", "Yellow")) {

            return 0.85;
        }

        if (matches(first, second, "Blue", "Green")
                || matches(first, second, "Pink", "Purple")
                || matches(first, second, "Red", "Orange")) {

            return 0.9;
        }

        return 0.45;
    }

    private static boolean matches(
            String first,
            String second,
            String a,
            String b) {

        return (
                first.equals(a)
                        && second.equals(b)
        ) || (
                first.equals(b)
                        && second.equals(a)
        );
    }

    // OCCASION MATCHING RULES

    private static double occasionCompatibility(
            String clothingOccasion,
            String selectedOccasion) {

        if (clothingOccasion.equalsIgnoreCase(
                selectedOccasion)) {

            return 1.0;
        }

        if (matches(
                clothingOccasion,
                selectedOccasion,
                "Casual",
                "University")) {

            return 0.9;
        }

        if (matches(
                clothingOccasion,
                selectedOccasion,
                "Office",
                "Formal")) {

            return 0.85;
        }

        if (matches(
                clothingOccasion,
                selectedOccasion,
                "Party",
                "Formal")) {

            return 0.65;
        }

        return 0.25;
    }

    // SEASON MATCHING RULES

    private static double seasonCompatibility(
            String clothingSeason,
            String selectedSeason) {

        if (clothingSeason.equals("All Seasons")
                || clothingSeason.equals(
                selectedSeason)) {

            return 1.0;
        }

        if (matches(
                clothingSeason,
                selectedSeason,
                "Summer",
                "Spring")
                || matches(
                clothingSeason,
                selectedSeason,
                "Winter",
                "Autumn")) {

            return 0.75;
        }

        return 0.2;
    }
}
