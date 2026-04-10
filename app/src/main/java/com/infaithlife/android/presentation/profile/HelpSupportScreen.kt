package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

private val HelpFaqCardShape = RoundedCornerShape(16.dp)
private val RaiseConcernRed = Color(0xFFA00000)

@Composable
fun HelpSupportScreen(
    onBack: () -> Unit = {},
    onRaiseConcern: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.78f else 0.62f)
    val cardColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val cardBorderColor = primary.copy(alpha = if (isDark) 0.24f else 0.30f)

    val faqQuestions = List(8) { stringResource(R.string.profile_help_faq_question) }
    var expandedIndex by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 30.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.profile_edit_back_content_description),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(16.dp)
                    .clickable(onClick = onBack),
                tint = onBackground
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = stringResource(R.string.profile_help_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.profile_help_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                    color = subtitleColor,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onRaiseConcern,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RaiseConcernRed,
                contentColor = Color.White
            )
        ) {
            Text(
                text = stringResource(R.string.profile_help_raise_concern),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(33.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = HelpFaqCardShape,
            border = if(!isDark) BorderStroke(1.dp, cardBorderColor) else null,
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                faqQuestions.forEachIndexed { index, question ->
                    val expanded = expandedIndex == index
                    FaqRow(
                        question = question,
                        expanded = expanded,
                        onClick = { expandedIndex = if (expanded) -1 else index },
                        primary = primary,
                        onBackground = onBackground
                    )
                    if (expanded) {
                        Text(
                            text = stringResource(R.string.profile_help_faq_answer),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                            color = onBackground,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 25.dp, vertical = 20.dp)
                        )
                    }
                    if (index != faqQuestions.lastIndex) {
                        HorizontalDivider(
                            color = onBackground.copy(alpha = if (isDark) 0.22f else 0.10f),
                            thickness = 1.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FaqRow(
    question: String,
    expanded: Boolean,
    onClick: () -> Unit,
    primary: Color,
    onBackground: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min=50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = question,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
            color = onBackground,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp
        )
        Icon(
            painter = painterResource(R.drawable.ic_arrow_down),
            contentDescription = null,
            tint = primary,
            modifier = Modifier
                .size(18.dp)
                .rotate(if (expanded) 180f else 0f)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HelpSupportLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HelpSupportScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HelpSupportDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HelpSupportScreen()
        }
    }
}
