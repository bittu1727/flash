package com.example.signal

enum class SignalMode {
    SOS,
    STROBE,
    TORCH,
    CUSTOM_MORSE
}

enum class BeaconColor {
    WHITE,
    RED,
    AMBER
}

data class MorseElement(
    val id: Int,
    val charIndex: Int,
    val character: Char,
    val isDash: Boolean
)

data class MorseStep(
    val isLightOn: Boolean,
    val durationUnits: Int,
    val activeElementId: Int? = null,
    val activeCharIndex: Int = -1
)

data class EncodedMorseSequence(
    val normalizedText: String,
    val elements: List<MorseElement>,
    val steps: List<MorseStep>,
    val morseDisplayString: String
)

object MorseEncoder {

    private val morseTable: Map<Char, String> = mapOf(
        'A' to ".-",
        'B' to "-...",
        'C' to "-.-.",
        'D' to "-..",
        'E' to ".",
        'F' to "..-.",
        'G' to "--.",
        'H' to "....",
        'I' to "..",
        'J' to ".---",
        'K' to "-.-",
        'L' to ".-..",
        'M' to "--",
        'N' to "-.",
        'O' to "---",
        'P' to ".--.",
        'Q' to "--.-",
        'R' to ".-.",
        'S' to "...",
        'T' to "-",
        'U' to "..-",
        'V' to "...-",
        'W' to ".--",
        'X' to "-..-",
        'Y' to "-.--",
        'Z' to "--..",
        '0' to "-----",
        '1' to ".----",
        '2' to "..---",
        '3' to "...--",
        '4' to "....-",
        '5' to ".....",
        '6' to "-....",
        '7' to "--...",
        '8' to "---..",
        '9' to "----."
    )

    val sosSequence: EncodedMorseSequence = encode("SOS")

    fun encode(rawText: String): EncodedMorseSequence {
        val cleaned = rawText
            .uppercase()
            .filter { it in morseTable || it == ' ' }
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { "SOS" }

        val elements = mutableListOf<MorseElement>()
        val steps = mutableListOf<MorseStep>()
        val displayBuilder = StringBuilder()

        var elementId = 0
        val words = cleaned.split(' ')
        var runningCharIndex = 0

        words.forEachIndexed { wordIdx, word ->
            word.forEachIndexed { charInWordIdx, ch ->
                val code = morseTable[ch] ?: return@forEachIndexed
                if (displayBuilder.isNotEmpty() && !displayBuilder.endsWith(" / ")) {
                    displayBuilder.append("  ")
                }
                code.forEachIndexed { symIdx, sym ->
                    val isDash = sym == '-'
                    val id = elementId++
                    elements.add(
                        MorseElement(
                            id = id,
                            charIndex = runningCharIndex,
                            character = ch,
                            isDash = isDash
                        )
                    )
                    displayBuilder.append(if (isDash) "—" else "•")
                    if (symIdx < code.lastIndex) {
                        displayBuilder.append(' ')
                    }

                    // Signal ON step (1 unit for dot, 3 units for dash)
                    steps.add(
                        MorseStep(
                            isLightOn = true,
                            durationUnits = if (isDash) 3 else 1,
                            activeElementId = id,
                            activeCharIndex = runningCharIndex
                        )
                    )

                    // Intra-character gap (1 unit) if more symbols in this letter
                    if (symIdx < code.lastIndex) {
                        steps.add(
                            MorseStep(
                                isLightOn = false,
                                durationUnits = 1,
                                activeElementId = null,
                                activeCharIndex = runningCharIndex
                            )
                        )
                    }
                }

                // Inter-character gap (3 units) if more characters in this word
                if (charInWordIdx < word.lastIndex) {
                    steps.add(
                        MorseStep(
                            isLightOn = false,
                            durationUnits = 3,
                            activeElementId = null,
                            activeCharIndex = -1
                        )
                    )
                }
                runningCharIndex++
            }

            if (wordIdx < words.lastIndex) {
                displayBuilder.append(" / ")
                // Inter-word gap (7 units)
                steps.add(
                    MorseStep(
                        isLightOn = false,
                        durationUnits = 7,
                        activeElementId = null,
                        activeCharIndex = -1
                    )
                )
                runningCharIndex++ // account for space
            }
        }

        // Cycle pause (7 units) before next repeat
        steps.add(
            MorseStep(
                isLightOn = false,
                durationUnits = 7,
                activeElementId = null,
                activeCharIndex = -1
            )
        )

        return EncodedMorseSequence(
            normalizedText = cleaned,
            elements = elements,
            steps = steps,
            morseDisplayString = displayBuilder.toString()
        )
    }
}
