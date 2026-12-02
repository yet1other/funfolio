package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.engine.lonelybot.mixHash

/**
 * An open-addressing set of `Long` with linear probing and backward-shift deletion, hashed
 * with the solver's mixer. No boxing: 0 marks an empty slot, and the value 0 itself is kept in
 * a flag. The table doubles at a load of 3/4. Original code (not part of the lonelybot port):
 * the solver's transposition table.
 */
internal class LongHashSet(initialCapacity: Int = 1 shl 12) {
    private var keys = LongArray(tableSize(initialCapacity))
    private var mask = keys.size - 1
    private var hasZero = false
    private var stored = 0

    val size: Int get() = stored + if (hasZero) 1 else 0

    fun add(value: Long): Boolean {
        if (value == 0L) {
            if (hasZero) return false
            hasZero = true
            return true
        }
        if ((stored + 1) * 4 > keys.size * 3) grow()
        var i = slot(value)
        while (true) {
            val key = keys[i]
            if (key == 0L) break
            if (key == value) return false
            i = (i + 1) and mask
        }
        keys[i] = value
        stored += 1
        return true
    }

    operator fun contains(value: Long): Boolean {
        if (value == 0L) return hasZero
        var i = slot(value)
        while (true) {
            val key = keys[i]
            if (key == 0L) return false
            if (key == value) return true
            i = (i + 1) and mask
        }
    }

    fun remove(value: Long): Boolean {
        if (value == 0L) {
            val had = hasZero
            hasZero = false
            return had
        }
        var i = slot(value)
        while (true) {
            val key = keys[i]
            if (key == 0L) return false
            if (key == value) {
                deleteAt(i)
                stored -= 1
                return true
            }
            i = (i + 1) and mask
        }
    }

    fun clear() {
        keys.fill(0L)
        stored = 0
        hasZero = false
    }

    private fun deleteAt(start: Int) {
        var hole = start
        var i = (start + 1) and mask
        while (keys[i] != 0L) {
            val home = slot(keys[i])
            // Move the entry back when the hole lies on its probe path (cyclically from home to i).
            val shouldMove = if (hole <= i) home <= hole || home > i else home <= hole && home > i
            if (shouldMove) {
                keys[hole] = keys[i]
                hole = i
            }
            i = (i + 1) and mask
        }
        keys[hole] = 0L
    }

    private fun slot(value: Long): Int = (mixHash(value) ushr 32).toInt() and mask

    private fun grow() {
        val oldKeys = keys
        keys = LongArray(oldKeys.size * 2)
        mask = keys.size - 1
        for (key in oldKeys) {
            if (key == 0L) continue
            var i = slot(key)
            while (keys[i] != 0L) i = (i + 1) and mask
            keys[i] = key
        }
    }

    private companion object {
        fun tableSize(capacity: Int): Int {
            var n = 16
            while (n < capacity) n = n shl 1
            return n
        }
    }
}
