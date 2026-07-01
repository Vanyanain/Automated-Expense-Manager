package com.smartwallet.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import com.smartwallet.R;
import com.smartwallet.data.local.dao.ExpenseDao;
import com.smartwallet.data.local.entity.ExpenseEntity;
import com.smartwallet.util.AppExecutors;
import com.smartwallet.util.MoneyUtil;

import dagger.hilt.android.EntryPointAccessors;
import dagger.hilt.EntryPoint;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

/**
 * Home-screen quick-add widget. Shows the most recent expense and an Add button
 * that launches the scan flow through {@link WidgetAddActivity}. Reads the
 * latest expense off the main thread via a Hilt entry point (AppWidgetProvider
 * can't use @AndroidEntryPoint field injection).
 */
public class QuickAddWidgetProvider extends AppWidgetProvider {

    @EntryPoint
    @InstallIn(SingletonComponent.class)
    interface WidgetEntryPoint {
        ExpenseDao expenseDao();
        AppExecutors appExecutors();
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] ids) {
        WidgetEntryPoint ep = EntryPointAccessors.fromApplication(
                context.getApplicationContext(), WidgetEntryPoint.class);
        ExpenseDao dao = ep.expenseDao();
        AppExecutors executors = ep.appExecutors();

        for (int id : ids) {
            executors.disk().execute(() -> {
                ExpenseEntity latest = dao.getLatestSync();
                String summary = latest != null
                        ? MoneyUtil.format(latest.amountMinor, latest.currency)
                          + " · " + latest.merchantName
                        : context.getString(R.string.widget_no_expenses);
                executors.main().execute(() -> render(context, mgr, id, summary));
            });
        }
    }

    private void render(Context context, AppWidgetManager mgr, int id, String summary) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_quick_add);
        views.setTextViewText(R.id.widget_last_expense, summary);

        Intent intent = new Intent(context, WidgetAddActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pi = PendingIntent.getActivity(context, id, intent, flags);
        views.setOnClickPendingIntent(R.id.widget_add_button, pi);
        views.setOnClickPendingIntent(R.id.widget_root, pi);

        mgr.updateAppWidget(id, views);
    }
}
