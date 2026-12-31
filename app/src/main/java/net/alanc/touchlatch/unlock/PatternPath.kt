package net.alanc.touchlatch.unlock

/** The dots of a pattern, in order, on a [SIZE] by [SIZE] grid numbered from the top left, row by row. */
class PatternPath {
    private val visited = mutableListOf<Int>()
    val dots: List<Int> get() = visited

    /** Adds [dot], and first any unvisited dot exactly halfway on the way to it, as Android's own pattern does. */
    fun add(dot: Int) {
        if (dot in visited) return
        visited.lastOrNull()?.let { last ->
            val rows = last / SIZE + dot / SIZE
            val columns = last % SIZE + dot % SIZE
            if (rows % 2 == 0 && columns % 2 == 0) {
                val middle = rows / 2 * SIZE + columns / 2
                if (middle !in visited) visited += middle
            }
        }
        visited += dot
    }

    fun clear() = visited.clear()

    /** The pattern as an [UnlockMethod] code. */
    fun code() = visited.joinToString("-")

    companion object {
        const val SIZE = 3
        const val DOTS = SIZE * SIZE

        /** How many dots a [code] has. */
        fun length(code: String) = if (code.isEmpty()) 0 else code.count { it == '-' } + 1
    }
}
