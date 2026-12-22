package com.mylaptopmarket

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.ui.screens.AdminKeyboardDoneBar
import com.mylaptopmarket.ui.screens.rememberAdminKeyboardDismiss
import androidx.navigation.compose.rememberNavController
import com.mylaptopmarket.network.AdminSessionManager
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.ui.navigation.AdminNavGraph
import com.mylaptopmarket.ui.theme.MyLaptopMarketTheme
import com.mylaptopmarket.ui.theme.PrimaryBlue
import com.mylaptopmarket.util.confirmAdminBiometric
import kotlinx.coroutines.launch

@Composable
fun AdminApp() {
    MyLaptopMarketTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            val session by AdminSessionManager.currentSession.collectAsState()
            var unlocked by remember { mutableStateOf(session == null) }
            val scope = rememberCoroutineScope()
            LaunchedEffect(session?.token) {
                if (session == null) {
                    unlocked = true
                    return@LaunchedEffect
                }
                unlocked = confirmAdminBiometric()
                ApiAdminRepository().notificationPrefs().onFailure {
                    if (AdminSessionManager.currentSession.value == null) unlocked = true
                }
            }
            if (session != null && !unlocked) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("MLM Admin", fontWeight = FontWeight.Bold, fontSize = 28.sp, color = PrimaryBlue)
                    Text("Unlock with Face ID to continue.", modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                    Button(onClick = {
                        scope.launch { unlocked = confirmAdminBiometric() }
                    }) { Text("Unlock") }
                }
            } else {
                val navController = rememberNavController()
                val dismissKeyboard = rememberAdminKeyboardDismiss()
                val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                Box(Modifier.fillMaxSize()) {
                    AdminNavGraph(navController = navController, standalone = true)
                    Column(Modifier.align(Alignment.BottomCenter)) {
                        AdminKeyboardDoneBar(imeVisible, dismissKeyboard)
                    }
                }
            }
        }
    }
}
