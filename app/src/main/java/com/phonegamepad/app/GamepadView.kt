package com.phonegamepad.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.min

class GamepadView(ctx: Context, private val sender: Sender) : View(ctx) {
    @Volatile var status: String = ""

    private class Btn(val bit: Int, val label: String, val round: Boolean) { val r = RectF() }

    // Биты: 0 A, 1 B, 2 X, 3 Y, 4 LB, 5 RB, 6 BACK, 7 START, 8 LT, 9 RT, 10 UP, 11 DOWN, 12 LEFT, 13 RIGHT
    private val btns = listOf(
        Btn(0, "A", true), Btn(1, "B", true), Btn(2, "X", true), Btn(3, "Y", true),
        Btn(4, "LB", false), Btn(5, "RB", false), Btn(8, "LT", false), Btn(9, "RT", false),
        Btn(6, "BACK", false), Btn(7, "START", false),
        Btn(10, "▲", false), Btn(11, "▼", false), Btn(12, "◀", false), Btn(13, "▶", false)
    )
    private fun b(bit: Int) = btns.first { it.bit == bit }

    private var lcx = 0f; private var lcy = 0f; private var lr = 1f
    private var rcx = 0f; private var rcy = 0f; private var rr = 1f

    private var leftId = -1; private var rightId = -1
    private var lx = 0f; private var ly = 0f; private var rx = 0f; private var ry = 0f
    private var mask = 0

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val W = w.toFloat(); val H = h.toFloat()
        fun rect(bit: Int, l: Float, t: Float, r: Float, bt: Float) = b(bit).r.set(l * W, t * H, r * W, bt * H)
        rect(8, 0.03f, 0.04f, 0.20f, 0.20f); rect(4, 0.03f, 0.24f, 0.20f, 0.40f)
        rect(9, 0.80f, 0.04f, 0.97f, 0.20f); rect(5, 0.80f, 0.24f, 0.97f, 0.40f)
        rect(6, 0.34f, 0.05f, 0.47f, 0.17f); rect(7, 0.53f, 0.05f, 0.66f, 0.17f)

        lcx = 0.16f * W; lcy = 0.70f * H; lr = 0.22f * H
        rcx = 0.64f * W; rcy = 0.72f * H; rr = 0.16f * H

        val dx = 0.40f * W; val dy = 0.72f * H; val s = 0.09f * H
        b(10).r.set(dx - s, dy - 3 * s, dx + s, dy - s)
        b(11).r.set(dx - s, dy + s, dx + s, dy + 3 * s)
        b(12).r.set(dx - 3 * s, dy - s, dx - s, dy + s)
        b(13).r.set(dx + s, dy - s, dx + 3 * s, dy + s)

        val fx = 0.86f * W; val fy = 0.68f * H; val o = 0.15f * H; val fr = 0.085f * H
        fun face(bit: Int, cx: Float, cy: Float) = b(bit).r.set(cx - fr, cy - fr, cx + fr, cy + fr)
        face(3, fx, fy - o); face(0, fx, fy + o); face(2, fx - o, fy); face(1, fx + o, fy)
    }

    private fun bind(id: Int, x: Float, y: Float) {
        if (btns.any { it.r.contains(x, y) }) return
        if (leftId == -1 && hypot(x - lcx, y - lcy) < lr * 1.25f) leftId = id
        else if (rightId == -1 && hypot(x - rcx, y - rcy) < rr * 1.4f) rightId = id
    }

    private fun norm(x: Float, y: Float, cx: Float, cy: Float, r: Float): FloatArray {
        var dx = (x - cx) / r; var dy = (y - cy) / r
        val l = hypot(dx, dy)
        if (l > 1f) { dx /= l; dy /= l }
        return floatArrayOf(dx, dy)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val act = e.actionMasked
        if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_POINTER_DOWN) {
            val i = e.actionIndex
            bind(e.getPointerId(i), e.getX(i), e.getY(i))
        }
        if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
            leftId = -1; rightId = -1
            lx = 0f; ly = 0f; rx = 0f; ry = 0f; mask = 0
            publish(); return true
        }
        var skip = -1
        if (act == MotionEvent.ACTION_POINTER_UP) {
            skip = e.actionIndex
            val id = e.getPointerId(skip)
            if (id == leftId) leftId = -1
            if (id == rightId) rightId = -1
        }
        var m = 0
        var nlx = 0f; var nly = 0f; var nrx = 0f; var nry = 0f
        for (i in 0 until e.pointerCount) {
            if (i == skip) continue
            val id = e.getPointerId(i)
            val x = e.getX(i); val y = e.getY(i)
            if (id == leftId) {
                val v = norm(x, y, lcx, lcy, lr); nlx = v[0]; nly = v[1]
            } else if (id == rightId) {
                val v = norm(x, y, rcx, rcy, rr); nrx = v[0]; nry = v[1]
            } else {
                for (bt in btns) if (bt.r.contains(x, y)) m = m or (1 shl bt.bit)
            }
        }
        lx = nlx; ly = nly; rx = nrx; ry = nry; mask = m
        publish()
        return true
    }

    private fun publish() {
        fun i(v: Float) = (v * 1000).toInt()
        sender.state = "${i(lx)} ${-i(ly)} ${i(rx)} ${-i(ry)} $mask\n"
        invalidate()
    }

    private fun colorFor(l: String): Int = when (l) {
        "A" -> 0xFF4CAF50; "B" -> 0xFFE53935; "X" -> 0xFF1E88E5; "Y" -> 0xFFFDD835
        else -> 0xFF90A4AE
    }.toInt()

    private fun stick(c: Canvas, cx: Float, cy: Float, r: Float, vx: Float, vy: Float) {
        p.style = Paint.Style.FILL; p.color = 0xFF1A2029.toInt()
        c.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0xFF546E7A.toInt()
        c.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.FILL; p.color = 0xFF78909C.toInt()
        c.drawCircle(cx + vx * r, cy + vy * r, r * 0.45f, p)
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(0xFF12161C.toInt())
        stick(c, lcx, lcy, lr, lx, ly)
        stick(c, rcx, rcy, rr, rx, ry)
        p.textAlign = Paint.Align.CENTER
        for (bt in btns) {
            val on = (mask and (1 shl bt.bit)) != 0
            val col = colorFor(bt.label)
            p.style = Paint.Style.FILL
            p.color = if (on) col else 0xFF222A34.toInt()
            if (bt.round) c.drawOval(bt.r, p) else c.drawRoundRect(bt.r, 18f, 18f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = col
            if (bt.round) c.drawOval(bt.r, p) else c.drawRoundRect(bt.r, 18f, 18f, p)
            p.style = Paint.Style.FILL
            p.color = if (on) 0xFF000000.toInt() else col
            p.textSize = min(bt.r.height() * 0.42f, bt.r.width() * 0.3f)
            val cy = bt.r.centerY() - (p.ascent() + p.descent()) / 2
            c.drawText(bt.label, bt.r.centerX(), cy, p)
        }
        p.color = 0xFFB0BEC5.toInt(); p.textSize = height * 0.045f
        c.drawText(status, width / 2f, height * 0.30f, p)
    }
}
