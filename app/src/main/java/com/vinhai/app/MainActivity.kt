package com.vinhai.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

private val Purple = Color(0xFF5B21D6)
private val DeepPurple = Color(0xFF351078)
private val Pale = Color(0xFFF7F4FF)
private val Ink = Color(0xFF211638)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(75, 30, 170)
        window.navigationBarColor = android.graphics.Color.rgb(247, 244, 255)
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val store = Store(this)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Purple, background = Pale, surface = Color.White)) {
                VinhApp(store)
            }
        }
    }
}

private class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("vinhai_local", Context.MODE_PRIVATE)
    private fun hash(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    init {
        if (!p.getBoolean("seeded", false)) {
            val users = JSONArray().put(JSONObject().put("name", "admin").put("hash", hash("admin123")))
            p.edit().putString("users", users.toString()).putBoolean("seeded", true).apply()
        }
    }
    fun register(name: String, pass: String): Boolean {
        val users = JSONArray(p.getString("users", "[]"))
        for (i in 0 until users.length()) if (users.getJSONObject(i).optString("name").equals(name, true)) return false
        users.put(JSONObject().put("name", name).put("hash", hash(pass)))
        p.edit().putString("users", users.toString()).apply(); return true
    }
    fun login(name: String, pass: String): Boolean {
        val users = JSONArray(p.getString("users", "[]"))
        for (i in 0 until users.length()) { val u = users.getJSONObject(i); if (u.optString("name").equals(name, true) && u.optString("hash") == hash(pass)) { p.edit().putString("session", name).apply(); return true } }
        return false
    }
    fun session() = p.getString("session", "") ?: ""
    fun logout() = p.edit().remove("session").apply()
    fun apiKey() = p.getString("api_key", "") ?: ""
    fun endpoint() = p.getString("endpoint", "https://api.openai.com/v1") ?: "https://api.openai.com/v1"
    fun model() = p.getString("model", "gpt-4o-mini") ?: "gpt-4o-mini"
    fun saveApi(k: String, e: String, m: String) { p.edit().putString("api_key", k.trim()).putString("endpoint", e.trim().trimEnd('/')).putString("model", m.trim()).apply() }
    fun chats(): JSONArray = JSONArray(p.getString("chats", "[]"))
    fun saveChats(a: JSONArray) = p.edit().putString("chats", a.toString()).apply()
}

private data class Msg(val role: String, val text: String)
private data class Chat(val id: String, val title: String, val messages: List<Msg>)

