package com.smartwallet.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CategoryClassifierTest {

    @Test
    public void classifies_known_food_merchant() {
        CategoryClassifier c = new CategoryClassifier();
        CategoryClassifier.Classification r = c.classify("Starbucks Coffee");
        assertEquals("Food & Dining", r.category);
        assertTrue(r.confidence > 0.7f);
    }

    @Test
    public void classifies_swiggy_as_food_dining() {
        CategoryClassifier c = new CategoryClassifier();
        assertEquals("Food & Dining", c.classify("SWIGGY").category);
    }

    @Test
    public void classifies_uber_as_travel() {
        CategoryClassifier c = new CategoryClassifier();
        assertEquals("Travel & Transport", c.classify("UBER INDIA").category);
    }

    @Test
    public void classifies_amazon_as_shopping() {
        CategoryClassifier c = new CategoryClassifier();
        assertEquals("Shopping", c.classify("Amazon").category);
    }

    @Test
    public void classifies_netflix_as_entertainment() {
        CategoryClassifier c = new CategoryClassifier();
        assertEquals("Entertainment", c.classify("Netflix.com").category);
    }

    @Test
    public void classifies_pharmacy_as_health() {
        CategoryClassifier c = new CategoryClassifier();
        assertEquals("Health & Fitness", c.classify("Apollo Pharmacy").category);
    }

    @Test
    public void unknown_merchant_returns_other_with_low_confidence() {
        CategoryClassifier c = new CategoryClassifier();
        CategoryClassifier.Classification r = c.classify("Asdf Random Vendor");
        assertEquals("Other", r.category);
        assertTrue(r.confidence < 0.5f);
    }

    @Test
    public void empty_input_returns_default() {
        CategoryClassifier c = new CategoryClassifier();
        assertEquals("Other", c.classify("").category);
        assertEquals("Other", c.classify(null).category);
    }

    @Test
    public void user_override_beats_seed_dictionary() {
        CategoryClassifier c = new CategoryClassifier();
        c.learn("Starbucks", "Custom Coffee Bucket");
        assertEquals("Custom Coffee Bucket", c.classify("Starbucks").category);
    }

    @Test
    public void longer_keyword_wins_over_shorter() {
        // "pizza hut" should win over "pizza" if both matched, because it's more specific.
        CategoryClassifier c = new CategoryClassifier();
        CategoryClassifier.Classification r = c.classify("Pizza Hut Express");
        assertEquals("Food & Dining", r.category);
        assertTrue(r.reason.contains("pizza hut"));
    }

    @Test
    public void normalize_lowercases_and_strips() {
        assertEquals("mcdonald s", CategoryClassifier.normalize("McDonald's"));
        assertEquals("big bazaar", CategoryClassifier.normalize("BIG-BAZAAR"));
    }
}
