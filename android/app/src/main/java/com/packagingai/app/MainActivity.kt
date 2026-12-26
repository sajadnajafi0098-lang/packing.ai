AA
package com.packagingai.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val Purple = Color(0xFF7650B8)
private val Pink = Color(0xFFD98BCB)
private val Beige = Color(0xFFE8CFAF)
private val Gold = Color(0xFFD4AD67)
private val Canvas = Color(0xFFFAF7FB)
private val Ink = Color(0xFF342642)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PackagingAiApp() }
    }
}

@Composable
fun PackagingAiApp() {
    var product by remember { mutableStateOf("پسته") }
    var brief by remember { mutableStateOf("طراحی لوکس، مینیمال و مناسب فروشگاه؛ با فضای کافی برای اطلاعات محصول") }
    var packageType by remember { mutableStateOf("پاکت ایستاده") }
    var colorHex by remember { mutableStateOf("#7650B8") }
    var title by remember { mutableStateOf("ایده طراحی بسته‌بندی") }
    var description by remember { mutableStateOf("مشخصات محصول را وارد کن و ساخت طرح را بزن.") }
    var svg by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml")) { uri ->
        if (uri != null && svg.isNotBlank()) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(svg.toByteArray(Charsets.UTF_8)) }
            Toast.makeText(context, "فایل SVG ذخیره شد", Toast.LENGTH_SHORT).show()
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Purple, secondary = Pink, tertiary = Gold, background = Canvas, surface = Color.White, onSurface = Ink)) {
        Column(Modifier.fillMaxSize().background(Canvas).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
            Row(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Purple, Pink, Beige)), RoundedCornerShape(24.dp)).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(15.dp), color = Color.White.copy(alpha = .22f)) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.padding(12.dp).size(28.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Packaging AI", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    Text("SMART PACKAGING STUDIO", color = Color.White, fontSize = 10.sp, letterSpacing = 1.5.sp)
                }
            }
            Text("استودیوی طراحی بسته‌بندی", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text("ایده‌ات را بنویس؛ پیش‌نمایش برداری بگیر.", color = Ink.copy(alpha = .65f))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("نام محصول", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(product, { product = it }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("نوع بسته‌بندی", fontWeight = FontWeight.SemiBold)
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(packageType); Spacer(Modifier.weight(1f)); Icon(Icons.Rounded.Widgets, null)
                        }
                        DropdownMenu(expanded, { expanded = false }) {
                            listOf("پاکت ایستاده","بسته بالشتی","بغل کاست","کف کاست","ساشه","جعبه مقوایی","رول بسته‌بندی","لیبل").forEach {
                                DropdownMenuItem(text = { Text(it) }, onClick = { packageType = it; expanded = false })
                            }
                        }
                    }
                    Text("توضیحات طراحی", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(brief, { brief = it }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Text("رنگ اصلی (HEX)", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(colorHex, { colorHex = it }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = {
                        loading = true; error = ""
                        scope.launch {
                            try {
                                val result = withContext(Dispatchers.IO) { requestDesign(product, packageType, brief, colorHex) }
                                title = result.optString("title", "طرح پیشنهادی")
                                description = result.optString("description", "")
                                svg = result.optString("svg", "")
                                if (svg.isBlank()) error = "پاسخ سرویس فایل SVG نداشت."
                            } catch (e: Exception) {
                                error = "اتصال برقرار نشد؛ اجرای بک‌اند و آدرس سرور را بررسی کن."
                            } finally { loading = false }
                        }
                    }, enabled = !loading && product.isNotBlank() && brief.length >= 5, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) {
                        if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else { Icon(Icons.Rounded.AutoAwesome, null); Spacer(Modifier.width(8.dp)); Text("ساخت طرح با هوش مصنوعی", fontWeight = FontWeight.Bold) }
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("پیش‌نمایش طرح", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(title, fontWeight = FontWeight.SemiBold, color = Purple)
                    Text(description, color = Ink.copy(alpha = .75f))
                    if (svg.isNotBlank()) {
                        Box(Modifier.fillMaxWidth().background(Color(0xFFF7F1F8), RoundedCornerShape(16.dp)).padding(14.dp)) {
                            Text("فایل برداری آماده است؛ دانلود کن و در Illustrator باز کن.", textAlign = TextAlign.Center)
                        }
                        OutlinedButton(onClick = { saveLauncher.launch("packaging-ai-design.svg") }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp)); Text("دانلود فایل وکتور SVG")
                        }
                    }
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
            Text("نسخه آزمایشی ۰.۱ • خروجی مفهومی است و هنوز فایل نهایی چاپ/دایکات نیست.", color = Ink.copy(alpha = .55f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

private suspend fun requestDesign(product: String, type: String, brief: String, color: String): JSONObject {
    val client = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(100, TimeUnit.SECONDS).build()
    val body = JSONObject().apply {
        put("product_name", product); put("package_type", type); put("description", brief); put("main_color", color)
    }.toString().toRequestBody("application/json".toMediaType())
    val request = Request.Builder().url(ApiConfig.BASE_URL + "design").post(body).build()
    client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
        return JSONObject(response.body?.string() ?: "{}")
    }
}
