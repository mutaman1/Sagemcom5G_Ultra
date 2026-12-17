package com.ultra.sagemcom

import android.webkit.WebView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun ToolsPanel(webView: WebView) {
    val ctx = LocalContext.current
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
