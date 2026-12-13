package com.tanu.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val Ink = Color(0xFF070812)
private val Panel = Color(0xFF111528)
private val Violet = Color(0xFF8172FF)
private val Cyan = Color(0xFF35D8E6)
private val Muted = Color(0xFF9BA2BC)
private val client = OkHttpClient()

data class ChatLine(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
        }
        setContent { TanuApp(onSpeak = { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "tanu") }) }
    }
    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun TanuApp(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("tanu_settings", 0)
    var provider by remember { mutableStateOf(prefs.getString("provider", "Gemini") ?: "Gemini") }
    var geminiKey by remember { mutableStateOf(prefs.getString("gemini_key", "") ?: "") }
    var geminiModel by remember { mutableStateOf(prefs.getString("gemini_model", "gemini-2.0-flash-lite") ?: "") }
    var groqKey by remember { mutableStateOf(prefs.getString("groq_key", "") ?: "") }
    var groqModel by remember { mutableStateOf(prefs.getString("groq_model", "openai/gpt-oss-20b") ?: "") }
    var showSettings by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf(ChatLine("Hey! আমি TANU. আজ কীভাবে সাহায্য করতে পারি?", false)) }
    val scope = rememberCoroutineScope()
    var recognizer: SpeechRecognizer? by remember { mutableStateOf(null) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startSpeech(context, { listening = true; input = it; listening = false }, { listening = false; error = it })
        else error = "Voice input-এর জন্য Microphone permission প্রয়োজন।"
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Violet, secondary = Cyan,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF11152B), Ink, Color(0xFF090B18))))) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(Violet, Cyan))), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(25.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("TANU AI", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                        Text("PERSONAL ASSISTANT  ·  $provider", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                    }
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Rounded.Tune, "Settings", tint = Color.White) }
                }

                if (!showSettings) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Good evening.", color = Muted, fontSize = 14.sp)
                            Text("What’s on your mind?", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        }
                        Orb()
                    }
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickChip("✦  Ask anything")
                        QuickChip("⌁  Voice chat")
                        QuickChip("◈  Explore")
                    }
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 14.dp)) {
                        items(messages) { line ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                                Column(
                                    Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(18.dp))
                                        .background(if (line.fromUser) Brush.linearGradient(listOf(Color(0xFF5146A8), Color(0xFF34305F))) else Brush.linearGradient(listOf(Color(0xFF171D32), Color(0xFF121729))))
                                        .padding(14.dp)
                                ) {
                                    Text(if (line.fromUser) "YOU" else "TANU", color = if (line.fromUser) Color(0xFFDAD6FF) else Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                    Spacer(Modifier.height(5.dp))
                                    Text(line.text, color = Color(0xFFF5F5FF), fontSize = 14.sp, lineHeight = 21.sp)
                                }
                            }
                        }
                    }
                    if (error.isNotBlank()) Text(error, color = Color(0xFFFF9292), fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF171C30))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(Cyan),
                            decorationBox = { inner -> Box { if (input.isEmpty()) Text("Message TANU...", color = Muted); inner() } })
                        IconButton(onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                                startSpeech(context, { input = it }, { error = it })
                            else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }) { Icon(Icons.Rounded.Mic, "Voice input", tint = Cyan) }
                        IconButton(enabled = input.isNotBlank() && !busy, onClick = {
                            val prompt = input.trim()
                            input = ""
                            messages.add(ChatLine(prompt, true))
                            busy = true; error = ""
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    askAI(provider, prompt, geminiKey, geminiModel, groqKey, groqModel, messages.toList())
                                }
                                messages.add(ChatLine(result, false))
                                if (result.startsWith("Connection error:").not() && result.startsWith("API error:").not()) onSpeakIfVoiceDisabled(result, onSpeak)
                                if (result.startsWith("Connection error:") || result.startsWith("API error:")) error = result
                                busy = false
                            }
                        }) { Icon(Icons.Rounded.ArrowUpward, "Send", tint = if (input.isNotBlank()) Color.White else Muted) }
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = Cyan, trackColor = Color.Transparent)
                    Spacer(Modifier.height(12.dp))
                } else {
                    SettingsPanel(
                        provider, { provider = it; prefs.edit().putString("provider", it).apply() },
                        geminiKey, { geminiKey = it; prefs.edit().putString("gemini_key", it).apply() },
                        geminiModel, { geminiModel = it; prefs.edit().putString("gemini_model", it).apply() },
                        groqKey, { groqKey = it; prefs.edit().putString("groq_key", it).apply() },
                        groqModel, { groqModel = it; prefs.edit().putString("groq_model", it).apply() },
                        onBack = { showSettings = false }
                    )
                }
            }
        }
    }
}

private fun onSpeakIfVoiceDisabled(text: String, speak: (String) -> Unit) {
    // Text-to-speech is initialized and ready; automatic reading is intentionally opt-in in a later setting.
}

