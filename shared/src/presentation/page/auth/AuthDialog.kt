package ink.qingshuige.tangyuan.presentation.page.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Lucide
import ink.qingshuige.tangyuan.core.network.userMessage
import ink.qingshuige.tangyuan.core.session.SessionStore
import ink.qingshuige.tangyuan.data.api.AuthApi
import ink.qingshuige.tangyuan.data.dto.LoginRequest
import ink.qingshuige.tangyuan.data.dto.RegisterRequest
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private enum class AuthTab(val label: String) {
    LOGIN("登录"),
    REGISTER("注册"),
}

@Composable
fun AuthDialog(
    onDismiss: () -> Unit,
    onAuthenticated: () -> Unit = onDismiss,
    initialRegister: Boolean = false,
    authApi: AuthApi = koinInject(),
    sessionStore: SessionStore = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(if (initialRegister) AuthTab.REGISTER else AuthTab.LOGIN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var isoRegionName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty()) {
            errorMessage = if (tab == AuthTab.LOGIN) "请输入邮箱或手机号" else "请输入邮箱地址"
            return
        }
        if (password.isEmpty()) {
            errorMessage = "请输入密码"
            return
        }
        if (tab == AuthTab.REGISTER) {
            if (nickname.trim().isEmpty()) {
                errorMessage = "请输入昵称"
                return
            }
            if (password.length < 8) {
                errorMessage = "密码长度至少为 8 位"
                return
            }
        }
        scope.launch {
            isSubmitting = true
            errorMessage = null
            val result = if (tab == AuthTab.LOGIN) {
                authApi.login(LoginRequest(email = cleanEmail, password = password))
            } else {
                authApi.register(
                    RegisterRequest(
                        email = cleanEmail,
                        password = password,
                        nickname = nickname.trim(),
                        phoneNumber = phoneNumber.trim().takeIf { it.isNotEmpty() },
                        isoRegionName = isoRegionName.trim().uppercase().takeIf { it.isNotEmpty() },
                    )
                )
            }
            isSubmitting = false
            result.fold(
                onSuccess = { loginResponse ->
                    sessionStore.applyLogin(loginResponse)
                    onAuthenticated()
                },
                onFailure = { error ->
                    errorMessage = error.userMessage
                },
            )
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (tab == AuthTab.LOGIN) "登录糖原社区" else "加入糖原社区")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AuthTab.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = tab == item,
                            onClick = {
                                if (!isSubmitting) {
                                    tab = item
                                    errorMessage = null
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, AuthTab.entries.size),
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMessage = null },
                    label = { Text(if (tab == AuthTab.LOGIN) "邮箱 / 手机号（老用户）" else "邮箱") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (tab == AuthTab.LOGIN) KeyboardType.Text else KeyboardType.Email,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (tab == AuthTab.REGISTER) {
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { if (it.length <= 20) nickname = it; errorMessage = null },
                        label = { Text("昵称（1-20 字）") },
                        singleLine = true,
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text(if (tab == AuthTab.REGISTER) "密码（至少 8 位）" else "密码") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Lucide.EyeOff else Lucide.Eye,
                                contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (tab == AuthTab.REGISTER) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = isoRegionName,
                            onValueChange = { if (it.length <= 8) isoRegionName = it },
                            label = { Text("地区代码（可选）") },
                            placeholder = { Text("如 CN") },
                            singleLine = true,
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { if (it.length <= 32) phoneNumber = it },
                            label = { Text("手机号（可选）") },
                            singleLine = true,
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1.3f),
                        )
                    }
                }

                errorMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = ::submit,
                enabled = !isSubmitting,
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("提交中...")
                } else {
                    Text(if (tab == AuthTab.LOGIN) "登录" else "注册并登录")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("取消")
            }
        },
    )
}
