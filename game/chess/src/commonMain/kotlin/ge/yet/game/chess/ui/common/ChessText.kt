package ge.yet.game.chess.ui.common

import androidx.compose.runtime.Composable
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.domain.model.ChessPly
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessPiece
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.domain.rules.ChessSquare
import ge.yet.game.chess.generated.resources.MR
import ge.yet.game.chess.generated.resources.chess_black
import ge.yet.game.chess.generated.resources.chess_level_1
import ge.yet.game.chess.generated.resources.chess_level_2
import ge.yet.game.chess.generated.resources.chess_level_3
import ge.yet.game.chess.generated.resources.chess_level_4
import ge.yet.game.chess.generated.resources.chess_level_5
import ge.yet.game.chess.generated.resources.chess_move_announcement
import ge.yet.game.chess.generated.resources.chess_piece_bishop
import ge.yet.game.chess.generated.resources.chess_piece_king
import ge.yet.game.chess.generated.resources.chess_piece_knight
import ge.yet.game.chess.generated.resources.chess_piece_pawn
import ge.yet.game.chess.generated.resources.chess_piece_queen
import ge.yet.game.chess.generated.resources.chess_piece_rook
import ge.yet.game.chess.generated.resources.chess_white

internal fun colorRes(color: ChessColor): StringResource = when (color) {
    ChessColor.WHITE -> MR.strings.chess_white
    ChessColor.BLACK -> MR.strings.chess_black
}

internal fun pieceRes(type: ChessPieceType): StringResource = when (type) {
    ChessPieceType.PAWN -> MR.strings.chess_piece_pawn
    ChessPieceType.KNIGHT -> MR.strings.chess_piece_knight
    ChessPieceType.BISHOP -> MR.strings.chess_piece_bishop
    ChessPieceType.ROOK -> MR.strings.chess_piece_rook
    ChessPieceType.QUEEN -> MR.strings.chess_piece_queen
    ChessPieceType.KING -> MR.strings.chess_piece_king
}

internal fun levelRes(level: ChessAiLevel): StringResource = when (level) {
    ChessAiLevel.NOVICE -> MR.strings.chess_level_1
    ChessAiLevel.CASUAL -> MR.strings.chess_level_2
    ChessAiLevel.CLUB -> MR.strings.chess_level_3
    ChessAiLevel.STRONG -> MR.strings.chess_level_4
    ChessAiLevel.EXPERT -> MR.strings.chess_level_5
}

/** "White knight", lower-case piece. */
@Composable
internal fun pieceName(piece: ChessPiece): Pair<String, String> =
    stringResource(colorRes(piece.color)) to stringResource(pieceRes(piece.type))

/** "White knight g1 to f3 (Nf3)". */
@Composable
internal fun moveAnnouncement(ply: ChessPly): String = stringResource(
    MR.strings.chess_move_announcement,
    stringResource(colorRes(ply.color)),
    stringResource(pieceRes(ply.piece.type)),
    ChessSquare.name(ply.move.from),
    ChessSquare.name(ply.move.to),
    ply.san,
)
