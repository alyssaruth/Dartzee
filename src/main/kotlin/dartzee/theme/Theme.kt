package dartzee.theme

import com.github.weisj.jsvg.SVGDocument
import dartzee.logging.CODE_THEME_APPLIED
import dartzee.`object`.DartsClient
import dartzee.screen.animation.IAnimation
import dartzee.screen.animation.IAnimationTrigger
import dartzee.utils.InjectedThings.logger
import dartzee.utils.InjectedThings.now
import dartzee.utils.ResourceCache.BASE_FONT
import java.awt.Color
import java.awt.GraphicsEnvironment
import java.net.URL
import java.time.LocalDate
import javax.swing.ImageIcon
import javax.swing.UIManager

data class Theme(
    val id: ThemeId,
    val description: String,
    val primary: Color,
    private val primaryDark: Color,
    val background: Color,
    val lightBackground: Color,
    private val dartboardColours: IDartboardPainter?,
    val linkColour: Color = Color.BLUE,
    val fontColor: Color = Color.BLACK,
    val menuFontSize: Float? = null,
    val animations: Map<IAnimationTrigger, IAnimation> = emptyMap(),
    val svgWidthScaleFactor: Float = 1f,
    val bannerTextRenderer: BannerTextRenderer? = null,
    val festivalInfo: FestivalInfo? = null,
    val unlockDate: LocalDate? = null,
    val dartFactory: DartFactory? = null,
    val buttonOverrideColours: Map<String, Color> = emptyMap(),
    val customIcons: Map<String, () -> URL?> = emptyMap(),
    val resultConverter: ((Int) -> String)? = null,
    val menuAnimation: AbstractMenuAnimation? = null,
    val dartboardFlasher: Boolean = false,
    val slideImage: String? = null,
) {
    val name = id.name
    private val resourcePath = name.lowercase()
    val font = fontForResource("/theme/$resourcePath/font.ttf") ?: BASE_FONT

    val dartboardFont = fontForResource("/theme/$resourcePath/dartboard.ttf") ?: font

    val bannerFont = fontForResource("/theme/$resourcePath/banner.ttf") ?: font

    var menuMusic: AudioClip? = null

    var newGameSfx: AudioClip? = null

    val dartboardColourWrapper: IDartboardPainter?
        get() = dartboardColours?.withFont(dartboardFont)

    fun getBanner(): SVGDocument? = svgForResource("/theme/$resourcePath/banner.svg")

    fun apply() {
        logger.info(CODE_THEME_APPLIED, "Applying theme $name")

        val defaults = UIManager.getDefaults()

        defaults["control"] = background
        defaults["nimbusBase"] = primary
        defaults["nimbusBlueGrey"] = primaryDark
        defaults["nimbusFocus"] = primaryDark
        defaults["background"] = background
        defaults["nimbusLightBackground"] = lightBackground
        defaults["Table.alternateRowColor"] = null
        defaults["DesktopPane.background"] = background
        defaults["Panel.background"] = background
        defaults["text"] = fontColor
        defaults["nimbusSelectionBackground"] = primaryDark
        defaults["nimbusOrange"] = lightBackground
        defaults["nimbusBorder"] = background

        val env = GraphicsEnvironment.getLocalGraphicsEnvironment()
        env.registerFont(font)
        env.registerFont(dartboardFont)
        env.registerFont(bannerFont)

        menuMusic = clipForResource("/theme/$resourcePath/menu.wav")
        newGameSfx = clipForResource("/theme/$resourcePath/newGame.wav")
    }

    fun icon(path: String): ImageIcon? {
        val icon: URL? =
            customIcons[path]?.invoke() ?: javaClass.getResource("/theme/$resourcePath$path")
        return icon?.let(::ImageIcon)
    }

    fun isLocked() = !DartsClient.devMode && unlockDate != null && now.isBefore(unlockDate)

    fun <T> getIfUnlocked(getter: (Theme) -> T, lockedValue: T) =
        if (isLocked()) lockedValue else getter(this)
}
