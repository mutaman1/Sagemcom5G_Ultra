package com.ultra.sagemcom

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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

val DarkBg = Color(0xFF0A0E17)
val PanelBg = Color(0xFF141C2F)
val NeonBlue = Color(0xFF00E5FF)
val NeonGreen = Color(0xFF00E676)
val NeonRed = Color(0xFFFF1744)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = NeonBlue, background = DarkBg, surface = PanelBg)) {
                UltraRouterApp()
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UltraRouterApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var rsrp by remember { mutableStateOf("-- dBm") }
    var sinr by remember { mutableStateOf("-- dB") }
    var rsrq by remember { mutableStateOf("-- dB") }
    var pci by remember { mutableStateOf("--") }
    var ping by remember { mutableLongStateOf(0L) }
    var speed by remember { mutableDoubleStateOf(0.0) }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            loadUrl("http://192.168.1.1")
        }
    }

    // قارئ الإشارة التلقائي كل 3 ثوانٍ
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            webView.evaluateJavascript("(function(){return document.body?document.body.innerText:'';})();") { raw ->
                val txt = raw ?: ""
                Regex("""RSRP\s*[:\-]?\s*(-?\d+\s*dBm)""", RegexOption.IGNORE_CASE).find(txt)?.let { rsrp = it.groupValues[1] }
                Regex("""SINR\s*[:\-]?\s*(-?\d+(\.\d+)?\s*dB)""", RegexOption.IGNORE_CASE).find(txt)?.let { sinr = it.groupValues[1] }
                Regex("""RSRQ\s*[:\-]?\s*(-?\d+\s*dB)""", RegexOption.IGNORE_CASE).find(txt)?.let { rsrq = it.groupValues[1] }
                Regex("""PCI\s*[:\-]?\s*(\d+)""", RegexOption.IGNORE_CASE).find(txt)?.let { pci = it.groupValues[1] }
            }
        }
    }

    Scaffold(
        containerColor = DarkBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PanelBg),
                title = { Text("SAGEMCOM 5866T ULTRA", fontWeight = FontWeight.Black, fontSize = 16.sp, color = NeonBlue) },
                actions = {
                    IconButton(onClick = {
                        webView.evaluateJavascript("document.querySelectorAll('button,a,span').forEach(e=>{if((e.innerText||'').toLowerCase().includes('reboot'))e.click();});", null)
                        Toast.makeText(context, "جاري إرسال أمر إعادة التشغيل...", Toast.LENGTH_SHORT).show()
                    }) { Icon(Icons.Default.PowerSettingsNew, null, tint = NeonRed) }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = PanelBg) {
                listOf("الراوتر", "الإشارة والسرعة", "الترددات", "أدوات").forEachIndexed { idx, title ->
                    val icon = listOf(Icons.Default.Language, Icons.Default.Speed, Icons.Default.CellTower, Icons.Default.Build)[idx]
                    NavigationBarItem(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        icon = { Icon(icon, null) },
                        label = { Text(title, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            // إبقاء WebView نشطاً في الخلفية دائماً
            AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())

            if (tab != 0) {
                Surface(modifier = Modifier.fillMaxSize(), color = DarkBg.copy(alpha = 0.96f)) {
                    when (tab) {
                        1 -> SignalSpeedScreen(rsrp, sinr, rsrq, pci, ping, speed) {
                            scope.launch {
                                ping = withContext(Dispatchers.IO) {
                                    try {
                                        val s = System.currentTimeMillis()
                                        if (InetAddress.getByName("8.8.8.8").isReachable(2000)) System.currentTimeMillis() - s else -1
                                    } catch (_: Exception) { -1 }
                                }
                                speed = withContext(Dispatchers.IO) {
                                    try {
                                        val s = System.currentTimeMillis()
                                        val inp = URL("https://cloudflare.com").openConnection().getInputStream()
                                        val b = ByteArray(4096); var t = 0L; var r: Int
                                        while (inp.read(b).also { r = it } != -1) t += r
                                        inp.close()
                                        String.format("%.1f", ((t * 8) / 1_000_000.0) / ((System.currentTimeMillis() - s) / 1000.0)).toDouble()
                                    } catch (_: Exception) { 0.0 }
                                }
                            }
                        }
                        2 -> BandsScreen { selected ->
                            val arr = selected.joinToString("','", "['", "']")
                            val js = "let t=$arr;document.querySelectorAll('label,span,td,input').forEach(e=>{let x=(e.innerText||e.value||'').trim().toUpperCase();if(t.includes(x))e.click();});setTimeout(()=>{document.querySelectorAll('button,input[type=button]').forEach(b=>{let bt=(b.innerText||b.value||'').toLowerCase();if(bt.includes('apply')||bt.includes('save'))b.click();});},700);"
                            webView.evaluateJavascript(js, null)
                            Toast.makeText(context, "تم حقن الترددات المختارة!", Toast.LENGTH_SHORT).show()
                        }
                        3 -> ToolsScreen(
                            onDns = { d1, d2 ->
                                val js = "let i=Array.from(document.querySelectorAll('input[type=text]')).filter(x=>(x.id+x.name).toLowerCase().includes('dns'));if(i[0])i[0].value='$d1';if(i[1])i[1].value='$d2';"
                                webView.evaluateJavascript(js, null)
                                Toast.makeText(context, "تم تحديث DNS", Toast.LENGTH_SHORT).show()
                            },
                            onBlock = { mac ->
                                val js = "document.querySelectorAll('tr,div').forEach(r=>{if((r.innerText||'').toUpperCase().includes('${mac.uppercase()}')){let b=r.querySelector('button,input');if(b)b.click();}});"
                                webView.evaluateJavascript(js, null)
                                Toast.makeText(context, "تم إرسال أمر الحظر", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SignalSpeedScreen(rsrp: String, sinr: String, rsrq: String, pci: String, ping: Long, speed: Double, onTest: () -> Unit) {
    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("RSRP", rsrp, NeonBlue, Modifier.weight(1f))
                StatBox("SINR", sinr, NeonGreen, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("RSRQ", rsrq, Color(0xFFFFB74D), Modifier.weight(1f))
                StatBox("PCI", pci, Color(0xFFCE93D8), Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = PanelBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$speed Mbps", fontSize = 22.sp, fontWeight = FontWeight.Black, color = NeonBlue)
                            Text("سرعة التحميل", fontSize = 12.sp, color = Color.Gray)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$ping ms", fontSize = 22.sp, fontWeight = FontWeight.Black, color = NeonGreen)
                            Text("البنغ (Ping)", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = onTest, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = NeonBlue)) {
                        Text("بدء قياس السرعة والبنغ", color = DarkBg, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun StatBox(label: String, valStr: String, col: Color, mod: Modifier) {
    Card(modifier = mod, colors = CardDefaults.cardColors(containerColor = PanelBg), border = BorderStroke(1.dp, col.copy(0.3f))) {
        Column(Modifier.padding(14.dp)) {
            Text(label, color = col, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(valStr, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
        }
    }
}

@Composable
fun BandsScreen(onApply: (List<String>) -> Unit) {
    val bands = listOf("B1", "B3", "B5", "B7", "B8", "B20", "B28", "B38", "B40", "B41", "N28", "N41", "N78", "N79")
    val selected = remember { mutableStateListOf("B3", "B20", "N78") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختر الترددات لدمجها وقفلها:", color = NeonBlue, fontWeight = FontWeight.Bold)
        bands.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { b ->
                    val on = selected.contains(b)
                    Surface(
                        modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(10.dp)).clickable { if (on) selected.remove(b) else selected.add(b) },
                        color = if (on) NeonBlue.copy(0.2f) else PanelBg,
                        border = BorderStroke(1.dp, if (on) NeonBlue else Color.DarkGray)
                    ) { Box(contentAlignment = Alignment.Center) { Text(b, color = if (on) NeonBlue else Color.Gray, fontWeight = FontWeight.Bold) } }
                }
            }
        }
        Button(onClick = { onApply(selected.toList()) }, modifier = Modifier.fillMaxWidth().height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonBlue)) {
            Text("تثبيت الترددات المختارة", color = DarkBg, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ToolsScreen(onDns: (String, String) -> Unit, onBlock: (String) -> Unit) {
    var d1 by remember { mutableStateOf("1.1.1.1") }
    var d2 by remember { mutableStateOf("1.0.0.1") }
    var mac by remember { mutableStateOf("") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = PanelBg)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تغيير DNS للألعاب والتصفح", color = NeonGreen, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = d1, onValueChange = { d1 = it }, label = { Text("Primary DNS") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = d2, onValueChange = { d2 = it }, label = { Text("Secondary DNS") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { onDns(d1, d2) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)) {
                    Text("تطبيق DNS", color = DarkBg, fontWeight = FontWeight.Bold)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = PanelBg)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("حظر جهاز عبر MAC Address", color = NeonRed, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = mac, onValueChange = { mac = it }, placeholder = { Text("AA:BB:CC:11:22:33") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { if (mac.isNotEmpty()) onBlock(mac) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = NeonRed)) {
                    Text("حظر الجهاز الآن", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
