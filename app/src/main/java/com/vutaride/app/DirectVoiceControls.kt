package com.vutaride.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

@Composable
fun DirectVoiceControls() {
    val context = LocalContext.current
    var pending by remember { mutableStateOf("") }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) when (pending) {
            "call" -> DirectVoice.call()
            "accept" -> DirectVoice.accept()
            "ptt" -> DirectVoice.pttMode()
        }
        pending = ""
    }
    fun action(kind: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pending = kind; permission.launch(Manifest.permission.RECORD_AUDIO); return
        }
        when (kind) {
            "call" -> DirectVoice.call()
            "accept" -> DirectVoice.accept()
            "ptt" -> DirectVoice.pttMode()
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17232E)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("GỌI THOẠI / BỘ ĐÀM", color = Color.White)
            Text(DirectVoice.message, color = Color(0xFF9FB0BD))
            when (DirectVoice.state) {
                "ready", "ptt" -> {
                    Button(onClick = { action("call") }, modifier = Modifier.fillMaxWidth()) { Text("GỌI THOẠI") }
                    if (DirectVoice.state == "ready") Button(onClick = { action("ptt") }, modifier = Modifier.fillMaxWidth()) { Text("BẬT BỘ ĐÀM PTT") }
                    else {
                        Surface(color = if (DirectVoice.talking) Color(0xFF16804A) else Color(0xFF1765A3), shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                                detectTapGestures(onPress = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                        pending = "mic"; permission.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        DirectVoice.startMic()
                                        try { tryAwaitRelease() } finally { DirectVoice.stopMic() }
                                    }
                                })
                            }) {
                            Box(Modifier.padding(20.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                Text(if (DirectVoice.talking) "ĐANG NÓI…" else "NHẤN GIỮ ĐỂ NÓI", color = Color.White)
                            }
                        }
                        TextButton(onClick = { DirectVoice.hangup() }) { Text("Tắt bộ đàm") }
                    }
                }
                "incoming" -> {
                    Button(onClick = { action("accept") }) { Text("NHẬN CUỘC GỌI") }
                    TextButton(onClick = { DirectVoice.hangup() }) { Text("TỪ CHỐI") }
                }
                "calling", "call" -> Button(onClick = { DirectVoice.hangup() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))) { Text("KẾT THÚC / HỦY GỌI") }
                else -> Text("Kết nối điện thoại trước để gọi thoại.", color = Color(0xFF9FB0BD))
            }
        }
    }
}
