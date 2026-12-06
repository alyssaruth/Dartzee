package dartzee.theme

import dartzee.bean.PresentationDartboard
import dartzee.`object`.ComputedPoint
import dartzee.`object`.DartboardSegment
import dartzee.`object`.SegmentType
import dartzee.screen.animation.Animation
import dartzee.utils.RADIUS_RATIO
import dartzee.utils.UPPER_BOUND_OUTSIDE_BOARD_RATIO
import dartzee.utils.getAllNonMissSegments
import dartzee.utils.getAnglesForScore
import dartzee.utils.hmScoreToOrdinal
import dartzee.utils.isEven
import dartzee.utils.numberOrder
import dartzee.utils.translatePoint
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.event.ActionEvent
import java.awt.event.ActionListener
import javax.swing.JButton
import javax.swing.SwingUtilities
import kotlin.random.Random

enum class FlashMode {
    ALTERNATE_SLOW,
    CIRCUIT,
    OUT_AND_IN,
    ALL_FAST,
    DOUBLE_CIRCUIT,
    ALL_ON,
}

class ChristmasDartboardFlasher(
    private val dartboard: PresentationDartboard,
    private val showAnimation: (Animation) -> Unit,
    private val resetAnimation: () -> Unit,
    private var mode: FlashMode = FlashMode.ALTERNATE_SLOW,
) : ActionListener {
    private var step: Int = 0
    private var cableBroken: Boolean = false
    private var cableBrokenChecked: Boolean = false
    private val toggleButton = JButton()
    private val electricitySound = clipForResource("/theme/christmas/electricity.wav")
    private var g: Graphics2D? = null
    private val clickTimes = mutableListOf<Long>()
    private var stopped = false

    init {
        toggleButton.name = "FlashToggle"
        toggleButton.addActionListener(this)
        dartboard.add(toggleButton)
    }

    fun paintCable(g: Graphics2D) {
        val radius = dartboard.computeRadius()
        val btnSize = radius.toInt() / 5
        val (_, angle) = getAnglesForScore(15)
        val ratio = 1.0 / RADIUS_RATIO
        val buttonTopLeft =
            translatePoint(dartboard.computeCenter(), radius * ratio, angle.toDouble())
        toggleButton.setSize(btnSize, btnSize)
        toggleButton.setLocation(buttonTopLeft.x, buttonTopLeft.y)

        val (wireAngle, _) = getAnglesForScore(17)
        val wirePt =
            translatePoint(
                dartboard.computeCenter(),
                radius * UPPER_BOUND_OUTSIDE_BOARD_RATIO,
                wireAngle.toDouble(),
            )

        val cableWidth = buttonTopLeft.x + (btnSize / 2) - wirePt.x
        g.color = Color.BLACK
        g.stroke = BasicStroke(2f)
        g.drawArc(wirePt.x, wirePt.y - btnSize / 2, cableWidth, btnSize, 0, -180)

        if (cableBroken) {
            val brokenSectionWidth = cableWidth / 4
            g.color = christmasBackground
            g.fillRect(
                wirePt.x + cableWidth / 2 - brokenSectionWidth / 2,
                wirePt.y,
                brokenSectionWidth,
                btnSize,
            )
        }

        this.g = g
    }

    fun startFlashing() {
        val r = Runnable {
            while (!stopped) {
                Thread.sleep(100)
                SwingUtilities.invokeAndWait { flashDartboard() }
            }
        }

        val t = Thread(r, "DartboardFlasher-" + dartboard.hashCode())
        t.start()
    }

    fun stop() {
        stopped = true
    }

    fun dartThrown(pt: ComputedPoint) {
        val color = dartboard.colorAt(pt.pt)
        if (color == Color.BLACK && pt.radius > UPPER_BOUND_OUTSIDE_BOARD_RATIO) {
            triggerExplosion()
        }
    }

    private fun triggerExplosion() {
        if (cableBroken) {
            return
        }

        breakCable()
        electricitySound?.playOnce()
        doExplosionAnimation()
    }

    fun breakCable() {
        cableBroken = true
        g?.let(::paintCable)
    }

    private fun doExplosionAnimation() {
        val t = Thread {
            resetAnimation()

            (1..7).forEach { index ->
                val animation =
                    Animation(
                        null,
                        "/theme/christmas/horrific/explosion$index.png",
                        xOffsetPercent = 0.2,
                    )
                showAnimation(animation)
                Thread.sleep(100)
            }

            resetAnimation()
        }

        t.start()
    }

    fun shouldAnimateMiss(): Boolean {
        if (cableBroken && !cableBrokenChecked) {
            cableBrokenChecked = true
            return false
        }

        return true
    }

    override fun actionPerformed(e: ActionEvent) {
        when (e.source) {
            toggleButton -> toggleMode()
        }
    }

    fun toggleMode() {
        val modes = FlashMode.entries
        val currentIx = modes.indexOf(mode)
        val newIx = (currentIx + 1) % modes.size
        mode = modes[newIx]

        val currentTime = System.currentTimeMillis()
        clickTimes.add(currentTime)
        clickTimes.removeIf { (currentTime - it) > 3000 }

        if (clickTimes.size >= 10) {
            triggerExplosion()
        }
    }

    fun flashDartboard() {
        step = (step + 1) % 20 // 0-19

        val litNumbers = (1..20).filter { isNumberLit(it, mode, step) }
        val wrapper =
            ChristmasDartboardPainter(litNumbers = litNumbers).withFont(CHRISTMAS.dartboardFont)
        val overrides =
            getAllNonMissSegments()
                .filter { it.score == 25 || it.getMultiplier() > 1 }
                .filter { isLit(it, mode, step) }
                .associateWith { wrapper.getFlashColour(it) }

        dartboard.overrideScoringSegmentColours(overrides)
        dartboard.repaintScoreLabels(wrapper)
    }

    private fun isNumberLit(number: Int, mode: FlashMode, step: Int): Boolean =
        if (cableBroken) {
            if (step % 2 == 0) number == Random.nextInt(50) else false
        } else
            when (mode) {
                FlashMode.ALTERNATE_SLOW -> hmScoreToOrdinal[number] == step < 10
                FlashMode.ALL_FAST -> step % 4 == 0 || step % 4 == 1
                FlashMode.CIRCUIT ->
                    numberOrder[step] == number || numberOrder[(20 - step) % 20] == number
                FlashMode.DOUBLE_CIRCUIT -> {
                    val targets = listOf(step / 2, (20 - (step / 2)) % 20)
                    val allTargets =
                        targets.flatMap { listOf(numberOrder[it], numberOrder[(it + 10) % 20]) }
                    allTargets.contains(number)
                }
                FlashMode.OUT_AND_IN -> step in listOf(0, 1, 18, 19)
                FlashMode.ALL_ON -> true
            }

    private fun isLit(segment: DartboardSegment, mode: FlashMode, step: Int): Boolean =
        if (cableBroken) false
        else
            when (mode) {
                FlashMode.ALTERNATE_SLOW ->
                    (segment.isEven() || segment.getTotal() == 50) == step < 10
                FlashMode.ALL_FAST -> step % 4 == 0 || step % 4 == 1
                FlashMode.CIRCUIT ->
                    if (segment.type == SegmentType.DOUBLE) {
                        numberOrder[step] == segment.score
                    } else {
                        numberOrder[(20 - step) % 20] == segment.score
                    }
                FlashMode.DOUBLE_CIRCUIT -> {
                    val target =
                        if (segment.type == SegmentType.DOUBLE) {
                            step / 2
                        } else {
                            (20 - (step / 2)) % 20
                        }

                    val litScores = listOf(numberOrder[target], numberOrder[(target + 10) % 20])
                    litScores.contains(segment.score) ||
                        segment.score == 25 && (litScores.contains(20) || litScores.contains(6))
                }
                FlashMode.OUT_AND_IN ->
                    when (step) {
                        in listOf(0, 1, 18, 19) -> false
                        in listOf(2, 3, 16, 17) -> segment.isDoubleExcludingBull()
                        in listOf(4, 5, 14, 15) -> segment.getMultiplier() == 3
                        in listOf(6, 7, 12, 13) ->
                            segment.getMultiplier() == 1 && segment.score == 25
                        else -> segment.getMultiplier() == 2 && segment.score == 25
                    }
                FlashMode.ALL_ON -> true
            }
}
