package com.hk.storymaker

/**
 * Builds an image-to-video motion instruction from a scene's narration.
 * This is deterministic prompt preparation; it does not itself generate video.
 */
internal object SceneMotionPromptBuilder {
    fun build(sceneText: String, sceneIndex: Int, directorInstruction: String = ""): String {
        val source = sceneText.trim().take(1200)
        val action = when {
            CharacterActionClassifier.isRunning(source) ->
                "The main character runs forward with a natural alternating stride, visible body bounce and coordinated arm swing."
            CharacterActionClassifier.isWalking(source) ->
                "The main character walks naturally with alternating steps, gentle arm swing and subtle body movement."
            CharacterActionClassifier.isJumping(source) ->
                "The main character bends the knees, jumps upward, briefly hangs in the air, then lands with believable weight."
            CharacterActionClassifier.isDancing(source) ->
                "The main character performs a continuous rhythmic dance with coordinated footwork, torso movement and arm gestures."
            CharacterActionClassifier.isWaving(source) ->
                "The main character raises one hand and waves it naturally several times while keeping the face expressive."
            CharacterActionClassifier.isPointing(source) ->
                "The main character turns slightly and points clearly toward the object or direction being indicated."
            CharacterActionClassifier.isClapping(source) ->
                "The main character brings both hands together in repeated natural claps, then separates them."
            CharacterActionClassifier.isPraying(source) ->
                "The main character holds a calm prayer posture with hands raised or cupped, subtle breathing and a gentle downward gaze."
            CharacterActionClassifier.isReading(source) ->
                "The main character looks down at the book, moves the eyes across the page and gently turns one page."
            CharacterActionClassifier.isWriting(source) ->
                "The main character writes continuously with a pen, moving the writing hand across the page and glancing at the work."
            CharacterActionClassifier.isTyping(source) ->
                "The main character types on the keyboard with small alternating finger and hand movements while looking at the screen."
            CharacterActionClassifier.isSitting(source) ->
                "The main character remains seated, shifts posture slightly, breathes naturally and makes a small expressive hand gesture."
            CharacterActionClassifier.isLooking(source) ->
                "The main character turns the head and eyes toward the thing being observed, pauses, and reacts with a clear expression."
            CharacterActionClassifier.isTalking(source) ->
                "The main character speaks with natural head nods and expressive hand gestures; keep the mouth movement subtle and continuous."
            else ->
                "Animate the main character with subtle natural breathing, a small head turn, expressive eye movement and restrained hand motion that fits the scene."
        }

        val camera = when (sceneIndex % 4) {
            0 -> "Use a slow cinematic camera push-in."
            1 -> "Use a gentle camera pan from left to right."
            2 -> "Use a subtle camera pull-back to reveal more of the environment."
            else -> "Use a slow cinematic camera pan from right to left."
        }

        return buildString {
            append("Animate the supplied image into one continuous cinematic story shot. ")
            append(action).append(' ')
            append(camera).append(' ')
            append("Preserve the exact identity, face, clothing, body proportions, objects, composition, and art style from the input image. ")
            append("Keep the scene coherent and physically plausible. Animate only what is described; do not add people, objects, text, subtitles, logos, cuts, or scene changes. ")
            append("Maintain stable anatomy, consistent lighting, smooth motion, and a clean 16:9 composition. ")
            val directorNote = directorInstruction.trim().take(500)
            if (directorNote.isNotBlank()) {
                append("Director visual instruction: ").append(directorNote).append(". ")
                append("Apply this instruction to the environment, lighting, weather, and shot mood while keeping the narrated action unchanged. ")
            }
            append("Scene narration for context: ").append(source)
        }
    }
}
