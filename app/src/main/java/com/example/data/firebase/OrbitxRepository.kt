package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AiAgent
import com.example.data.model.ChatFolder
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.GeneratedImageRecord
import com.example.data.model.ProjectWorkspace
import com.example.data.model.TelemetryEvent
import com.example.data.model.UserMemory
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class OrbitxRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- USER PROFILE ---
    suspend fun ensureUserProfile(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val snap = userDoc(uid).get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val initial = UserProfile(
                userId = uid,
                displayName = (user.displayName ?: "ORBITX Explorer").take(80),
                email = (user.email ?: "").take(160),
                photoUrl = user.photoUrl?.toString()?.take(500)
            )
            userDoc(uid).set(initial.toCreateMap()).await()
            Result.success(initial.copy(id = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowFlowError(error, OperationType.GET, path, uid) }
        )
    }

    suspend fun updateProfilePreferences(updates: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val sanitized = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            userDoc(uid).update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- FOLDERS ---
    fun observeFolders(uid: String): Flow<List<ChatFolder>> =
        observeSubcollection(uid, "folders", ChatFolder::class.java)

    suspend fun createFolder(name: String, colorTag: String = "#38BDF8"): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("folders").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(60),
                "colorTag" to colorTag.take(32),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> =
        deleteSubdoc("folders", folderId)

    // --- CONVERSATIONS ---
    fun observeConversations(uid: String): Flow<List<Conversation>> =
        observeSubcollection(uid, "conversations", Conversation::class.java)

    suspend fun createConversation(
        title: String,
        modelId: String,
        providerLabel: String,
        folderId: String? = null,
        projectId: String? = null,
        agentId: String? = null,
        temporary: Boolean = false
    ): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "New Conversation" }.take(120),
                "modelId" to modelId.take(128),
                "providerLabel" to providerLabel.take(64),
                "folderId" to folderId?.take(128),
                "projectId" to projectId?.take(128),
                "agentId" to agentId?.take(128),
                "pinned" to false,
                "archived" to false,
                "temporary" to temporary,
                "shared" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateConversation(conversationId: String, fields: Map<String, Any>): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document(conversationId)
        return try {
            val sanitized = fields.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        val uid = requireUserId()
        val convRef = userDoc(uid).collection("conversations").document(conversationId)
        return try {
            val msgs = convRef.collection("messages").get().await()
            val batch = db.batch()
            msgs.documents.forEach { batch.delete(it.reference) }
            batch.delete(convRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, convRef.path)
            Result.failure(e)
        }
    }

    // --- MESSAGES ---
    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            userDoc(uid).collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun addMessage(
        conversationId: String,
        role: String,
        content: String,
        modelUsed: String? = null,
        providerBadge: String? = null,
        attachmentSummary: String? = null,
        latencyMs: Long = 0L
    ): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document(conversationId)
            .collection("messages").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "conversationId" to conversationId,
                "role" to role,
                "content" to content.take(40000),
                "modelUsed" to modelUsed?.take(128),
                "providerBadge" to providerBadge?.take(64),
                "attachmentSummary" to attachmentSummary?.take(500),
                "feedback" to "none",
                "latencyMs" to latencyMs.coerceIn(0L, 600000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageFeedback(conversationId: String, messageId: String, feedback: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document(conversationId)
            .collection("messages").document(messageId)
        return try {
            ref.update(mapOf("feedback" to feedback, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateMessageContent(conversationId: String, messageId: String, content: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("conversations").document(conversationId)
            .collection("messages").document(messageId)
        return try {
            ref.update(mapOf("content" to content.take(40000), "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- PROJECTS ---
    fun observeProjects(uid: String): Flow<List<ProjectWorkspace>> =
        observeSubcollection(uid, "projects", ProjectWorkspace::class.java)

    suspend fun saveProject(
        projectId: String?,
        title: String,
        description: String,
        instructions: String,
        preferredModelId: String,
        attachedDocNames: List<String>
    ): Result<String> {
        val uid = requireUserId()
        val coll = userDoc(uid).collection("projects")
        val ref = if (projectId.isNullOrBlank()) coll.document() else coll.document(projectId)
        return try {
            if (projectId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().take(100),
                        "description" to description.trim().take(500),
                        "instructions" to instructions.trim().take(4000),
                        "preferredModelId" to preferredModelId.take(128),
                        "attachedDocNames" to attachedDocNames.take(20),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to title.trim().take(100),
                        "description" to description.trim().take(500),
                        "instructions" to instructions.trim().take(4000),
                        "preferredModelId" to preferredModelId.take(128),
                        "attachedDocNames" to attachedDocNames.take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> =
        deleteSubdoc("projects", projectId)

    // --- AGENTS ---
    fun observeAgents(uid: String): Flow<List<AiAgent>> =
        observeSubcollection(uid, "agents", AiAgent::class.java)

    suspend fun saveAgent(
        agentId: String?,
        name: String,
        description: String,
        iconKey: String,
        systemInstructions: String,
        preferredModelId: String,
        suggestedTasks: List<String>
    ): Result<String> {
        val uid = requireUserId()
        val coll = userDoc(uid).collection("agents")
        val ref = if (agentId.isNullOrBlank()) coll.document() else coll.document(agentId)
        return try {
            if (agentId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to name.trim().take(80),
                        "description" to description.trim().take(300),
                        "iconKey" to iconKey.take(40),
                        "systemInstructions" to systemInstructions.trim().take(4000),
                        "preferredModelId" to preferredModelId.take(128),
                        "suggestedTasks" to suggestedTasks.take(10),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to name.trim().take(80),
                        "description" to description.trim().take(300),
                        "iconKey" to iconKey.take(40),
                        "systemInstructions" to systemInstructions.trim().take(4000),
                        "preferredModelId" to preferredModelId.take(128),
                        "suggestedTasks" to suggestedTasks.take(10),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAgent(agentId: String): Result<Unit> =
        deleteSubdoc("agents", agentId)

    // --- MEMORIES ---
    fun observeMemories(uid: String): Flow<List<UserMemory>> =
        observeSubcollection(uid, "memories", UserMemory::class.java)

    suspend fun saveMemory(memoryId: String?, category: String, content: String, approved: Boolean = true): Result<String> {
        val uid = requireUserId()
        val coll = userDoc(uid).collection("memories")
        val ref = if (memoryId.isNullOrBlank()) coll.document() else coll.document(memoryId)
        return try {
            if (memoryId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.trim().ifBlank { "Preference" }.take(40),
                        "content" to content.trim().take(1000),
                        "approved" to approved,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "category" to category.trim().ifBlank { "Preference" }.take(40),
                        "content" to content.trim().take(1000),
                        "approved" to approved,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> =
        deleteSubdoc("memories", memoryId)

    // --- TELEMETRY & GENERATED IMAGES ---
    fun observeTelemetry(uid: String): Flow<List<TelemetryEvent>> =
        observeSubcollection(uid, "telemetry", TelemetryEvent::class.java)

    suspend fun logTelemetry(
        eventType: String,
        modelId: String,
        provider: String,
        latencyMs: Long,
        success: Boolean,
        errorMessage: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val ref = userDoc(uid).collection("telemetry").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "eventType" to eventType.take(60),
                "modelId" to modelId.take(128),
                "provider" to provider.take(64),
                "latencyMs" to latencyMs.coerceIn(0L, 600000L),
                "success" to success,
                "errorMessage" to errorMessage?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeGeneratedImages(uid: String): Flow<List<GeneratedImageRecord>> =
        observeSubcollection(uid, "generatedImages", GeneratedImageRecord::class.java)

    suspend fun saveGeneratedImageRecord(
        prompt: String,
        enhancedPrompt: String?,
        style: String,
        aspectRatio: String,
        modelId: String,
        source: String,
        localUri: String?
    ): Result<String> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("generatedImages").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "prompt" to prompt.take(2000),
                "enhancedPrompt" to enhancedPrompt?.take(3000),
                "style" to style.take(60),
                "aspectRatio" to aspectRatio.take(20),
                "modelId" to modelId.take(128),
                "source" to source.take(64),
                "localUri" to localUri?.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    // --- PRIVACY: DATA EXPORT & ACCOUNT DELETION ---
    suspend fun exportAllUserDataJson(): Result<String> {
        val uid = requireUserId()
        return try {
            val profile = userDoc(uid).get().await().data
            val convs = userDoc(uid).collection("conversations").get().await().documents.map { it.id to it.data }
            val projects = userDoc(uid).collection("projects").get().await().documents.map { it.data }
            val agents = userDoc(uid).collection("agents").get().await().documents.map { it.data }
            val memories = userDoc(uid).collection("memories").get().await().documents.map { it.data }
            val root = JSONObject().apply {
                put("exportedAt", System.currentTimeMillis())
                put("userId", uid)
                put("profile", profile?.let { JSONObject(it) } ?: JSONObject())
                put("conversationsCount", convs.size)
                put("projects", JSONArray(projects))
                put("agents", JSONArray(agents))
                put("memories", JSONArray(memories))
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun clearAllChatHistory(): Result<Unit> {
        val uid = requireUserId()
        return try {
            val convs = userDoc(uid).collection("conversations").get().await()
            for (doc in convs.documents) {
                deleteConversation(doc.id)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/conversations")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountDataAndUser(): Result<Unit> {
        val uid = requireUserId()
        return try {
            clearAllChatHistory()
            listOf("folders", "projects", "agents", "memories", "telemetry", "generatedImages").forEach { sub ->
                val docs = userDoc(uid).collection(sub).get().await()
                val batch = db.batch()
                docs.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            userDoc(uid).delete().await()
            auth.currentUser?.delete()?.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- HELPERS ---
    private fun <T : Any> observeSubcollection(
        uid: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowFlowError(error, OperationType.LIST, path, uid) }
        )
    }

    private suspend fun deleteSubdoc(subcollection: String, docId: String): Result<Unit> {
        val uid = requireUserId()
        val ref = userDoc(uid).collection(subcollection).document(docId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    private fun logAndRethrowFlowError(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }
}
