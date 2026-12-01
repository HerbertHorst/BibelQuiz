package com.herberthorst.bibelquiz

import com.herberthorst.bibelquiz.data.Question

fun question(
    text: String,
    book: String = "1. Mose",
    type: String = "Zitate",
    answerIndex: Int = 0,
    intro: String = "Wer hat gesagt:",
) = Question(
    key = "$type/$book/$text",
    text = text,
    passage = "1.Mose 1,3",
    choices = listOf("$text-A", "$text-B", "$text-C", "$text-D"),
    correct = setOf(answerIndex),
    book = book,
    type = type,
    introText = intro,
)