@Composable
private fun VinhApp(store: Store) {
    var user by remember { mutableStateOf(store.session()) }
    var page by remember { mutableStateOf(if (user.isBlank()) "welcome" else "chat") }
    var authMode by remember { mutableStateOf("welcome") }
    var drawer by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var currentId by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var chats by remember { mutableStateOf(loadChats(store)) }
    val scope = rememberCoroutineScope()
    val current = chats.find { it.id == currentId }

    fun persist(list: List<Chat>) { chats = list; store.saveChats(toJson(list)) }
    fun newChat() { val c = Chat(UUID.randomUUID().toString(), "Cuộc trò chuyện mới", emptyList()); persist(listOf(c) + chats); currentId = c.id; page = "chat"; drawer = false }
    fun deleteChat(id: String) { persist(chats.filterNot { it.id == id }); if (currentId == id) currentId = chats.firstOrNull { it.id != id }?.id ?: "" }

    if (user.isBlank()) {
        AuthScreen(mode = authMode, notice = notice, onMode = { authMode = it; notice = "" }, onSubmit = { name, pass ->
            if (name.isBlank() || pass.length < 6) notice = "Vui lòng nhập tài khoản và mật khẩu từ 6 ký tự."
            else if (authMode == "register") { if (store.register(name.trim(), pass)) { notice = "Đăng ký thành công. Hãy đăng nhập."; authMode = "login" } else notice = "Tên tài khoản đã tồn tại." }
            else if (store.login(name.trim(), pass)) { user = name.trim(); page = "chat"; notice = "" } else notice = "Sai tài khoản hoặc mật khẩu."
        })
    } else {
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        LaunchedEffect(drawer) { if (drawer) drawerState.open() else drawerState.close() }
        ModalNavigationDrawer(drawerState = drawerState, drawerContent = {
            ModalDrawerSheet(drawerContainerColor = Color.White) {
                Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(DeepPurple, Purple))).padding(20.dp)) {
                    Box(Modifier.size(54.dp).background(Color.White.copy(alpha=.18f), CircleShape), contentAlignment = Alignment.Center) { Text("V", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.height(10.dp)); Text(user, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp); Text(if (user == "admin") "Quản trị viên" else "Thành viên", color = Color.White.copy(alpha=.8f))
                }
                DrawerItem("＋", "Tạo cuộc trò chuyện mới") { newChat() }
                DrawerItem("◷", "Lịch sử trò chuyện") { page = "history"; drawer = false }
                if (user == "admin") DrawerItem("⚙", "Cài đặt API (Admin)") { page = "admin"; drawer = false }
                DrawerItem("ⓘ", "Giới thiệu") { page = "about"; drawer = false }
                Spacer(Modifier.weight(1f)); DrawerItem("⇥", "Đăng xuất") { store.logout(); user = ""; page = "welcome"; authMode = "welcome"; drawer = false }
                Text("VinhAI 3.0 · Phiên bản 3.0.0", Modifier.padding(20.dp), color = Purple, fontSize = 12.sp)
            }
        }) {
            Column(Modifier.fillMaxSize().background(Pale)) {
                Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(DeepPurple, Purple))).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { drawer = true }) { Icon(Icons.Default.Menu, null, tint = Color.White) }
                    Text("VinhAI 3.0", Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    IconButton(onClick = { newChat() }) { Icon(Icons.Default.Add, null, tint = Color.White) }
                }
                when (page) {
                    "chat" -> ChatScreen(current, input, { input = it }, busy, onSend = {
                        val prompt = input.trim(); if (prompt.isNotEmpty() && !busy) {
                            val base = current ?: Chat(UUID.randomUUID().toString(), prompt.take(32), emptyList())
                            val msgs = base.messages + Msg("user", prompt)
                            val updated = base.copy(title = if (base.messages.isEmpty()) prompt.take(32) else base.title, messages = msgs)
                            persist(listOf(updated) + chats.filterNot { it.id == base.id }); currentId = base.id; input = ""; busy = true
                            scope.launch {
                                val answer = withContext(Dispatchers.IO) { callAi(store, msgs) }
                                val latest = chats.find { it.id == base.id } ?: updated
                                persist(chats.map { if (it.id == base.id) latest.copy(messages = latest.messages + Msg("assistant", answer)) else it })
                                busy = false
                            }
                        }
                    })
                    "history" -> HistoryScreen(chats, onOpen = { currentId = it; page = "chat" }, onDelete = { deleteChat(it) }, onDeleteAll = { persist(emptyList()); currentId = "" })
                    "admin" -> if (user == "admin") AdminScreen(store, notice, { notice = it }) else { page = "chat" }
                    else -> AboutScreen()
                }
            }
        }
    }
}

private fun loadChats(s: Store): List<Chat> {
    val a = s.chats(); return (0 until a.length()).map { i -> val o = a.getJSONObject(i); val m = o.optJSONArray("messages") ?: JSONArray(); Chat(o.optString("id"), o.optString("title"), (0 until m.length()).map { j -> Msg(m.getJSONObject(j).optString("role"), m.getJSONObject(j).optString("text")) }) }
}
private fun toJson(chats: List<Chat>) = JSONArray().apply { chats.forEach { c -> put(JSONObject().put("id", c.id).put("title", c.title).put("messages", JSONArray().apply { c.messages.forEach { put(JSONObject().put("role", it.role).put("text", it.text)) } })) } }

