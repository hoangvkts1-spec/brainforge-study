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

import org.json.JSONArray;
import org.json.JSONObject;

public class RecallCardWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_NEXT_CARD = "vn.brainforge.study.ACTION_NEXT_RECALL_CARD";
    public static final String ACTION_TOGGLE_ANSWER = "vn.brainforge.study.ACTION_TOGGLE_RECALL_ANSWER";
    private static final String CAP_PREFS = "CapacitorStorage";
    private static final String KEY_CARDS = "bf_widget_cards";
    private static final String WIDGET_PREFS = "BrainForgeRecallWidgetState";
    private static final String KEY_INDEX = "card_index";
    private static final String KEY_REVEALED = "card_revealed";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // Rotate card automatically on scheduled system update tick
        SharedPreferences wPrefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE);
        int idx = wPrefs.getInt(KEY_INDEX, 0);
        wPrefs.edit().putInt(KEY_INDEX, idx + 1).putBoolean(KEY_REVEALED, false).apply();

        for (int appWidgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        SharedPreferences wPrefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE);

        if (ACTION_NEXT_CARD.equals(action)) {
            int idx = wPrefs.getInt(KEY_INDEX, 0);
            wPrefs.edit().putInt(KEY_INDEX, idx + 1).putBoolean(KEY_REVEALED, false).apply();
            updateAllWidgets(context);
        } else if (ACTION_TOGGLE_ANSWER.equals(action)) {
            boolean rev = wPrefs.getBoolean(KEY_REVEALED, false);
            wPrefs.edit().putBoolean(KEY_REVEALED, !rev).apply();
            updateAllWidgets(context);
        }
    }

    public static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName component = new ComponentName(context, RecallCardWidgetProvider.class);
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
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_recall_card);

        SharedPreferences capPrefs = context.getSharedPreferences(CAP_PREFS, Context.MODE_PRIVATE);
        SharedPreferences wPrefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE);
        String raw = capPrefs.getString(KEY_CARDS, null);
        boolean revealed = wPrefs.getBoolean(KEY_REVEALED, false);

        JSONArray arr = null;
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                arr = new JSONArray(raw);
            } catch (Exception ignored) {
            }
        }

        if (arr == null || arr.length() == 0) {
            views.setTextViewText(R.id.tv_recall_topic, "BrainForge • Thẻ nhắc nhớ");
            views.setTextViewText(R.id.tv_recall_index, "0/0");
            views.setTextViewText(R.id.tv_recall_front, "Mở BrainForge lần đầu để nạp bộ thẻ xoay vòng nhắc nhớ.");
            views.setTextViewText(R.id.tv_recall_back, "Hỗ trợ xem nhanh từ vựng, bẫy tư duy & khái niệm chuyên môn.");
            views.setTextViewText(R.id.btn_recall_toggle, "Xem đáp án");
        } else {
            int len = arr.length();
            int rawIdx = wPrefs.getInt(KEY_INDEX, 0);
            int idx = ((rawIdx % len) + len) % len;
            JSONObject card = arr.optJSONObject(idx);
            if (card != null) {
                String topic = card.optString("topicShort", "Ôn nhanh");
                String typeLabel = card.optString("typeLabel", "Thẻ");
                String front = card.optString("front", "");
                String back = card.optString("back", "");
                String hint = card.optString("hint", "");

                views.setTextViewText(R.id.tv_recall_topic, topic + " • " + typeLabel);
                views.setTextViewText(R.id.tv_recall_index, (idx + 1) + "/" + len);
                views.setTextViewText(R.id.tv_recall_front, front);

                if (revealed) {
                    views.setTextViewText(R.id.tv_recall_back, "Đáp án: " + back);
                    views.setTextViewText(R.id.btn_recall_toggle, "Ẩn đáp án");
                } else {
                    String preview = !hint.isEmpty()
                            ? "Gợi ý: " + hint
                            : "Tự nhẩm đáp án rồi chạm 'Xem đáp án'";
                    views.setTextViewText(R.id.tv_recall_back, preview);
                    views.setTextViewText(R.id.btn_recall_toggle, "Xem đáp án");
                }
            }
        }

        // Tap top/content area -> open app
        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(context, 201, openIntent, pendingFlags());
        views.setOnClickPendingIntent(R.id.recall_content_area, openPi);

        // Toggle answer
        Intent toggleIntent = new Intent(context, RecallCardWidgetProvider.class);
        toggleIntent.setAction(ACTION_TOGGLE_ANSWER);
        PendingIntent togglePi = PendingIntent.getBroadcast(context, 202, toggleIntent, pendingFlags());
        views.setOnClickPendingIntent(R.id.btn_recall_toggle, togglePi);

        // Next card
        Intent nextIntent = new Intent(context, RecallCardWidgetProvider.class);
        nextIntent.setAction(ACTION_NEXT_CARD);
        PendingIntent nextPi = PendingIntent.getBroadcast(context, 203, nextIntent, pendingFlags());
        views.setOnClickPendingIntent(R.id.btn_recall_next, nextPi);

        manager.updateAppWidget(widgetId, views);
    }
}
