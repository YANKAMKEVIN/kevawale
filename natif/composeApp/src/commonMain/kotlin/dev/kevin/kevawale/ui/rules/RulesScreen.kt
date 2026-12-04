package dev.kevin.kevawale.ui.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kevin.kevawale.resources.Res
import dev.kevin.kevawale.resources.rule_1_text
import dev.kevin.kevawale.resources.rule_1_title
import dev.kevin.kevawale.resources.rule_2_text
import dev.kevin.kevawale.resources.rule_2_title
import dev.kevin.kevawale.resources.rule_3_text
import dev.kevin.kevawale.resources.rule_3_title
import dev.kevin.kevawale.resources.rule_4_text
import dev.kevin.kevawale.resources.rule_4_title
import dev.kevin.kevawale.resources.rule_5_text
import dev.kevin.kevawale.resources.rule_5_title
import dev.kevin.kevawale.resources.rule_6_text
import dev.kevin.kevawale.resources.rule_6_title
import dev.kevin.kevawale.resources.rule_tip_text
import dev.kevin.kevawale.resources.rule_tip_title
import dev.kevin.kevawale.resources.rules_subtitle
import dev.kevin.kevawale.resources.rules_title
import dev.kevin.kevawale.ui.components.MenuScaffold
import dev.kevin.kevawale.ui.theme.Dimens
import dev.kevin.kevawale.ui.theme.KevAwaleTheme
import dev.kevin.kevawale.ui.theme.KevColors
import dev.kevin.kevawale.ui.theme.KevTheme
import dev.kevin.kevawale.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

private val RULES: List<Pair<StringResource, StringResource>> =
    listOf(
        Res.string.rule_1_title to Res.string.rule_1_text,
        Res.string.rule_2_title to Res.string.rule_2_text,
        Res.string.rule_3_title to Res.string.rule_3_text,
        Res.string.rule_4_title to Res.string.rule_4_text,
        Res.string.rule_5_title to Res.string.rule_5_text,
        Res.string.rule_6_title to Res.string.rule_6_text,
    )

/** Règles : écran statique, sans ViewModel (rien à charger, rien à enregistrer). */
@Composable
fun RulesScreen(onBack: () -> Unit) {
    MenuScaffold(
        title = stringResource(Res.string.rules_title),
        subtitle = stringResource(Res.string.rules_subtitle),
        onBack = onBack,
        tag = "ecran-regles",
    ) {
        RULES.forEachIndexed { i, (t, p) -> Rule((i + 1).toString(), stringResource(t), stringResource(p)) }
        Rule("★", stringResource(Res.string.rule_tip_title), stringResource(Res.string.rule_tip_text))
    }
}

@Composable
private fun Rule(
    number: String,
    title: String,
    text: String,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Box(
            Modifier
                .size(NUM_SIZE)
                .background(KevColors.Ecru, RoundedCornerShape(Dimens.clothCorner)),
            contentAlignment = Alignment.Center,
        ) {
            Text(number, style = KevTheme.type.label.copy(color = KevColors.Ndop))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(title, style = KevTheme.type.heading)
            Text(text, style = KevTheme.type.body)
        }
    }
}

private val NUM_SIZE = 32.dp

@Preview
@Composable
private fun RulesScreenPreview() {
    KevAwaleTheme { RulesScreen(onBack = {}) }
}
