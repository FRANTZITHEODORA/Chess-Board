package com.example.mychessboard

object KnightSolver {
    private val deltas = listOf(
        2 to 1, 2 to -1, -2 to 1, -2 to -1,
        1 to 2, 1 to -2, -1 to 2, -1 to -2
    )

    fun nextMoves(p: Position, n: Int): List<Position> =
        deltas.map { Position(p.r + it.first, p.c + it.second) }
            .filter { it.inBounds(n) }

    fun findAllPathsExactMoves(
        n: Int,
        start: Position,
        end: Position,
        moves: Int
    ): List<List<Position>> {
        val results = mutableListOf<List<Position>>()
        val visited = Array(n) { BooleanArray(n) }
        val currentPath = mutableListOf<Position>()

        dfs(n, start, end, moves, currentPath, visited, results)

        return results
    }

    private fun dfs(
        n: Int,
        current: Position,
        end: Position,
        remaining: Int,
        path: MutableList<Position>,
        visited: Array<BooleanArray>,
        results: MutableList<List<Position>>
    ) {
        path.add(current)
        visited[current.r][current.c] = true

        if (remaining == 0) {
            if (current == end) results.add(ArrayList(path))
        } else {
            for (next in nextMoves(current, n)) {
                if (!visited[next.r][next.c]) {
                    dfs(n, next, end, remaining - 1, path, visited, results)
                }
            }
        }

        visited[current.r][current.c] = false
        path.removeAt(path.size - 1)
    }
}
