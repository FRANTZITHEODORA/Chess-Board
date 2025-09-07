package com.example.mychessboard

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.NumberPicker
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val viewModel: MainActivityViewModel by viewModels()

    private lateinit var npSize: NumberPicker
    private lateinit var npMoves: NumberPicker
    private lateinit var btnFind: Button
    private lateinit var btnReset: Button
    private lateinit var boardContainer: FrameLayout
    private lateinit var boardGrid: GridLayout
    private lateinit var tvStatus: TextView
    private lateinit var rvPaths: RecyclerView
    private val adapter = PathsAdapter()

    private var overlayPiece: TextView? = null
    private var cellSizePx: Int = 0

    private val prefs by lazy { Prefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        npSize = findViewById(R.id.npSize)
        npMoves = findViewById(R.id.npMoves)
        btnFind = findViewById(R.id.btnFind)
        btnReset = findViewById(R.id.btnReset)
        boardContainer = findViewById(R.id.boardContainer)
        boardGrid = findViewById(R.id.boardGrid)
        tvStatus = findViewById(R.id.tvStatus)
        rvPaths = findViewById(R.id.rvPaths)

        rvPaths.layoutManager = LinearLayoutManager(this)
        rvPaths.adapter = adapter

        npSize.minValue = 6
        npSize.maxValue = 16
        npMoves.minValue = 1
        npMoves.maxValue = 8

        npSize.setOnValueChangedListener { _, _, newVal ->
            viewModel.n = newVal
            viewModel.resetBoard()
            boardContainer.post { buildBoard() }
        }
        npMoves.setOnValueChangedListener { _, _, newVal -> viewModel.maxMoves = newVal }

        // --- Observers ---
        viewModel.statusText.observe(this) { text ->
            tvStatus.text = text
        }

        viewModel.paths.observe(this) { paths ->
            adapter.submit(paths)
            if (paths.isNotEmpty() && viewModel.isAnimating.value != true) {
                val firstPath = paths.firstOrNull()?.split(" → ")?.map {
                    Position.fromAlgebraic(it, viewModel.n)
                }
                firstPath?.let { animateKnight(it) }
            }
        }

        viewModel.isAnimating.observe(this) { isAnimating ->
            if (!isAnimating && viewModel.start != null) {
                placeOverlayAt(viewModel.start!!)
            }
        }

        btnFind.setOnClickListener { viewModel.findPaths(prefs) }
        btnReset.setOnClickListener {
            viewModel.resetBoard()
            overlayPiece?.visibility = View.GONE
            boardContainer.post { buildBoard() }
        }


        if (!viewModel.loadState(prefs)) {
            tvStatus.text = "Select start and end squares"
        }

        boardContainer.post {
            npSize.value = viewModel.n
            npMoves.value = viewModel.maxMoves
            buildBoard()
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.saveState(prefs)
    }

    private fun buildBoard() {
        boardGrid.removeAllViews()
        boardGrid.columnCount = viewModel.n
        boardGrid.rowCount = viewModel.n

        val fallback = resources.displayMetrics.widthPixels - 32
        val boardSize = minOf(
            boardContainer.width.takeIf { it > 0 } ?: fallback,
            boardContainer.height.takeIf { it > 0 } ?: fallback
        )

        cellSizePx = (boardSize / viewModel.n.toFloat()).toInt().coerceAtLeast(1)

        (boardGrid.layoutParams as FrameLayout.LayoutParams).apply {
            width = cellSizePx * viewModel.n
            height = cellSizePx * viewModel.n
            gravity = Gravity.CENTER
        }.also { boardGrid.layoutParams = it }

        if (overlayPiece == null) {
            overlayPiece = TextView(this).apply {
                text = "♞"
                textSize = 22f
                setTextColor(Color.parseColor("#111111"))
                visibility = View.GONE
                gravity = Gravity.CENTER
            }
            boardContainer.addView(
                overlayPiece,
                FrameLayout.LayoutParams(cellSizePx, cellSizePx).apply { gravity = Gravity.TOP or Gravity.START }
            )
        } else {
            (overlayPiece!!.layoutParams as FrameLayout.LayoutParams).apply {
                width = cellSizePx
                height = cellSizePx
            }.also { overlayPiece!!.layoutParams = it }
        }

        val darkColor = Color.parseColor("#34495e")
        val lightColor = Color.parseColor("#ecf0f1")

        for (r in 0 until viewModel.n) {
            for (c in 0 until viewModel.n) {
                val square = layoutInflater.inflate(R.layout.item_square, boardGrid, false)
                square.layoutParams = GridLayout.LayoutParams(
                    GridLayout.spec(r),
                    GridLayout.spec(c)
                ).apply {
                    width = cellSizePx
                    height = cellSizePx
                }

                val dark = (r + c) % 2 == 1
                square.findViewById<View>(R.id.squareRoot)
                    .setBackgroundColor(if (dark) darkColor else lightColor)

                val tv = square.findViewById<TextView>(R.id.tvCoord)
                tv.text = Position(r, c).toAlgebraic(viewModel.n)
                tv.setPadding(2)

                val pos = Position(r, c)
                val isStart = viewModel.start == pos
                val isEnd = viewModel.end == pos

                if (isStart || isEnd) {
                    square.findViewById<View>(R.id.squareRoot)
                        .setBackgroundColor(Color.parseColor("#4caf50"))
                }

                square.setOnClickListener {
                    viewModel.onSquareClicked(pos)
                    viewModel.start?.let { placeOverlayAt(it) }
                    buildBoard()
                }

                boardGrid.addView(square)
            }
        }

        viewModel.start?.let {
            placeOverlayAt(it)
            overlayPiece?.visibility = View.VISIBLE
        }
    }

    private fun gridOriginInContainer(): Pair<Int, Int> {
        return boardGrid.left to boardGrid.top
    }

    private fun placeOverlayAt(p: Position) {
        val (gx, gy) = gridOriginInContainer()
        overlayPiece?.let { piece ->
            piece.visibility = View.VISIBLE
            piece.x = (gx + p.c * cellSizePx).toFloat()
            piece.y = (gy + p.r * cellSizePx).toFloat()
        }
    }

    private fun highlightPathSquares(path: List<Position>) {
        val darkColor = Color.parseColor("#34495e")
        val lightColor = Color.parseColor("#ecf0f1")
        val highlightColor = Color.parseColor("#4caf50")

        for (r in 0 until viewModel.n) {
            for (c in 0 until viewModel.n) {
                val square = boardGrid.getChildAt(r * viewModel.n + c) as View
                val dark = (r + c) % 2 == 1
                val pos = Position(r, c)
                val isStartOrEnd = pos == viewModel.start || pos == viewModel.end

                if (isStartOrEnd) {
                    square.findViewById<View>(R.id.squareRoot).setBackgroundColor(highlightColor)
                } else {
                    square.findViewById<View>(R.id.squareRoot).setBackgroundColor(
                        if (dark) darkColor else lightColor
                    )
                }
            }
        }

        for (pos in path) {
            val square = boardGrid.getChildAt(pos.r * viewModel.n + pos.c) as View
            square.findViewById<View>(R.id.squareRoot).setBackgroundColor(highlightColor)
        }
    }

    private fun animateKnight(path: List<Position>) {
        if (path.isEmpty()) return
        val (gx, gy) = gridOriginInContainer()
        val piece = overlayPiece ?: return

        viewModel.onAnimationStarted()

        lifecycleScope.launch {
            placeOverlayAt(path.first())

            highlightPathSquares(path)

            delay(150)
            for (i in 1 until path.size) {
                val p = path[i]
                val targetX = (gx + p.c * cellSizePx).toFloat()
                val targetY = (gy + p.r * cellSizePx).toFloat()
                piece.animate()
                    .x(targetX)
                    .y(targetY)
                    .setDuration(400)
                    .withLayer()
                    .start()
                delay(450)
            }
            viewModel.onAnimationFinished()
        }
    }
}
