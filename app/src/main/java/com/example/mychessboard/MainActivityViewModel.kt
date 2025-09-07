package com.example.mychessboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivityViewModel : ViewModel() {

    private val _statusText = MutableLiveData<String>()
    val statusText: LiveData<String> = _statusText

    private val _paths = MutableLiveData<List<String>>()
    val paths: LiveData<List<String>> = _paths

    private val _isAnimating = MutableLiveData<Boolean>(false)
    val isAnimating: LiveData<Boolean> = _isAnimating

    private var realPaths: List<List<Position>> = emptyList()

    var n: Int = 8
    var maxMoves: Int = 3
    var start: Position? = null
    var end: Position? = null

    fun findPaths(prefs: Prefs) {
        val s = start
        val e = end
        if (s == null || e == null) {
            _statusText.value = "Please select start and end."
            return
        }

        _statusText.value = "Calculating (exactly $maxMoves moves)..."
        _paths.value = emptyList()
        realPaths = emptyList()

        viewModelScope.launch {
            val foundPaths = withContext(Dispatchers.Default) {
                KnightSolver.findAllPathsExactMoves(n, s, e, maxMoves)
            }

            if (foundPaths.isEmpty()) {
                _statusText.value = "No solution found in exactly $maxMoves moves."
            } else {
                _statusText.value = "Found ${foundPaths.size} path(s) in exactly $maxMoves moves."
                realPaths = foundPaths
                val displayPaths = foundPaths.map { it.joinToString(" → ") { p -> p.toAlgebraic(n) } }
                _paths.value = displayPaths


                saveState(prefs)
            }
        }
    }

    fun resetBoard() {
        start = null
        end = null
        _statusText.value = "Select start and end squares"
        _paths.value = emptyList()
        realPaths = emptyList()
    }

    fun onSquareClicked(pos: Position) {
        when {
            start == null -> start = pos
            end == null && pos != start -> end = pos
        }
        _statusText.value = statusText()
    }

    fun onAnimationStarted() { _isAnimating.value = true }
    fun onAnimationFinished() { _isAnimating.value = false }

    private fun statusText(): String {
        val s = start?.toAlgebraic(n) ?: "—"
        val e = end?.toAlgebraic(n) ?: "—"
        return "Start: $s   End: $e   N=$n   MaxMoves=$maxMoves"
    }

    fun saveState(prefs: Prefs) {
        prefs.save(n, maxMoves, start, end, realPaths)
    }

    fun loadState(prefs: Prefs): Boolean {
        prefs.load()?.let { saved ->
            n = saved.n
            maxMoves = saved.max
            start = saved.start
            end = saved.end
            realPaths = saved.paths

            _statusText.value = statusText()
            _paths.value = realPaths.map { path ->
                path.joinToString(" → ") { p -> p.toAlgebraic(n) }
            }
            return true
        }
        return false
    }
}
