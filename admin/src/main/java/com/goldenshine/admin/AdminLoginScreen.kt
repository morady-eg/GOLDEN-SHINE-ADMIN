package com.goldenshine.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Admin sign-in. Same fields and same call as the admin app staff use today: phone first, then the
 * password, no email, no Dahab. The role gate is applied after the server answers, so a technician
 * account is refused with a sentence rather than being let into a screen it cannot use.
 */
@Composable
fun AdminLoginScreen(
    repository: AdminRepository,
    onSignedIn: (AdminProfile) -> Unit,
) {
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().background(GsAdmin.Bg).padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "إدارة جولدن شاين",
            color = GsAdmin.Navy,
            fontSize = 24.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        )
        Spacer(Modifier.height(18.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(GsAdmin.Card)
                .padding(18.dp),
        ) {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("اسم المستخدم أو رقم الموبايل") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("كلمة المرور") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            val shown = error
            if (shown != null) {
                Spacer(Modifier.height(8.dp))
                Text(shown, color = GsAdmin.Danger, fontSize = 12.5.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            onSignedIn(repository.signIn(phone, password))
                        } catch (e: Exception) {
                            error = e.message ?: "تعذر تسجيل الدخول. جرّب تاني."
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy && phone.isNotBlank() && password.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GsAdmin.Navy,
                    contentColor = Color.White,
                    disabledContainerColor = GsAdmin.Disabled,
                    disabledContentColor = Color.White,
                ),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                if (busy) CircularProgressIndicator(color = GsAdmin.Gold, strokeWidth = 2.dp, modifier = Modifier.height(20.dp))
                else Text("تسجيل الدخول", fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.Center) {
            Text(
                "الدخول لمدير التشغيل والمدير العام",
                color = GsAdmin.Muted,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GsAdmin.Gold,
    unfocusedBorderColor = Color.Transparent,
    focusedContainerColor = GsAdmin.Field,
    unfocusedContainerColor = GsAdmin.Field,
    focusedTextColor = GsAdmin.Ink,
    unfocusedTextColor = GsAdmin.Ink,
)
