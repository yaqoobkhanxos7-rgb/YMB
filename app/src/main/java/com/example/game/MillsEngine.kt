package com.example.game

import androidx.compose.ui.geometry.Offset
import kotlin.random.Random

enum class PlayerSide { P1, P2 }

enum class MillsPhase {
    PLACING,
    MOVING,
    REMOVING,
    FINISHED
}

enum class MillsOpponentType(val label: String) {
    SMART_AI("AI Challenger"),
    LOCAL_DUEL("2-Player Duel"),
    ARENA_MATCH("Online Arena")
}

data class MillsMatchResult(
    val winner: PlayerSide?, // null = draw
    val reason: String
)

data class MillsMoveAnimation(
    val player: PlayerSide,
    val fromNode: Int?, // null for placement
    val toNode: Int,
    val timestamp: Long = System.currentTimeMillis()
)

data class MillsRemoveAnimation(
    val node: Int,
    val removedPlayer: PlayerSide,
    val timestamp: Long = System.currentTimeMillis()
)

data class MillsGameState(
    val board: List<PlayerSide?> = List(24) { null },
    val currentTurn: PlayerSide = PlayerSide.P1,
    val phase: MillsPhase = MillsPhase.PLACING,
    val p1ToPlace: Int = 9,
    val p2ToPlace: Int = 9,
    val selectedNode: Int? = null,
    val validTargets: Set<Int> = emptySet(),
    val removableNodes: Set<Int> = emptySet(),
    val lastFormedMill: List<Int>? = null,
    val lastMoveAnim: MillsMoveAnimation? = null,
    val lastRemoveAnim: MillsRemoveAnimation? = null,
    val movesWithoutCapture: Int = 0,
    val turnCount: Int = 1,
    val result: MillsMatchResult? = null,
    val statusBanner: String = "Place your piece on any glowing node"
)

object MillsEngine {

    // 24 normalized coordinates on [0..1] x [0..1] board
    val nodeCoords: List<Offset> = listOf(
        // Outer square (0..7)
        Offset(0.08f, 0.08f), // 0 TL
        Offset(0.50f, 0.08f), // 1 TM
        Offset(0.92f, 0.08f), // 2 TR
        Offset(0.92f, 0.50f), // 3 MR
        Offset(0.92f, 0.92f), // 4 BR
        Offset(0.50f, 0.92f), // 5 BM
        Offset(0.08f, 0.92f), // 6 BL
        Offset(0.08f, 0.50f), // 7 ML
        // Middle square (8..15)
        Offset(0.22f, 0.22f), // 8 TL
        Offset(0.50f, 0.22f), // 9 TM
        Offset(0.78f, 0.22f), // 10 TR
        Offset(0.78f, 0.50f), // 11 MR
        Offset(0.78f, 0.78f), // 12 BR
        Offset(0.50f, 0.78f), // 13 BM
        Offset(0.22f, 0.78f), // 14 BL
        Offset(0.22f, 0.50f), // 15 ML
        // Inner square (16..23)
        Offset(0.36f, 0.36f), // 16 TL
        Offset(0.50f, 0.36f), // 17 TM
        Offset(0.64f, 0.36f), // 18 TR
        Offset(0.64f, 0.50f), // 19 MR
        Offset(0.64f, 0.64f), // 20 BR
        Offset(0.50f, 0.64f), // 21 BM
        Offset(0.36f, 0.64f), // 22 BL
        Offset(0.36f, 0.50f)  // 23 ML
    )

    val edges: List<Pair<Int, Int>> = listOf(
        // Outer
        0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 7, 7 to 0,
        // Middle
        8 to 9, 9 to 10, 10 to 11, 11 to 12, 12 to 13, 13 to 14, 14 to 15, 15 to 8,
        // Inner
        16 to 17, 17 to 18, 18 to 19, 19 to 20, 20 to 21, 21 to 22, 22 to 23, 23 to 16,
        // Spokes
        1 to 9, 9 to 17,
        3 to 11, 11 to 19,
        5 to 13, 13 to 21,
        7 to 15, 15 to 23
    )

