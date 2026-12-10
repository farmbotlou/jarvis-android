package com.farmbotlou.chessai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Side
import kotlinx.coroutines.launch

private const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

class ChessActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ChessScreen() }
    }

    override fun onDestroy() {
        StockfishEngine.stop()
        super.onDestroy()
    }
}

private val pieceGlyphs = mapOf(
    'K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
    'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟"
)

private fun fenToSquares(fen: String): List<Char?> {
    val ranks = fen.substringBefore(" ").split("/")
    val result = mutableListOf<Char?>()
    for (rank in ranks) {
        for (symbol in rank) {
            if (symbol.isDigit()) repeat(symbol.digitToInt()) { result.add(null) }
            else result.add(symbol)
        }
    }
    return result.take(64)
}

@Composable
private fun ChessScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val board = remember { Board() }
    val revision = remember { mutableIntStateOf(0) }
    val selected = remember { mutableStateOf<String?>(null) }
    val thinking = remember { mutableStateOf(false) }
    val message = remember { mutableStateOf("Your turn — White") }
    val moveHistory = remember { mutableStateListOf<String>() }

    val version = revision.intValue
    val fen = board.getFen()
    val squares = remember(version) { fenToSquares(fen) }
    val legalMoves = remember(version) { board.legalMoves().map { it.toString().lowercase() } }
    val isMate = board.isMated()
    val isStalemate = board.isStaleMate()
    val isDraw = board.isDraw()
    val finished = isMate || isStalemate || isDraw

    val status = when {
        isMate -> if (board.getSideToMove() == Side.WHITE) "Checkmate — Stockfish wins" else "Checkmate — You win!"
        isStalemate -> "Draw — stalemate"
        isDraw -> "Draw"
        thinking.value -> "Stockfish is thinking…"
        board.getSideToMove() == Side.WHITE -> "Your turn — White"
        else -> "Stockfish to move"
    }

    fun requestEngineMove() {
        if (finished || thinking.value) return
        thinking.value = true
        message.value = "Stockfish is calculating the strongest move…"
        scope.launch {
            try {
                val best = StockfishEngine.bestMove(context, board.getFen())
                val engineMove = board.legalMoves().firstOrNull {
                    it.toString().lowercase() == best.lowercase()
                }
                if (engineMove == null) {
                    message.value = "Engine returned a move that was not legal. Restart and try again."
                } else {
                    board.doMove(engineMove)
                    moveHistory.add(best)
                    message.value = "Stockfish played $best"
                    revision.intValue++
                }
            } catch (error: Exception) {
                message.value = "Engine error: ${error.message ?: "unknown error"}"
            } finally {
                thinking.value = false
                revision.intValue++
            }
        }
    }

    fun tapSquare(square: String) {
        if (thinking.value || finished || board.getSideToMove() != Side.WHITE) return
        val current = selected.value
        if (current == null) {
            val row = 8 - square[1].digitToInt()
            val col = square[0] - 'a'
            val piece = squares.getOrNull(row * 8 + col)
            if (piece != null && piece.isUpperCase()) selected.value = square
            return
        }

        val candidates = legalMoves.filter {
            it.length >= 4 && it.substring(0, 2) == current && it.substring(2, 4) == square
        }
        if (candidates.isNotEmpty()) {
            // Automatically choose a queen if a pawn reaches its promotion rank.
            val chosen = candidates.firstOrNull { it.endsWith("q") } ?: candidates.first()
            val move = board.legalMoves().first { it.toString().lowercase() == chosen }
            board.doMove(move)
            moveHistory.add(chosen)
            selected.value = null
            revision.intValue++
            requestEngineMove()
        } else {
            val row = 8 - square[1].digitToInt()
            val col = square[0] - 'a'
            val piece = squares.getOrNull(row * 8 + col)
            selected.value = if (piece != null && piece.isUpperCase()) square else null
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0B1220)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "CHESS AI",
                    color = Color(0xFFF4F7FB),
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                )
                Text(
                    "GRANDMASTER MODE • STOCKFISH 19",
                    color = Color(0xFF7DD3FC),
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    status,
                    color = if (isMate && board.getSideToMove() == Side.WHITE) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                ) {
                    items((0 until 64).toList()) { index ->
                        val row = index / 8
                        val col = index % 8
                        val square = "${'a' + col}${8 - row}"
                        val piece = squares.getOrNull(index)
                        val isLight = (row + col) % 2 == 0
                        val isSelected = selected.value == square
                        val isTarget = selected.value != null && legalMoves.any {
                            it.length >= 4 && it.substring(0, 2) == selected.value && it.substring(2, 4) == square
                        }
                        val squareColor = when {
                            isSelected -> Color(0xFFEAB308)
                            isTarget -> if (isLight) Color(0xFFB9D8B0) else Color(0xFF6B9467)
                            isLight -> Color(0xFFE8DCC8)
                            else -> Color(0xFF77936D)
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(squareColor)
                                .clickable { tapSquare(square) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (piece != null) {
                                Text(
                                    pieceGlyphs[piece] ?: "",
                                    color = if (piece.isUpperCase()) Color(0xFFFFFEF8) else Color(0xFF151923),
                                    fontSize = 31.sp,
                                    textAlign = TextAlign.Center
                                )
                            } else if (isTarget) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(0.22f)
                                        .background(Color(0x88303B2D), RoundedCornerShape(50))
                                )
                            }
                            if (col == 0) {
                                Text(
                                    (8 - row).toString(),
                                    modifier = Modifier.align(Alignment.TopStart).padding(2.dp),
                                    fontSize = 8.sp,
                                    color = Color(0xFF263238)
                                )
                            }
                            if (row == 7) {
                                Text(
                                    ('a' + col).toString(),
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
                                    fontSize = 8.sp,
                                    color = Color(0xFF263238)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    message.value,
                    color = Color(0xFFBAE6FD),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (thinking.value || moveHistory.isEmpty()) return@Button
                            val undoCount = minOf(2, moveHistory.size)
                            repeat(undoCount) {
                                board.undoMove()
                                moveHistory.removeAt(moveHistory.lastIndex)
                            }
                            selected.value = null
                            message.value = "Last turn undone"
                            revision.intValue++
                        },
                        enabled = !thinking.value && moveHistory.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155))
                    ) { Text("UNDO") }

                    Button(
                        onClick = {
                            if (thinking.value) return@Button
                            board.loadFromFen(START_FEN)
                            moveHistory.clear()
                            selected.value = null
                            message.value = "New game — White to move"
                            revision.intValue++
                        },
                        enabled = !thinking.value,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9))
                    ) { Text("NEW GAME", color = Color(0xFF06111F)) }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    if (moveHistory.isEmpty()) "Moves will appear here"
                    else moveHistory.takeLast(8).joinToString("  "),
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "Full-strength engine • Runs on your phone • No account needed",
                    color = Color(0xFF64748B),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
