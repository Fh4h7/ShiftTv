package com.shifttv.app

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID

@Composable
fun SourcesScreen(vm: MainViewModel) {
    var form by remember { mutableStateOf<SourceType?>(null) }
    BackHandler(enabled = form != null) { form = null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 56.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("ShiftTV", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)

        val kind = form
        if (kind == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvButton("Add M3U link") { form = SourceType.M3U }
                TvButton("Add login (domain / user / password)") { form = SourceType.XTREAM }
            }
            if (vm.sources.isEmpty()) {
                Text(
                    "No sources yet. Add an M3U link, or log in with the details from your provider.",
                    color = Muted,
                )
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.sources, key = { it.id }) { s ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FocusCard(modifier = Modifier.weight(1f), onClick = { vm.open(s) }) {
                            Column {
                                Text(s.name, color = Color.White, fontSize = 18.sp, maxLines = 1)
                                Text(subtitle(s), color = Muted, fontSize = 13.sp, maxLines = 1)
                            }
                        }
                        TvButton("Remove") { vm.remove(s.id) }
                    }
                }
            }
        } else {
            SourceForm(
                type = kind,
                onSave = { vm.save(it) { form = null } },
                onCancel = { form = null },
            )
        }
    }
}

private fun subtitle(s: Source): String = when (s.type) {
    SourceType.M3U -> s.url
    SourceType.XTREAM -> XtreamApi.base(s.url).substringAfter("://") + "  ·  " + s.username
}

@Composable
private fun SourceForm(type: SourceType, onSave: (Source) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var ext by remember { mutableStateOf("ts") }
    var error by remember { mutableStateOf<String?>(null) }
    val xtream = type == SourceType.XTREAM

    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            if (xtream) "Log in with your provider's details" else "Add an M3U link",
            color = Color.White,
            fontSize = 22.sp,
        )
        LabeledField(label = "Name (optional)", value = name, onChange = { name = it })
        LabeledField(
            label = if (xtream) "Server (domain or domain:port)" else "M3U link",
            value = url,
            onChange = { url = it },
            keyboard = KeyboardType.Uri,
        )
        if (xtream) {
            LabeledField(label = "Username", value = user, onChange = { user = it })
            LabeledField(label = "Password", value = pass, onChange = { pass = it }, secret = !showPass)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvButton(if (showPass) "Hide password" else "Show password") { showPass = !showPass }
                TvButton("Stream format: ${ext.uppercase()}") {
                    ext = if (ext == "ts") "m3u8" else "ts"
                }
            }
        }
        error?.let { Text(it, color = Color(0xFFFF7A7A)) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvButton("Save") {
                when {
                    url.isBlank() -> error = "Enter the address first"
                    xtream && (user.isBlank() || pass.isBlank()) -> error = "Enter the username and password"
                    else -> {
                        error = null
                        val host = runCatching { Uri.parse(XtreamApi.base(url)).host }.getOrNull()
                        onSave(
                            Source(
                                id = UUID.randomUUID().toString(),
                                name = name.ifBlank { host ?: "Source" },
                                type = type,
                                url = url.trim(),
                                username = user.trim(),
                                password = pass,
                                ext = ext,
                            ),
                        )
                    }
                }
            }
            TvButton("Cancel") { onCancel() }
        }
    }
}
