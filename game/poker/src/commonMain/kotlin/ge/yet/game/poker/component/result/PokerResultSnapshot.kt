package ge.yet.game.poker.component.result

import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.TableEnd
import kotlinx.serialization.Serializable

/**
 * Everything the result panel shows; kept in the Decompose configuration.
 * - Bust: "Out of chips", detail "Best stack 3 140 · 38 hands".
 * - Won: score [finalStack] "12 000", "Table won", detail "6 seats · Sharp · 112 hands".
 * - Left: "Left the table".
 */
@Serializable
internal data class PokerResultSnapshot(
    val tableId: Long,
    /** [TableEnd] by name. */
    val end: String,
    val finalStack: Int,
    val seats: Int,
    /** The AI level number (1 Loose, 2 Steady, 3 Sharp). */
    val level: Int,
    val hands: Int,
    /** Your best stack at this table. */
    val bestStack: Int,
    /** Your all-time best stack before this table. */
    val previousBest: Int,
) {
    val kind: TableEnd get() = TableEnd.valueOf(end)

    /** This table beat your all-time best: the count form of `NewBestSequence(previousBest, bestStack, "Best stack")`. */
    val newBest: Boolean get() = bestStack > previousBest && previousBest > 0

    companion object {
        /** Your chips off the table: leaving mid-hand forfeits what you had put in. */
        private fun finalStack(record: PokerRecord): Int {
            val hand = record.table.hand
            return if (hand != null && !hand.isComplete) hand.players[PokerRecord.HUMAN].stack else record.table.seats[PokerRecord.HUMAN].stack
        }

        fun from(record: PokerRecord): PokerResultSnapshot? {
            val end = record.end ?: return null
            return PokerResultSnapshot(
                tableId = record.tableId,
                end = end.name,
                finalStack = finalStack(record),
                seats = record.setup.seats,
                level = record.setup.level.number,
                hands = record.table.handsPlayed,
                bestStack = record.bestStack,
                previousBest = record.bestBefore,
            )
        }
    }
}
