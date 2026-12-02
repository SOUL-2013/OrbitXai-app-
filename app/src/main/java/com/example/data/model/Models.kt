package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "ORBITX Explorer",
    val email: String = "",
    val photoUrl: String? = null,
    val themeMode: String = "dark",
    val accentPreset: String = "electric_blue",
    val fontSizeScale: String = "normal",
    val compactMode: Boolean = false,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false,
    val defaultModelId: String = "gemini-3.8-flash",
    val defaultLanguage: String = "English",
    val responseLength: String = "balanced",
    val responseTone: String = "professional",
    val customInstructions: String = "",
    val memoryEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.ifBlank { "ORBITX Explorer" }.take(80),
        "email" to email.take(160),
        "photoUrl" to photoUrl?.take(500),
        "themeMode" to themeMode,
        "accentPreset" to accentPreset,
        "fontSizeScale" to fontSizeScale,
        "compactMode" to compactMode,
        "reducedMotion" to reducedMotion,
        "highContrast" to highContrast,
        "defaultModelId" to defaultModelId.take(128),
        "defaultLanguage" to defaultLanguage.take(32),
        "responseLength" to responseLength,
        "responseTone" to responseTone,
        "customInstructions" to customInstructions.take(2000),
        "memoryEnabled" to memoryEnabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ChatFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorTag: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Conversation",
    val modelId: String = "gemini-3.8-flash",
    val providerLabel: String = "ORBITX Built-In",
    val folderId: String? = null,
    val projectId: String? = null,
    val agentId: String? = null,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val temporary: Boolean = false,
    val shared: Boolean = false,
    val lastPreview: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    val modelUsed: String? = null,
    val providerBadge: String? = null,
    val attachmentSummary: String? = null,
    val feedback: String = "none",
    val latencyMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectWorkspace(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val instructions: String = "",
    val preferredModelId: String = "gemini-3.8-flash",
    val attachedDocNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiAgent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val iconKey: String = "assistant",
    val systemInstructions: String = "",
    val preferredModelId: String = "gemini-3.8-flash",
    val suggestedTasks: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "Preference",
    val content: String = "",
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TelemetryEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = "",
    val modelId: String = "",
    val provider: String = "",
    val latencyMs: Long = 0L,
    val success: Boolean = true,
    val errorMessage: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GeneratedImageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val prompt: String = "",
    val enhancedPrompt: String? = null,
    val style: String = "Cinematic",
    val aspectRatio: String = "1:1",
    val modelId: String = "gemini-nano-banana-2.1",
    val source: String = "ORBITX Built-In",
    val localUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ModelCategory(val label: String) {
    ALL("All Models"),
    FAST("Fast Models"),
    GENERAL("General Intelligence"),
    REASONING("Advanced Reasoning"),
    CODING("Coding Models"),
    RESEARCH("Research Models"),
    VISION("Vision Models"),
    LIGHTWEIGHT("Lightweight Models"),
    IMAGE("Image Models")
}

enum class ModelSource(val badge: String) {
    BUILT_IN_ZERO_KEY("Built-In • No Key Needed"),
    POLLINATIONS_LIVE("Pollinations Live")
}

data class AiModelInfo(
    val id: String,
    val name: String,
    val publisher: String,
    val description: String,
    val category: ModelCategory,
    val capabilities: List<String>,
    val pricingInfo: String,
    val available: Boolean,
    val requiresApiKey: Boolean,
    val source: ModelSource,
    val supportsVision: Boolean = false,
    val supportsImageGen: Boolean = false
)

enum class WorkspaceRoute(val title: String, val subtitle: String) {
    CHAT("Chat", "Conversational Intelligence"),
    IMAGE_STUDIO("Image Studio", "Generate & Understand Visuals"),
    DOCUMENT_DATA("Docs & Data", "RAG Workspace & CSV Analytics"),
    RESEARCH("Research Mode", "Structured Reports & Citations"),
    CODING("Code Assistant", "Multi-Language Dev Studio"),
    WRITING("Writing Studio", "Content, Rewrite & Translate"),
    LEARNING("Learning Lab", "Lessons, Flashcards & Quizzes"),
    AGENTS("AI Agents", "Specialist & Custom Personas"),
    PROJECTS("Projects", "Organized Knowledge Spaces"),
    MEMORY("Personal Memory", "Transparent User Context"),
    ADMIN_ARCH("Architecture & Health", "7-Layer Engine & Telemetry"),
    SETTINGS("Settings", "Preferences, Privacy & Pollinations")
}

data class AgentTemplate(
    val id: String,
    val name: String,
    val iconKey: String,
    val description: String,
    val systemInstructions: String,
    val preferredModelId: String,
    val suggestedTasks: List<String>
)

object BuiltInAgentCatalog {
    val defaults = listOf(
        AgentTemplate(
            id = "builtin_general",
            name = "General Assistant",
            iconKey = "auto_awesome",
            description = "Balanced everyday intelligence for planning, analysis, and multi-language Q&A.",
            systemInstructions = "You are ORBITX General Assistant. Deliver clear, well-structured, accurate answers with practical next steps.",
            preferredModelId = "gemini-3.8-flash",
            suggestedTasks = listOf("Summarize complex topics", "Draft daily action plan", "Compare pros and cons")
        ),
        AgentTemplate(
            id = "builtin_research",
            name = "Research Assistant",
            iconKey = "science",
            description = "Deep synthesis with structured executive summaries, hypotheses, and source separation.",
            systemInstructions = "You are ORBITX Research Assistant. Organize answers into Executive Summary, Key Findings, Methodology/Evidence Notes, Limitations, and Related Follow-up Questions. Never invent external URLs.",
            preferredModelId = "gemini-3.8-flash",
            suggestedTasks = listOf("Literature briefing", "Market comparison", "Hypothesis evaluation")
        ),
        AgentTemplate(
            id = "builtin_coding",
            name = "Coding Assistant",
            iconKey = "code",
            description = "Production-ready software architecture, debugging, optimization, and line-by-line reviews.",
            systemInstructions = "You are ORBITX Coding Assistant. Write clean, idiomatic, secure code with complexity notes, edge-case checks, and concise diffs.",
            preferredModelId = "gemini-3.8-flash",
            suggestedTasks = listOf("Debug stack trace", "Optimize SQL query", "Convert Python to Kotlin")
        ),
        AgentTemplate(
            id = "builtin_writing",
            name = "Writing Assistant",
            iconKey = "edit_note",
            description = "Editorial drafting, tone adaptation, emails, scripts, and multilingual polishing.",
            systemInstructions = "You are ORBITX Writing Assistant. Craft crisp, engaging prose tailored to audience, tone, and format without filler.",
            preferredModelId = "gemini-3.8-flash",
            suggestedTasks = listOf("Write executive email", "Polish grammar & clarity", "Draft YouTube script")
        ),
        AgentTemplate(
            id = "builtin_learning",
            name = "Learning Assistant",
            iconKey = "school",
            description = "Step-by-step tutoring in math, science, programming, history, and languages.",
            systemInstructions = "You are ORBITX Learning Assistant. Teach interactively using intuition first, worked examples, analogies, and quick comprehension checks.",
            preferredModelId = "gemini-3.8-flash",
            suggestedTasks = listOf("Explain calculus step by step", "Practice Bengali conversation", "Quiz me on Physics")
        ),
        AgentTemplate(
            id = "builtin_data",
            name = "Data Analysis Assistant",
            iconKey = "analytics",
            description = "Interprets CSV profiles, statistics, trends, outliers, and cleaning strategies.",
            systemInstructions = "You are ORBITX Data Analyst. Base every numeric claim strictly on provided statistics, identify anomalies, and suggest reproducible cleaning steps.",
            preferredModelId = "gemini-3.8-flash",
            suggestedTasks = listOf("Interpret CSV metrics", "Spot data quality issues", "Recommend KPI charts")
        ),
        AgentTemplate(
            id = "builtin_document",
            name = "Document Assistant",
            iconKey = "description",
            description = "Extracts insights, answers grounded questions, and builds study notes from uploaded files.",
            systemInstructions = "You are ORBITX Document Assistant. Cite retrieved document chunks explicitly like [Chunk 2]. If a detail is absent from the excerpts, state that clearly.",
            preferredModelId = "gemini-3.8-flash",
            suggestedTasks = listOf("Extract action items", "Explain dense paragraphs", "Compare two documents")
        ),
        AgentTemplate(
            id = "builtin_creative",
            name = "Creative Assistant",
            iconKey = "palette",
            description = "Storytelling, worldbuilding, campaign concepts, and rich visual image prompt engineering.",
            systemInstructions = "You are ORBITX Creative Assistant. Bring vivid imagination, sensory detail, and original angles to concepts and image prompts.",
            preferredModelId = "gemini-3.8-flash",
            suggestedTasks = listOf("Brainstorm product names", "Enhance image prompt", "Write short sci-fi scene")
        )
    )
}
