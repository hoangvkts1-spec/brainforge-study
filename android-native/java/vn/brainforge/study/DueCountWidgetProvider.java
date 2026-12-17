package vn.brainforge.study;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.widget.RemoteViews;

import org.json.JSONObject;

public class DueCountWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "vn.brainforge.study.ACTION_REFRESH_DUE_WIDGET";
    private static final String CAP_PREFS = "CapacitorStorage";
    private static final String KEY_SUMMARY = "bf_widget_summary";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && ACTION_REFRESH.equals(intent.getAction())) {
            updateAllWidgets(context);
        }
    }

    public static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName component = new ComponentName(context, DueCountWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(component);
        if (ids != null && ids.length > 0) {
            for (int id : ids) {
                updateWidget(context, manager, id);
            }
        }
    }

    private static int pendingFlags() {
        return PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
    }

    private static void updateWidget(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_due_count);

        SharedPreferences prefs = context.getSharedPreferences(CAP_PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_SUMMARY, null);

        int dueCount = 0;
        int estMin = 0;
        int doneToday = 0;
        int totalItems = 0;
        boolean lowEnergy = false;
        String topTrap = "";
        String updatedAt = "";
        boolean hasData = false;

        if (raw != null && !raw.trim().isEmpty()) {
            try {
                JSONObject obj = new JSONObject(raw);
                dueCount = obj.optInt("dueCount", 0);
                estMin = obj.optInt("estMin", 1);
                doneToday = obj.optInt("doneToday", 0);
                totalItems = obj.optInt("totalItems", 0);
                lowEnergy = obj.optBoolean("lowEnergy", false);
                topTrap = obj.optString("topTrap", "");
                updatedAt = obj.optString("updatedAt", "");
                hasData = true;
            } catch (Exception ignored) {
            }
        }

        if (!hasData) {
            views.setTextViewText(R.id.tv_due_main, "Mở BrainForge");
            views.setTextViewText(R.id.tv_due_meta, "Chạm để đồng bộ lịch ôn FSRS");
            views.setTextViewText(R.id.tv_due_footer, "Sẵn sàng học ngoại tuyến");
        } else {
            if (dueCount > 0) {
                views.setTextViewText(R.id.tv_due_main, dueCount + " câu cần ôn");
            } else {
                views.setTextViewText(R.id.tv_due_main, "Hết bài hôm nay!");
            }
            String modeTag = lowEnergy ? " • Giảm tải" : "";
            views.setTextViewText(
                    R.id.tv_due_meta,
                    "~" + Math.max(1, estMin) + " phút • Đã làm: " + doneToday + " / " + totalItems + modeTag
            );
            if (!topTrap.isEmpty()) {
                views.setTextViewText(R.id.tv_due_footer, "Điểm mù: " + topTrap);
            } else if (!updatedAt.isEmpty()) {
                views.setTextViewText(R.id.tv_due_footer, "Cập nhật " + updatedAt + " • Chạm để ôn ngay");
            } else {
                views.setTextViewText(R.id.tv_due_footer, "Chạm để bắt đầu phiên FSRS");
            }
        }

        // Open app when tapping widget container
        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(context, 101, openIntent, pendingFlags());
        views.setOnClickPendingIntent(R.id.widget_due_root, openPi);

        // Manual refresh button
        Intent refreshIntent = new Intent(context, DueCountWidgetProvider.class);
        refreshIntent.setAction(ACTION_REFRESH);
        PendingIntent refreshPi = PendingIntent.getBroadcast(context, 102, refreshIntent, pendingFlags());
        views.setOnClickPendingIntent(R.id.btn_due_refresh, refreshPi);

        manager.updateAppWidget(widgetId, views);
    }
}
