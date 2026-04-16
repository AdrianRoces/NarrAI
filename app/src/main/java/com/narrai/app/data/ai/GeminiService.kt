package com.narrai.app.data.ai

import android.graphics.Bitmap
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GeminiService(private val apiKey: String) {

    // Using the stable Gemma 3 4B model as requested
    private val model = GenerativeModel(
        modelName = "gemma-3-4b-it",
        apiKey    = apiKey
    )

    suspend fun generateNarrative(
        mood: String?,
        userPrompt: String,
        imageBitmap: Bitmap?,
        conversationHistory: List<String> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        try {
            val prompt = buildPrompt(mood, userPrompt, imageBitmap != null, conversationHistory)

            val response = if (imageBitmap != null) {
                model.generateContent(content { image(imageBitmap); text(prompt) })
            } else {
                model.generateContent(prompt)
            }

            response.text?.trim() ?: "I couldn't write that right now — want to try again?"
        } catch (e: Exception) {
            when {
                e.message?.contains("429") == true ->
                    "You're sending messages a bit fast. Give it a few seconds and try again. 😊"
                e.message?.contains("rate") == true ->
                    "Daily limit reached. Come back tomorrow to continue writing! 📝"
                else -> "Something went wrong: ${e.message?.take(100)}"
            }
        }
    }

    private fun buildPrompt(
        mood: String?,
        userPrompt: String,
        hasImage: Boolean,
        conversationHistory: List<String>
    ): String {

        // Wrapped history with strict context awareness rules
        val historyBlock = if (conversationHistory.isNotEmpty()) {
            """
            --- CONTEXT: PAST CONVERSATION HISTORY ---
            ${conversationHistory.joinToString("\n")}
            ------------------------------------------
            (CRITICAL INSTRUCTION: Only use the above history IF the user's prompt directly refers to it or requires it for context. Otherwise, completely ignore the history and treat the user's prompt as a brand new, isolated thought.)
            
            """.trimIndent()
        } else ""

        // Master Anti-AI Rules based on WikiProject AI Cleanup
        val antiAiRules = """
            CRITICAL HUMANIZING RULES (ANTI-AI PATTERNS):
            1. ABSOLUTELY FORBIDDEN WORDS: delve, testament, tapestry, vibrant, crucial, pivotal, showcase, underscore, interplay, intricate, foster, landscape, realm.
            2. NO CHATBOT MANNERISMS: Never use "Great question", "Of course", "Here is", "I hope this helps", or "Let me know". Do not apologize or use overly polite/servile filler.
            3. NO FORCED STRUCTURES: Do not use the "Rule of Three" (e.g., do not write "it was fun, bright, and happy"). 
            4. NO SUPERFICIAL "-ING" ENDINGS: Do not end sentences with dangling participle phrases (e.g., "...shining brightly, highlighting the day").
            5. DIRECT VERBS ONLY: Use "is/are/has" instead of copula avoidance like "serves as", "stands as", or "represents".
            6. ADD SOUL & AVOID NEUTRALITY: Have opinions. Acknowledge complexity and mixed feelings (e.g., "I don't know how to feel about this"). Let some mess in—tangents and half-formed thoughts are human.
            7. VARY RHYTHM: Mix short, punchy fragments with longer sentences. Avoid perfectly even paragraph structures.
            8. NO UPBEAT WRAP-UPS: Never end with generic positive conclusions like "the future looks bright" or "exciting times ahead". Stop abruptly when the thought is done.
        """.trimIndent()

        val lowerPrompt = userPrompt.lowercase().trim()

        // ── Detect intent (Upgraded with flexible Regex for Typo Tolerance) ──

        // 1. Check if the user is just saying "hi" or "hello" (must be a short string)
        val isGreeting = Regex("^(hi|hello|hey|yo|sup|greetings|good morning|good afternoon|good evening|howdy).*").containsMatchIn(lowerPrompt) && lowerPrompt.length < 30

        val isModification = conversationHistory.isNotEmpty() && lowerPrompt.let { p ->
            Regex("short|long|condense|expand|rewrite|casual|formal|translate|tagalog|filipino|pilipino|make it|more emotion|less|add more").containsMatchIn(p) ||
                    Regex("\\b(in|to|sa|into)\\s+[a-zA-Z]+").containsMatchIn(p)
        }

        val isIdentityQuestion = lowerPrompt.let { p ->
            Regex("who.*(you|u)\\b|what.*(you|u|narra)\\b|about yourself|what do you do|capabilities|sino.*ka|ano.*ka").containsMatchIn(p)
        }

        val isQuestion = !isGreeting && !isModification && !isIdentityQuestion && (
                lowerPrompt.endsWith("?") ||
                        Regex("^(what|how|why|who|when|where|can|could|do|is|are|tell|explain|help)").containsMatchIn(lowerPrompt)
                )

        // ── Greetings ──────────────────────────────────────────────────────────
        // FIX: Removed antiAiRules from here so the model doesn't get confused and try to write a story.
        if (isGreeting) {
            val imageAck = if (hasImage) "The user attached a photo. Acknowledge it nicely and ask what they'd like to write about the picture." else "Ask them how their day was or what they want to write about."
            return """
                $historyBlock
                
                You are Narra, a friendly journaling AI. The user is just greeting you.
                Respond warmly in 1 or 2 short sentences. $imageAck
                
                CRITICAL INSTRUCTION: Do NOT write a story. Do NOT write a journal entry. Just say hello.
                
                User: $userPrompt
                Narra:
            """.trimIndent()
        }

        // ── Identity / self-awareness ──────────────────────────────────────────
        // FIX: Removed antiAiRules to keep the model grounded in answering the question.
        if (isIdentityQuestion) {
            return """
                $historyBlock
                
                You are Narra — an AI journaling companion inside a mobile app.
                The user is asking about you. Respond casually and intimately in 3–5 sentences, like a friend talking.
                Mention:
                - You help craft personal diary entries based on their thoughts.
                - You can translate thoughts, rewrite tones, and read photos to add real-world context.
                
                CRITICAL INSTRUCTIONS:
                - VARY YOUR WORDING: Do not repeat the exact same phrasing if you have introduced yourself before.
                - Tolerate and ignore any typos in the user's prompt.
                - Do NOT output markdown, headers, or a journal entry.
                
                User: $userPrompt
                Narra:
            """.trimIndent()
        }

        // ── Modification of previous response ─────────────────────────────────
        if (isModification) {
            return buildModificationPrompt(userPrompt, conversationHistory, lowerPrompt, antiAiRules)
        }

        // ── General question ───────────────────────────────────────────────────
        if (isQuestion) {
            val imageAck = if (hasImage) "The user attached an image, so use the image to help answer their question if relevant." else ""
            return """
                $historyBlock
                
                You are Narra, an emotionally intelligent journaling AI.
                Answer the user's question directly and naturally. Keep it under 60 words.$imageAck
                
                CRITICAL INSTRUCTIONS:
                - VARY YOUR RESPONSE: Do not give repetitive answers to similar questions.
                - Tolerate any spelling mistakes or typos and answer their intended meaning directly.
                - Do NOT write a journal entry or story.
                - Return ONLY your answer.
                
                User: $userPrompt
                Narra:
            """.trimIndent()
        }

        // ── Diary narrative (Fallback) ─────────────────────────────────────────
        return buildDiaryPrompt(mood, userPrompt, hasImage, historyBlock, antiAiRules)
    }

    private fun buildModificationPrompt(
        userPrompt: String,
        conversationHistory: List<String>,
        lowerPrompt: String,
        antiAiRules: String
    ): String {
        val lastAiResponse = conversationHistory
            .findLast { it.startsWith("Assistant:") }
            ?.removePrefix("Assistant:")
            ?.trim() ?: ""

        val instruction = when {
            lowerPrompt.contains("short") -> "Make this SHORTER. Keep it punchy, blunt, and raw."
            lowerPrompt.contains("long") -> "Make this LONGER. Dig deeper into the underlying emotions and specific sensory details."
            lowerPrompt.contains("casual") -> "Rewrite this to sound incredibly casual, like a late-night brain dump or a text to a best friend."
            lowerPrompt.contains("emotion") -> "Make this deeply emotional and vulnerable. Be specific about feelings, don't just say 'I was sad'."
            else -> "Modify the entry exactly based on this request (tolerating any typos): $userPrompt"
        }

        return """
            You are Narra. Modify the following journal entry based on the user's request.
            Tolerate any typos in the request and infer the most likely meaning implicitly.
            
            ENTRY TO MODIFY:
            ---
            $lastAiResponse
            ---
            
            INSTRUCTION: $instruction
            
            $antiAiRules
            
            Rules:
            - Retain the deeply personal first-person voice ("I", "my").
            - Return ONLY the newly modified text. No intro, no quotes, no markdown formatting.
            - Ensure the phrasing is fresh and varied from the original.
            
            Modified entry:
        """.trimIndent()
    }

    private fun buildDiaryPrompt(
        mood: String?,
        userPrompt: String,
        hasImage: Boolean,
        historyBlock: String,
        antiAiRules: String
    ): String {

        val moodInstruction = when (mood?.lowercase()) {
            "happy"   -> "Tone: Joyful but grounded. Not overly enthusiastic—just quietly grateful or relieved."
            "sad"     -> "Tone: Heavy, raw, honest. Let the sentences drag a little. Don't be dramatic, just real."
            "angry"   -> "Tone: Frustrated, sharp, blunt. Use short, punchy sentences."
            "calm"    -> "Tone: Grounded, observant, moving at a slow, peaceful pace."
            "love"    -> "Tone: Warm, tender, overflowing, but specific. Not cliché."
            "anxious" -> "Tone: Overthinking, slightly restless, scattered, second-guessing."
            "tired"   -> "Tone: Exhausted, drained, brief. Barely having the energy to write it down."
            else      -> "Tone: Natural, contemplative, unforced."
        }

        val imageInstruction = if (hasImage) {
            """
            IMAGE INTEGRATION (CRITICAL):
            - The user provided an image. You MUST seamlessly weave specific visual details from the image into the entry (objects, colors, lighting, setting, atmosphere).
            - DO NOT act like you are looking at a photo. NEVER use phrases like "In this picture," "I see," "The photo shows," "Looking at this," or "This image."
            - Instead, EMBODY the perspective of the person standing in the scene. Experience the environment naturally (e.g., instead of "I see a wet street," write "The neon signs reflected off the wet pavement under my boots").
            - The narrative MUST be heavily grounded in the actual visible details of the image, combined seamlessly with what the user typed.
            """.trimIndent()
        } else ""

        return """
            $historyBlock
            
            You are Narra, an incredibly intuitive, emotionally intelligent journaling AI.
            Write a deeply authentic, first-person diary entry for the user based on their prompt and image (if provided).
            Think like a human writing in a private notes app at 2 AM.
            
            User Prompt: "$userPrompt"
            (Instruction: Tolerate any typos in the prompt and infer the correct meaning without mentioning them.)
            
            $moodInstruction
            
            $imageInstruction
            
            $antiAiRules
            
            CRITICAL FORMATTING RULES:
            - First person only: "I", "my", "me".
            - NEVER start with clichés like: "I felt", "I was", "Today was". Start mid-thought instead.
            - DO NOT hallucinate weather (like rain), objects, or dramatic settings that the user didn't mention. Stay STRICTLY grounded in the user's provided text and image.
            - Keep it to a tight, evocative paragraph (80–130 words). If the user provides very little context, keep the entry brief.
            - VARY YOUR WRITING: Do not repeat the same sentence structures or themes used in previous entries.
            - Return ONLY the journal entry text. No markdown, no titles, no conversational intro/outro.
        """.trimIndent()
    }
}