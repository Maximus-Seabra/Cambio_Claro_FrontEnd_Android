package com.cambioclaro.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private val CambioColors = lightColorScheme(
    primary = Color(0xFF0B6E8A),
    onPrimary = Color.White,
    secondary = Color(0xFF084F64),
    error = Color(0xFFB3261E)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = CambioColors) {
                Surface(Modifier.fillMaxSize()) {
                    AppNav()
                }
            }
        }
    }
}

/**
 * Rotas:
 *  home                      tela inicial
 *  list/{key}                listagem de uma entidade
 *  detail/{key}/{id}         detalhe do registro
 *  form/{key}/{id}           formulário (id = 0 significa novo cadastro)
 */
@Composable
fun AppNav() {
    val nav = rememberNavController()
    val idArg = listOf(navArgument("id") { type = NavType.LongType })

    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(onOpen = { key -> nav.navigate("list/$key") })
        }
        composable("list/{key}") { entry ->
            val key = entry.arguments?.getString("key") ?: "usuarios"
            ListScreen(
                def = entityOf(key),
                onBack = { nav.popBackStack() },
                onOpen = { id -> nav.navigate("detail/$key/$id") },
                onNew = { nav.navigate("form/$key/0") }
            )
        }
        composable("detail/{key}/{id}", arguments = idArg) { entry ->
            val key = entry.arguments?.getString("key") ?: "usuarios"
            val id = entry.arguments?.getLong("id") ?: 0L
            DetailScreen(
                def = entityOf(key),
                id = id,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate("form/$key/$id") },
                onDeleted = { nav.popBackStack() }
            )
        }
        composable("form/{key}/{id}", arguments = idArg) { entry ->
            val key = entry.arguments?.getString("key") ?: "usuarios"
            val id = entry.arguments?.getLong("id") ?: 0L
            FormScreen(
                def = entityOf(key),
                id = if (id == 0L) null else id,
                onBack = { nav.popBackStack() },
                onSaved = { nav.popBackStack() }
            )
        }
    }
}
