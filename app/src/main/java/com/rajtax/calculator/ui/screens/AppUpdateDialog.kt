package com.rajtax.calculator.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rajtax.calculator.update.ApkInstallLaunchResult
import com.rajtax.calculator.update.AppUpdateInfo
import com.rajtax.calculator.update.GitHubUpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AppUpdateDialog(
    update: AppUpdateInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isDownloading by remember(update) { mutableStateOf(false) }
    var progressPct by remember(update) { mutableIntStateOf(0) }
    var downloadedApk by remember(update) { mutableStateOf<File?>(null) }
    var statusMessage by remember(update) { mutableStateOf<String?>(null) }

    val tryLaunchInstall: (File) -> Unit = { file ->
        when (val res = GitHubUpdateChecker.launchApkInstaller(context, file)) {
            is ApkInstallLaunchResult.LaunchedInstaller -> {
                statusMessage = "इंस्टॉलर खुल गया है — कृपया Update दबाएँ।"
            }
            is ApkInstallLaunchResult.NeedsUnknownSourcePermission -> {
                statusMessage = "कृपया 'Allow from this source' चालू करें, फिर नीचे 'अब इंस्टॉल करें' दबाएँ।"
            }
            is ApkInstallLaunchResult.Failed -> {
                statusMessage = res.message
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF0B1E4B), Color(0xFF059669))
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "नया ऐप अपडेट उपलब्ध है!",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = update.releaseTitle,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .heightIn(max = 390.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Text("आपका वर्जन", fontSize = 10.sp, color = Color(0xFF64748B))
                                Text(
                                    "v${update.currentVersionName} (${update.currentVersionCode})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF334155)
                                )
                            }
                        }
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Text("नया वर्जन", fontSize = 10.sp, color = Color(0xFF047857))
                                Text(
                                    update.displayVersionLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF065F46)
                                )
                            }
                        }
                    }

                    if (update.releaseNotes.isNotBlank()) {
                        Surface(
                            color = Color(0xFFF8FAFF),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFDBEAFE)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "नए अपडेट में क्या बदला है:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF0F2D6B)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = update.releaseNotes,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = Color(0xFF334155)
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color(0xFFFFFBEB),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "इंटरनेट का उपयोग केवल GitHub से अपडेट जाँचने/डाउनलोड करने हेतु होता है। आपका डेटा 100% ऑफलाइन डिवाइस पर ही सुरक्षित है।",
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = Color(0xFF78350F)
                            )
                        }
                    }

                    if (isDownloading) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { (progressPct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                            Text(
                                text = "अपडेट APK डाउनलोड हो रहा है... $progressPct%",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0F2D6B)
                            )
                        }
                    }

                    statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1D4ED8)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isDownloading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Text("बाद में", fontWeight = FontWeight.SemiBold)
                        }

                        val readyApk = downloadedApk
                        if (readyApk != null && readyApk.exists()) {
                            Button(
                                onClick = { tryLaunchInstall(readyApk) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                                modifier = Modifier.weight(1.45f).height(46.dp)
                            ) {
                                Text("अब इंस्टॉल करें", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                enabled = !isDownloading,
                                onClick = {
                                    isDownloading = true
                                    progressPct = 0
                                    statusMessage = null
                                    scope.launch {
                                        val dlRes = runCatching {
                                            withContext(Dispatchers.IO) {
                                                GitHubUpdateChecker.downloadApkToCache(
                                                    context = context,
                                                    apkUrl = update.apkDownloadUrl,
                                                    onProgress = { pct -> progressPct = pct }
                                                )
                                            }
                                        }
                                        isDownloading = false
                                        dlRes.onSuccess { file ->
                                            downloadedApk = file
                                            tryLaunchInstall(file)
                                        }.onFailure { err ->
                                            statusMessage = "डाउनलोड विफल: ${err.message} — नीचे ब्राउज़र से डाउनलोड करें।"
                                            Toast.makeText(
                                                context,
                                                "डाउनलोड में समस्या आई, ब्राउज़र विकल्प आज़माएँ",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F2D6B)),
                                modifier = Modifier.weight(1.45f).height(46.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("अभी अपडेट करें", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(update.apkDownloadUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("या GitHub ब्राउज़र से सीधा डाउनलोड करें", fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}
