package com.shifttv.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@Composable
fun ChannelsScreen(vm: MainViewModel) {
    val channels = vm.channels
    val groups = remember(channels) { listOf("All") + channels.map { it.group }.distinct() }
    var group by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }
    val visible = remember(channels, group, query) {
        val q = query.trim()
        channels.filter { ch ->
            (group == "All" || ch.group == group) &&
                (q.isEmpty() || ch.name.contains(q, ignoreCase = true))
        }
    }

    val rowFocus = remember { FocusRequester() }
    val groupFocus = remember { FocusRequester() }

    LaunchedEffect(vm.screen) {
        if (vm.screen == Screen.CHANNELS) {
            delay(150)
            val restored = vm.lastPlayedId != null && runCatching { rowFocus.requestFocus() }.isSuccess
            if (!restored) runCatching { groupFocus.requestFocus() }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp, vertical = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(modifier = Modifier.width(270.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                vm.activeName,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(groups) { i, g ->
                    val mod = if (i == 0) Modifier.focusRequester(groupFocus) else Modifier
                    TvButton(
                        text = g,
                        modifier = mod.fillMaxWidth(),
                        selected = g == group,
                    ) { group = g }
                }
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search channels") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("${visible.size} channels", color = Muted, fontSize = 13.sp)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(visible, key = { it.id }) { ch ->
                    val mod = if (ch.id == vm.lastPlayedId) Modifier.focusRequester(rowFocus) else Modifier
                    FocusCard(
                        modifier = mod.fillMaxWidth(),
                        onClick = { vm.play(ch, visible) },
                    ) {
                        ChannelLogo(ch.logo)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.name, color = Color.White, fontSize = 17.sp, maxLines = 1)
                            Text(ch.group, color = Muted, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelLogo(url: String?) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x33FFFFFF)),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp),
            )
        }
    }
}
