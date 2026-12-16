package com.vinhai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject

private val Purple = Color(0xFF5B16D6)
private val Deep = Color(0xFF351080)
private val Pale = Color(0xFFF7F3FF)
private val Ink = Color(0xFF21143D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { VinhApp() } }
}

@Composable fun VinhApp() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("vinhai", 0) }
    var logged by remember { mutableStateOf(prefs.getBoolean("logged", false)) }
    var screen by remember { mutableStateOf("login") }
    var drawer by remember { mutableStateOf(false) }
    var user by remember { mutableStateOf("admin") }
    var pass by remember { mutableStateOf("") }
    var key by remember { mutableStateOf(prefs.getString("key", "") ?: "") }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "https://api.openai.com/v1") ?: "") }
    var model by remember { mutableStateOf(prefs.getString("model", "gpt-4o-mini") ?: "") }
    var message by remember { mutableStateOf("") }
    var chats by remember { mutableStateOf(listOf("Hỏi về AI", "Viết code Android", "Tóm tắt bài viết", "Tạo hình ảnh đẹp")) }
    var current by remember { mutableStateOf("Xin chào!") }
    var showDelete by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = lightColorScheme(primary = Purple, background = Pale, surface = Color.White)) {
        Box(Modifier.fillMaxSize().background(Pale)) {
            if (!logged) {
                LoginScreen(user, { user = it }, pass, { pass = it }) {
                    if (user == "admin" && pass == "admin123") {
                        logged = true; prefs.edit().putBoolean("logged", true).apply(); screen = "chat"
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().height(58.dp).background(Brush.horizontalGradient(listOf(Deep, Purple))).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { drawer = !drawer }) { Icon(Icons.Default.Menu, null, tint = Color.White) }
                        Text("VinhAI 3.0", Modifier.weight(1f), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("♛", color = Color(0xFFFFD740), fontSize = 22.sp)
                    }
                    when (screen) {
                        "chat" -> ChatScreen(current, message, { message = it }) {
                            if (message.isNotBlank()) { current = message; chats = listOf(message.take(24)) + chats; message = "" }
                        }
                        "history" -> HistoryScreen(chats, { current = it; screen = "chat" }, { chats = chats - it }, { showDelete = true })
                        "admin" -> AdminScreen(key, { key = it }, endpoint, { endpoint = it }, model, { model = it }) {
                            prefs.edit().putString("key", key).putString("endpoint", endpoint).putString("model", model).apply()
                        }
                        else -> ChatScreen(current, message, { message = it }) { screen = "chat" }
                    }
                }
                if (drawer) {
                    Row(Modifier.fillMaxSize().background(Color(0x66000000))) {
                        Column(Modifier.fillMaxHeight().width(285.dp).background(Color.White)) {
                            Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Deep, Purple))).padding(20.dp)) {
                                Text("◉", color = Color.White, fontSize = 42.sp)
                                Text("♛  admin", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("Quản trị viên", color = Color.White, modifier = Modifier.padding(top = 4.dp).clip(CircleShape).background(Color(0x665B16D6)).padding(horizontal = 12.dp, vertical = 4.dp))
                            }
                            DrawerItem("＋", "Tạo cuộc trò chuyện mới") { current = "Xin chào!"; screen = "chat"; drawer = false }
                            DrawerItem("◷", "Lịch sử trò chuyện") { screen = "history"; drawer = false }
                            DrawerItem("⚙", "Cài đặt API (Admin)") { screen = "admin"; drawer = false }
                            DrawerItem("ⓘ", "Giới thiệu") { drawer = false }
                            DrawerItem("?", "Trợ giúp") { drawer = false }
                            Spacer(Modifier.weight(1f))
                            DrawerItem("⇥", "Đăng xuất") { logged = false; prefs.edit().putBoolean("logged", false).apply(); drawer = false }
                            Text("  ◈  VinhAI 3.0\n      Phiên bản 3.0.0", color = Purple, modifier = Modifier.fillMaxWidth().background(Pale).padding(18.dp))
                        }
                        Spacer(Modifier.fillMaxSize().clickable { drawer = false })
                    }
                }
                if (showDelete) AlertDialog(onDismissRequest = { showDelete = false }, icon = { Icon(Icons.Default.Delete, null, tint = Purple) }, title = { Text("Xác nhận xóa lịch sử?") }, text = { Text("Bạn có chắc chắn muốn xóa tất cả lịch sử trò chuyện không?") }, confirmButton = { TextButton(onClick = { chats = emptyList(); showDelete = false }) { Text("Xóa") } }, dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Hủy") } })
            }
        }
    }
}

