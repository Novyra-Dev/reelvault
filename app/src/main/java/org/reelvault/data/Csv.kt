package org.reelvault.data

// Spreadsheets run a cell that starts with = + - @ (or a tab or line break) as a formula.
// Such text gets an apostrophe in front so it is shown as plain text.
fun csvSafe(v: String): String =
    if (v.isNotEmpty() && v[0] in "=+-@\t\r") "'$v" else v

// Wraps a value in quotes when CSV needs it (commas, quotes, line breaks).
fun csvEscape(v: String): String =
    if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
