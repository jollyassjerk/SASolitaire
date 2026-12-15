package com.example.solitaire.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.solitaire.model.Card
import com.example.solitaire.model.Rank
import com.example.solitaire.model.Suit
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldWinnable
import com.example.ui.theme.HighContrastBlack
import com.example.ui.theme.HighContrastIvoryBottom
import com.example.ui.theme.HighContrastIvoryTop
import com.example.ui.theme.HighContrastRed
import com.example.ui.theme.PlusJakartaSansFamily

@Composable
fun PlayingCardView(
    card: Card,
    cardWidth: Dp,
    modifier: Modifier = Modifier,
    isElevated: Boolean = false,
    isHinted: Boolean = false,
    isCompactHeaderOnly: Boolean = false,
    sideFanExposedFraction: Float? = null,
    overrideRotationY: Float? = null,
) {
    val density = LocalDensity.current.density
    val cornerRadius = (cardWidth * 0.11f).coerceIn(5.dp, 11.dp)

    val animatedRotationY by animateFloatAsState(
        targetValue = if (card.faceUp) 0f else 180f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "cardFlip",
    )
    val effectiveRotationY = overrideRotationY ?: animatedRotationY
    val showBack = effectiveRotationY > 90f

    val elevation by animateDpAsState(
        targetValue = if (isElevated) 14.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cardElevation",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isHinted -> EmeraldWinnable
            isElevated -> ChampagneGoldBright
            showBack -> AntiqueBrass.copy(alpha = 0.85f)
            else -> AntiqueBrass.copy(alpha = 0.88f)
        },
        label = "cardBorder",
    )
    val borderWidth = if (isHinted || isElevated) 2.4.dp else 1.35.dp

    Surface(
        modifier = modifier
            .graphicsLayer {
                rotationY = effectiveRotationY
                cameraDistance = 18f * density
            }
            .shadow(
                elevation = elevation,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color.Black,
                spotColor = Color.Black,
            )
            .semantics { contentDescription = card.contentDescription },
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(borderWidth, borderColor),
        color = Color.Transparent,
    ) {
        if (showBack) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f },
            ) {
                CardBackContent(cornerRadius = cornerRadius)
            }
        } else {
            CardFaceContent(
                card = card,
                cardWidth = cardWidth,
                cornerRadius = cornerRadius,
                isCompactHeaderOnly = isCompactHeaderOnly,
                sideFanExposedFraction = sideFanExposedFraction,
            )
        }
    }
}

@Composable
private fun CardBackContent(cornerRadius: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(cornerRadius))
            .background(EmeraldDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_card_back_velvet),
            contentDescription = "Amano-inspired celestial filigree card back",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.5.dp)
                .border(
                    width = 0.8.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            ChampagneGoldBright.copy(alpha = 0.78f),
                            AntiqueBrass.copy(alpha = 0.35f),
                            ChampagneGoldBright.copy(alpha = 0.78f),
                        )
                    ),
                    shape = RoundedCornerShape((cornerRadius - 2.dp).coerceAtLeast(3.dp)),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(EmeraldDeep.copy(alpha = 0.72f))
                    .border(0.7.dp, ChampagneGoldBright.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sa_signature_gold),
                    contentDescription = "SA signature",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize(0.76f)
                        .graphicsLayer {
                            // Match FeltRunicEmblem's 18dp / 5dp offset on 204dp artwork so the S-A intersection sits at circle center
                            translationX = size.width * (18f / 204f)
                            translationY = size.height * (5f / 204f)
                        },
                )
            }
        }
    }
}

