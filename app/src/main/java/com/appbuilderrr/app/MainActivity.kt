package com.appbuilderrr.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.appbuilderrr.app.ui.AppBuilderViewModel
import com.appbuilderrr.app.ui.screens.BuildScreen
import com.appbuilderrr.app.ui.screens.CodeScreen
import com.appbuilderrr.app.ui.screens.CreateScreen
import com.appbuilderrr.app.ui.screens.PreviewScreen
import com.appbuilderrr.app.ui.screens.SettingsScreen
import com.appbuilderrr.app.ui.theme.AppBuilderRRTheme
import com.appbuilderrr.app.ui.theme.GlassBackground

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppBuilderRRTheme {
                AppBuilderRRRoot()
            }
        }
    }
}

@Composable
private fun AppBuilderRRRoot(viewModel: AppBuilderViewModel = viewModel()) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        "Create" to Icons.Rounded.AutoAwesome,
        "Preview" to Icons.Rounded.PhoneAndroid,
        "Code" to Icons.Rounded.Code,
        "Export" to Icons.Rounded.Folder,
        "Settings" to Icons.Rounded.Settings
    )

    GlassBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    NavigationBar(containerColor = Color.Transparent) {
                        tabs.forEachIndexed { index, (title, icon) ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(icon, contentDescription = title) },
                                label = { Text(title, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                viewModel.errorMessage?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                viewModel.statusMessage?.let { msg ->
                    Surface(
                        color = Color(0xFF00E676).copy(alpha = 0.18f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            color = Color(0xFF00E676),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith
                            fadeOut(animationSpec = tween(180))
                    },
                    label = "TabTransition",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        0 -> CreateScreen(
                            viewModel = viewModel,
                            onGenerated = { selectedTab = 1 }
                        )
                        1 -> PreviewScreen(
                            viewModel = viewModel,
                            onGoToExport = { selectedTab = 3 }
                        )
                        2 -> CodeScreen(
                            viewModel = viewModel,
                            onGoToExport = { selectedTab = 3 }
                        )
                        3 -> BuildScreen(viewModel = viewModel)
                        4 -> SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
