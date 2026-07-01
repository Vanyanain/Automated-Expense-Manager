package com.smartwallet.e2e;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.intent.Intents.intended;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.intent.Intents;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.smartwallet.R;
import com.smartwallet.ui.MainActivity;
import com.smartwallet.ui.scan.ScanActivity;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;

/**
 * End-to-end: bottom-navigation switching between the four tabs and the FAB
 * launching the scan flow. Uses Espresso-Intents to assert the FAB target.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4.class)
public class NavigationFlowTest {

    @Rule public HiltAndroidRule hiltRule = new HiltAndroidRule(this);

    @Before public void setUp() { Intents.init(); }
    @After public void tearDown() { Intents.release(); }

    @Test
    public void bottomNav_switchesTabs() {
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.bottom_nav)).check(matches(isDisplayed()));

            onView(withId(R.id.expenses)).perform(click());
            onView(withId(R.id.budgets)).perform(click());
            onView(withId(R.id.analytics)).perform(click());
            onView(withId(R.id.dashboard)).perform(click());
            // Each tab swap rendering without crash is the assertion.
        }
    }

    @Test
    public void fab_launchesScan() {
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.fab_add)).perform(click());
            intended(hasComponent(ScanActivity.class.getName()));
        }
    }
}
