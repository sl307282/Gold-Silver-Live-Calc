package com.goldsilver.livecalc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.calculator.WeightUnit
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary

data class UnitItem(
    val key: String,
    val name: String,
    val menuLabel: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitDropdown(
    selectedUnit: String,
    onUnitSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val units = listOf(
        UnitItem(WeightUnit.GRAM.key, stringResource(R.string.unit_name_gram), stringResource(R.string.unit_gram)),
        UnitItem(WeightUnit.KILOGRAM.key, stringResource(R.string.unit_name_kilogram), stringResource(R.string.unit_kilogram)),
        UnitItem(WeightUnit.TOLA.key, stringResource(R.string.unit_name_tola), stringResource(R.string.unit_tola)),
        UnitItem(WeightUnit.OUNCE.key, stringResource(R.string.unit_name_ounce), stringResource(R.string.unit_ounce)),
        UnitItem(WeightUnit.MILLIGRAM.key, stringResource(R.string.unit_name_milligram), stringResource(R.string.unit_milligram))
    )

    val collapsedDisplay = units.find { it.key == selectedUnit }?.name ?: selectedUnit

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = collapsedDisplay,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            maxLines = 1,
            label = { Text(stringResource(R.string.unit_label), lineHeight = 18.sp) },
            trailingIcon = {
                Text(
                    text = "▼",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(end = 4.dp)
                )
            },
            textStyle = LocalTextStyle.current.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Start
            ),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Color.Gray,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .fillMaxHeight()
                .heightIn(min = 56.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(DarkSurface)
                .exposedDropdownSize(matchTextFieldWidth = false)
                .widthIn(min = 220.dp)
        ) {
            units.forEach { unit ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = unit.menuLabel,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    onClick = {
                        onUnitSelected(unit.key)
                        expanded = false
                    }
                )
            }
        }
    }
}
