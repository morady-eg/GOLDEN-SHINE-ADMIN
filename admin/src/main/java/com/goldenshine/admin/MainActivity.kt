package com.goldenshine.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = AdminRepository.fromBuild()
        setContent { AdminTheme { AdminRoot(repository) } }
    }
}

private sealed interface AdminScreen {
    data object Login : AdminScreen
    data class Home(val profile: AdminProfile) : AdminScreen
    data object Approvals : AdminScreen
    data object Inbox : AdminScreen
}

@Composable
private fun AdminRoot(repository: AdminRepository) {
    var screen by remember { mutableStateOf<AdminScreen>(AdminScreen.Login) }
    // Kept so the back arrow from a module returns to the home screen instead of throwing
    // the person back to the sign-in screen.
    var signedIn by remember { mutableStateOf<AdminProfile?>(null) }
    var pending by remember { mutableStateOf(0) }
    var gaps by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    when (val current = screen) {
        AdminScreen.Login -> AdminLoginScreen(repository) { profile ->
            signedIn = profile
            screen = AdminScreen.Home(profile)
            scope.launch {
                // Counts come from the same tables the approvals screen reads; a failure leaves them
                // at zero and says nothing, because a wrong number is worse than no number.
                pending = runCatching { repository.pendingApprovals().size }.getOrDefault(0)
            }
        }

        is AdminScreen.Home -> {
            val modules = adminModules(current.profile, pending, gaps)
            AdminHomeScreen(
                profile = current.profile,
                modules = modules,
                onOpen = { module ->
                    when {
                        module.title == "الموافقات" -> screen = AdminScreen.Approvals
                        module.title == "الإشعارات" -> screen = AdminScreen.Inbox
                        module.ready -> Unit
                        else -> note = "«${module.title}» مش في النسخة دي لسه"
                    }
                },
                onSignOut = {
                    signedIn = null
                    screen = AdminScreen.Login
                },
            )
            val shown = note
            if (shown != null) {
                androidx.compose.material3.Text(shown, color = GsAdmin.Muted)
                note = null
            }
        }

        AdminScreen.Approvals -> AdminApprovalsScreen(
            load = { repository.pendingApprovals() },
            decide = { id, approve -> repository.decide(id, approve) },
            onBack = {
                screen = signedIn?.let { AdminScreen.Home(it) } ?: AdminScreen.Login
            },
        )

        AdminScreen.Inbox -> AdminInboxScreen(
            load = { repository.inbox() },
            markRead = { id -> repository.markInboxRead(id) },
            onBack = {
                screen = signedIn?.let { AdminScreen.Home(it) } ?: AdminScreen.Login
            },
        )
    }
}