    val adjacency: Map<Int, List<Int>> = (0..23).associateWith { node ->
        edges.mapNotNull { (a, b) ->
            when (node) {
                a -> b
                b -> a
                else -> null
            }
        }
    }

    val allMills: List<List<Int>> = listOf(
        // Outer
        listOf(0, 1, 2), listOf(2, 3, 4), listOf(4, 5, 6), listOf(6, 7, 0),
        // Middle
        listOf(8, 9, 10), listOf(10, 11, 12), listOf(12, 13, 14), listOf(14, 15, 8),
        // Inner
        listOf(16, 17, 18), listOf(18, 19, 20), listOf(20, 21, 22), listOf(22, 23, 16),
        // Spokes
        listOf(1, 9, 17), listOf(3, 11, 19), listOf(5, 13, 21), listOf(7, 15, 23)
    )

    fun countOnBoard(board: List<PlayerSide?>, player: PlayerSide): Int =
        board.count { it == player }

    fun canFly(state: MillsGameState, player: PlayerSide): Boolean {
        val toPlace = if (player == PlayerSide.P1) state.p1ToPlace else state.p2ToPlace
        return toPlace == 0 && countOnBoard(state.board, player) == 3
    }

    fun formedMillAt(board: List<PlayerSide?>, node: Int, player: PlayerSide): List<Int>? {
        return allMills.firstOrNull { mill ->
            node in mill && mill.all { board[it] == player }
        }
    }

    fun isInMill(board: List<PlayerSide?>, node: Int): Boolean {
        val owner = board[node] ?: return false
        return formedMillAt(board, node, owner) != null
    }

    fun getRemovableOpponentNodes(board: List<PlayerSide?>, opponent: PlayerSide): Set<Int> {
        val oppNodes = (0..23).filter { board[it] == opponent }
        val nonMillNodes = oppNodes.filterNot { isInMill(board, it) }
        return (if (nonMillNodes.isNotEmpty()) nonMillNodes else oppNodes).toSet()
    }

    fun getValidMoveTargets(state: MillsGameState, fromNode: Int): Set<Int> {
        val player = state.currentTurn
        if (state.board[fromNode] != player) return emptySet()
        return if (canFly(state, player)) {
            (0..23).filter { state.board[it] == null }.toSet()
        } else {
            adjacency[fromNode].orEmpty().filter { state.board[it] == null }.toSet()
        }
    }

    fun hasAnyLegalMove(state: MillsGameState, player: PlayerSide): Boolean {
        val toPlace = if (player == PlayerSide.P1) state.p1ToPlace else state.p2ToPlace
        if (toPlace > 0) return state.board.any { it == null }
        val flying = countOnBoard(state.board, player) == 3
        if (flying) return state.board.any { it == null }
        return (0..23).any { idx ->
            state.board[idx] == player && adjacency[idx].orEmpty().any { state.board[it] == null }
        }
    }

    enum class ActionFeedback {
        PLACED,
        MOVED,
        SELECTED,
        MILL_FORMED,
        REMOVED,
        INVALID,
        WIN,
        LOSE,
        DRAW
    }

    data class StepOutcome(
        val newState: MillsGameState,
        val feedback: ActionFeedback,
        val actingPlayer: PlayerSide
    )

