package com.st_10256115.hangman

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

// ---------- Simple game logic (in-memory) ----------
private val WORDS = listOf(
    "ANDROID", "KOTLIN", "COMPOSE", "MOBILE", "VIEWMODEL",
    "LIFECYCLE", "MATERIAL", "GRADLE", "FUNCTION", "REPOSITORY",
    "DATABASE", "CLOUD", "WIDGET", "NAVIGATION", "ASYNC"
)
private const val MAX_WRONG = 6

data class HangmanState(
    val secret: String,
    val guessed: Set<Char> = emptySet(),
    val wrong: Int = 0,
    val gameOver: Boolean = false,
    val won: Boolean = false
) {
    val displayWord: String
        get() = secret.map { c -> if (guessed.contains(c)) c else '_' }.joinToString(" ")

    fun isComplete(): Boolean = secret.all { guessed.contains(it) }
}

private fun newGame(): HangmanState =
    HangmanState(secret = WORDS.random())

private fun guess(state: HangmanState, letter: Char): HangmanState {
    if (state.gameOver || state.guessed.contains(letter)) return state
    val good = state.secret.contains(letter)
    val nextGuessed = state.guessed + letter
    val nextWrong = state.wrong + if (good) 0 else 1
    val completed = state.copy(
        guessed = nextGuessed,
        wrong = nextWrong
    )
    val won = completed.isComplete()
    val lost = completed.wrong >= MAX_WRONG
    return completed.copy(
        gameOver = won || lost,
        won = won && !lost
    )
}

// ---------- Activity ----------
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HangmanApp() }
    }
}

// ---------- UI ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HangmanApp() {
    var state by remember { mutableStateOf(newGame()) }
    var highScore by remember { mutableIntStateOf(0) }

    fun reset() { state = newGame() }

    // Update high score on win
    LaunchedEffect(state.gameOver, state.won) {
        if (state.gameOver && state.won) {
            highScore += 1
        }
    }

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Hangman") },
                    actions = {
                        Text(
                            "Wins: $highScore",
                            modifier = Modifier.padding(end = 16.dp),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                )
            }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Word
                Text(
                    text = state.displayWord,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        letterSpacing = 6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(12.dp))

                // Wrong letters
                val wrongLetters = state.guessed.filterNot { state.secret.contains(it) }
                Text(
                    text = "Wrong: ${wrongLetters.joinToString(" ")}",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(12.dp))

                // Gallows
                HangmanCanvas(wrong = state.wrong, modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp))

                Spacer(Modifier.height(12.dp))

                // Keyboard
                Keyboard(
                    enabled = !state.gameOver,
                    onClick = { c -> state = guess(state, c) },
                    used = state.guessed
                )

                Spacer(Modifier.height(12.dp))

                // Actions
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = {
                        // smart hint: reveal random unguessed letter
                        val remaining = state.secret.toSet() - state.guessed
                        if (remaining.isNotEmpty() && !state.gameOver) {
                            val reveal = remaining.random()
                            state = guess(state, reveal)
                        }
                    }, enabled = !state.gameOver) {
                        Text("Hint")
                    }
                    OutlinedButton(onClick = { reset() }) { Text("New Game") }
                }
            }

            // Game over dialog
            if (state.gameOver) {
                val title = if (state.won) "You Won 🎉" else "You Lost 😔"
                val msg = "The word was: ${state.secret}"
                AlertDialog(
                    onDismissRequest = {},
                    confirmButton = {
                        TextButton(onClick = { reset() }) { Text("Play Again") }
                    },
                    title = { Text(title) },
                    text = { Text(msg) }
                )
            }
        }
    }
}

@Composable
fun Keyboard(
    enabled: Boolean,
    onClick: (Char) -> Unit,
    used: Set<Char>
) {
    val letters = ('A'..'Z').toList()
    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.heightIn(min = 220.dp)
    ) {
        items(letters.size) { i ->
            val c = letters[i]
            val already = used.contains(c)
            Button(
                onClick = { onClick(c) },
                enabled = enabled && !already,
                content = { Text(c.toString()) },
                modifier = Modifier.height(40.dp)
            )
        }
    }
}

@Composable
fun HangmanCanvas(wrong: Int, modifier: Modifier = Modifier) {
    // Draw gallows + body parts based on 'wrong' count (0..6)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseY = h * 0.9f
        val leftX = w * 0.15f
        val topY = h * 0.1f
        val beamX = w * 0.55f
        val ropeY = h * 0.2f

        // Gallows
        drawLine(androidx.compose.ui.graphics.Color.Black, Offset(leftX, baseY), Offset(w * 0.85f, baseY), 6f)
        drawLine(androidx.compose.ui.graphics.Color.Black, Offset(leftX, baseY), Offset(leftX, topY), 6f)
        drawLine(androidx.compose.ui.graphics.Color.Black, Offset(leftX, topY), Offset(beamX, topY), 6f)
        drawLine(androidx.compose.ui.graphics.Color.Black, Offset(beamX, topY), Offset(beamX, ropeY), 6f)

        // Body parts appear with wrong guesses
        val headCenter = Offset(beamX, ropeY + 30f)
        if (wrong >= 1) { // head
            drawCircle(androidx.compose.ui.graphics.Color.Black, radius = 30f, center = headCenter, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f))
        }
        if (wrong >= 2) { // body
            drawLine(androidx.compose.ui.graphics.Color.Black, Offset(beamX, ropeY + 60f), Offset(beamX, ropeY + 140f), 6f)
        }
        if (wrong >= 3) { // left arm
            drawLine(androidx.compose.ui.graphics.Color.Black, Offset(beamX, ropeY + 80f), Offset(beamX - 40f, ropeY + 110f), 6f)
        }
        if (wrong >= 4) { // right arm
            drawLine(androidx.compose.ui.graphics.Color.Black, Offset(beamX, ropeY + 80f), Offset(beamX + 40f, ropeY + 110f), 6f)
        }
        if (wrong >= 5) { // left leg
            drawLine(androidx.compose.ui.graphics.Color.Black, Offset(beamX, ropeY + 140f), Offset(beamX - 35f, ropeY + 190f), 6f)
        }
        if (wrong >= 6) { // right leg
            drawLine(androidx.compose.ui.graphics.Color.Black, Offset(beamX, ropeY + 140f), Offset(beamX + 35f, ropeY + 190f), 6f)
        }
    }
}