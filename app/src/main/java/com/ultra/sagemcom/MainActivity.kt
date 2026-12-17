package com.ultra.sagemcom

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF00E5FF), background = Color(0xFF080D1A))) {
                NativeSagemcomApp()
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeSagemcomApp() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var rsrp by remember { mutableStateOf("-- dBm") }
    var sinr by remember { mutableStateOf("-- dB") }
    var rsrq by remember { mutableStateOf("-- dB") }
    var pci by remember { mutableStateOf("--") }
    var ping by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableDoubleStateOf(0.0) }
    var testing by remember { mutableStateOf(false) }

    val webView = remember {
        WebView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            loadUrl("http://192.168.1.1")
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2500)
            webView.evaluateJavascript("(function(){return document.body?document.body.innerText:'';})();") { raw ->
                val t = raw ?: ""
                Regex("""RSRP\s*[:\-]?\s*(-?\d+\s*dBm)""", RegexOption.IGNORE_CASE).find(t)?.let { rsrp = it.groupValues[1] }
                Regex("""SINR\s*[:\-]?\s*(-?\d+(\.\d+)?\s*dB)""", RegexOption.IGNORE_CASE).find(t)?.let { sinr = it.groupValues[1] }
                Regex("""RSRQ\s*[:\-]?\s*(-?\d+\s*dB)""", RegexOption.IGNORE_CASE).find(t)?.let { rsrq = it.groupValues[1] }
                Regex("""PCI\s*[:\-]?\s*(\d+)""", RegexOption.IGNORE_CASE).find(t)?.let { pci = it.groupValues[1] }
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFF080D1A),
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFF080D1A)),
                title = { Text("SAGEMCOM 5866T PRO", fontWeight = FontWeight.Black, color = Color.White, fontSize = 17.sp) },
                actions = {
                    IconButton(onClick = {
                        webView.evaluateJavascript("document.querySelectorAll('button,a,span').forEach(e=>{if((e.innerText||'').toLowerCase().includes('reboot'))e.click();});", null)
                        Toast.makeText(ctx, "جاري إعادة التشغيل...", Toast.LENGTH_SHORT).show()
                    }) { Icon(Icons.Default.PowerSettingsNew, null, tint = Color(0xFFFF1744)) }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF11192E)) {
                listOf("الرئيسية", "الترددات", "الأدوات", "الراوتر").forEachIndexed { idx, title ->
                    val icon = listOf(Icons.Default.Dashboard, Icons.Default.CellTower, Icons.Default.Tune, Icons.Default.Language)[idx]
                    NavigationBarItem(selected = tab == idx, onClick = { tab = idx }, icon = { Icon(icon, null) }, label = { Text(title, fontSize = 11.sp) })
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
            if (tab != 3) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF080D1A)) {
                    when (tab) {
                        0 -> LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MetricPill("RSRP", rsrp, Color(0xFF00E5FF), Modifier.weight(1f))
                                    MetricPill("SINR", sinr, Color(0xFF00E676), Modifier.weight(1f))
                                }
                            }
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MetricPill("RSRQ", rsrq, Color(0xFFFFB74D), Modifier.weight(1f))
                                    MetricPill("PCI", pci, Color(0xFFCE93D8), Modifier.weight(1f))
                                }
                            }
                            item {
                                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)), shape = RoundedCornerShape(18.dp)) {
                                    Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("$speed Mbps", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color(0xFF00E5FF))
                                                Text("التحميل", fontSize = 12.sp, color = Color.Gray)
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("$ping ms", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color(0xFF00E676))
                                                Text("البنغ", fontSize = 12.sp, color = Color.Gray)
                                            }
                                        }
                                        Spacer(Modifier.height(14.dp))
                                        Button(
                                            onClick = {
                                                if (!testing) scope.launch {
                                                    testing = true
                                                    ping = withContext(Dispatchers.IO) { try { val s = System.currentTimeMillis(); if (InetAddress.getByName("8.8.8.8").isReachable(2000)) System.currentTimeMillis() - s else -1 } catch (_: Exception) { -1 } }
                                                    speed = withContext(Dispatchers.IO) { try { val s = System.currentTimeMillis(); val inp = URL("https://cloudflare.com").openConnection().getInputStream(); val b = ByteArray(8192); var t = 0L; var r: Int; while (inp.read(b).also { r = it } != -1) t += r; inp.close(); String.format("%.1f", ((t * 8) / 1_000_000.0) / ((System.currentTimeMillis() - s) / 1000.0)).toDouble() } catch (_: Exception) { 0.0 } }
                                                    testing = false
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                                        ) { Text(if (testing) "جاري الفحص..." else "بدء اختبار السرعة والبنغ", color = Color.Black, fontWeight = FontWeight.Black) }
                                    }
                                }
                            }
                        }
                        1 -> BandsPanel(webView)
                        2 -> ToolsPanel(webView)
                    }
                }
            }
        }
    }
}
