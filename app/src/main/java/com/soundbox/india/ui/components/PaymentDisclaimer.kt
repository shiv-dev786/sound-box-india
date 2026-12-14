package com.soundbox.india.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.R
import com.soundbox.india.ui.theme.InfoBlueBg
import com.soundbox.india.ui.theme.InfoBlueBorder
import com.soundbox.india.ui.theme.InfoBlueText
import com.soundbox.india.ui.theme.SlatePrimary

@Composable
fun PaymentVerificationDisclaimer(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = InfoBlueBg),
        border = BorderStroke(1.dp, InfoBlueBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = stringResource(R.string.disclaimer_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = InfoBlueText
            )
            Text(
                text = stringResource(R.string.disclaimer_en),
                style = MaterialTheme.typography.bodySmall,
                color = SlatePrimary
            )
            Text(
                text = stringResource(R.string.disclaimer_hi),
                style = MaterialTheme.typography.bodySmall,
                color = SlatePrimary
            )
        }
    }
}
