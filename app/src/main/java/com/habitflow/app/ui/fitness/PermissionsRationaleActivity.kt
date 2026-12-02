package com.habitflow.app.ui.fitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.habitflow.app.data.preferences.ThemeMode
import com.habitflow.app.ui.components.ForestCard
import com.habitflow.app.ui.theme.HabitFlowTheme
import com.habitflow.app.ui.theme.HabitFlowThemeTokens

/**
 * Privacy rationale Activity required by Android Health Connect when users inspect
 * why HabitFlow requests read-only fitness permissions.
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HabitFlowTheme(themeMode = ThemeMode.DARK) {
                val tokens = HabitFlowThemeTokens.colors
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "HabitFlow Health Data Privacy",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    ForestCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "How HabitFlow uses Health Connect",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "HabitFlow reads only the fitness metrics you authorize (steps, distance, active/total calories, exercise sessions, heart rate, and speed) directly from on-device Health Connect storage to display your personal fitness summaries and charts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.mutedText
                        )
                    }
                    ForestCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "100% On-Device & Read-Only",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "• HabitFlow never uploads, sells, or shares your health records with any backend or third party.\n• Imported summaries stay locally on your device.\n• You can delete locally imported fitness records in Settings without affecting Health Connect.\n• You can revoke permissions at any time in Android Health Connect settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { finish() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.vibrantAccent)
                    ) {
                        Text("Close", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}
