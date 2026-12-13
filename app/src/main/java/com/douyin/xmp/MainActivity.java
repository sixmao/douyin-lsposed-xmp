package com.douyin.xmp;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText("抖音 _10_xmp.png -> _12_xmp.png\n\n"
                + "作用域: com.ss.android.ugc.aweme / .lite\n"
                + "规则: 正则 _10_xmp\\.png 替换为 _12_xmp.png\n"
                + "在 LSPosed 中启用本模块并勾选抖音，重启抖音生效。");
        tv.setTextSize(16);
        tv.setPadding(48, 48, 48, 48);
        setContentView(tv);
    }
}
