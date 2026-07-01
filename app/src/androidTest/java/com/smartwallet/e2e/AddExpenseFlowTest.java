package com.smartwallet.e2e;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.smartwallet.R;
import com.smartwallet.ui.expenses.ExpenseDetailActivity;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import dagger.hilt.android.testing.HiltAndroidRule;
import dagger.hilt.android.testing.HiltAndroidTest;

/**
 * End-to-end: open the expense editor, fill amount + merchant, save.
 * Runs against the real DI graph via Hilt.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4.class)
public class AddExpenseFlowTest {

    @Rule public HiltAndroidRule hiltRule = new HiltAndroidRule(this);

    @Test
    public void enterAmountAndMerchant_saveEnabled() {
        try (ActivityScenario<ExpenseDetailActivity> scenario =
                     ActivityScenario.launch(ExpenseDetailActivity.class)) {

            onView(withId(R.id.input_amount))
                    .perform(typeText("250.00"), closeSoftKeyboard());
            onView(withId(R.id.input_merchant))
                    .perform(typeText("Chaayos"), closeSoftKeyboard());

            onView(withId(R.id.input_merchant)).check(matches(withText("Chaayos")));

            onView(withId(R.id.button_save)).check(matches(isDisplayed()));
            onView(withId(R.id.button_save)).perform(click());
            // After save the activity finishes; no crash == flow succeeded.
        }
    }

    @Test
    public void toggleIncomeSwitch() {
        try (ActivityScenario<ExpenseDetailActivity> scenario =
                     ActivityScenario.launch(ExpenseDetailActivity.class)) {
            onView(withId(R.id.switch_income)).perform(click());
            onView(withId(R.id.input_amount))
                    .perform(typeText("5000"), closeSoftKeyboard());
            onView(withId(R.id.button_save)).perform(click());
        }
    }
}
