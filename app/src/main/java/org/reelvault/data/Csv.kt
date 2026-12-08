package org.reelvault.data

// Wraps a value in quotes when CSV needs it (commas, quotes, line breaks).
fun csvEscape(v: String): String =
    if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
