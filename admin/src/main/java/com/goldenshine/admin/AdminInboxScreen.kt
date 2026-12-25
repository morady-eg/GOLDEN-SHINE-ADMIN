package com.goldenshine.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** One row of the notifications inbox, as the admin app reads it today. */
data class InboxRow(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: String,
    val unread: Boolean,
)

/**
 * The notifications inbox: newest first, unread marked with a gold dot, tap marks one read. A failed
 * read says so instead of showing an empty list, because an empty inbox and an unreachable server are
 * not the same thing.
 */
@Composable
fun AdminInboxScreen(
    load: suspend () -> List<InboxRow>,
    markRead: suspend (String) -> Unit,
    onBack: () -> Unit,
) {
    var rows by remember { mutableStateOf<List<InboxRow>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            rows = load()
        } catch (e: Exception) {
            error = e.message ?: "تعذر تحميل الإشعارات"
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(GsAdmin.Bg)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(GsAdmin.Card).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("رجوع", color = GsAdmin.BlueDark, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.width(12.dp))
            Text("الإشعارات", color = GsAdmin.Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(GsAdmin.Gold))

        val list = rows
        when {
            error != null -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(error!!, color = GsAdmin.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GsAdmin.Navy)
            }
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("مفيش إشعارات", color = GsAdmin.Muted, fontSize = 13.sp)
            }
            else -> LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(list, key = { it.id }) { row ->
                    InboxCard(row) {
                        if (row.unread) {
                            rows = rows?.map { if (it.id == row.id) it.copy(unread = false) else it }
                            scope.launch { runCatching { markRead(row.id) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxCard(row: InboxRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GsAdmin.Card)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(if (row.unread) GsAdmin.Gold else Color.Transparent),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(row.title, color = GsAdmin.Navy, fontSize = 13.5.sp, fontWeight = if (row.unread) FontWeight.Bold else FontWeight.Medium)
            if (row.body.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(row.body, color = GsAdmin.Muted, fontSize = 12.sp)
            }
            if (row.createdAt.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(row.createdAt.take(16).replace('T', ' '), color = GsAdmin.Silver, fontSize = 10.5.sp)
            }
        }
    }
}
