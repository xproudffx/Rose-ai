package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.RoseSecondary
import com.example.ui.theme.TextPrimary

@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary
) {
    Column(modifier = modifier) {
        val lines = text.split("\n")
        var inCodeBlock = false
        val codeBuffer = StringBuilder()

        for (line in lines) {
            if (line.trim().startsWith("```")) {
                if (inCodeBlock) {
                    // Render code block
                    CodeBlock(code = codeBuffer.toString().trimEnd())
                    codeBuffer.clear()
                    inCodeBlock = false
                } else {
                    inCodeBlock = true
                }
                continue
            }

            if (inCodeBlock) {
                codeBuffer.append(line).append("\n")
            } else {
                if (line.isNotBlank()) {
                    if (line.trim().startsWith("•") || line.trim().startsWith("-") || line.trim().startsWith("*")) {
                        Row(modifier = Modifier.padding(vertical = 2.dp, horizontal = 4.dp)) {
                            Text(
                                text = "• ",
                                color = RoseSecondary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = parseInlineMarkdown(line.trim().substring(1).trim()),
                                color = color,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else if (line.trim().startsWith("#")) {
                        val headerLevel = line.takeWhile { it == '#' }.length
                        val headerText = line.drop(headerLevel).trim()
                        Text(
                            text = parseInlineMarkdown(headerText),
                            color = RoseSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (headerLevel <= 2) 18.sp else 16.sp,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    } else {
                        Text(
                            text = parseInlineMarkdown(line),
                            color = color,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
            }
        }

        if (inCodeBlock && codeBuffer.isNotEmpty()) {
            CodeBlock(code = codeBuffer.toString().trimEnd())
        }
    }
}

@Composable
private fun CodeBlock(code: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurfaceElevated)
            .padding(10.dp)
    ) {
        Text(
            text = code,
            color = RoseSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

private fun parseInlineMarkdown(input: String): AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        val regex = Regex("(\\*\\*|__)(.*?)\\1|(`)(.*?)\\3")
        val matches = regex.findAll(input)

        for (match in matches) {
            if (match.range.first > cursor) {
                append(input.substring(cursor, match.range.first))
            }

            if (match.value.startsWith("**") || match.value.startsWith("__")) {
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(match.groupValues[2])
                }
            } else if (match.value.startsWith("`")) {
                withStyle(
                    style = SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF00E5FF),
                        background = Color(0x3300E5FF)
                    )
                ) {
                    append(match.groupValues[4])
                }
            }
            cursor = match.range.last + 1
        }

        if (cursor < input.length) {
            append(input.substring(cursor))
        }
    }
}
