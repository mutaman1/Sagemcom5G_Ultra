package com.ultra.sagemcom

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF00E5FF), background = Color(0xFF070B14))) {
                ProFloatingRouterUI()
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ProFloatingRouterUI() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(true) }
    var activePanel by remember { mutableIntStateOf(0) } // 0: إشارة/سرعة, 1: ترددات, 2: DNS وحظر
    var rsrp by remember { mutableStateOf("-84 dBm") }
    var sinr by remember { mutableStateOf("19.5 dB") }
    var rsrq by remember { mutableStateOf("-6 dB") }
    var pci by remember { mutableStateOf("108") }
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

    Box(Modifier.fillMaxSize().background(Color(0xFF070B14))) {
        // 1. واجهة الراوتر الحقيقية في الخلفية بالكامل
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize().padding(bottom = if (expanded) 260.dp else 70.dp))

        // 2. شريط علوي شفاف لعرض الإشارة الحية وإعادة التشغيل
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xEE070B14), Color.Transparent)))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF00E676)))
                Spacer(Modifier.width(6.dp))
                Text("5866T ULTRA", fontWeight = FontWeight.Black, color = Color.White, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniBadge("RSRP $rsrp", Color(0xFF00E5FF))
                MiniBadge("SINR $sinr", Color(0xFF00E676))
                IconButton(
                    onClick = {
                        webView.evaluateJavascript("document.querySelectorAll('button,a,span').forEach(e=>{if((e.innerText||'').toLowerCase().includes('reboot'))e.click();});", null)
                        Toast.makeText(ctx, "جاري إعادة تشغيل الراوتر...", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0x33FF1744))
                ) { Icon(Icons.Default.PowerSettingsNew, null, tint = Color(0xFFFF1744), modifier = Modifier.size(16.dp)) }
            }
        }

        // 3. لوحة التحكم الزجاجية السفلية العائمة (HUD)
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Color(0xF20F172A),
            border = BorderStroke(1.dp, Color(0x4400E5FF))
        ) {
            Column(Modifier.padding(14.dp)) {
                // شريط التبويبات السريعة + زر تصغير/تكبير اللوحة
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudTab("السرعة والإشارة", activePanel == 0) { activePanel = 0; expanded = true }
                        HudTab("دمج الترددات", activePanel == 1) { activePanel = 1; expanded = true }
                        HudTab("DNS والحظر", activePanel == 2) { activePanel = 2; expanded = true }
                    }
                    IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(32.dp)) {
                        Icon(if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp, null, tint = Color(0xFF00E5FF))
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Column(Modifier.padding(top = 12.dp)) {
                        when (activePanel) {
                            0 -> {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    MetricPill("RSRP", rsrp, Color(0xFF00E5FF))
                                    MetricPill("SINR", sinr, Color(0xFF00E676))
                                    MetricPill("RSRQ", rsrq, Color(0xFFFFB74D))
                                    MetricPill("PCI", pci, Color(0xFFCE93D8))
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("$speed Mbps  •  $ping ms", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color.White)
                                        Text("سرعة التحميل والاستجابة الحية", fontSize = 11.sp, color = Color.Gray)
                                    }
                                    Button(
                                        onClick = {
                                            if (!testing) scope.launch {
                                                testing = true
                                                ping = withContext(Dispatchers.IO) {
                                                    try { val s = System.currentTimeMillis(); if (InetAddress.getByName("8.8.8.8").isReachable(2000)) System.currentTimeMillis() - s else -1 } catch (_: Exception) { -1 }
                                                }
                                                speed = withContext(Dispatchers.IO) {
                                                    try {
                                                        val s = System.currentTimeMillis()
                                                        val target = "https://cloudflare.com"
                                                        val inp = URL(target).openConnection().getInputStream()
                                                        val b = ByteArray(8192); var t = 0L; var r: Int
                                                        while (inp.read(b).also { r = it } != -1) t += r
                                                        inp.close()
                                                        String.format("%.1f", ((t * 8) / 1_000_000.0) / ((System.currentTimeMillis() - s) / 1000.0)).toDouble()
                                                    } catch (_: Exception) { 0.0 }
                                                }
                                                testing = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text(if (testing) "جاري الفحص..." else "فحص السرعة", color = Color.Black, fontWeight = FontWeight.Bold) }
                                    ) { Text(if (testing) "جاري الفحص..." else "فحص السرعة", color = Color.Black, fontWeight = FontWeight.Bold) }
                                }
                            }
                            1 -> {
                                val bands = listOf("B1", "B3", "B7", "B8", "B20", "B28", "B40", "B41", "N28", "N41", "N78")
                                val sel = remember { mutableStateListOf("B3", "B20", "N78") }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(bands.size) { i ->
                                        val b = bands[i]; val on = sel.contains(b)
                                        Surface(
                                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { if (on) sel.remove(b) else sel.add(b) },
                                            color = if (on) Color(0x3300E5FF) else Color(0xFF1E293B),
                                            border = BorderStroke(1.dp, if (on) Color(0xFF00E5FF) else Color.Transparent)
                                        ) { Text(b, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), color = if (on) Color(0xFF00E5FF) else Color.LightGray, fontWeight = FontWeight.Bold) }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        val arr = sel.joinToString("','", "['", "']")
                                        webView.evaluateJavascript("let t=$arr;document.querySelectorAll('label,span,td,input').forEach(e=>{let x=(e.innerText||e.value||'').trim().toUpperCase();if(t.includes(x))e.click();});setTimeout(()=>{document.querySelectorAll('button,input[type=button]').forEach(b=>{let bt=(b.innerText||b.value||'').toLowerCase();if(bt.includes('apply')||bt.includes('save'))b.click();});},600);", null)
                                        Toast.makeText(ctx, "تم دمج وتثبيت (${sel.size}) ترددات!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("دمج وتثبيت الترددات المختارة", color = Color.Black, fontWeight = FontWeight.Bold) }
                            }
                            2 -> {
                                var d1 by remember { mutableStateOf("1.1.1.1") }
                                var mac by remember { mutableStateOf("") }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = d1, onValueChange = { d1 = it }, label = { Text("DNS") }, modifier = Modifier.weight(1f), singleLine = true)
                                    Button(
                                        onClick = {
                                            webView.evaluateJavascript("let i=Array.from(document.querySelectorAll('input[type=text]')).filter(x=>(x.id+x.name).toLowerCase().includes('dns'));if(i[0])i[0].value='$d1';", null)
                                            Toast.makeText(ctx, "تم حقن DNS", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                                    ) { Text("تطبيق", color = Color.Black, fontWeight = FontWeight.Bold) }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = mac, onValueChange = { mac = it }, placeholder = { Text("MAC لحظر الجهاز") }, modifier = Modifier.weight(1f), singleLine = true)
                                    Button(
                                        onClick = {
                                            if (mac.isNotEmpty()) webView.evaluateJavascript("document.querySelectorAll('tr,div').forEach(r=>{if((r.innerText||'').toUpperCase().includes('${mac.uppercase()}')){let b=r.querySelector('button,input');if(b)b.click();}});", null)
                                            Toast.makeText(ctx, "تم إرسال أمر الحظر", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744))
                                    ) { Text("حظر", color = Color.White, fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniBadge(text: String, color: Color) {
    Surface(color = color.copy(0.15f), shape = RoundedCornerShape(8.dp)) {
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
    }
}

@Composable
fun HudTab(title: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onClick() },
        color = if (selected) Color(0xFF00E5FF) else Color(0xFF1E293B)
    ) {
        Text(title, color = if (selected) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

@Composable
fun MetricPill(label: String, value: String, color: Color) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF1E293B)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}