    fun handleNodeTap(state: MillsGameState, node: Int): StepOutcome {
        val player = state.currentTurn
        if (state.phase == MillsPhase.FINISHED) {
            return StepOutcome(state, ActionFeedback.INVALID, player)
        }

        // 1. Removing opponent piece after forming a mill
        if (state.phase == MillsPhase.REMOVING) {
            if (node !in state.removableNodes) {
                return StepOutcome(
                    state.copy(statusBanner = "Tap a highlighted opponent piece to remove!"),
                    ActionFeedback.INVALID,
                    player
                )
            }
            val nextBoard = state.board.toMutableList()
            val opponent = if (player == PlayerSide.P1) PlayerSide.P2 else PlayerSide.P1
            nextBoard[node] = null

            val oppToPlace = if (opponent == PlayerSide.P1) state.p1ToPlace else state.p2ToPlace
            val oppCount = countOnBoard(nextBoard, opponent)

            // Check win condition after placement phase
            if (oppToPlace == 0 && oppCount < 3) {
                return StepOutcome(
                    state.copy(
                        board = nextBoard,
                        phase = MillsPhase.FINISHED,
                        removableNodes = emptySet(),
                        lastRemoveAnim = MillsRemoveAnimation(node, opponent),
                        result = MillsMatchResult(player, "${playerName(player)} reduced opponent below 3 pieces!"),
                        statusBanner = "${playerName(player)} Wins!"
                    ),
                    if (player == PlayerSide.P1) ActionFeedback.WIN else ActionFeedback.LOSE,
                    player
                )
            }

            val nextTurn = opponent
            val nextPhase = if (state.p1ToPlace > 0 || state.p2ToPlace > 0) MillsPhase.PLACING else MillsPhase.MOVING
            val preCheck = state.copy(
                board = nextBoard,
                currentTurn = nextTurn,
                phase = nextPhase,
                removableNodes = emptySet(),
                selectedNode = null,
                validTargets = emptySet(),
                lastRemoveAnim = MillsRemoveAnimation(node, opponent),
                movesWithoutCapture = 0,
                turnCount = state.turnCount + 1
            )

            if (!hasAnyLegalMove(preCheck, nextTurn)) {
                return StepOutcome(
                    preCheck.copy(
                        phase = MillsPhase.FINISHED,
                        result = MillsMatchResult(player, "${playerName(nextTurn)} has no legal moves left!"),
                        statusBanner = "${playerName(player)} Wins!"
                    ),
                    if (player == PlayerSide.P1) ActionFeedback.WIN else ActionFeedback.LOSE,
                    player
                )
            }

            val banner = if (nextPhase == MillsPhase.PLACING) {
                "${playerName(nextTurn)}'s Turn • Place a piece"
            } else if (canFly(preCheck, nextTurn)) {
                "${playerName(nextTurn)}'s Turn • Flying mode active!"
            } else {
                "${playerName(nextTurn)}'s Turn • Select a piece to move"
            }
            return StepOutcome(preCheck.copy(statusBanner = banner), ActionFeedback.REMOVED, player)
        }

        // 2. Placing phase
        if (state.phase == MillsPhase.PLACING) {
            if (state.board[node] != null) {
                return StepOutcome(
                    state.copy(statusBanner = "Occupied node! Tap an empty intersection."),
                    ActionFeedback.INVALID,
                    player
                )
            }
            val nextBoard = state.board.toMutableList()
            nextBoard[node] = player
            val nextP1Place = if (player == PlayerSide.P1) state.p1ToPlace - 1 else state.p1ToPlace
            val nextP2Place = if (player == PlayerSide.P2) state.p2ToPlace - 1 else state.p2ToPlace
            val mill = formedMillAt(nextBoard, node, player)
            val anim = MillsMoveAnimation(player, null, node)

            if (mill != null) {
                val opponent = if (player == PlayerSide.P1) PlayerSide.P2 else PlayerSide.P1
                val removable = getRemovableOpponentNodes(nextBoard, opponent)
                if (removable.isNotEmpty()) {
                    return StepOutcome(
                        state.copy(
                            board = nextBoard,
                            p1ToPlace = nextP1Place,
                            p2ToPlace = nextP2Place,
                            phase = MillsPhase.REMOVING,
                            removableNodes = removable,
                            lastFormedMill = mill,
                            lastMoveAnim = anim,
                            statusBanner = "MILL FORMED! Remove an opponent piece!"
                        ),
                        ActionFeedback.MILL_FORMED,
                        player
                    )
                }
            }

            val nextTurn = if (player == PlayerSide.P1) PlayerSide.P2 else PlayerSide.P1
            val nextPhase = if (nextP1Place == 0 && nextP2Place == 0) MillsPhase.MOVING else MillsPhase.PLACING
            val nextState = state.copy(
                board = nextBoard,
                p1ToPlace = nextP1Place,
                p2ToPlace = nextP2Place,
                currentTurn = nextTurn,
                phase = nextPhase,
                lastFormedMill = null,
                lastMoveAnim = anim,
                turnCount = state.turnCount + 1
            )

            if (!hasAnyLegalMove(nextState, nextTurn)) {
                return StepOutcome(
                    nextState.copy(
                        phase = MillsPhase.FINISHED,
                        result = MillsMatchResult(player, "${playerName(nextTurn)} is blocked with no moves!"),
                        statusBanner = "${playerName(player)} Wins!"
                    ),
                    if (player == PlayerSide.P1) ActionFeedback.WIN else ActionFeedback.LOSE,
                    player
                )
            }

            val banner = if (nextPhase == MillsPhase.PLACING) {
                "${playerName(nextTurn)}'s Turn • Place a piece"
            } else {
                "All 18 pieces placed! ${playerName(nextTurn)}'s Turn to move"
            }
            return StepOutcome(nextState.copy(statusBanner = banner), ActionFeedback.PLACED, player)
        }

        // 3. Moving / Flying phase
        if (state.phase == MillsPhase.MOVING) {
            val selected = state.selectedNode
            // Selecting own piece
            if (state.board[node] == player) {
                val targets = getValidMoveTargets(state, node)
                if (targets.isEmpty()) {
                    return StepOutcome(
                        state.copy(statusBanner = "Piece is blocked! Choose another piece."),
                        ActionFeedback.INVALID,
                        player
                    )
                }
                return StepOutcome(
                    state.copy(
                        selectedNode = node,
                        validTargets = targets,
                        statusBanner = if (canFly(state, player)) "Flying enabled: tap any empty node" else "Tap a glowing adjacent node"
                    ),
                    ActionFeedback.SELECTED,
                    player
                )
            }

            // Moving to target node
            if (selected != null && node in state.validTargets) {
                val nextBoard = state.board.toMutableList()
                nextBoard[selected] = null
                nextBoard[node] = player
                val mill = formedMillAt(nextBoard, node, player)
                val anim = MillsMoveAnimation(player, selected, node)

                if (mill != null) {
                    val opponent = if (player == PlayerSide.P1) PlayerSide.P2 else PlayerSide.P1
                    val removable = getRemovableOpponentNodes(nextBoard, opponent)
                    return StepOutcome(
                        state.copy(
                            board = nextBoard,
                            selectedNode = null,
                            validTargets = emptySet(),
                            phase = MillsPhase.REMOVING,
                            removableNodes = removable,
                            lastFormedMill = mill,
                            lastMoveAnim = anim,
                            movesWithoutCapture = 0,
                            statusBanner = "MILL FORMED! Remove an opponent piece!"
                        ),
                        ActionFeedback.MILL_FORMED,
                        player
                    )
                }

                val nextMoveCount = state.movesWithoutCapture + 1
                if (nextMoveCount >= 50) {
                    return StepOutcome(
                        state.copy(
                            board = nextBoard,
                            selectedNode = null,
                            validTargets = emptySet(),
                            phase = MillsPhase.FINISHED,
                            lastMoveAnim = anim,
                            result = MillsMatchResult(null, "50 moves without capture — Draw!"),
                            statusBanner = "Match Draw!"
                        ),
                        ActionFeedback.DRAW,
                        player
                    )
                }

                val nextTurn = if (player == PlayerSide.P1) PlayerSide.P2 else PlayerSide.P1
                val nextState = state.copy(
                    board = nextBoard,
                    currentTurn = nextTurn,
                    selectedNode = null,
                    validTargets = emptySet(),
                    lastFormedMill = null,
                    lastMoveAnim = anim,
                    movesWithoutCapture = nextMoveCount,
                    turnCount = state.turnCount + 1
                )

                if (!hasAnyLegalMove(nextState, nextTurn)) {
                    return StepOutcome(
                        nextState.copy(
                            phase = MillsPhase.FINISHED,
                            result = MillsMatchResult(player, "${playerName(nextTurn)} has no legal moves!"),
                            statusBanner = "${playerName(player)} Wins!"
                        ),
                        if (player == PlayerSide.P1) ActionFeedback.WIN else ActionFeedback.LOSE,
                        player
                    )
                }

                val banner = if (canFly(nextState, nextTurn)) {
                    "${playerName(nextTurn)}'s Turn • Flying mode active!"
                } else {
                    "${playerName(nextTurn)}'s Turn • Select a piece"
                }
                return StepOutcome(nextState.copy(statusBanner = banner), ActionFeedback.MOVED, player)
            }

            return StepOutcome(
                state.copy(statusBanner = "Select one of your pieces or tap a valid highlight."),
                ActionFeedback.INVALID,
                player
            )
        }

        return StepOutcome(state, ActionFeedback.INVALID, player)
    }

