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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The admin home frame: the same shape as the shipped admin app — a white bar with a gold line, the
 * live counters under it, then the module grid, each tile carrying the icon in a coloured circle and
 * its waiting count as a red badge. Slice 1 fills in four of these tiles; the rest are listed and
 * say plainly that they are not in this build yet rather than disappearing.
 */
data class AdminModule(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val badge: Int = 0,
    val ready: Boolean = false,
)

fun adminModules(profile: AdminProfile, pendingApprovals: Int, attendanceGaps: Int): List<AdminModule> = buildList {
    add(AdminModule("الموافقات", Icons.Filled.Checklist, GsAdmin.Blue, pendingApprovals, ready = true))
    add(AdminModule("طلبات المصاريف", Icons.Filled.Payments, GsAdmin.Gold, pendingApprovals, ready = true))
    add(AdminModule("تسجيل الحضور", Icons.Filled.CalendarMonth, GsAdmin.Success, attendanceGaps, ready = true))
    add(AdminModule("الإشعارات", Icons.Filled.Notifications, GsAdmin.Warning, 0, ready = true))
    add(AdminModule("الموظفون", Icons.Filled.Groups, GsAdmin.BlueDark))
    add(AdminModule("المواقع والورديات", Icons.Filled.LocationCity, GsAdmin.Navy))
    add(AdminModule("بحث", Icons.Filled.Search, GsAdmin.Silver))
    add(AdminModule("المهام والبلاغات", Icons.Filled.TaskAlt, GsAdmin.Warning))
    add(AdminModule("الماكينات", Icons.Filled.PrecisionManufacturing, GsAdmin.Blue))
    add(AdminModule("المخازن والمعرض", Icons.Filled.Warehouse, GsAdmin.NavyDark))
    add(AdminModule("التقارير", Icons.Filled.Assessment, GsAdmin.Gold))
    add(AdminModule("المالية", Icons.Filled.AccountBalanceWallet, GsAdmin.Success))
    add(AdminModule("البريد الإلكتروني", Icons.Filled.Mail, GsAdmin.BlueDark))
    add(AdminModule("المستخدمون والصلاحيات", Icons.Filled.Badge, GsAdmin.Navy))
    if (profile.role == AdminRole.OPS_MANAGER) {
        add(AdminModule("الأجهزة وإيقاف الحسابات", Icons.Filled.Notifications, GsAdmin.Danger))
    }
}

@Composable
fun AdminHomeScreen(
    profile: AdminProfile,
    modules: List<AdminModule>,
    onOpen: (AdminModule) -> Unit,
    onSignOut: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(GsAdmin.Bg)) {
        // White bar, gold hairline underneath: the admin app's header, not the technician app's.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GsAdmin.Card)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("إدارة جولدن شاين", color = GsAdmin.Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(profile.name.ifBlank { profile.role.labelAr }, color = GsAdmin.Muted, fontSize = 12.sp)
            }
            Text(
                "خروج",
                color = GsAdmin.BlueDark,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onSignOut() },
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(GsAdmin.Gold))

        val pending = modules.firstOrNull { it.title == "الموافقات" }?.badge ?: 0
        val gaps = modules.firstOrNull { it.title == "تسجيل الحضور" }?.badge ?: 0
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CounterCard("طلبات مستنية", pending, GsAdmin.Danger, Modifier.weight(1f))
            CounterCard("نواقص حضور النهاردة", gaps, GsAdmin.Warning, Modifier.weight(1f))
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(modules) { module -> ModuleTile(module) { onOpen(module) } }
        }
    }
}

@Composable
private fun CounterCard(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GsAdmin.Card)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value.toString(), color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            Text(label, color = GsAdmin.Muted, fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun ModuleTile(module: AdminModule, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(GsAdmin.Card)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(module.tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(module.icon, contentDescription = null, tint = module.tint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            if (module.badge > 0) {
                Box(
                    modifier = Modifier.clip(CircleShape).background(GsAdmin.Danger).padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(module.badge.toString(), color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            module.title,
            color = GsAdmin.Navy,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )
        if (!module.ready) {
            Text("مش في النسخة دي لسه", color = GsAdmin.Muted, fontSize = 10.5.sp)
        }
    }
}
