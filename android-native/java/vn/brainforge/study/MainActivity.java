package vn.brainforge.study;

import android.os.Bundle;
import android.view.WindowManager;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Block screenshots, screen recording, and blank out Recent Apps thumbnail
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    @Override
    public void onPause() {
        super.onPause();
        DueCountWidgetProvider.updateAllWidgets(this);
        RecallCardWidgetProvider.updateAllWidgets(this);
    }

    @Override
    public void onStop() {
        super.onStop();
        DueCountWidgetProvider.updateAllWidgets(this);
        RecallCardWidgetProvider.updateAllWidgets(this);
    }
}
