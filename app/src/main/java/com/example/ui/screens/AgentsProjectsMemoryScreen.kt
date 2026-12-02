package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.IndexedDocument
import com.example.data.model.AiAgent
import com.example.data.model.AiModelInfo
import com.example.data.model.BuiltInAgentCatalog
import com.example.data.model.Conversation
import com.example.data.model.ProjectWorkspace
import com.example.data.model.UserMemory
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalOrbitxColors
import com.example.ui.theme.OrbitxBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentsScreen(
    customAgents: List<AiAgent>,
    selectedAgentId: String?,
    availableModels: List<AiModelInfo>,
    onStartChatWithAgent: (String, String?) -> Unit,
    onClearActiveAgent: () -> Unit,
    onSaveAgent: (String?, String, String, String, String, String, List<String>) -> Unit,
    onDeleteAgent: (String) -> Unit
) {
    val ext = LocalOrbitxColors.current
    var showEditor by remember { mutableStateOf(false) }
    var editingAgent by remember { mutableStateOf<AiAgent?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp)) {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ORBITX AI Agents", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Switch between specialized system personas or build custom agents with tailored instructions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = {
                            editingAgent = null
                            showEditor = true
                        },
                        modifier = Modifier.testTag("create_agent_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Agent")
                    }
                }
            }

            if (selectedAgentId != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ext.accentGlow.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OrbitxBadge(text = "ACTIVE AGENT: $selectedAgentId")
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onClearActiveAgent) {
                            Text("Reset to Default")
                        }
                    }
                }
            }

            if (customAgents.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("Your Custom Agents", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                customAgents.forEach { agent ->
                    val isSelected = selectedAgentId == agent.id
                    GlassCard(
                        cornerRadius = 18.dp,
                        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else ext.glassBorder,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    agentIconForKey(agent.iconKey),
                                    contentDescription = null,
                                    tint = ext.accentGlow,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(agent.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(agent.preferredModelId, style = MaterialTheme.typography.labelSmall, color = ext.accentGlow)
                                }
                                IconButton(onClick = {
                                    editingAgent = agent
                                    showEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit agent")
                                }
                                IconButton(onClick = { onDeleteAgent(agent.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete agent", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (agent.description.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(agent.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(8.dp))
                            if (agent.suggestedTasks.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    agent.suggestedTasks.forEach { task ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { onStartChatWithAgent(agent.id, task) },
                                            label = { Text(task) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            Button(
                                onClick = { onStartChatWithAgent(agent.id, null) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isSelected) "Active • Open Chat" else "Launch Agent Chat")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("ORBITX Built-In Specialist Agents", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            BuiltInAgentCatalog.defaults.forEach { tpl ->
                val isSelected = selectedAgentId == tpl.id
                GlassCard(
                    cornerRadius = 18.dp,
                    borderColor = if (isSelected) MaterialTheme.colorScheme.primary else ext.glassBorder,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                agentIconForKey(tpl.iconKey),
                                contentDescription = null,
                                tint = ext.accentGlow,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Specialist • ${tpl.preferredModelId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isSelected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Active agent", tint = ext.success)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            tpl.suggestedTasks.forEach { task ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onStartChatWithAgent(tpl.id, task) },
                                    label = { Text(task) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onStartChatWithAgent(tpl.id, null) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isSelected) "Active in Chat" else "Start Chat with ${tpl.name}")
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AgentEditorDialog(
            initial = editingAgent,
            availableModels = availableModels,
            onDismiss = { showEditor = false },
            onSave = { name, desc, iconKey, instructions, modelId, tasks ->
                onSaveAgent(editingAgent?.id, name, desc, iconKey, instructions, modelId, tasks)
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsScreen(
    projects: List<ProjectWorkspace>,
    conversations: List<Conversation>,
    indexedDocs: List<IndexedDocument>,
    availableModels: List<AiModelInfo>,
    onStartChatInProject: (String) -> Unit,
    onSelectConversation: (Conversation) -> Unit,
    onSaveProject: (String?, String, String, String, String, List<String>) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    val ext = LocalOrbitxColors.current
    var showEditor by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectWorkspace?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 900.dp)) {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ORBITX Project Workspaces", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Group related chats, custom system instructions, preferred models, and knowledge files into focused workspaces.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = {
                            editingProject = null
                            showEditor = true
                        },
                        modifier = Modifier.testTag("create_project_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Project")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (projects.isEmpty()) {
                GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.FolderSpecial, contentDescription = null, tint = ext.accentGlow, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No projects yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Create a project workspace for coursework, software builds, research papers, or client deliverables.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                projects.forEach { proj ->
                    val projectConvs = conversations.filter { it.projectId == proj.id }
                    GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.FolderSpecial, contentDescription = null, tint = ext.accentGlow)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${projectConvs.size} conversation(s) • Model: ${proj.preferredModelId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.accentGlow
                                    )
                                }
                                IconButton(onClick = {
                                    editingProject = proj
                                    showEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit project")
                                }
                                IconButton(onClick = { onDeleteProject(proj.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (proj.description.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(proj.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (proj.instructions.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Instructions: ${proj.instructions}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            if (proj.attachedDocNames.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    proj.attachedDocNames.forEach { docName ->
                                        OrbitxBadge(text = docName)
                                    }
                                }
                            }
                            if (projectConvs.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = ext.glassBorder)
                                Spacer(Modifier.height(8.dp))
                                Text("Project Conversations", style = MaterialTheme.typography.labelMedium)
                                projectConvs.take(4).forEach { conv ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectConversation(conv) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(conv.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Text(conv.modelId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onStartChatInProject(proj.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("New Chat in ${proj.title}")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        ProjectEditorDialog(
            initial = editingProject,
            indexedDocNames = indexedDocs.map { it.name },
            availableModels = availableModels,
            onDismiss = { showEditor = false },
            onSave = { title, desc, instructions, modelId, docs ->
                onSaveProject(editingProject?.id, title, desc, instructions, modelId, docs)
                showEditor = false
            }
        )
    }
}

@Composable
fun MemoryScreen(
    memories: List<UserMemory>,
    memoryEnabled: Boolean,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onSaveMemory: (String?, String, String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    val ext = LocalOrbitxColors.current
    var showEditor by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<UserMemory?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 880.dp)) {
            GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = ext.accentGlow)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Personal Memory Center", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Explicit, inspectable user preferences injected only when enabled and approved.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = memoryEnabled,
                            onCheckedChange = onToggleMemoryEnabled
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.success.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ext.success.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = ext.success, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Zero hidden memory: edit, pause approval, or permanently delete any fact anytime. Temporary chats never read or save memory.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            editingMemory = null
                            showEditor = true
                        },
                        modifier = Modifier.fillMaxWidth().testTag("add_memory_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Memory Fact or Preference")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (memories.isEmpty()) {
                GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No saved personal memories yet. Add preferences like coding stack, language level, or writing style.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                memories.forEach { mem ->
                    GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OrbitxBadge(
                                    text = mem.category,
                                    color = if (mem.approved) ext.accentGlow else ext.warning
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = if (mem.approved) "Active" else "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (mem.approved) ext.success else ext.warning
                                )
                                Spacer(Modifier.width(6.dp))
                                Switch(
                                    checked = mem.approved,
                                    onCheckedChange = { checked ->
                                        onSaveMemory(mem.id, mem.category, mem.content, checked)
                                    }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(mem.content, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(onClick = {
                                    editingMemory = mem
                                    showEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit memory")
                                }
                                IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete memory", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        MemoryEditorDialog(
            initial = editingMemory,
            onDismiss = { showEditor = false },
            onSave = { category, content ->
                onSaveMemory(editingMemory?.id, category, content, editingMemory?.approved ?: true)
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgentEditorDialog(
    initial: AiAgent?,
    availableModels: List<AiModelInfo>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var instructions by remember { mutableStateOf(initial?.systemInstructions ?: "") }
    var modelId by remember { mutableStateOf(initial?.preferredModelId ?: "gemini-3.8-flash") }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "smart_toy") }
    var tasksCsv by remember { mutableStateOf(initial?.suggestedTasks?.joinToString(", ") ?: "") }

    val icons = listOf("smart_toy", "code", "science", "edit_note", "school", "analytics", "palette")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Custom AI Agent" else "Edit AI Agent") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Agent Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Short Description") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("System Instructions & Persona Rules") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tasksCsv,
                    onValueChange = { tasksCsv = it },
                    label = { Text("Suggested Tasks (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Icon", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    icons.forEach { key ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Icon(agentIconForKey(key), contentDescription = key, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
                Text("Preferred Model", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableModels.take(6).forEach { m ->
                        FilterChip(
                            selected = modelId == m.id,
                            onClick = { modelId = m.id },
                            label = { Text(m.id) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val tasks = tasksCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(name, desc, iconKey, instructions, modelId, tasks)
                },
                enabled = name.isNotBlank() && instructions.isNotBlank()
            ) { Text("Save Agent") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ProjectEditorDialog(
    initial: ProjectWorkspace?,
    indexedDocNames: List<String>,
    availableModels: List<AiModelInfo>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, List<String>) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var instructions by remember { mutableStateOf(initial?.instructions ?: "") }
    var modelId by remember { mutableStateOf(initial?.preferredModelId ?: "gemini-3.8-flash") }
    var docNamesCsv by remember { mutableStateOf(initial?.attachedDocNames?.joinToString(", ") ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Project Workspace" else "Edit Project") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Project Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Project Custom Instructions") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = docNamesCsv,
                    onValueChange = { docNamesCsv = it },
                    label = { Text("Linked Document Titles (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (indexedDocNames.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val current = docNamesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
                            docNamesCsv = (current + indexedDocNames).joinToString(", ")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Link Indexed Docs (${indexedDocNames.size})")
                    }
                }
                Text("Preferred Model", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableModels.take(6).forEach { m ->
                        FilterChip(selected = modelId == m.id, onClick = { modelId = m.id }, label = { Text(m.id) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val docs = docNamesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(title, desc, instructions, modelId, docs)
                },
                enabled = title.isNotBlank()
            ) { Text("Save Project") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MemoryEditorDialog(
    initial: UserMemory?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val categories = listOf("Preference", "Goal", "Expertise", "Constraint", "Project Context")
    var category by remember { mutableStateOf(initial?.category ?: categories.first()) }
    var content by remember { mutableStateOf(initial?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Personal Memory" else "Edit Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Fact or preference (e.g., 'I code in Kotlin & Python')") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(category, content) }, enabled = content.isNotBlank()) {
                Text("Save Memory")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

fun agentIconForKey(key: String): ImageVector = when (key) {
    "science" -> Icons.Rounded.Science
    "code" -> Icons.Rounded.Code
    "edit_note" -> Icons.Rounded.EditNote
    "school" -> Icons.Rounded.School
    "analytics" -> Icons.Rounded.Analytics
    "description" -> Icons.Rounded.Description
    "palette" -> Icons.Rounded.Palette
    "smart_toy" -> Icons.Rounded.SmartToy
    else -> Icons.Rounded.AutoAwesome
}
