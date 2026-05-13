package sg.edu.nus.iss

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import sg.edu.nus.iss.ui.auth.LoginScreen
import sg.edu.nus.iss.ui.auth.RequestScreen
import sg.edu.nus.iss.ui.auth.Role
import sg.edu.nus.iss.ui.facilitator.BrainstormScreen
import sg.edu.nus.iss.ui.facilitator.CreateSessionScreen
import sg.edu.nus.iss.ui.participant.ParticipantScreen
import sg.edu.nus.iss.ui.theme.FlipflipTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlipflipTheme {
                FlipflipApp()
            }
        }
    }
}

@Composable
fun FlipflipApp() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "request") {

        composable("request") {
            RequestScreen(
                onNavigateToLogin = { email ->
                    navController.navigate("login/${Uri.encode(email)}")
                }
            )
        }

        composable(
            route = "login/{email}",
            arguments = listOf(navArgument("email") { type = NavType.StringType })
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            LoginScreen(
                email = email,
                onNavigateToRequest = {
                    navController.popBackStack("request", inclusive = false)
                },
                onLoginSuccess = { loggedInEmail, role ->
                    when (role) {
                        Role.FACILITATOR ->
                            navController.navigate("facilitator/${Uri.encode(loggedInEmail)}/brainstorm") {
                                popUpTo("request") { inclusive = true }
                            }
                        Role.PARTICIPANT ->
                            navController.navigate("participant/${Uri.encode(loggedInEmail)}") {
                                popUpTo("request") { inclusive = true }
                            }
                    }
                }
            )
        }

        // Facilitator routes
        composable(
            route = "facilitator/{email}/brainstorm",
            arguments = listOf(navArgument("email") { type = NavType.StringType })
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            BrainstormScreen(
                email = email,
                onCreateSession = {
                    navController.navigate("facilitator/${Uri.encode(email)}/brainstorm/new")
                },
                onLogout = {
                    navController.navigate("request") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "facilitator/{email}/brainstorm/new",
            arguments = listOf(navArgument("email") { type = NavType.StringType })
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            CreateSessionScreen(
                email = email,
                onBack = { navController.popBackStack() }
            )
        }

        // Participant routes
        composable(
            route = "participant/{email}",
            arguments = listOf(navArgument("email") { type = NavType.StringType })
        ) { backStackEntry ->
            val email = backStackEntry.arguments?.getString("email") ?: ""
            ParticipantScreen(
                email = email,
                onLogout = {
                    navController.navigate("request") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
