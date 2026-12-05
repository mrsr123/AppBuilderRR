package com.appbuilderrr.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.appbuilderrr.app.R
import com.appbuilderrr.app.network.InputMode
import com.appbuilderrr.app.ui.AppBuilderViewModel
import com.appbuilderrr.app.ui.theme.GlassCard

private val accentPresets = listOf(
    "#7C4DFF" to Color(0xFF7C4DFF),
    "#00E5FF" to Color(0xFF00E5FF),
    "#FF4081" to Color(0xFFFF4081),
    "#00E676" to Color(0xFF00E676),
    "#FF9100" to Color(0xFFFF9100)
)

@Composable
fun CreateScreen(
    viewModel: AppBuilderViewModel,
    onGenerated: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_app_logo),
                    contentDescription = "App Builder RR Logo",
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column {
                    Text(
                        text = "App Builder RR",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Prompt বা HTML → Live Preview & Kotlin Native",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = viewModel.inputMode == InputMode.PROMPT,
                        onClick = { viewModel.inputMode = InputMode.PROMPT },
                        label = { Text("AI Prompt (বাংলা/EN)") },
                        leadingIcon = {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = viewModel.inputMode == InputMode.HTML,
                        onClick = { viewModel.inputMode = InputMode.HTML },
                        label = { Text("HTML → Native") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = viewModel.appName,
                        onValueChange = { viewModel.appName = it },
                        label = { Text("App Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = viewModel.packageName,
                        onValueChange = { viewModel.packageName = it },
                        label = { Text("Package Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Theme:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    accentPresets.forEach { (hex, color) ->
                        val selected = viewModel.primaryColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) Modifier.border(2.5.dp, Color.White, CircleShape)
                                    else Modifier
                                )
                                .clickable { viewModel.primaryColorHex = hex }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (viewModel.inputMode == InputMode.PROMPT) {
                AssistChip(
                    onClick = {
                        viewModel.appName = "Bangla Todo"
                        viewModel.packageName = "com.rr.banglatodo"
                        viewModel.userInput = "একটা সুন্দর গ্লাসমরফিজম ডার্ক মোড বাংলা টাস্ক ম্যানেজার অ্যাপ বানাও যেখানে নতুন কাজ যোগ করা, সম্পন্ন মার্ক করা এবং ডিলিট করা যাবে।"
                    },
                    label = { Text("বাংলা টাস্ক অ্যাপ") }
                )
                AssistChip(
                    onClick = {
                        viewModel.appName = "Smart Calc"
                        viewModel.packageName = "com.rr.smartcalc"
                        viewModel.userInput = "Build a smooth glassmorphic scientific calculator app with glowing buttons, calculation history, and clean dark UI."
                    },
                    label = { Text("Calculator App") }
                )
                AssistChip(
                    onClick = {
                        viewModel.appName = "Expense Tracker"
                        viewModel.packageName = "com.rr.expense"
                        viewModel.userInput = "একটা দৈনিক খরচ হিসাব রাখার অ্যাপ বানাও যেখানে ক্যাটাগরি অনুযায়ী আয়-ব্যয় যোগ ও মোট ব্যালেন্স দেখা যাবে।"
                    },
                    label = { Text("খরচের হিসাব অ্যাপ") }
                )
            } else {
                AssistChip(
                    onClick = {
                        viewModel.appName = "HTML Card App"
                        viewModel.packageName = "com.rr.htmlcard"
                        viewModel.userInput = """
                            <div style="padding:24px; background:#0d1124; color:white; font-family:sans-serif;">
                              <h2>স্বাগতম</h2>
                              <p>আপনার নাম লিখুন এবং সাবমিট করুন</p>
                              <input id="name" placeholder="নাম লিখুন" style="padding:10px; width:100%; border-radius:10px;" />
                              <button onclick="document.getElementById('out').innerText='হ্যালো ' + document.getElementById('name').value" style="margin-top:12px; padding:12px 20px; border-radius:10px; background:#7C4DFF; color:white; border:none;">সাবমিট</button>
                              <p id="out"></p>
                            </div>
                        """.trimIndent()
                    },
                    label = { Text("Sample HTML Form") }
                )
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = viewModel.userInput,
                onValueChange = { viewModel.userInput = it },
                label = {
                    Text(
                        if (viewModel.inputMode == InputMode.PROMPT)
                            "আপনার অ্যাপের বিবরণ লিখুন (বাংলা বা ইংরেজিতে)..."
                        else
                            "HTML / CSS / JS কোড এখানে পেস্ট করুন..."
                    )
                },
                minLines = 7,
                maxLines = 13,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = { viewModel.generateApp(onSuccess = onGenerated) },
            enabled = !viewModel.isGenerating,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            if (viewModel.isGenerating) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("অ্যাপ ও লাইভ প্রিভিউ তৈরি হচ্ছে...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate App & Preview", fontWeight = FontWeight.Bold)
            }
        }
    }
}
