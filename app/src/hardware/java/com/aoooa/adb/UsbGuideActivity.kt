package com.aoooa.adb

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

class UsbGuideActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(TextView(this).apply {
            id = android.R.id.text1
            gravity = Gravity.CENTER
            textSize = 22f
            setPadding(36, 36, 36, 36)
        })
    }
}
