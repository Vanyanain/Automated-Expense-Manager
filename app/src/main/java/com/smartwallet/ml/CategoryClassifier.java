package com.smartwallet.ml;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rule-based merchant → category classifier with optional override layer
 * for learned mappings.
 *
 * Lookup order:
 *  1. Exact normalized name in {@link #overrides} (user-corrected or learned).
 *  2. Keyword match in seed dictionary {@link #SEED_KEYWORDS}.
 *  3. Default → {@link #DEFAULT_CATEGORY}.
 *
 * The seed dictionary is intentionally English-biased but includes a curated
 * set of common Indian, US, and European merchant brands. The repository layer
 * is expected to feed the {@link #overrides} map from the {@code merchant_rules}
 * table at startup.
 */
public class CategoryClassifier {

    public static final String DEFAULT_CATEGORY = "Other";

    /** Seed dictionary. Key = lowercase keyword. Value = canonical category name. */
    private static final Map<String, String> SEED_KEYWORDS = new HashMap<>();
    static {
        // Food & dining
        for (String k : Arrays.asList(
            "starbucks","mcdonald","mcdonalds","burger king","kfc","subway","domino",
            "pizza hut","papa john","chipotle","taco bell","wendy","dunkin","tim horton",
            "costa coffee","cafe coffee day","ccd","barista","chai point","chaayos",
            "haldiram","saravana","punjabi by nature","biryani","tandoor","cafe",
            "restaurant","bistro","grill","diner","kitchen","eatery","food court",
            "swiggy","zomato","uber eats","doordash","grubhub","deliveroo",
            "burger","pizza","kebab","sushi","ramen","noodle","bakery","boulangerie",
            "patisserie","pret a manger","wagamama","nando","five guys","shake shack",
            "in-n-out","panera","jamba juice","smoothie","ice cream","baskin robbins"
        )) SEED_KEYWORDS.put(k, "Food & Dining");

        // Groceries
        for (String k : Arrays.asList(
            "big bazaar","reliance fresh","more","dmart","spencers","star bazaar",
            "nature basket","big basket","grofers","blinkit","instamart","zepto",
            "walmart","target","kroger","whole foods","trader joe","aldi","lidl",
            "tesco","sainsbury","asda","morrisons","waitrose","carrefour","auchan",
            "grocer","grocery","supermarket","market","mart","food bazaar","fresh"
        )) SEED_KEYWORDS.put(k, "Groceries");

        // Transport / travel
        for (String k : Arrays.asList(
            "uber","ola","lyft","grab","didi","bolt","careem","cab","taxi","auto",
            "rapido","yulu","bounce","vogo",
            "irctc","indian railway","amtrak","sncf","db bahn","trenitalia","eurostar",
            "indigo","airindia","spicejet","vistara","goair","jet airways",
            "delta","united","american airlines","southwest","jetblue","frontier",
            "british airways","lufthansa","ryanair","easyjet","emirates","qatar",
            "ihg","marriott","hilton","hyatt","accor","airbnb","booking.com","oyo",
            "expedia","makemytrip","goibibo","cleartrip","yatra","trivago","kayak",
            "metro","subway","transit","bus","fuel","petrol","gas station","bp","shell",
            "indianoil","hp petrol","exxon","chevron","total","esso"
        )) SEED_KEYWORDS.put(k, "Travel & Transport");

        // Shopping
        for (String k : Arrays.asList(
            "amazon","flipkart","myntra","ajio","meesho","nykaa","tatacliq","snapdeal",
            "ebay","etsy","shein","zara","h&m","uniqlo","nike","adidas","puma",
            "decathlon","apple store","best buy","argos","john lewis","ikea","home depot",
            "lowes","bed bath","macy","nordstrom","kohl","walmart.com","target.com",
            "shopping","store","mart","mall","mall of"
        )) SEED_KEYWORDS.put(k, "Shopping");

        // Bills & utilities
        for (String k : Arrays.asList(
            "electricity","electric","water","gas bill","gasworks","tata power","bses",
            "reliance energy","airtel","jio","vodafone","vi","bsnl","mtnl","verizon",
            "at&t","t-mobile","comcast","xfinity","spectrum","cox","sky","virgin media",
            "internet","broadband","wifi","mobile bill","postpaid","prepaid","utility"
        )) SEED_KEYWORDS.put(k, "Bills & Utilities");

        // Entertainment
        for (String k : Arrays.asList(
            "netflix","prime video","disney+","hotstar","sony liv","zee5","jio cinema",
            "voot","mx player","spotify","apple music","gaana","wynk","jiosaavn","pandora",
            "youtube premium","hbo","peacock","paramount","hulu","crunchyroll","funimation",
            "twitch","steam","epic games","playstation","xbox","nintendo","cinema",
            "pvr","inox","cinepolis","amc","regal","cineworld","odeon","vue","bookmyshow"
        )) SEED_KEYWORDS.put(k, "Entertainment");

        // Health
        for (String k : Arrays.asList(
            "apollo","fortis","max hospital","aiims","manipal","medanta","narayana",
            "pharmacy","chemist","apollo pharmacy","medplus","netmeds","1mg","pharmeasy",
            "cvs","walgreens","rite aid","boots","tesco pharmacy","clinic","hospital",
            "doctor","dental","optician","lenskart","specsavers","practo","cult.fit",
            "gym","fitness","yoga","crossfit"
        )) SEED_KEYWORDS.put(k, "Health & Fitness");

        // Education
        for (String k : Arrays.asList(
            "udemy","coursera","edx","skillshare","linkedin learning","pluralsight",
            "byju","unacademy","vedantu","khan academy","duolingo","masterclass",
            "school","college","university","tuition","textbook","library"
        )) SEED_KEYWORDS.put(k, "Education");

        // Income/transfer related (used when income flag is set elsewhere)
        for (String k : Arrays.asList(
            "salary","payroll","stipend","refund","cashback","dividend","interest"
        )) SEED_KEYWORDS.put(k, "Income");
    }

    /** Sorted by length DESC so longer (more specific) keywords win. */
    private static final List<String> SORTED_KEYS;
    static {
        SORTED_KEYS = new java.util.ArrayList<>(SEED_KEYWORDS.keySet());
        SORTED_KEYS.sort((a, b) -> Integer.compare(b.length(), a.length()));
    }

    /** User/learned overrides: normalizedMerchantName → categoryName. */
    // Concurrent: populated from a background thread at startup while classify() may read on the UI thread.
    private final Map<String, String> overrides = new java.util.concurrent.ConcurrentHashMap<>();

    public CategoryClassifier() { }

    public CategoryClassifier(@NonNull Map<String, String> overrides) {
        this.overrides.putAll(overrides);
    }

    /** Set or update a learned override (called after user re-categorizes). */
    public void learn(@NonNull String merchantName, @NonNull String categoryName) {
        overrides.put(normalize(merchantName), categoryName);
    }

    /**
     * Classify a merchant. Returns the best category match, or
     * {@link #DEFAULT_CATEGORY} if nothing matches.
     */
    @NonNull
    public Classification classify(@Nullable String merchantName) {
        if (merchantName == null || merchantName.trim().isEmpty()) {
            return new Classification(DEFAULT_CATEGORY, 0.0f, "default");
        }
        String norm = normalize(merchantName);

        // 1. Exact override
        String override = overrides.get(norm);
        if (override != null) {
            return new Classification(override, 1.0f, "override");
        }

        // 2. Keyword match (longest first)
        for (String keyword : SORTED_KEYS) {
            if (norm.contains(keyword)) {
                float conf = Math.min(0.95f, 0.55f + 0.04f * keyword.length());
                return new Classification(SEED_KEYWORDS.get(keyword), conf, "keyword:" + keyword);
            }
        }

        // 3. Default
        return new Classification(DEFAULT_CATEGORY, 0.1f, "default");
    }

    /** Strip punctuation, collapse spaces, lowercase. */
    public static String normalize(@NonNull String s) {
        return s.toLowerCase(Locale.ROOT)
                .replaceAll("['`’.,!?#&_\\-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    /** All canonical category names this classifier may emit. */
    public static List<String> allCategoryNames() {
        return Collections.unmodifiableList(Arrays.asList(
            "Food & Dining", "Groceries", "Travel & Transport", "Shopping",
            "Bills & Utilities", "Entertainment", "Health & Fitness", "Education",
            "Income", "Other"
        ));
    }

    /** Result of classification. */
    public static class Classification {
        public final String category;
        public final float confidence;
        public final String reason;
        public Classification(String category, float confidence, String reason) {
            this.category = category;
            this.confidence = confidence;
            this.reason = reason;
        }
    }
}
