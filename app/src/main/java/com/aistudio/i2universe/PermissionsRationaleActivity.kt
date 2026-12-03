package com.aistudio.i2universe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.ui.theme.I2UniverseTheme

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            I2UniverseTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "I² Universe — Health Connect Privacy",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "I² Universe reads your daily step count and sleep duration solely when you tap Sync in Habits & Support so you can log wellness without manual typing. Your partner only sees wellness summaries if you explicitly opt in inside your Consent Matrix.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = { finish() }) {
                            Text("Back to App")
                        }
                    }
                }
            }
        }
    }
}