@Composable private fun AuthScreen(mode: String, notice: String, onMode: (String) -> Unit, onSubmit: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    val isWelcome = mode == "welcome"
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE9E0FF), Color(0xFFFAF8FF), Color.White, Pale))).imePadding().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!isWelcome) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onMode("welcome") }) { Icon(Icons.Default.ArrowBack, "Quay lại", tint = DeepPurple) }
            }
        }
        Box(Modifier.size(if (isWelcome) 104.dp else 82.dp).background(Brush.linearGradient(listOf(Purple, DeepPurple)), RoundedCornerShape(if (isWelcome) 32.dp else 26.dp)), contentAlignment = Alignment.Center) {
            Text("V", color = Color.White, fontSize = if (isWelcome) 66.sp else 54.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(14.dp))
        Text("VinhAI 3.0", color = Purple, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        if (isWelcome) {
            Spacer(Modifier.height(8.dp))
            Text("Chat thông minh", color = Ink, fontSize = 16.sp)
            Text("Khám phá vô hạn", color = Ink, fontSize = 16.sp)
            Spacer(Modifier.height(42.dp))
            Button(onClick = { onMode("login") }, Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(22.dp)) {
                Icon(Icons.Default.Login, null); Spacer(Modifier.width(10.dp)); Text("Đăng nhập", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { onMode("register") }, Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(22.dp)) {
                Icon(Icons.Default.PersonAdd, null); Spacer(Modifier.width(10.dp)); Text("Đăng ký tài khoản", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(28.dp))
            Text("© 2026 VinhAI · Made with ♥ by Vinh", color = Color.Gray, fontSize = 11.sp)
        } else {
            Spacer(Modifier.height(5.dp))
            Text(if (mode == "register") "Tạo tài khoản để bắt đầu" else "Chào mừng trở lại!", color = Ink)
            Spacer(Modifier.height(26.dp))
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Tên đăng nhập") }, leadingIcon = { Icon(Icons.Default.Person, null) }, singleLine = true, shape = RoundedCornerShape(16.dp))
            if (mode == "register") {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email (tùy chọn)") }, leadingIcon = { Icon(Icons.Default.Email, null) }, singleLine = true, shape = RoundedCornerShape(16.dp))
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("Mật khẩu") }, leadingIcon = { Icon(Icons.Default.Lock, null) }, trailingIcon = { IconButton(onClick = { show = !show }) { Icon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility, null) } }, visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(16.dp))
            if (mode == "register") {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(confirm, { confirm = it }, Modifier.fillMaxWidth(), label = { Text("Xác nhận mật khẩu") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(16.dp))
            }
            if (notice.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(notice, color = Color(0xFFB3261E), fontSize = 13.sp) }
            Spacer(Modifier.height(20.dp))
            Button(onClick = { if (mode == "register" && pass != confirm) onSubmit("", "") else onSubmit(name, pass) }, Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(22.dp)) {
                Text(if (mode == "register") "Đăng ký" else "Đăng nhập", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { onMode(if (mode == "register") "login" else "register") }) {
                Text(if (mode == "register") "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký ngay", color = Purple)
            }
            TextButton(onClick = { onMode("welcome") }) { Text("Quay về trang đầu", color = Color.Gray) }
        }
    }
}

@Composable private fun DrawerItem(icon: String, label: String, action: () -> Unit) { Row(Modifier.fillMaxWidth().clickable { action() }.padding(horizontal = 20.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) { Text(icon, color = Purple, fontSize = 22.sp, modifier = Modifier.width(38.dp)); Text(label, color = Ink, fontWeight = FontWeight.Medium) } }

@Composable private fun ChatScreen(chat: Chat?, input: String, onInput: (String) -> Unit, busy: Boolean, onSend: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        if (chat?.messages.isNullOrEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(Modifier.size(70.dp).background(Brush.linearGradient(listOf(Purple, DeepPurple)), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) { Text("V", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black) }
                Spacer(Modifier.height(12.dp)); Text("Xin chào! Tôi là VinhAI.", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text("Bạn cần tôi giúp gì hôm nay?", color = Ink)
                Spacer(Modifier.height(24.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Suggestion("Giải thích khái niệm"); Suggestion("Viết mã lập trình") }
                Spacer(Modifier.height(8.dp)); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Suggestion("Tóm tắt văn bản"); Suggestion("Lên ý tưởng") }
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(chat!!.messages) { m -> Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.role == "user") Arrangement.End else Arrangement.Start) { Surface(color = if (m.role == "user") Purple else Color.White, shape = RoundedCornerShape(18.dp), shadowElevation = 1.dp, modifier = Modifier.widthIn(max = 310.dp)) { Text(m.text, Modifier.padding(14.dp), color = if (m.role == "user") Color.White else Ink) } } }
                if (busy) item { Text("VinhAI đang suy nghĩ…", color = Purple, modifier = Modifier.padding(8.dp)) }
            }
        }
        Row(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding().imePadding().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, onInput, Modifier.weight(1f), placeholder = { Text("Nhập tin nhắn…") }, shape = RoundedCornerShape(24.dp), maxLines = 5)
            Spacer(Modifier.width(8.dp)); IconButton(onClick = onSend, enabled = !busy, modifier = Modifier.size(48.dp).background(Purple, CircleShape)) { Icon(Icons.Default.Send, null, tint = Color.White) }
        }
    }
}
@Composable private fun Suggestion(s: String) { Surface(color = Color.White, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2D7FF))) { Text(s, Modifier.padding(horizontal = 12.dp, vertical = 9.dp), color = Purple, fontSize = 12.sp) } }