@Composable fun BrandMark() {
    Box(Modifier.size(92.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF7B3FF0), Deep))), contentAlignment = Alignment.Center) {
        Text("V", color = Color.White, fontSize = 68.sp, fontWeight = FontWeight.Black)
    }
}
@Composable fun LoginScreen(user:String, onUser:(String)->Unit, pass:String, onPass:(String)->Unit, login:()->Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE7D9FF), Color.White, Pale))).padding(horizontal=28.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
        BrandMark()
        Text("VinhAI 3.0", color=Purple, fontSize=34.sp, fontWeight=FontWeight.ExtraBold, modifier=Modifier.padding(top=14.dp))
        Text("Chào mừng trở lại!", color=Ink, fontSize=16.sp, modifier=Modifier.padding(bottom=34.dp))
        Field("Tên đăng nhập", user, onUser)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value=pass, onValueChange=onPass, modifier=Modifier.fillMaxWidth(), shape=RoundedCornerShape(16.dp), placeholder={Text("Mật khẩu")}, leadingIcon={Icon(Icons.Default.Lock,null)}, visualTransformation=PasswordVisualTransformation(), singleLine=true)
        Row(Modifier.fillMaxWidth().padding(vertical=14.dp), verticalAlignment=Alignment.CenterVertically) { Text("☑  Ghi nhớ đăng nhập", color=Ink, fontSize=13.sp); Spacer(Modifier.weight(1f)); Text("Quên mật khẩu?", color=Purple, fontSize=12.sp) }
        Button(onClick=login, modifier=Modifier.fillMaxWidth().height(54.dp), shape=RoundedCornerShape(28.dp), colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Text("Đăng nhập", fontWeight=FontWeight.Bold) }
        Text("Chỉ admin được phép đăng nhập", color=Color.Gray, fontSize=12.sp, modifier=Modifier.padding(top=20.dp))
    }
}
@Composable fun Field(hint:String, value:String, change:(String)->Unit) { OutlinedTextField(value, change, modifier=Modifier.fillMaxWidth(), placeholder={Text(hint)}, shape=RoundedCornerShape(16.dp), singleLine=true) }
@Composable fun ChatScreen(current:String, message:String, change:(String)->Unit, send:()->Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.White, Pale))).padding(16.dp)) {
        Spacer(Modifier.height(55.dp))
        BrandMark()
        Text("Xin chào!", fontSize=23.sp, fontWeight=FontWeight.Bold, color=Ink, modifier=Modifier.padding(top=10.dp))
        Text("Tôi là VinhAI.\nBạn cần tôi giúp gì hôm nay?", fontSize=17.sp, color=Ink, lineHeight=25.sp)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { Suggestion("Giải thích một khái niệm"); Suggestion("Viết mã lập trình") }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp), modifier=Modifier.padding(top=8.dp)) { Suggestion("Tóm tắt văn bản"); Suggestion("Tạo hình ảnh") }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White).border(1.dp, Color(0xFFE0D4FA), RoundedCornerShape(28.dp)).padding(8.dp), verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Default.AddCircle, null, tint=Purple, modifier=Modifier.padding(6.dp))
            BasicTextField(message, change, Modifier.weight(1f).padding(10.dp), decorationBox={ inner -> if(message.isEmpty()) Text("Nhập tin nhắn...", color=Color.Gray); inner() })
            IconButton(onClick=send) { Icon(Icons.Default.Send, null, tint=Purple) }
        }
    }
}
@Composable fun Suggestion(t:String) { Text(t, modifier=Modifier.clip(RoundedCornerShape(22.dp)).background(Color.White).border(1.dp, Color(0xFFE5D8FF), RoundedCornerShape(22.dp)).clickable{}.padding(horizontal=12.dp, vertical=10.dp), color=Ink, fontSize=11.sp) }
@Composable fun DrawerItem(icon:String, label:String, click:()->Unit) { Row(Modifier.fillMaxWidth().clickable(onClick=click).padding(horizontal=20.dp, vertical=14.dp), verticalAlignment=Alignment.CenterVertically) { Text(icon, color=Deep, fontSize=22.sp, modifier=Modifier.width(36.dp)); Text(label, color=Ink, fontSize=14.sp, fontWeight=FontWeight.Medium) } }
@Composable fun HistoryScreen(items:List<String>, open:(String)->Unit, remove:(String)->Unit, clear:()->Unit) {
    Column(Modifier.fillMaxSize().background(Pale).padding(16.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) { Text("Lịch sử trò chuyện", Modifier.weight(1f), fontSize=20.sp, fontWeight=FontWeight.Bold, color=Ink); IconButton(onClick=clear) { Icon(Icons.Default.Delete, null, tint=Purple) } }
        items.forEach { item -> Row(Modifier.fillMaxWidth().padding(vertical=5.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).clickable { open(item) }.padding(16.dp), verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Default.Chat, null, tint=Purple); Column(Modifier.weight(1f).padding(start=12.dp)) { Text(item, color=Ink, fontWeight=FontWeight.SemiBold); Text("Hôm nay", color=Color.Gray, fontSize=12.sp) }; IconButton(onClick={remove(item)}) { Icon(Icons.Default.Delete, null, tint=Color(0xFFE91E63)) } } }
        Spacer(Modifier.height(12.dp)); Button(onClick=clear, modifier=Modifier.fillMaxWidth(), colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFE7D9FF))) { Text("Xóa tất cả", color=Purple) }
    }
}
@Composable fun AdminScreen(key:String, setKey:(String)->Unit, endpoint:String, setEndpoint:(String)->Unit, model:String, setModel:(String)->Unit, save:()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(Pale).padding(16.dp)) {
        Text("Cài đặt API (Admin) 🛡", color=Ink, fontSize=21.sp, fontWeight=FontWeight.Bold, modifier=Modifier.padding(bottom=18.dp))
        Text("ⓘ  Chỉ tài khoản admin mới có thể thay đổi các cấu hình này!", modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFE9D9FF)).padding(16.dp), color=Deep, fontSize=13.sp)
        Text("API Key", modifier=Modifier.padding(top=18.dp), fontWeight=FontWeight.Bold, color=Ink)
        Field("sk-xxxxxxxxxxxxxxxx", key, setKey)
        Text("Endpoint", modifier=Modifier.padding(top=14.dp), fontWeight=FontWeight.Bold, color=Ink)
        Field("https://api.openai.com/v1", endpoint, setEndpoint)
        Text("Model", modifier=Modifier.padding(top=14.dp), fontWeight=FontWeight.Bold, color=Ink)
        var expanded by remember { mutableStateOf(false) }
        Box { OutlinedButton(onClick={expanded=true}, modifier=Modifier.fillMaxWidth()) { Text(model, Modifier.weight(1f), color=Ink); Icon(Icons.Default.ArrowDropDown,null) }; DropdownMenu(expanded, {expanded=false}) { listOf("gpt-4o-mini","gpt-4o","gpt-4.1-mini").forEach { DropdownMenuItem(text={Text(it)}, onClick={setModel(it); expanded=false}) } } }
        Button(onClick=save, modifier=Modifier.fillMaxWidth().padding(top=22.dp).height(52.dp), colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Icon(Icons.Default.Save,null); Spacer(Modifier.width(8.dp)); Text("Lưu thay đổi") }
    }
}
