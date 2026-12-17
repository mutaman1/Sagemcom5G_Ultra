package com.ultra.sagemcom

import android.webkit.WebView
import android.widget.Toast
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

@Composable
fun BandsPanel(webView: WebView) {
    val ctx = LocalContext.current
    val lteBands = listOf("B1", "B3", "B5", "B7", "B8", "B20", "B28", "B38", "B40", "B41")
    val nrBands = listOf("N1", "N28", "N41", "N78", "N79")
    val sel = remember { mutableStateListOf("B3", "B20", "N78") }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("دمج ترددات 4G LTE", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("تحديد الكل", color = Color(0xFF00E676), fontSize = 12.sp, modifier = Modifier.clickable {
                            sel.clear(); sel.addAll(lteBands + nrBands)
                        })
                    }
                    Spacer(Modifier.height(10.dp))
                    lteBands.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { b ->
                                val on = sel.contains(b)
                                Surface(
                                    modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(10.dp)).clickable { if (on) sel.remove(b) else sel.add(b) },
                                    color = if (on) Color(0x3300E5FF) else Color(0xFF080D1A),
                                    border = BorderStroke(1.5.dp, if (on) Color(0xFF00E5FF) else Color.White.copy(0.1f))
                                ) { Box(contentAlignment = Alignment.Center) { Text(b, color = if (on) Color(0xFF00E5FF) else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 12.sp) } }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("قفل ترددات 5G NR", color = Color(0xFF00E676), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        nrBands.forEach { b ->
                            val on = sel.contains(b)
                            Surface(
                                modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(10.dp)).clickable { if (on) sel.remove(b) else sel.add(b) },
                                color = if (on) Color(0x3300E676) else Color(0xFF080D1A),
                                border = BorderStroke(1.5.dp, if (on) Color(0xFF00E676) else Color.White.copy(0.1f))
                            ) { Box(contentAlignment = Alignment.Center) { Text(b, color = if (on) Color(0xFF00E676) else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 12.sp) } }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    val arr = sel.joinToString("','", "['", "']")
                    val js = """
                        (function() {
                            // محاولة فتح قائمة الشبكة/الترددات تلقائياً
                            document.querySelectorAll('a, li, span, div').forEach(m => {
                                let mt = (m.innerText || '').toLowerCase();
                                if (mt === 'mobile' || mt === 'lte' || mt === '5g' || mt === 'network' || mt === 'band' || mt === 'cellular') m.click();
                            });
                            setTimeout(() => {
                                let targets = $arr;
                                document.querySelectorAll('input[type="checkbox"], label, span, td').forEach(el => {
                                    let txt = (el.innerText || el.value || el.id || '').toUpperCase().trim();
                                    targets.forEach(b => {
                                        let num = b.replace('B','').replace('N','');
                                        if (txt === b || txt === 'BAND ' + num || txt === 'LTE_B' + num || txt === 'NR_N' + num) {
                                            let cb = el.tagName === 'INPUT' ? el : (el.querySelector('input') || el.previousElementSibling);
                                            if (cb && cb.type === 'checkbox') {
                                                if (!cb.checked) cb.click();
                                                cb.dispatchEvent(new Event('change', { bubbles: true }));
                                            } else { el.click(); }
                                        }
                                    });
                                });
                                setTimeout(() => {
                                    document.querySelectorAll('button, input[type="button"], input[type="submit"]').forEach(btn => {
                                        let bt = (btn.innerText || btn.value || '').toLowerCase();
                                        if (bt.includes('apply') || bt.includes('save') || bt.includes('ok')) btn.click();
                                    });
                                }, 800);
                            }, 1000);
                        })();
                    """.trimIndent()
                    webView.evaluateJavascript(js, null)
                    Toast.makeText(ctx, "جاري حقن وتثبيت (${sel.size}) ترددات في الراوتر...", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.CheckCircle, null, tint = Color.Black)
                Spacer(Modifier.width(8.dp))
                Text("دمج وتثبيت الترددات المختارة", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun ToolsPanel(webView: WebView) {
    val ctx = LocalContext.current
    var d1 by remember { mutableStateOf("1.1.1.1") }
    var d2 by remember { mutableStateOf("1.0.0.1") }
    var mac by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تغيير DNS للألعاب وتسريع التصفح", color = Color(0xFF00E676), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { d1 = "1.1.1.1"; d2 = "1.0.0.1" }, modifier = Modifier.weight(1f)) { Text("Cloudflare", fontSize = 11.sp) }
                        OutlinedButton(onClick = { d1 = "8.8.8.8"; d2 = "8.8.4.4" }, modifier = Modifier.weight(1f)) { Text("Google", fontSize = 11.sp) }
                        OutlinedButton(onClick = { d1 = "94.140.14.14"; d2 = "94.140.15.15" }, modifier = Modifier.weight(1f)) { Text("AdGuard", fontSize = 11.sp) }
                    }
                    OutlinedTextField(value = d1, onValueChange = { d1 = it }, label = { Text("Primary DNS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = d2, onValueChange = { d2 = it }, label = { Text("Secondary DNS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            val js = """
                                (function() {
                                    document.querySelectorAll('a, li, span').forEach(m => {
                                        let mt = (m.innerText || '').toLowerCase();
                                        if (mt.includes('dhcp') || mt.includes('lan') || mt.includes('dns')) m.click();
                                    });
                                    setTimeout(() => {
                                        let inputs = Array.from(document.querySelectorAll('input[type="text"]')).filter(x => 
                                            (x.id + x.name + (x.getAttribute('ng-model') || '')).toLowerCase().includes('dns')
                                        );