@Composable
private fun Orb() {
    val transition = rememberInfiniteTransition(label = "orb")
    val scale by transition.animateFloat(0.94f, 1.06f, infiniteRepeatable(tween(1700), RepeatMode.Reverse), label = "scale")
    Box(Modifier.size(62.dp).scale(scale).clip(CircleShape).background(Brush.radialGradient(listOf(Cyan.copy(.8f), Violet.copy(.45f), Color.Transparent))), contentAlignment = Alignment.Center) {
        Box(Modifier.size(37.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF9A8DFF), Color(0xFF29D9E8)))))
        Box(Modifier.size(14.dp).clip(CircleShape).background(Color.White.copy(.9f)))
    }
}

@Composable
private fun QuickChip(text: String) {
    Surface(color = Color.White.copy(.06f), shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(.08f))) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 9.dp), color = Color(0xFFD8D9EA), fontSize = 11.sp)
    }
}

@Composable
private fun SettingsPanel(
    provider: String, setProvider: (String) -> Unit,
    geminiKey: String, setGeminiKey: (String) -> Unit,
    geminiModel: String, setGeminiModel: (String) -> Unit,
    groqKey: String, setGroqKey: (String) -> Unit,
    groqModel: String, setGroqModel: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, null) }
            Text("AI Configuration", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Text("Choose your assistant engine", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = provider == "Gemini", onClick = { setProvider("Gemini") }, label = { Text("Gemini") })
            FilterChip(selected = provider == "Groq", onClick = { setProvider("Groq") }, label = { Text("Groq") })
        }
        Spacer(Modifier.height(12.dp))
        Text("GOOGLE GEMINI", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        OutlinedTextField(geminiKey, setGeminiKey, Modifier.fillMaxWidth(), label = { Text("Gemini API key") }, singleLine = true)
        OutlinedTextField(geminiModel, setGeminiModel, Modifier.fillMaxWidth(), label = { Text("Model ID") }, singleLine = true)
        Spacer(Modifier.height(18.dp))
        Text("GROQ", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        OutlinedTextField(groqKey, setGroqKey, Modifier.fillMaxWidth(), label = { Text("Groq API key") }, singleLine = true)
        OutlinedTextField(groqModel, setGroqModel, Modifier.fillMaxWidth(), label = { Text("Model ID") }, singleLine = true)
        Spacer(Modifier.height(12.dp))
        Text("Keys are stored locally on this device. For stronger protection, use a secured backend rather than shipping a personal key in an app.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        Spacer(Modifier.weight(1f))
        Button(onClick = onBack, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Save & return") }
        Spacer(Modifier.height(20.dp))
    }
}

private fun startSpeech(context: android.content.Context, onResult: (String) -> Unit, onError: (String) -> Unit) {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
        onError("এই ডিভাইসে Speech Recognition service পাওয়া যায়নি।"); return
    }
    val sr = SpeechRecognizer.createSpeechRecognizer(context)
    sr.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onError(error: Int) { onError("Voice recognition failed ($error). আবার চেষ্টা করুন।"); sr.destroy() }
        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!text.isNullOrBlank()) onResult(text) else onError("কথা বুঝতে পারিনি।")
            sr.destroy()
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    })
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
    }
    sr.startListening(intent)
}

private fun askAI(
    provider: String, prompt: String, gKey: String, gModel: String,
    qKey: String, qModel: String, history: List<ChatLine>
): String {
    return try {
        if (provider == "Gemini") {
            if (gKey.isBlank()) return "API error: Settings থেকে Gemini API key যোগ করুন।"
            val contents = JSONArray()
            history.takeLast(12).forEach { line ->
                contents.put(JSONObject().put("role", if (line.fromUser) "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", line.text))))
            }
            val body = JSONObject().put("contents", contents).toString()
            val url = "https://generativelanguage.googleapis.com/v1beta/models/${gModel.ifBlank { "gemini-2.0-flash-lite" }}:generateContent?key=$gKey"
            val req = Request.Builder().url(url).post(body.toRequestBody("application/json".toMediaType())).build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) "API error: ${res.code} ${raw.take(220)}"
                else JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")
                    ?.optJSONArray("parts")?.optJSONObject(0)?.optString("text") ?: "উত্তর পাওয়া যায়নি।"
            }
        } else {
            if (qKey.isBlank()) return "API error: Settings থেকে Groq API key যোগ করুন।"
            val msgs = JSONArray()
            msgs.put(JSONObject().put("role", "system").put("content", "You are TANU, a friendly and helpful bilingual Bangla-English personal assistant."))
            history.takeLast(12).forEach { line -> msgs.put(JSONObject().put("role", if (line.fromUser) "user" else "assistant").put("content", line.text)) }
            val body = JSONObject().put("model", qModel.ifBlank { "openai/gpt-oss-20b" }).put("messages", msgs).toString()
            val req = Request.Builder().url("https://api.groq.com/openai/v1/chat/completions")
                .header("Authorization", "Bearer $qKey").post(body.toRequestBody("application/json".toMediaType())).build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) "API error: ${res.code} ${raw.take(220)}"
                else JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content") ?: "উত্তর পাওয়া যায়নি।"
            }
        }
    } catch (e: Exception) { "Connection error: ${e.message ?: "Network unavailable"}" }
}
