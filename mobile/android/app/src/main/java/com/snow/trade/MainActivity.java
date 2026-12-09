package com.snow.trade;

import android.os.Bundle;

import androidx.core.view.WindowCompat;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 让网页内容布局在状态栏之内，避免顶栏的“返回/刷新”等按钮被状态栏遮挡
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
    }
}
