package com.moxietech.family_tree.ui

import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerFormatter
import androidx.compose.material3.ExperimentalMaterial3Api

/** FT-144: Material formats the calendar's labels in UTC here, so its own formatter names the right days. */
@OptIn(ExperimentalMaterial3Api::class)
internal actual fun calendarDateFormatter(): DatePickerFormatter = DatePickerDefaults.dateFormatter()
