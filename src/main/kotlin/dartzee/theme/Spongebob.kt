package dartzee.theme

import dartzee.screen.animation.IAnimation
import dartzee.screen.animation.IAnimationTrigger
import java.awt.Color
import java.awt.Point
import java.awt.Rectangle

private val animations: List<Pair<IAnimationTrigger, IAnimation>> = emptyList()
private val lightBlue = Color.decode("#26B9C8")
private val lightYellow = Color.decode("#FFF56C")

private fun getBannerDetails(
    svgBounds: Rectangle,
    dartboardCenter: Point,
): List<BannerRenderDetails> {
    val topBanner =
        BannerRenderDetails(
            "Merry",
            (svgBounds.height * 0.15).toInt(),
            Point(dartboardCenter.x, dartboardCenter.y - (0.05 * svgBounds.height).toInt()),
        )

    val bottomBanner =
        BannerRenderDetails(
            "Christmas!",
            (svgBounds.height * 0.15).toInt(),
            Point(dartboardCenter.x, dartboardCenter.y + (0.1 * svgBounds.height).toInt()),
        )

    return listOf(topBanner, bottomBanner)
}

private val dartboardColours =
    ColourWrapper(
        lightYellow,
        lightBlue,
        lightBlue,
        lightBlue,
        lightYellow,
        lightYellow,
        lightBlue,
        lightYellow,
    )

val Themes.SPONGEBOB: Theme
    get() =
        Theme(
            ThemeId.Spongebob,
            "Ho ho ho!",
            Color.decode("#0457A0"),
            lightBlue,
            Color.decode("#AEAD0D"),
            lightYellow,
            dartboardColours = dartboardColours,
            animations = animations.toMap(),
            bannerTextRenderer = ::getBannerDetails,
            menuAnimation = null,
            slideImage = "/theme/spongebob/horrific/spongebob.png",
        )