@Composable private fun HistoryScreen(chats: List<Chat>, onOpen: (String) -> Unit, onDelete: (String) -> Unit, onDeleteAll: () -> Unit) {
    var confirmAll by remember { mutableStateOf(false) }
    if (confirmAll) AlertDialog(
        onDismissRequest = { confirmAll = false },
        title = { Text("Xác nhận xóa lịch sử?") },
        text = { Text("Bạn có chắc chắn muốn xóa tất cả cuộc trò chuyện trên thiết bị này không?") },
        confirmButton = { TextButton(onClick = { onDeleteAll(); confirmAll = false }) { Text("Xóa", color = Color(0xFFB4235A)) } },
        dismissButton = { TextButton(onClick = { confirmAll = false }) { Text("Hủy") } }
    )
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Lịch sử trò chuyện", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink); TextButton(onClick = { confirmAll = true }) { Text("Xóa tất cả", color = Color(0xFFB4235A)) } }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(chats, key = { it.id }) { c -> Surface(color = Color.White, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { onOpen(c.id) }) { Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.ChatBubbleOutline, null, tint = Purple); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(c.title, fontWeight = FontWeight.SemiBold, color = Ink); Text("${c.messages.size} tin nhắn", color = Color.Gray, fontSize = 12.sp) }; IconButton(onClick = { onDelete(c.id) }) { Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFCA2860)) } } } } }
    }
}

@Composable private fun AdminScreen(store: Store, notice: String, setNotice: (String) -> Unit) {
    var key by remember { mutableStateOf(store.apiKey()) }; var endpoint by remember { mutableStateOf(store.endpoint()) }; var model by remember { mutableStateOf(store.model()) }; var show by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Cài đặt API (Admin) 🛡", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
        Surface(color = Color(0xFFEDE3FF), shape = RoundedCornerShape(16.dp)) { Text("Chỉ tài khoản admin mới được xem và thay đổi các cấu hình này. Nhập API Key có sẵn của bạn; ứng dụng không tự tạo key.", Modifier.padding(14.dp), color = DeepPurple) }
        Text("API Key", fontWeight = FontWeight.Bold); OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), singleLine = true, visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { IconButton(onClick = { show = !show }) { Icon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility, null) } })
        Text("Endpoint", fontWeight = FontWeight.Bold); OutlinedTextField(endpoint, { endpoint = it }, Modifier.fillMaxWidth(), singleLine = true)
        Text("Model", fontWeight = FontWeight.Bold); OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), singleLine = true)
        Button(onClick = { if (!endpoint.startsWith("https://") || model.isBlank()) setNotice("Endpoint phải dùng HTTPS và model không được trống.") else { store.saveApi(key, endpoint, model); setNotice("Đã lưu cấu hình thành công!") } }, Modifier.fillMaxWidth().height(52.dp)) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Lưu thay đổi") }
        if (notice.isNotBlank()) Text(notice, color = if (notice.contains("thành công")) Color(0xFF16803C) else Color(0xFFB3261E))
        Text("Lưu ý: API key hiện được lưu cục bộ trong vùng dữ liệu riêng của ứng dụng. Không chia sẻ thiết bị hoặc bản sao lưu không tin cậy.", color = Color.Gray, fontSize = 12.sp)
    }
}
@Composable private fun AboutScreen() { Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text("V", color = Purple, fontSize = 64.sp, fontWeight = FontWeight.Black); Text("VinhAI 3.0", color = Purple, fontSize = 28.sp, fontWeight = FontWeight.Bold); Text("Trợ lý AI của bạn", color = Ink); Spacer(Modifier.height(12.dp)); Text("Giao diện tím – trắng · Chat API tương thích OpenAI · Lưu lịch sử trên thiết bị", color = Color.Gray) } }

private fun callAi(store: Store, msgs: List<Msg>): String {
    val key = store.apiKey(); if (key.isBlank()) return "Chưa cấu hình API Key. Admin hãy mở Cài đặt API để thiết lập trước."
    return try {
        val body = JSONObject().put("model", store.model()).put("messages", JSONArray().apply { msgs.forEach { put(JSONObject().put("role", it.role).put("content", it.text)) } }).toString()
        val request = Request.Builder().url(store.endpoint().trimEnd('/') + "/chat/completions").addHeader("Authorization", "Bearer $key").addHeader("Content-Type", "application/json").post(body.toRequestBody("application/json".toMediaType())).build()
        OkHttpClient().newCall(request).execute().use { response -> val raw = response.body?.string().orEmpty(); if (!response.isSuccessful) "Lỗi API (${response.code}): ${raw.take(500)}" else JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content") ?: "Không nhận được nội dung trả lời." }
    } catch (e: Exception) { "Không thể kết nối API: ${e.message ?: "Lỗi mạng"}" }
}
