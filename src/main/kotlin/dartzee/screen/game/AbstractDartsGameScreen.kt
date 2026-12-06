package dartzee.screen.game

import dartzee.achievements.AbstractAchievement
import dartzee.screen.FocusableWindow
import dartzee.screen.ScreenCache
import dartzee.utils.InjectedThings
import java.awt.event.WindowEvent
import java.awt.event.WindowListener

abstract class AbstractDartsGameScreen : FocusableWindow(), WindowListener {
    var haveLostFocus = false
    protected var shouldPack = !InjectedThings.partyMode

    init {
        defaultCloseOperation = DISPOSE_ON_CLOSE
        addWindowListener(this)
    }

    /** Abstract fns */
    abstract fun achievementUnlocked(
        gameId: String,
        playerId: String,
        achievement: AbstractAchievement,
    )

    fun fireAppearancePreferencesChanged() {
        getGamePanels().forEach { it.fireAppearancePreferencesChanged() }
    }

    abstract fun getGamePanels(): List<DartsGamePanel<*, *>>

    /** Hook for when a GameId has been clicked and the screen is already visible. */
    open fun displayGame(gameId: String) {
        toFront()
        state = NORMAL
    }

    open fun startNextGameIfNecessary() {
        // Do nothing by default
    }

    fun packIfNecessary() {
        if (shouldPack) {
            pack()
        }
    }

    /** WindowListener */
    override fun windowClosed(arg0: WindowEvent) {
        ScreenCache.removeDartsGameScreen(this)

        getGamePanels().forEach { it.cleanup() }
    }

    override fun windowDeactivated(arg0: WindowEvent) {
        haveLostFocus = true
    }

    override fun windowActivated(arg0: WindowEvent) {}

    override fun windowClosing(arg0: WindowEvent) {}

    override fun windowDeiconified(arg0: WindowEvent) {}

    override fun windowIconified(arg0: WindowEvent) {}

    override fun windowOpened(arg0: WindowEvent) {}
}
