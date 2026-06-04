package com.ud.riddle.presentacion.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ud.riddle.dominio.models.Player
import com.ud.riddle.dominio.models.enums.GameStateEnum
import com.ud.riddle.dominio.models.states.GameUiState
import com.ud.riddle.presentacion.viewmodels.GameViewModel
import kotlinx.coroutines.launch

@Composable
fun GameScreenOnline(viewModel: GameViewModel) {

    val game by viewModel.gameState.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var localState by remember { mutableStateOf(GameStateEnum.CREATING_PLAYERS) }
    val players = remember { mutableStateListOf<Player>() }
    var secret by remember { mutableStateOf("") }
    var impostorPosition by remember { mutableIntStateOf(0) }
    var positionClue by remember { mutableStateOf(0) }

    game?.word?.let { word ->
        if (word.isNotBlank() && secret.isBlank()) secret = word
    }

    when (localState) {

        GameStateEnum.CREATING_PLAYERS -> {
            MatchScreen(
                viewModel = viewModel,
                onGameCreated = {
                    // Avanzar a configuración sin llamar al ViewModel todavía
                    localState = GameStateEnum.GAME_CONFIG
                }
            )
        }

        GameStateEnum.GAME_CONFIG -> {
            GameConfigScreen(
                onCreateGame = { config ->
                    // Asignar jugadores y sortear impostor
                    val playerNames = listOfNotNull(
                        game?.player1?.takeIf { it.isNotBlank() },
                        game?.player2?.takeIf { it.isNotBlank() }
                    )
                    players.clear()
                    playerNames.forEach { players.add(Player(name = it)) }

                    if (players.isEmpty()) {
                        // Si aún no hay jugadores en Firebase, agregar al menos el creador
                        players.add(Player(name = "Jugador 1"))
                    }

                    val randomPos = players.indices.random()
                    players.forEachIndexed { index, player ->
                        player.isImpostor = (index == randomPos)
                    }
                    impostorPosition = randomPos

                    viewModel.startNewGame(
                        category = config.category.label.lowercase(),
                        language = config.language.apiCode
                    )

                    localState = GameStateEnum.SHOWING_CLUE
                }
            )
        }

        // ── 3. Mostrar pistas ─────────────────────────────────────────────
        GameStateEnum.SHOWING_CLUE -> {
            val currentPlayer = players.getOrNull(positionClue)

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (uiState is GameUiState.Loading || secret.isBlank()) {
                    CircularProgressIndicator()
                    Text("Obteniendo palabra secreta…")
                } else {
                    Text("Pasa el teléfono a ${currentPlayer?.name}")

                    Button(onClick = {
                        if (currentPlayer?.isImpostor == true) {
                            Toast.makeText(context, "No tienes pista", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Pista: $secret", Toast.LENGTH_LONG).show()
                        }
                    }) { Text("Ver pista") }

                    Button(onClick = {
                        positionClue++
                        if (positionClue == players.size) {
                            positionClue = 0
                            localState = GameStateEnum.IN_TURNS
                        }
                    }) { Text("Siguiente") }
                }
            }
        }

        // ── 4. Turnos ─────────────────────────────────────────────────────
        GameStateEnum.IN_TURNS -> {
            val currentPlayer = players.getOrNull(positionClue)

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Pasa el teléfono a ${currentPlayer?.name}")

                Button(onClick = {
                    positionClue++
                    if (positionClue == players.size) {
                        positionClue = 0
                        localState = GameStateEnum.END
                    }
                }) { Text("Siguiente") }
            }
        }

        GameStateEnum.END -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(onClick = {
                    val nameImpostor = players.getOrNull(impostorPosition)?.name
                    Toast.makeText(context, "Impostor: $nameImpostor", Toast.LENGTH_LONG).show()
                }) { Text("Mostrar impostor") }
            }
        }
    }
}