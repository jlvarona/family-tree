package com.moxietech.family_tree.ui

/** FT-144: Material formats the calendar's labels in UTC here, so the calendar's own instant is right. */
internal actual fun calendarLabelInstant(utcMillis: Long): Long = utcMillis