@Composable
private fun CardFaceContent(
    card: Card,
    cardWidth: Dp,
    cornerRadius: Dp,
    isCompactHeaderOnly: Boolean,
    sideFanExposedFraction: Float?,
) {
    val inkColor = if (card.isRed) HighContrastRed else HighContrastBlack
    val backgroundBrush = Brush.verticalGradient(listOf(HighContrastIvoryTop, HighContrastIvoryBottom))

    val rankFontSize = if (card.rank == Rank.TEN) {
        (cardWidth.value * 0.365f).coerceIn(17f, 24f).sp
    } else {
        (cardWidth.value * 0.415f).coerceIn(19f, 27f).sp
    }
    val cornerPipSize = (cardWidth * 0.28f).coerceIn(13.dp, 20.dp)
    val horizontalPad = (cardWidth * 0.055f).coerceIn(2.5.dp, 5.dp)
    val verticalPad = (cardWidth * 0.02f).coerceIn(1.dp, 2.5.dp)
    val rankSpacing = if (card.rank == Rank.TEN) (-1.1).sp else 0.sp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .drawBehind {
                val inset = size.width * 0.042f
                drawRoundRect(
                    color = AntiqueBrass.copy(alpha = 0.34f),
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(
                        size.width - inset * 2f,
                        size.height - inset * 2f,
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        cornerRadius.toPx() * 0.72f,
                        cornerRadius.toPx() * 0.72f,
                    ),
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }
    ) {
        if (sideFanExposedFraction != null) {
            val fanRankFontSize = if (card.rank == Rank.TEN) {
                (cardWidth.value * 0.30f).coerceIn(13f, 21f).sp
            } else {
                (cardWidth.value * 0.36f).coerceIn(15f, 24f).sp
            }
            val fanRankSpacing = if (card.rank == Rank.TEN) (-1.3).sp else 0.sp
            val fanPipSize = (cardWidth * 0.25f).coerceIn(11.dp, 18.dp)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .width(cardWidth * sideFanExposedFraction)
                    .padding(top = verticalPad, start = 1.dp, end = 1.dp),
            ) {
                Text(
                    text = card.rank.shortLabel,
                    style = TextStyle(
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = fanRankFontSize,
                        lineHeight = fanRankFontSize * 0.96f,
                        color = inkColor,
                        letterSpacing = fanRankSpacing,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
                SuitPipCanvas(
                    suit = card.suit,
                    color = inkColor,
                    modifier = Modifier.size(fanPipSize),
                )
            }
        } else {
            // Top corner index strip (visible on full cards and stacked tableau cards)
            CardCornerIndexRow(
                rankLabel = card.rank.shortLabel,
                suit = card.suit,
                inkColor = inkColor,
                rankFontSize = rankFontSize,
                rankSpacing = rankSpacing,
                cornerPipSize = cornerPipSize,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = verticalPad),
            )

            if (!isCompactHeaderOnly) {
                val isCourtCard = card.rank == Rank.JACK || card.rank == Rank.QUEEN || card.rank == Rank.KING
                // Classic framed center card field clearly separated from top corner index
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = cardWidth * 0.085f,
                            end = cardWidth * 0.085f,
                            top = cardWidth * 0.44f,
                            bottom = cardWidth * 0.085f,
                        )
                        .clip(RoundedCornerShape(4.dp))
                        .border(
                            width = if (isCourtCard) 0.9.dp else 0.75.dp,
                            color = AntiqueBrass.copy(alpha = if (isCourtCard) 0.65f else 0.42f),
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(
                            horizontal = if (isCourtCard) 0.dp else 2.dp,
                            vertical = if (isCourtCard) 0.dp else 2.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when (card.rank) {
                        Rank.JACK, Rank.QUEEN, Rank.KING -> CourtPortraitCenterpiece(
                            drawableRes = courtDrawableRes(card.rank, card.suit),
                        )
                        Rank.ACE -> AceMedallionCenterpiece(
                            suit = card.suit,
                            inkColor = inkColor,
                        )
                        else -> JumboSuitCenterpiece(
                            suit = card.suit,
                            inkColor = inkColor,
                        )
                    }
                }
            }
        }
    }
}

private fun courtDrawableRes(rank: Rank, suit: Suit): Int = when (rank) {
    Rank.JACK -> when (suit) {
        Suit.HEARTS -> R.drawable.img_court_jack_hearts
        Suit.DIAMONDS -> R.drawable.img_court_jack_diamonds
        Suit.SPADES -> R.drawable.img_court_jack_spades
        Suit.CLUBS -> R.drawable.img_court_jack_clubs
    }
    Rank.QUEEN -> when (suit) {
        Suit.HEARTS -> R.drawable.img_court_queen_hearts
        Suit.DIAMONDS -> R.drawable.img_court_queen_diamonds
        Suit.SPADES -> R.drawable.img_court_queen_spades
        Suit.CLUBS -> R.drawable.img_court_queen_clubs
    }
    Rank.KING -> when (suit) {
        Suit.HEARTS -> R.drawable.img_court_king_hearts
        Suit.DIAMONDS -> R.drawable.img_court_king_diamonds
        Suit.SPADES -> R.drawable.img_court_king_spades
        Suit.CLUBS -> R.drawable.img_court_king_clubs
    }
    else -> R.drawable.img_court_queen_hearts
}

@Composable
private fun CardCornerIndexRow(
    rankLabel: String,
    suit: Suit,
    inkColor: Color,
    rankFontSize: androidx.compose.ui.unit.TextUnit,
    rankSpacing: androidx.compose.ui.unit.TextUnit,
    cornerPipSize: Dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = rankLabel,
            style = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = rankFontSize,
                lineHeight = rankFontSize * 1.04f,
                color = inkColor,
                letterSpacing = rankSpacing,
            ),
            modifier = Modifier.padding(start = 1.dp),
            maxLines = 1,
            softWrap = false,
        )
        SuitPipCanvas(
            suit = suit,
            color = inkColor,
            modifier = Modifier.size(cornerPipSize),
        )
    }
}

@Composable
private fun CourtPortraitCenterpiece(
    drawableRes: Int,
) {
    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = BiasAlignment(0f, -0.58f),
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun JumboSuitCenterpiece(
    suit: Suit,
    inkColor: Color,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val r = minOf(size.width, size.height) * 0.36f
        drawSuitSymbol(
            suit = suit,
            center = Offset(size.width / 2f, size.height / 2f),
            radius = r,
            color = inkColor,
        )
    }
}

