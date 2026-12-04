package com.moxietech.family_tree.ui

import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.DateFormats

/** The browser's order of day, month and year for the locale (`Intl.DateTimeFormat`), as "dmy", "mdy" or "ymd"; empty if unknown. */
// Plain statements: Kotlin/JS reprints this code and dropped the grouping of `new X(...).call()`.
private fun jsDateOrder(tag: String): String = js(
    "(function(t){try{var f=new Intl.DateTimeFormat(t,{year:'numeric',month:'numeric',day:'numeric'});var parts=f.formatToParts(new Date(1901,2,12));var order='';for(var i=0;i<parts.length;i++){var k=parts[i].type;if(k==='day'||k==='month'||k==='year'){order=order+k.charAt(0);}}return order;}catch(e){return '';}})(tag)",
)

internal actual fun platformDateOrder(languageTag: String): DateFormat? = DateFormats.orderOfPattern(jsDateOrder(languageTag))
