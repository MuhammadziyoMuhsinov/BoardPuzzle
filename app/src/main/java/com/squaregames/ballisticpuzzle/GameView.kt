package com.squaregames.ballisticpuzzle

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.*

class GameView(
    context: Context,
    private var levelIndex: Int,
    private val listener: Listener
) : SurfaceView(context), SurfaceHolder.Callback, Runnable {

    interface Listener {
        fun onHudUpdate(shotsLeft: Int, targetsLeft: Int)
        fun onLevelComplete(stars: Int)
        fun onLevelFail()
    }

    private val holder0 = holder.apply { addCallback(this@GameView) }
    @Volatile private var running = false
    private var thread: Thread? = null

    // UI posting
    private val ui = Handler(Looper.getMainLooper())
    private inline fun onUi(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else ui.post { block() }
    }

    // ---- Thread-safety ----
    private val stateLock = Any()                 // protects balls/walls/targets/shots
    @Volatile private var pendingReload: Int? = null  // set from UI, consumed by loop

    // World size (pixels)
    private var widthF = 1f
    private var heightF = 1f

    // ===== Physics tuning (near-elastic, low drag) =====
    private val gravity = 820f
    private val restitution = 0.99f
    private val airDrag = 0.9995f
    private val groundFriction = 0.985f
    private val minSpeedDelete = 12.0
    private val subStep = 0.008f

    // Cannon / shot
    private val cannonPos = PointF()
    private var aimAngle = (-Math.PI / 4).toFloat()
    private var aimPower = 900f
    private val minPower = 250f
    private val maxPower = 2600f

    // Game state (guard with stateLock)
    private var shotsLeft = 3
    private var par = 2
    private val balls = mutableListOf<Ball>()
    private val targets = mutableListOf<Target>()
    private val walls = mutableListOf<RectF>() // pixel rects

    // ---- ART: bitmaps & drawing helpers ----
    private var bgBitmap: Bitmap? = null
    private var ballBitmap: Bitmap? = null
    private var targetIdleBitmap: Bitmap? = null
    private var targetHitBitmap: Bitmap? = null
    private var barrelBitmap: Bitmap? = null

    private val paintAim = Paint().apply { color = Color.WHITE; strokeWidth = 3f; isAntiAlias = true }
    private val paintWall = Paint().apply { color = Color.rgb(178, 60, 48); isAntiAlias = true } // brick red
    private val paintBgFallback = Paint().apply { color = Color.rgb(22, 26, 32) }

    // Barrel sizing + ball sizing (ball matches barrel diameter)
    private var barrelDrawH = 80f
    private var barrelDrawW = 238f
    private var barrelDst = RectF()
    private var ballRadius = 16f

    // Background crop rects + chosen index
    private var bgSrc = Rect()
    private var bgDst = Rect()
    private var currentBgIndex = -1 // force initial load

    private var dragging = false

    init {
        loadBitmaps(context, forceBg = true)
        requestLevel(levelIndex) // defer actual load to game loop
    }

    /** Load PNGs from drawable. Background uses Theme.backgroundRes() and hot-swaps on index change. */
    private fun loadBitmaps(ctx: Context, forceBg: Boolean = false) {
        fun load(name: String): Bitmap? {
            val resId = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
            return if (resId != 0) BitmapFactory.decodeResource(ctx.resources, resId) else null
        }
        // Background chosen by settings
        val idx = Storage.getBackgroundIndex(ctx)
        if (forceBg || idx != currentBgIndex) {
            currentBgIndex = idx
            bgBitmap = BitmapFactory.decodeResource(ctx.resources, Theme.backgroundRes(ctx))
            // bgSrc/bgDst are computed in surfaceChanged (and also below if we know size)
            if (widthF > 1f && heightF > 1f) {
                bgBitmap?.let { computeCenterCrop(it.width, it.height, widthF.toInt(), heightF.toInt(), bgSrc, bgDst) }
            }
        }
        // Other sprites
        if (ballBitmap == null)       ballBitmap       = load("ball")
        if (targetIdleBitmap == null) targetIdleBitmap = load("target_idle")
        if (targetHitBitmap == null)  targetHitBitmap  = load("target_hit")
        if (barrelBitmap == null)     barrelBitmap     = load("cannon_barrel")
    }

    /** UI thread: request to load a level safely (applied by loop). */
    fun requestLevel(idx: Int) { pendingReload = idx }

    fun pause() { running = false }
    fun resume() { if (!running && holder0.surface.isValid) startLoop() }
    fun shutdown() { running = false }

    private fun startLoop() {
        running = true
        thread = Thread(this, "GameLoop").also { it.start() }
    }

    // Surface callbacks
    override fun surfaceCreated(holder: SurfaceHolder) { startLoop() }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        widthF = width.toFloat()
        heightF = height.toFloat()

        // Cannon position (slightly inset)
        cannonPos.set(widthF * 0.08f, heightF * 0.78f)

        // Barrel size relative to screen height
        barrelDrawH = heightF * 0.05f
        barrelBitmap?.let {
            val aspect = it.width.toFloat() / it.height
            barrelDrawW = barrelDrawH * aspect
        }

        // Ball size tied to barrel (match look): diameter ≈ 0.9 * barrel height
        ballRadius = (barrelDrawH * 0.9f) / 2f

        // Background center-crop
        loadBitmaps(context, forceBg = false) // ensure bg reflects current setting
        bgBitmap?.let { computeCenterCrop(it.width, it.height, width, height, bgSrc, bgDst) }
            ?: run { bgSrc.setEmpty(); bgDst.set(0, 0, width, height) }

        // ask loop to rebuild geometry after (re)load
        pendingReload = pendingReload ?: levelIndex
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        running = false
        thread?.join(400)
    }

    // Run loop
    override fun run() {
        var acc = 0f
        var last = System.nanoTime()
        while (running) {
            // Apply pending reload on the game thread
            pendingReload?.let { idx ->
                doLoadLevel(idx)
                pendingReload = null
            }

            // Hot-swap background if user changed it in Settings
            val idx = Storage.getBackgroundIndex(context)
            if (idx != currentBgIndex) {
                loadBitmaps(context, forceBg = true)
                // recompute crop with current surface size
                if (widthF > 1f && heightF > 1f) {
                    bgBitmap?.let { computeCenterCrop(it.width, it.height, widthF.toInt(), heightF.toInt(), bgSrc, bgDst) }
                }
            }

            val now = System.nanoTime()
            val dt = ((now - last) / 1_000_000_000.0).toFloat()
            last = now
            acc += dt.coerceAtMost(0.05f)

            while (acc >= subStep) {
                update(subStep)
                acc -= subStep
            }
            drawFrame()
        }
    }

    // =================== LOAD ===================
    private fun doLoadLevel(idx: Int) {
        levelIndex = idx
        val lv = LevelData.levels[idx]
        synchronized(stateLock) {
            shotsLeft = lv.shots
            par = lv.par

            targets.clear()
            targets.addAll(lv.targets.map { Target(it.x, it.y, it.r) })

            walls.clear()
            walls.addAll(lv.walls.map { RectF(it.l, it.t, it.r, it.b) })

            balls.clear()
        }
        rebuildGeometryToPixels()
        onUi { listener.onHudUpdate(shotsLeft, synchronized(stateLock) { targets.count { !it.hit } }) }
    }

    private fun rebuildGeometryToPixels() {
        synchronized(stateLock) {
            // walls to pixels
            for (i in walls.indices) {
                val r = walls[i]
                walls[i] = RectF(r.left * widthF, r.top * heightF, r.right * widthF, r.bottom * heightF)
            }
            // targets to pixels (and radius from normalized → pixels)
            for (t in targets) {
                t.px = t.x * widthF
                t.py = t.y * heightF
                t.pr = t.r * min(widthF, heightF)
            }
        }
    }

    // =================== UPDATE ===================
    private fun update(dt: Float) {
        val localBalls: MutableList<Ball>
        val localWalls: List<RectF>
        val localTargets: MutableList<Target>
        synchronized(stateLock) {
            localBalls = balls
            localWalls = walls.toList()
            localTargets = targets
        }
        if (localBalls.isEmpty()) return

        var anyMoving = false

        for (i in localBalls.indices) {
            val b = localBalls[i]
            if (!b.active) continue

            // integrate
            b.vy += gravity * dt
            b.vx *= airDrag
            b.vy *= airDrag

            // move
            b.x += b.vx * dt
            b.y += b.vy * dt

            b.grounded = false

            // bounds collisions (normals)
            if (b.x - b.r < 0f) resolveBoundary(b, 1f, 0f, b.r)
            else if (b.x + b.r > widthF) resolveBoundary(b, -1f, 0f, widthF - b.r)
            if (b.y - b.r < 0f) resolveBoundary(b, 0f, 1f, b.r)
            else if (b.y + b.r > heightF) { resolveBoundary(b, 0f, -1f, heightF - b.r); b.grounded = true }

            // rect collisions (vector normal)
            for (w in localWalls) {
                val cx = b.x.coerceIn(w.left, w.right)
                val cy = b.y.coerceIn(w.top, w.bottom)
                val dx = b.x - cx
                val dy = b.y - cy
                val dist2 = dx*dx + dy*dy
                val r = b.r
                if (dist2 <= r*r) {
                    val dist = sqrt(max(1e-6f, dist2))
                    val nx = dx / dist
                    val ny = dy / dist
                    val penetration = r - dist
                    b.x += nx * penetration
                    b.y += ny * penetration
                    val vn = b.vx * nx + b.vy * ny
                    if (vn < 0f) {
                        val tx = b.vx - vn * nx
                        val ty = b.vy - vn * ny
                        b.vx = tx + (-vn * restitution) * nx
                        b.vy = ty + (-vn * restitution) * ny
                        if (abs(vn) > 60f) { /* hook for bounce SFX if added */ }
                    }
                    if (ny < -0.6f) b.grounded = true
                }
            }

            if (b.grounded) {
                b.vx *= groundFriction
                if (abs(b.vy) < 25f) b.vy = 0f
            }

            // target hits
            for (t in localTargets) if (!t.hit) {
                val dx = b.x - t.px
                val dy = b.y - t.py
                if (dx*dx + dy*dy <= (b.r + t.pr) * (b.r + t.pr)) t.hit = true
            }

            val speed = hypot(b.vx.toDouble(), b.vy.toDouble())
            b.active = speed >= minSpeedDelete && b.y - b.r <= heightF + 200f
            if (b.active) anyMoving = true
        }

        synchronized(stateLock) { localBalls.removeAll { !it.active } }

        val leftTargets = synchronized(stateLock) { localTargets.count { !it.hit } }
        onUi { listener.onHudUpdate(synchronized(stateLock){ shotsLeft }, leftTargets) }

        if (leftTargets == 0) {
            val stars = synchronized(stateLock) {
                when {
                    shotsLeft >= par -> 3
                    shotsLeft > 0 -> 2
                    else -> 1
                }
            }
            onUi { listener.onLevelComplete(stars) }
            synchronized(stateLock) { localBalls.clear() }
            return
        }
        if (!anyMoving && synchronized(stateLock) { shotsLeft <= 0 }) {
            onUi { listener.onLevelFail() }
        }
    }

    private fun resolveBoundary(b: Ball, nx: Float, ny: Float, clampPos: Float) {
        if (nx != 0f) b.x = clampPos else b.y = clampPos
        val vn = b.vx * nx + b.vy * ny
        if (vn < 0f) {
            val tx = b.vx - vn * nx
            val ty = b.vy - vn * ny
            b.vx = tx + (-vn * restitution) * nx
            b.vy = ty + (-vn * restitution) * ny
            if (abs(vn) > 60f) { /* hook for bounce SFX if added */ }
        }
    }

    // =================== RENDER ===================
    private fun drawFrame() {
        val c = holder0.lockCanvas() ?: return
        try {
            // Background
            val bg = bgBitmap
            if (bg != null && !bg.isRecycled && !bgSrc.isEmpty) {
                c.drawBitmap(bg, bgSrc, bgDst, null)
            } else {
                c.drawRect(0f, 0f, widthF, heightF, paintBgFallback)
            }

            // snapshot under lock to avoid concurrent modification
            val snapshotWalls: List<RectF>
            val snapshotTargets: List<Target>
            val snapshotBalls: List<Ball>
            synchronized(stateLock) {
                snapshotWalls = walls.toList()
                snapshotTargets = targets.map { it.copy() } // stable flags
                snapshotBalls = balls.toList()
            }

            // walls (brick color)
            for (w in snapshotWalls) c.drawRect(w, paintWall)

            // targets (sprites scaled to target radius)
            val idleBmp = targetIdleBitmap
            val hitBmp = targetHitBitmap
            if (idleBmp != null && hitBmp != null) {
                for (t in snapshotTargets) {
                    val dst = RectF(t.px - t.pr, t.py - t.pr, t.px + t.pr, t.py + t.pr)
                    c.drawBitmap(if (t.hit) hitBmp else idleBmp, null, dst, null)
                }
            } else {
                // fallback circles
                val pIdle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.YELLOW }
                val pHit  = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY }
                for (t in snapshotTargets) c.drawCircle(t.px, t.py, t.pr, if (t.hit) pHit else pIdle)
            }

            // cannon barrel (rotate around left-center)
            barrelBitmap?.let { bb ->
                val top = cannonPos.y - barrelDrawH / 2f
                barrelDst.set(cannonPos.x, top, cannonPos.x + barrelDrawW, top + barrelDrawH)
                c.save()
                c.rotate(aimAngle * 180f / Math.PI.toFloat(), cannonPos.x, cannonPos.y)
                c.drawBitmap(bb, null, barrelDst, null)
                c.restore()
            }

            // aim preview (only if enabled in Settings)
            if (Storage.isTrajectoryEnabled(context)) {
                drawTrajectoryPreview(c, snapshotWalls)
            }

            // balls (sprite scaled to current radius)
            ballBitmap?.let { bmap ->
                for (b in snapshotBalls) {
                    val dst = RectF(b.x - b.r, b.y - b.r, b.x + b.r, b.y + b.r)
                    c.drawBitmap(bmap, null, dst, null)
                }
            } ?: run {
                val pBall = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.CYAN }
                for (b in snapshotBalls) c.drawCircle(b.x, b.y, b.r, pBall)
            }
        } finally {
            holder0.unlockCanvasAndPost(c)
        }
    }

    private fun drawTrajectoryPreview(c: Canvas, snapshotWalls: List<RectF>) {
        val steps = 28
        val dt = 0.05f
        var px = cannonPos.x
        var py = cannonPos.y
        var vx = cos(aimAngle) * aimPower
        var vy = sin(aimAngle) * aimPower
        val dash = Paint(paintAim).apply { pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f) }

        repeat(steps) {
            vy += gravity * dt
            vx *= airDrag
            vy *= airDrag
            val nx = px + vx * dt
            val ny = py + vy * dt
            if (nx < 0f || nx > widthF || ny < 0f || ny > heightF) return
            c.drawLine(px, py, nx, ny, dash)

            for (w in snapshotWalls) {
                if (segmentIntersectsRect(px, py, nx, ny, w)) {
                    val cx = nx.coerceIn(w.left, w.right)
                    val cy = ny.coerceIn(w.top, w.bottom)
                    val dx = nx - cx
                    val dy = ny - cy
                    val len = sqrt(max(1e-6f, dx*dx + dy*dy))
                    val nxx = dx / len
                    val nyy = dy / len
                    val vdotn = vx * nxx + vy * nyy
                    vx = (vx - 2f * vdotn * nxx) * restitution
                    vy = (vy - 2f * vdotn * nyy) * restitution
                }
            }
            px = nx; py = ny
        }
    }

    // =================== INPUT ===================
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x; val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { dragging = true; updateAim(x, y) }
            MotionEvent.ACTION_MOVE -> if (dragging) updateAim(x, y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging) { dragging = false; fire() }
            }
        }
        return true
    }

    private fun updateAim(x: Float, y: Float) {
        val dx = x - cannonPos.x
        val dy = y - cannonPos.y
        // wider range so you can aim steep down/up
        aimAngle = atan2(dy, dx).coerceIn((-Math.PI/2).toFloat() - 0.35f, (Math.PI/2).toFloat())
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        aimPower = (dist * 13f).coerceIn(minPower, maxPower)
    }

    private fun fire() {
        synchronized(stateLock) {
            if (shotsLeft <= 0) return
            shotsLeft--

            val r = ballRadius
            balls.add(
                Ball(
                    x = cannonPos.x,
                    y = cannonPos.y,
                    vx = cos(aimAngle) * aimPower,
                    vy = sin(aimAngle) * aimPower,
                    r = r,
                    active = true
                )
            )
            onUi { listener.onHudUpdate(shotsLeft, targets.count { !it.hit }) }
        }
    }

    // =================== Helpers ===================
    private fun segmentIntersectsRect(x1: Float, y1: Float, x2: Float, y2: Float, r: RectF): Boolean {
        val minX = min(x1, x2)
        val minY = min(y1, y2)
        val maxX = max(x1, x2)
        val maxY = max(y1, y2)
        if (!RectF.intersects(RectF(minX, minY, maxX, maxY), r)) return false
        return (x1 in r.left..r.right && y1 in r.top..r.bottom) ||
                (x2 in r.left..r.right && y2 in r.top..r.bottom)
    }

    private fun computeCenterCrop(srcW: Int, srcH: Int, dstW: Int, dstH: Int, outSrc: Rect, outDst: Rect) {
        val srcAspect = srcW.toFloat() / srcH
        val dstAspect = dstW.toFloat() / dstH
        if (srcAspect > dstAspect) {
            // source wider → crop width
            val newW = (srcH * dstAspect).toInt()
            val left = (srcW - newW) / 2
            outSrc.set(left, 0, left + newW, srcH)
        } else {
            // source taller → crop height
            val newH = (srcW / dstAspect).toInt()
            val top = (srcH - newH) / 2
            outSrc.set(0, top, srcW, top + newH)
        }
        outDst.set(0, 0, dstW, dstH)
    }

    // ------------- Data -------------
    private data class Ball(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var r: Float,
        var active: Boolean,
        var grounded: Boolean = false
    )

    private data class Target(
        val x: Float, val y: Float, val r: Float,
        var px: Float = 0f, var py: Float = 0f, var pr: Float = 0f,
        var hit: Boolean = false
    )
}
