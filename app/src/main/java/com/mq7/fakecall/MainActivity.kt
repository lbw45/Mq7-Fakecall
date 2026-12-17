package com.mq7.fakecall

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.mq7.fakecall.ui.CallSetupScreen
import com.mq7.fakecall.ui.theme.Mq7FakecallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Mq7FakecallTheme {
                CallSetupScreen()
            }
        }
    }
}