@Composable
private fun AceMedallionCenterpiece(
    suit: Suit,
    inkColor: Color,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(size.width, size.height) * 0.45f

            val outerDiamond = Path().apply {
                moveTo(cx, cy - r * 1.18f)
                lineTo(cx + r * 0.96f, cy)
                lineTo(cx, cy + r * 1.18f)
                lineTo(cx - r * 0.96f, cy)
                close()
            }
            drawPath(
                path = outerDiamond,
                color = AntiqueBrass.copy(alpha = 0.65f),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = AntiqueBrass.copy(alpha = 0.35f),
                radius = r * 0.82f,
                center = Offset(cx, cy),
                style = Stroke(width = 0.9.dp.toPx()),
            )
            drawSuitSymbol(
                suit = suit,
                center = Offset(cx, cy),
                radius = r * 0.78f,
                color = inkColor,
            )
        }
    }
}

@Composable
fun SuitPipCanvas(
    suit: Suit,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val r = minOf(size.width, size.height) * 0.46f
        drawSuitSymbol(
            suit = suit,
            center = Offset(size.width / 2f, size.height / 2f),
            radius = r,
            color = color,
        )
    }
}

private fun DrawScope.drawSuitSymbol(
    suit: Suit,
    center: Offset,
    radius: Float,
    color: Color,
) {
    val cx = center.x
    val cy = center.y
    val path = Path()
    when (suit) {
        Suit.HEARTS -> {
            path.moveTo(cx, cy + radius * 0.92f)
            path.cubicTo(
                cx - radius * 1.15f, cy + radius * 0.22f,
                cx - radius * 1.05f, cy - radius * 0.85f,
                cx, cy - radius * 0.35f,
            )
            path.cubicTo(
                cx + radius * 1.05f, cy - radius * 0.85f,
                cx + radius * 1.15f, cy + radius * 0.22f,
                cx, cy + radius * 0.92f,
            )
            path.close()
            drawPath(path, color = color)
        }
        Suit.DIAMONDS -> {
            path.moveTo(cx, cy - radius * 1.02f)
            path.lineTo(cx + radius * 0.78f, cy)
            path.lineTo(cx, cy + radius * 1.02f)
            path.lineTo(cx - radius * 0.78f, cy)
            path.close()
            drawPath(path, color = color)
        }
        Suit.SPADES -> {
            path.moveTo(cx, cy - radius * 0.98f)
            path.cubicTo(
                cx + radius * 1.1f, cy - radius * 0.1f,
                cx + radius * 1.02f, cy + radius * 0.78f,
                cx + radius * 0.16f, cy + radius * 0.45f,
            )
            path.lineTo(cx + radius * 0.28f, cy + radius * 0.96f)
            path.lineTo(cx - radius * 0.28f, cy + radius * 0.96f)
            path.lineTo(cx - radius * 0.16f, cy + radius * 0.45f)
            path.cubicTo(
                cx - radius * 1.02f, cy + radius * 0.78f,
                cx - radius * 1.1f, cy - radius * 0.1f,
                cx, cy - radius * 0.98f,
            )
            path.close()
            drawPath(path, color = color)
        }
        Suit.CLUBS -> {
            val lobeR = radius * 0.42f
            drawCircle(color, radius = lobeR, center = Offset(cx, cy - radius * 0.46f))
            drawCircle(color, radius = lobeR, center = Offset(cx - radius * 0.45f, cy + radius * 0.14f))
            drawCircle(color, radius = lobeR, center = Offset(cx + radius * 0.45f, cy + radius * 0.14f))
            path.moveTo(cx, cy)
            path.lineTo(cx + radius * 0.26f, cy + radius * 0.94f)
            path.lineTo(cx - radius * 0.26f, cy + radius * 0.94f)
            path.close()
            drawPath(path, color = color)
        }
    }
}

@Composable
fun EmptySlotView(
    label: String? = null,
    isFoundationAceSlot: Boolean = false,
    isHighlightedTarget: Boolean = false,
    isStockEmpty: Boolean = false,
    cardWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val cornerRadius = (cardWidth * 0.11f).coerceIn(5.dp, 11.dp)
    Surface(
        modifier = modifier.aspectRatio(0.714f),
        shape = RoundedCornerShape(cornerRadius),
        color = if (isHighlightedTarget) {
            ChampagneGold.copy(alpha = 0.18f)
        } else {
            Color.Black.copy(alpha = 0.22f)
        },
        border = BorderStroke(
            width = if (isHighlightedTarget) 1.8.dp else 1.2.dp,
            color = if (isHighlightedTarget) ChampagneGoldBright else ChampagneGold.copy(alpha = 0.48f),
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isFoundationAceSlot -> {
                    Text(
                        text = "A",
                        color = ChampagneGold.copy(alpha = 0.72f),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = (cardWidth.value * 0.46f).coerceIn(16f, 30f).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                isStockEmpty -> {
                    Text(
                        text = "↻",
                        color = ChampagneGold.copy(alpha = 0.9f),
                        fontSize = (cardWidth.value * 0.48f).coerceIn(20f, 32f).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                label != null -> {
                    Text(
                        text = label,
                        color = ChampagneGold.copy(alpha = 0.62f),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = (cardWidth.value * 0.42f).coerceIn(15f, 28f).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
