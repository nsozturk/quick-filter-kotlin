package dev.nsozturk.quickfilter.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.nsozturk.quickfilter.app.compose.ComposeDemoActivity
import dev.nsozturk.quickfilter.app.views.ViewsDemoActivity

/**
 * Launcher screen for the quickfilter example app: pick which UI layer to exercise --
 * classic Android Views ([ViewsDemoActivity], drilldown + master-detail side panel) or Jetpack
 * Compose ([ComposeDemoActivity], master-detail side panel + bottom sheet).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LauncherScreen()
                }
            }
        }
    }
}

@Composable
private fun LauncherScreen() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(text = "quick-filter (Kotlin)", style = MaterialTheme.typography.headlineSmall)
        Text(text = "Pick a UI layer to exercise:", style = MaterialTheme.typography.bodyMedium)

        Button(
            onClick = { context.startActivity(Intent(context, ViewsDemoActivity::class.java)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Views Demo (drilldown + master-detail)")
        }

        Button(
            onClick = { context.startActivity(Intent(context, ComposeDemoActivity::class.java)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Compose Demo (master-detail + sheet)")
        }
    }
}
