package com.example.qrnavigationapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginScreen(
    container: AppContainer,
    onLoggedIn: () -> Unit
) {
    val session = container.session
    var mode by rememberSaveable { mutableStateOf(if (session.hasAccount) "login" else "register") }
    var name by rememberSaveable { mutableStateOf("") }
    var login by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var oldPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    var notice by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppLightGreen)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AppDarkGreen),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "QR-Навигация ТПУ",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        Text(
            text = "Методички и ИИ-наставник\nпо лабораторным работам",
            fontSize = 14.sp,
            color = Color(0xFF4A6B40),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                if (mode == "register") {
                    LoginField(label = "ФИО", value = name, onValueChange = { name = it })
                    Spacer(modifier = Modifier.height(12.dp))
                }
                LoginField(label = "Логин", value = login, onValueChange = { login = it })
                Spacer(modifier = Modifier.height(12.dp))
                if (mode == "change") {
                    LoginField(
                        label = "Старый пароль",
                        value = oldPassword,
                        onValueChange = { oldPassword = it },
                        password = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LoginField(
                        label = "Новый пароль",
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        password = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LoginField(
                        label = "Подтвердите пароль",
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        password = true
                    )
                } else {
                    LoginField(
                        label = "Пароль",
                        value = password,
                        onValueChange = { password = it },
                        password = true
                    )
                }

                if (error.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = error,
                        fontSize = 13.sp,
                        color = Color(0xFFC62828)
                    )
                }

                if (notice.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = notice,
                        fontSize = 13.sp,
                        color = Color(0xFF2E7D32)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val err = when (mode) {
                            "register" -> session.register(name, login, password)
                            "change" -> session.changePassword(login, oldPassword, newPassword, confirmPassword)
                            else -> session.signIn(login, password)
                        }
                        if (err == null) {
                            error = ""
                            notice = ""
                            if (mode == "change") {
                                notice = "Пароль изменён. Войдите"
                                mode = "login"
                                oldPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                            } else {
                                onLoggedIn()
                            }
                        } else {
                            error = err
                            notice = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppDarkGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = when (mode) {
                            "register" -> "Создать аккаунт"
                            "change" -> "Сменить пароль"
                            else -> "Войти"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                TextButton(
                    onClick = {
                        mode = if (mode == "register") "login" else "register"
                        error = ""
                        notice = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (mode == "register") "Уже есть аккаунт — войти" else "Нет аккаунта — зарегистрироваться",
                        color = AppDarkGreen,
                        fontSize = 14.sp
                    )
                }

                TextButton(
                    onClick = {
                        mode = if (mode == "change") "login" else "change"
                        error = ""
                        notice = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (mode == "change") "Вернуться ко входу" else "Сменить пароль",
                        color = AppDarkGreen,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Методички хранятся в университетском хранилище\nи скачиваются по HTTPS — интернет нужен при обновлении",
            fontSize = 12.sp,
            color = Color(0xFF608058),
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun LoginField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    password: Boolean = false
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 14.sp) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = FieldCream,
            unfocusedContainerColor = FieldCream,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedLabelColor = AppDarkGreen
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
