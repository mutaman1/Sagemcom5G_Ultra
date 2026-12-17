package com.ultra.sagemcom

import android.webkit.WebView
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BandsPanel(webView: WebView) {
    val ctx = LocalContext.current
    val lte = listOf("B1", "B3", "B5", "B7", "B8", "B20", "B28", "B38", "B40", "B41")
    val nr = listOf("N1", "N28", "N41", "N78", "N79")
    val sel = remember { mutableStateListOf("B3", "B20", "N78") }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("دمج ترددات 4G LTE", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)
                        Text("الكل", color = Color(0xFF00E676), modifier = Modifier.clickable { sel.clear(); sel.addAll(lte + nr) })
                    }
                    Spacer(Modifier.height(8.dp))
                    lte.chunked(5).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { b ->
                                val on = sel.contains(b)
                                BandChip(b, on, Color(0xFF00E5FF), Modifier.weight(1f)) { if (on) sel.remove(b) else sel.add(b) }
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("قفل ترددات 5G NR", color = Color(0xFF00E676), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        nr.forEach { b ->
                            val on = sel.contains(b)
                            BandChip(b, on, Color(0xFF00E676), Modifier.weight(1f)) { if (on) sel.remove(b) else sel.add(b) }
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = {
                    val arr = sel.joinToString("','", "['", "']")
                    val js = "let t=$arr;document.querySelectorAll('input[type=checkbox],label,span,td').forEach(e=>{let x=(e.innerText||e.value||e.id||'').toUpperCase().trim();if(t.includes(x))e.click();});setTimeout(()=>{document.querySelectorAll('button,input[type=button]').forEach(b=>{let bt=(b.innerText||b.value||'').toLowerCase();if(bt.includes('apply')||bt.includes('save'))b.click();});},600);"
                    webView.evaluateJavascript(js, null)
                    Toast.makeText(ctx, "تم تثبيت (${sel.size}) ترددات!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
            ) { Text("دمج وتثبيت الترددات المختارة", color = Color.Black, fontWeight = FontWeight.Black) }
        }
    }
}

@Composable
fun ToolsPanel(webView: WebView) {
    val ctx = LocalContext.current
    var d1 by remember { mutableStateOf("1.1.1.1") }
    var mac by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تغيير DNS للألعاب", color = Color(0xFF00E676), fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { d1 = "1.1.1.1" }, modifier = Modifier.weight(1f)) { Text("Cloudflare", fontSize = 11.sp) }
                        OutlinedButton(onClick = { d1 = "8.8.8.8" }, modifier = Modifier.weight(1f)) { Text("Google", fontSize = 11.sp) }
                        OutlinedButton(onClick = { d1 = "94.140.14.14" }, modifier = Modifier.weight(1f)) { Text("AdGuard", fontSize = 11.sp) }
                    }
                    OutlinedTextField(value = d1, onValueChange = { d1 = it }, label = { Text("Primary DNS") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            val js = "let i=Array.from(document.querySelectorAll('input[type=text]')).filter(x=>(x.id+x.name).toLowerCase().includes('dns'));if(i[0]){i[0].value='$d1';i[0].dispatchEvent(new Event('input',{bubbles:true}));}"
                            webView.evaluateJavascript(js, null)
                            Toast.makeText(ctx, "تم تطبيق DNS", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
                    ) { Text("تطبيق DNS", color = Color.Black, fontWeight = FontWeight.Bold) }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حظر المتصلين (MAC)", color = Color(0xFFFF1744), fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = mac, onValueChange = { mac = it }, placeholder = { Text("AA:BB:CC:11:22:33") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            if (mac.isNotEmpty()) {
                                val js = "document.querySelectorAll('tr,div').forEach(r=>{if((r.innerText||'').toUpperCase().includes('${mac.uppercase()}')){let b=r.querySelector('button,input');if(b)b.click();}});"
                                webView.evaluateJavascript(js, null)
                                Toast.makeText(ctx, "تم إرسال أمر الحظر", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744))
                    ) { Text("حظر الجهاز الآن", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
