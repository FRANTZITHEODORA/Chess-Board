package com.example.mychessboard


data class Position(val r: Int, val c: Int) {
    fun inBounds(n: Int) = r in 0 until n && c in 0 until n

    fun toAlgebraic(n: Int): String {
        // Στήλες: a.., Γραμμές: 1.. (από κάτω προς τα πάνω)
        val file = ('a'.code + c).toChar()
        val rank = (n - r)
        return "$file$rank"
    }

    companion object {
        fun fromAlgebraic(s: String, n: Int): Position {
            val c = s[0] - 'a'
            val r = n - (s[1].digitToInt())
            return Position(r, c)
        }
    }
}