    /**
     * Smart heuristic AI move picker for Player 2
     */
    fun chooseAiNode(state: MillsGameState): Int? {
        val ai = state.currentTurn
        val opp = if (ai == PlayerSide.P1) PlayerSide.P2 else PlayerSide.P1

        if (state.phase == MillsPhase.REMOVING) {
            // Prefer removing opponent piece that threatens a mill
            val removable = state.removableNodes.toList()
            val threatening = removable.firstOrNull { node ->
                allMills.any { m -> node in m && m.count { state.board[it] == opp } >= 2 }
            }
            return threatening ?: removable.randomOrNull()
        }

        if (state.phase == MillsPhase.PLACING) {
            val emptyNodes = (0..23).filter { state.board[it] == null }
            if (emptyNodes.isEmpty()) return null
            // 1. Complete own mill
            emptyNodes.firstOrNull { n ->
                val test = state.board.toMutableList().apply { this[n] = ai }
                formedMillAt(test, n, ai) != null
            }?.let { return it }
            // 2. Block opponent mill
            emptyNodes.firstOrNull { n ->
                val test = state.board.toMutableList().apply { this[n] = opp }
                formedMillAt(test, n, opp) != null
            }?.let { return it }
            // 3. Prefer intersections (middle ring or crossroads)
            val strategic = listOf(9, 11, 13, 15, 1, 3, 5, 7, 17, 19, 21, 23).filter { it in emptyNodes }
            return strategic.randomOrNull() ?: emptyNodes.random()
        }

        if (state.phase == MillsPhase.MOVING) {
            if (state.selectedNode != null && state.validTargets.isNotEmpty()) {
                // Complete mill with selected node if possible
                val bestTarget = state.validTargets.firstOrNull { target ->
                    val test = state.board.toMutableList().apply {
                        this[state.selectedNode] = null
                        this[target] = ai
                    }
                    formedMillAt(test, target, ai) != null
                }
                return bestTarget ?: state.validTargets.random()
            } else {
                val movable = (0..23).filter { n ->
                    state.board[n] == ai && getValidMoveTargets(state, n).isNotEmpty()
                }
                if (movable.isEmpty()) return null
                // Check if any piece can immediately form a mill
                for (m in movable) {
                    val targets = getValidMoveTargets(state, m)
                    if (targets.any { t ->
                            val test = state.board.toMutableList().apply {
                                this[m] = null
                                this[t] = ai
                            }
                            formedMillAt(test, t, ai) != null
                        }
                    ) return m
                }
                return movable[Random.nextInt(movable.size)]
            }
        }
        return null
    }

    private fun playerName(side: PlayerSide): String =
        if (side == PlayerSide.P1) "Player 1" else "Player 2"
}
