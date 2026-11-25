package com.nunziotech.koradest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nunziotech.koradest.ui.screens.*
import com.nunziotech.koradest.ui.screens.noipa.*
import com.nunziotech.koradest.ui.theme.KoradestTheme
import com.nunziotech.koradest.ui.viewmodel.KoradestViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: KoradestViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KoradestTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun AppNavigation(viewModel: KoradestViewModel) {
    val navController = rememberNavController()
    val scuola by viewModel.scuolaState.collectAsState()
    val assenze by viewModel.assenzeState.collectAsState()
    val movimenti by viewModel.movimentiState.collectAsState()
    val stipendio by viewModel.stipendioState.collectAsState()
    val overview by viewModel.overviewState.collectAsState()
    val cedolini by viewModel.cedoliniState.collectAsState()

    val ultimoCedolino = cedolini.firstOrNull()

    NavHost(
        navController = navController,
        startDestination = "boot"
    ) {
        composable("boot") {
            BootScreen(
                onBootComplete = {
                    try {
                        navController.navigate("home") {
                            popUpTo("boot") { inclusive = true }
                        }
                    } catch (_: Exception) {}
                }
            )
        }

        composable("home") {
            HomeScreen(
                scuola = scuola,
                overview = overview,
                ultimoCedolino = ultimoCedolino,
                onNavigaScuola = {
                    try {
                        navController.navigate("scuola")
                    } catch (_: Exception) {}
                },
                onNavigaAssenze = {
                    try {
                        navController.navigate("assenze")
                    } catch (_: Exception) {}
                },
                onNavigaBilancio = {
                    try {
                        navController.navigate("bilancio")
                    } catch (_: Exception) {}
                },
                onNavigaNoipa = {
                    try {
                        navController.navigate("noipa_hub")
                    } catch (_: Exception) {}
                },
                onNavigaAnalisi = {
                    try {
                        navController.navigate("analisi")
                    } catch (_: Exception) {}
                }
            )
        }

        composable("noipa_hub") {
            NoipaHubScreen(
                viewModel = viewModel,
                onNavigaCedolini = {
                    try {
                        navController.navigate("noipa_cedolini")
                    } catch (_: Exception) {}
                },
                onNavigaEmissioni = {
                    try {
                        navController.navigate("noipa_emissioni")
                    } catch (_: Exception) {}
                },
                onNavigaCu = {
                    try {
                        navController.navigate("noipa_cu")
                    } catch (_: Exception) {}
                },
                onNavigaRipartizione = {
                    try {
                        navController.navigate("noipa_ripartizione")
                    } catch (_: Exception) {}
                },
                onNavigaSimulatore = {
                    try {
                        navController.navigate("noipa_simulatore")
                    } catch (_: Exception) {}
                },
                onNavigaLoginSpid = {
                    try {
                        navController.navigate("noipa_login")
                    } catch (_: Exception) {}
                },
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("noipa_cedolini") {
            NoipaCedoliniScreen(
                viewModel = viewModel,
                onNavigaDettaglio = { id ->
                    try {
                        navController.navigate("cedolino_dettaglio/$id")
                    } catch (_: Exception) {}
                },
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("noipa_emissioni") {
            NoipaEmissioniScreen(
                viewModel = viewModel,
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("noipa_cu") {
            NoipaCuScreen(
                viewModel = viewModel,
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("noipa_ripartizione") {
            NoipaRipartizioneScreen(
                viewModel = viewModel,
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("noipa_simulatore") {
            NoipaSimulatoreScreen(
                viewModel = viewModel,
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("noipa_login") {
            NoipaLoginScreen(
                viewModel = viewModel,
                onLoginCompletato = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                },
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable(
            route = "cedolino_dettaglio/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("id") ?: ""
            CedolinoDettaglioScreen(
                cedolinoId = id,
                viewModel = viewModel,
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("scuola") {
            ScuolaScreen(
                scuolaAttuale = scuola,
                onSalva = {
                    try {
                        viewModel.aggiornaScuola(it)
                    } catch (_: Exception) {}
                },
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("assenze") {
            AssenzeScreen(
                assenze = assenze,
                comporto = overview.statisticheComporto,
                onAggiungiAssenza = {
                    try {
                        viewModel.aggiungiAssenza(it)
                    } catch (_: Exception) {}
                },
                onRimuoviAssenza = {
                    try {
                        viewModel.rimuoviAssenza(it)
                    } catch (_: Exception) {}
                },
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("bilancio") {
            BilancioScreen(
                movimenti = movimenti,
                stipendio = stipendio,
                statistiche = overview.statisticheFinanziarie,
                onAggiungiMovimento = {
                    try {
                        viewModel.aggiungiMovimento(it)
                    } catch (_: Exception) {}
                },
                onRimuoviMovimento = {
                    try {
                        viewModel.rimuoviMovimento(it)
                    } catch (_: Exception) {}
                },
                onAggiornaStipendio = {
                    try {
                        viewModel.aggiornaStipendio(it)
                    } catch (_: Exception) {}
                },
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }

        composable("analisi") {
            AnalisiScreen(
                overview = overview,
                onIndietro = {
                    try {
                        navController.popBackStack()
                    } catch (_: Exception) {}
                }
            )
        }
    }
}
