package com.smartwallet;

import android.app.Application;
import android.content.Context;

import androidx.test.runner.AndroidJUnitRunner;

import dagger.hilt.android.testing.HiltTestApplication;

/**
 * Custom instrumentation runner that swaps the real {@link SmartWalletApp} for
 * Hilt's {@link HiltTestApplication}, so @HiltAndroidTest classes get an
 * injectable test component. Referenced by build.gradle's
 * testInstrumentationRunner.
 */
public class HiltTestRunner extends AndroidJUnitRunner {
    @Override
    public Application newApplication(ClassLoader cl, String name, Context context)
            throws ClassNotFoundException, IllegalAccessException, InstantiationException {
        return super.newApplication(cl, HiltTestApplication.class.getName(), context);
    }
}
