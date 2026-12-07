package id.vern.antigravity.integrations

import android.content.Context
import id.vern.antigravity.oauth.EncryptedStoreCrypto
import id.vern.antigravity.service.McpConfigService
import id.vern.antigravity.service.McpServerItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Manages strict per-project bindings for GitHub, Vercel, Supabase, and Cloudflare Pages.
 * Each project path stores independent bindings; unlinked projects receive no tokens or Git creds.
 */
object ProjectIntegrationsManager {
    private const val STORE_FILE_NAME = "project_integrations.json"
    private const val KEYSTORE_ALIAS = "antigravity_project_bindings_aes_v1"

    const val MCP_KEY_VERCEL = "vercel-project"
    const val MCP_KEY_SUPABASE = "supabase-project"
    const val MCP_KEY_CLOUDFLARE = "cloudflare-pages-project"

    private val lock = Any()

    private fun getStoreFile(context: Context): File {
        val dir = File(context.filesDir, ".gemini")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, STORE_FILE_NAME)
    }

    internal fun normalizePath(rawPath: String?): String {
        val trimmed = rawPath?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        return runCatching { File(trimmed).canonicalPath }
            .getOrElse { File(trimmed).absolutePath }
            .trimEnd('/')
            .ifEmpty { "/" }
    }

    internal fun findBindingForPath(
        bindings: List<ProjectIntegrationBinding>,
        workingDirPath: String?
    ): ProjectIntegrationBinding? {
        val normalizedTarget = normalizePath(workingDirPath)
        if (normalizedTarget.isEmpty()) return null
        val exact = bindings.firstOrNull { normalizePath(it.projectPath) == normalizedTarget }
        if (exact != null) return exact

        // Match nearest registered parent directory so sub-folder commands inherit their project binding.
        return bindings
            .map { it to normalizePath(it.projectPath) }
            .filter { (_, p) ->
                p.isNotEmpty() && (normalizedTarget.startsWith("$p/") || (p == "/" && normalizedTarget.startsWith("/")))
            }
            .maxByOrNull { (_, p) -> p.length }
            ?.first
    }

    internal fun parseBindingsJson(jsonText: String): List<ProjectIntegrationBinding> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) return emptyList()
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("projects") ?: return emptyList()
        val list = mutableListOf<ProjectIntegrationBinding>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val path = normalizePath(obj.optString("projectPath"))
            if (path.isEmpty()) continue

            val ghObj = obj.optJSONObject("github")
            val github = ghObj?.let {
                val login = it.optString("accountLogin").trim()
                if (login.isBlank()) null else GitHubProjectBinding(
                    accountLogin = login,
                    repoFullName = it.optString("repoFullName"),
                    repoCloneUrl = it.optString("repoCloneUrl")
                )
            }

            fun parseVercel(it: JSONObject): VercelProjectBinding? {
                val accId = it.optString("accountId").trim()
                val projId = it.optString("projectId").trim()
                return if (accId.isBlank() || projId.isBlank()) null else VercelProjectBinding(
                    accountId = accId,
                    teamId = it.optString("teamId"),
                    orgId = it.optString("orgId"),
                    projectId = projId,
                    projectName = it.optString("projectName").ifBlank { projId },
                    injectEnv = it.optBoolean("injectEnv", true),
                    syncMcp = it.optBoolean("syncMcp", false)
                )
            }

            fun parseSupabase(it: JSONObject): SupabaseProjectBinding? {
                val accId = it.optString("accountId").trim()
                val ref = it.optString("projectRef").trim()
                return if (accId.isBlank() || ref.isBlank()) null else SupabaseProjectBinding(
                    accountId = accId,
                    organizationId = it.optString("organizationId"),
                    projectRef = ref,
                    projectName = it.optString("projectName").ifBlank { ref },
                    apiUrl = it.optString("apiUrl").ifBlank { "https://$ref.supabase.co" },
                    anonKey = it.optString("anonKey"),
                    injectEnv = it.optBoolean("injectEnv", true),
                    syncMcp = it.optBoolean("syncMcp", true)
                )
            }

            fun parseCloudflare(it: JSONObject): CloudflarePagesBinding? {
                val accId = it.optString("accountId").trim()
                val cfAccId = it.optString("cfAccountId").trim()
                val pagesName = it.optString("pagesProjectName").trim()
                return if (accId.isBlank() || cfAccId.isBlank() || pagesName.isBlank()) null else CloudflarePagesBinding(
                    accountId = accId,
                    cfAccountId = cfAccId,
                    cfAccountName = it.optString("cfAccountName"),
                    pagesProjectName = pagesName,
                    subdomain = it.optString("subdomain"),
                    injectEnv = it.optBoolean("injectEnv", true),
                    syncMcp = it.optBoolean("syncMcp", false)
                )
            }

            val vercelList = buildList {
                val arrV = obj.optJSONArray("vercelBindings")
                if (arrV != null) {
                    for (j in 0 until arrV.length()) {
                        arrV.optJSONObject(j)?.let(::parseVercel)?.let(::add)
                    }
                }
                obj.optJSONObject("vercel")?.let(::parseVercel)?.let { single ->
                    if (none { it.projectId == single.projectId }) add(0, single)
                }
            }.distinctBy { it.projectId }

            val supabaseList = buildList {
                val arrS = obj.optJSONArray("supabaseBindings")
                if (arrS != null) {
                    for (j in 0 until arrS.length()) {
                        arrS.optJSONObject(j)?.let(::parseSupabase)?.let(::add)
                    }
                }
                obj.optJSONObject("supabase")?.let(::parseSupabase)?.let { single ->
                    if (none { it.projectRef == single.projectRef }) add(0, single)
                }
            }.distinctBy { it.projectRef }

            val cloudflareList = buildList {
                val arrC = obj.optJSONArray("cloudflareBindings")
                if (arrC != null) {
                    for (j in 0 until arrC.length()) {
                        arrC.optJSONObject(j)?.let(::parseCloudflare)?.let(::add)
                    }
                }
                obj.optJSONObject("cloudflare")?.let(::parseCloudflare)?.let { single ->
                    if (none { it.cfAccountId == single.cfAccountId && it.pagesProjectName == single.pagesProjectName }) add(0, single)
                }
            }.distinctBy { "${it.cfAccountId}:${it.pagesProjectName}" }

            val binding = ProjectIntegrationBinding(
                projectPath = path,
                github = github,
                vercelBindings = vercelList,
                supabaseBindings = supabaseList,
                cloudflareBindings = cloudflareList
            )
            if (binding.linkedCount > 0) {
                list.add(binding)
            }
        }
        return list
    }

    internal fun serializeBindingsJson(bindings: List<ProjectIntegrationBinding>): String {
        val arr = JSONArray()
        bindings.filter { it.linkedCount > 0 }.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("projectPath", normalizePath(b.projectPath))
                    b.github?.let { gh ->
                        put("github", JSONObject().apply {
                            put("accountLogin", gh.accountLogin)
                            put("repoFullName", gh.repoFullName)
                            put("repoCloneUrl", gh.repoCloneUrl)
                        })
                    }
                    fun vercelToJson(v: VercelProjectBinding) = JSONObject().apply {
                        put("accountId", v.accountId)
                        put("teamId", v.teamId)
                        put("orgId", v.orgId)
                        put("projectId", v.projectId)
                        put("projectName", v.projectName)
                        put("injectEnv", v.injectEnv)
                        put("syncMcp", v.syncMcp)
                    }
                    fun supabaseToJson(s: SupabaseProjectBinding) = JSONObject().apply {
                        put("accountId", s.accountId)
                        put("organizationId", s.organizationId)
                        put("projectRef", s.projectRef)
                        put("projectName", s.projectName)
                        put("apiUrl", s.apiUrl)
                        put("anonKey", s.anonKey)
                        put("injectEnv", s.injectEnv)
                        put("syncMcp", s.syncMcp)
                    }
                    fun cloudflareToJson(cf: CloudflarePagesBinding) = JSONObject().apply {
                        put("accountId", cf.accountId)
                        put("cfAccountId", cf.cfAccountId)
                        put("cfAccountName", cf.cfAccountName)
                        put("pagesProjectName", cf.pagesProjectName)
                        put("subdomain", cf.subdomain)
                        put("injectEnv", cf.injectEnv)
                        put("syncMcp", cf.syncMcp)
                    }
                    b.vercel?.let { put("vercel", vercelToJson(it)) }
                    if (b.vercelBindings.isNotEmpty()) {
                        put("vercelBindings", JSONArray().apply { b.vercelBindings.forEach { put(vercelToJson(it)) } })
                    }
                    b.supabase?.let { put("supabase", supabaseToJson(it)) }
                    if (b.supabaseBindings.isNotEmpty()) {
                        put("supabaseBindings", JSONArray().apply { b.supabaseBindings.forEach { put(supabaseToJson(it)) } })
                    }
                    b.cloudflare?.let { put("cloudflare", cloudflareToJson(it)) }
                    if (b.cloudflareBindings.isNotEmpty()) {
                        put("cloudflareBindings", JSONArray().apply { b.cloudflareBindings.forEach { put(cloudflareToJson(it)) } })
                    }
                }
            )
        }
        return JSONObject().apply { put("projects", arr) }.toString()
    }

    private fun readAllInternal(context: Context): List<ProjectIntegrationBinding> {
        val file = getStoreFile(context)
        if (!file.isFile || file.length() == 0L) return emptyList()
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
        val plain = EncryptedStoreCrypto.decryptPayload(KEYSTORE_ALIAS, raw) ?: return emptyList()
        val parsed = parseBindingsJson(plain)
        if (!EncryptedStoreCrypto.isEncrypted(raw) && parsed.isNotEmpty()) {
            writeAllInternal(context, parsed)
        }
        return parsed
    }

    private fun writeAllInternal(context: Context, bindings: List<ProjectIntegrationBinding>) {
        val file = getStoreFile(context)
        val nonEmpty = bindings.filter { it.linkedCount > 0 }
        if (nonEmpty.isEmpty()) {
            if (file.exists()) file.delete()
            return
        }
        file.parentFile?.mkdirs()
        val json = serializeBindingsJson(nonEmpty)
        file.writeText(EncryptedStoreCrypto.encryptPayload(KEYSTORE_ALIAS, json), Charsets.UTF_8)
        EncryptedStoreCrypto.applyOwnerOnlyPermissions(file)
    }

    fun getAllBindings(context: Context): List<ProjectIntegrationBinding> = synchronized(lock) {
        readAllInternal(context)
    }

    fun getBindingForProject(context: Context, projectPath: String?): ProjectIntegrationBinding? = synchronized(lock) {
        findBindingForPath(readAllInternal(context), projectPath)
    }

    fun getExactBinding(context: Context, projectPath: String?): ProjectIntegrationBinding {
        val norm = normalizePath(projectPath)
        if (norm.isEmpty()) return ProjectIntegrationBinding(projectPath = "")
        return synchronized(lock) {
            readAllInternal(context).firstOrNull { normalizePath(it.projectPath) == norm }
                ?: ProjectIntegrationBinding(projectPath = norm)
        }
    }

    private fun updateProjectBinding(
        context: Context,
        projectPath: String,
        transform: (ProjectIntegrationBinding) -> ProjectIntegrationBinding
    ): ProjectIntegrationBinding? {
        val norm = normalizePath(projectPath)
        if (norm.isEmpty()) return null
        return synchronized(lock) {
            val all = readAllInternal(context).toMutableList()
            val idx = all.indexOfFirst { normalizePath(it.projectPath) == norm }
            val current = if (idx >= 0) all[idx] else ProjectIntegrationBinding(projectPath = norm)
            val updated = transform(current).copy(projectPath = norm)
            if (idx >= 0) {
                if (updated.linkedCount > 0) all[idx] = updated else all.removeAt(idx)
            } else if (updated.linkedCount > 0) {
                all.add(updated)
            }
            writeAllInternal(context, all)
            updated
        }
    }

    fun bindGitHub(
        context: Context,
        projectPath: String,
        accountLogin: String,
        repoFullName: String = "",
        repoCloneUrl: String = ""
    ) {
        updateProjectBinding(context, projectPath) {
            it.copy(
                github = GitHubProjectBinding(
                    accountLogin = accountLogin.trim(),
                    repoFullName = repoFullName.trim(),
                    repoCloneUrl = repoCloneUrl.trim()
                )
            )
        }
    }

    fun unbindGitHub(context: Context, projectPath: String) {
        updateProjectBinding(context, projectPath) { it.copy(github = null) }
    }

    private fun <T> upsertBindingItem(list: List<T>, item: T, keyOf: (T) -> String): List<T> {
        val key = keyOf(item)
        val idx = list.indexOfFirst { keyOf(it) == key }
        return if (idx >= 0) list.toMutableList().apply { set(idx, item) } else list + item
    }

    private fun <T> promoteBindingItem(list: List<T>, key: String, keyOf: (T) -> String): List<T> {
        val target = list.firstOrNull { keyOf(it) == key } ?: return list
        return listOf(target) + list.filterNot { keyOf(it) == key }
    }

    fun bindVercel(context: Context, projectPath: String, binding: VercelProjectBinding) {
        updateProjectBinding(context, projectPath) {
            it.copy(vercelBindings = upsertBindingItem(it.vercelBindings, binding) { b -> b.projectId })
        }
    }

    fun setActiveVercel(context: Context, projectPath: String, projectId: String) {
        updateProjectBinding(context, projectPath) {
            it.copy(vercelBindings = promoteBindingItem(it.vercelBindings, projectId) { b -> b.projectId })
        }
    }

    fun updateVercelToggles(context: Context, projectPath: String, injectEnv: Boolean, syncMcp: Boolean) {
        updateProjectBinding(context, projectPath) {
            it.copy(vercelBindings = it.vercelBindings.map { b -> b.copy(injectEnv = injectEnv, syncMcp = syncMcp) })
        }
    }

    fun unbindVercel(context: Context, projectPath: String, projectId: String? = null) {
        updateProjectBinding(context, projectPath) {
            val remaining = if (projectId.isNullOrBlank()) emptyList() else it.vercelBindings.filterNot { b -> b.projectId == projectId }
            it.copy(vercelBindings = remaining)
        }
    }

    fun bindSupabase(context: Context, projectPath: String, binding: SupabaseProjectBinding) {
        updateProjectBinding(context, projectPath) {
            it.copy(supabaseBindings = upsertBindingItem(it.supabaseBindings, binding) { b -> b.projectRef })
        }
    }

    fun setActiveSupabase(context: Context, projectPath: String, projectRef: String) {
        updateProjectBinding(context, projectPath) {
            it.copy(supabaseBindings = promoteBindingItem(it.supabaseBindings, projectRef) { b -> b.projectRef })
        }
    }

    fun updateSupabaseToggles(context: Context, projectPath: String, injectEnv: Boolean, syncMcp: Boolean) {
        updateProjectBinding(context, projectPath) {
            it.copy(supabaseBindings = it.supabaseBindings.map { b -> b.copy(injectEnv = injectEnv, syncMcp = syncMcp) })
        }
    }

    fun unbindSupabase(context: Context, projectPath: String, projectRef: String? = null) {
        updateProjectBinding(context, projectPath) {
            val remaining = if (projectRef.isNullOrBlank()) emptyList() else it.supabaseBindings.filterNot { b -> b.projectRef == projectRef }
            it.copy(supabaseBindings = remaining)
        }
    }

    fun bindCloudflare(context: Context, projectPath: String, binding: CloudflarePagesBinding) {
        updateProjectBinding(context, projectPath) {
            it.copy(cloudflareBindings = upsertBindingItem(it.cloudflareBindings, binding) { b -> "${b.cfAccountId}:${b.pagesProjectName}" })
        }
    }

    fun setActiveCloudflare(context: Context, projectPath: String, cfAccountId: String, pagesProjectName: String) {
        val targetKey = "$cfAccountId:$pagesProjectName"
        updateProjectBinding(context, projectPath) {
            it.copy(cloudflareBindings = promoteBindingItem(it.cloudflareBindings, targetKey) { b -> "${b.cfAccountId}:${b.pagesProjectName}" })
        }
    }

    fun updateCloudflareToggles(context: Context, projectPath: String, injectEnv: Boolean, syncMcp: Boolean) {
        updateProjectBinding(context, projectPath) {
            it.copy(cloudflareBindings = it.cloudflareBindings.map { b -> b.copy(injectEnv = injectEnv, syncMcp = syncMcp) })
        }
    }

    fun unbindCloudflare(context: Context, projectPath: String, cfAccountId: String? = null, pagesProjectName: String? = null) {
        updateProjectBinding(context, projectPath) {
            val remaining = if (pagesProjectName.isNullOrBlank()) {
                emptyList()
            } else {
                it.cloudflareBindings.filterNot { b ->
                    b.pagesProjectName == pagesProjectName && (cfAccountId.isNullOrBlank() || b.cfAccountId == cfAccountId)
                }
            }
            it.copy(cloudflareBindings = remaining)
        }
    }

    fun removeProjectBindings(context: Context, projectPath: String) {
        val norm = normalizePath(projectPath)
        if (norm.isEmpty()) return
        synchronized(lock) {
            val remaining = readAllInternal(context).filterNot { normalizePath(it.projectPath) == norm }
            writeAllInternal(context, remaining)
        }
    }

    /**
     * When a cloud account is removed from the vault, clean up any project bindings referencing it.
     */
    fun removeBindingsForCloudAccount(context: Context, accountId: String) {
        synchronized(lock) {
            val updated = readAllInternal(context).mapNotNull { b ->
                val cleaned = b.copy(
                    vercelBindings = b.vercelBindings.filterNot { it.accountId == accountId },
                    supabaseBindings = b.supabaseBindings.filterNot { it.accountId == accountId },
                    cloudflareBindings = b.cloudflareBindings.filterNot { it.accountId == accountId }
                )
                cleaned.takeIf { it.linkedCount > 0 }
            }
            writeAllInternal(context, updated)
        }
    }

    /**
     * When a GitHub account is removed from the vault, clean up project bindings referencing it.
     */
    fun removeBindingsForGitHubLogin(context: Context, login: String) {
        synchronized(lock) {
            val updated = readAllInternal(context).mapNotNull { b ->
                val cleaned = b.copy(
                    github = b.github?.takeUnless { it.accountLogin.equals(login, ignoreCase = true) }
                )
                cleaned.takeIf { it.linkedCount > 0 }
            }
            writeAllInternal(context, updated)
        }
    }

    internal fun buildRuntimeEnvFromBinding(
        binding: ProjectIntegrationBinding?,
        accountsById: Map<String, CloudAccount>
    ): Map<String, String> {
        if (binding == null) return emptyMap()
        val env = LinkedHashMap<String, String>()

        val enabledVercel = binding.vercelBindings.filter { it.injectEnv }
        enabledVercel.firstOrNull()?.let { v ->
            val acc = accountsById[v.accountId]
            if (acc != null && acc.provider == CloudProvider.VERCEL && acc.token.isNotBlank()) {
                env["VERCEL_TOKEN"] = acc.token
                env["VERCEL_PROJECT_ID"] = v.projectId
                val effectiveOrg = v.orgId.ifBlank { v.teamId }
                if (effectiveOrg.isNotBlank()) {
                    env["VERCEL_ORG_ID"] = effectiveOrg
                }
            }
        }
        val validVercel = enabledVercel.filter {
            val acc = accountsById[it.accountId]
            acc != null && acc.provider == CloudProvider.VERCEL && acc.token.isNotBlank()
        }
        if (validVercel.size > 1) {
            env["VERCEL_PROJECTS"] = validVercel.joinToString(",") { it.projectName }
            validVercel.forEachIndexed { index, v ->
                val n = index + 1
                val acc = accountsById[v.accountId]!!
                env["VERCEL_PROJECT_${n}_ID"] = v.projectId
                env["VERCEL_PROJECT_${n}_NAME"] = v.projectName
                env["VERCEL_PROJECT_${n}_TOKEN"] = acc.token
                val effectiveOrg = v.orgId.ifBlank { v.teamId }
                if (effectiveOrg.isNotBlank()) env["VERCEL_PROJECT_${n}_ORG_ID"] = effectiveOrg
            }
        }

        val enabledSupabase = binding.supabaseBindings.filter { it.injectEnv }
        enabledSupabase.firstOrNull()?.let { s ->
            val acc = accountsById[s.accountId]
            if (acc != null && acc.provider == CloudProvider.SUPABASE && acc.token.isNotBlank()) {
                env["SUPABASE_ACCESS_TOKEN"] = acc.token
                env["SUPABASE_PROJECT_REF"] = s.projectRef
                if (s.apiUrl.isNotBlank()) {
                    env["SUPABASE_URL"] = s.apiUrl
                    env["VITE_SUPABASE_URL"] = s.apiUrl
                }
                if (s.anonKey.isNotBlank()) {
                    env["SUPABASE_ANON_KEY"] = s.anonKey
                    env["VITE_SUPABASE_ANON_KEY"] = s.anonKey
                }
            }
        }
        val validSupabase = enabledSupabase.filter {
            val acc = accountsById[it.accountId]
            acc != null && acc.provider == CloudProvider.SUPABASE && acc.token.isNotBlank()
        }
        if (validSupabase.size > 1) {
            env["SUPABASE_PROJECTS"] = validSupabase.joinToString(",") { it.projectRef }
            validSupabase.forEachIndexed { index, s ->
                val n = index + 1
                val acc = accountsById[s.accountId]!!
                env["SUPABASE_PROJECT_${n}_REF"] = s.projectRef
                env["SUPABASE_PROJECT_${n}_NAME"] = s.projectName
                env["SUPABASE_PROJECT_${n}_TOKEN"] = acc.token
                if (s.apiUrl.isNotBlank()) env["SUPABASE_PROJECT_${n}_URL"] = s.apiUrl
                if (s.anonKey.isNotBlank()) env["SUPABASE_PROJECT_${n}_ANON_KEY"] = s.anonKey
            }
        }

        val enabledCloudflare = binding.cloudflareBindings.filter { it.injectEnv }
        enabledCloudflare.firstOrNull()?.let { cf ->
            val acc = accountsById[cf.accountId]
            if (acc != null && acc.provider == CloudProvider.CLOUDFLARE && acc.token.isNotBlank()) {
                env["CLOUDFLARE_API_TOKEN"] = acc.token
                env["CLOUDFLARE_ACCOUNT_ID"] = cf.cfAccountId
                env["CF_PAGES_PROJECT_NAME"] = cf.pagesProjectName
            }
        }
        val validCloudflare = enabledCloudflare.filter {
            val acc = accountsById[it.accountId]
            acc != null && acc.provider == CloudProvider.CLOUDFLARE && acc.token.isNotBlank()
        }
        if (validCloudflare.size > 1) {
            env["CF_PAGES_PROJECTS"] = validCloudflare.joinToString(",") { it.pagesProjectName }
            validCloudflare.forEachIndexed { index, cf ->
                val n = index + 1
                val acc = accountsById[cf.accountId]!!
                env["CF_PAGES_PROJECT_${n}_NAME"] = cf.pagesProjectName
                env["CF_PAGES_PROJECT_${n}_ACCOUNT_ID"] = cf.cfAccountId
                env["CF_PAGES_PROJECT_${n}_TOKEN"] = acc.token
            }
        }

        return env
    }

    fun buildRuntimeEnv(context: Context, workingDir: File?): Map<String, String> {
        val dirPath = workingDir?.absolutePath ?: return emptyMap()
        val binding = getBindingForProject(context, dirPath) ?: return emptyMap()
        val accountsById = CloudAccountVault.getAccounts(context).associateBy { it.id }
        return buildRuntimeEnvFromBinding(binding, accountsById)
    }

    /**
     * Returns a non-secret prompt note listing ONLY the integration environment variable names
     * exported to the workspace shell (never secret values), or null when none are active.
     */
    internal fun describeAvailableEnvVarsFromKeys(
        runtimeEnvKeys: Set<String>,
        gitEnvKeys: Set<String>
    ): String? {
        val keys = linkedSetOf<String>()
        if ("GITHUB_TOKEN" in gitEnvKeys) keys.add("GITHUB_TOKEN")
        if ("GH_TOKEN" in gitEnvKeys) keys.add("GH_TOKEN")
        keys.addAll(runtimeEnvKeys)
        if (keys.isEmpty()) return null
        return "<project_integrations_env>Connected project credentials are already exported in shell environment variables (do not look for local token files or ask the user to paste tokens): ${keys.joinToString(", ")}</project_integrations_env>"
    }

    fun describeAvailableEnvVars(context: Context, workingDir: File?): String? {
        val dirPath = workingDir?.absolutePath ?: return null
        val gitEnv = id.vern.antigravity.oauth.GitHubAuthManager.buildGitEnvForProject(context, File(dirPath))
        val runtimeEnv = buildRuntimeEnv(context, File(dirPath))
        return describeAvailableEnvVarsFromKeys(runtimeEnv.keys, gitEnv.keys)
    }

    internal fun buildManagedMcpServersFromBinding(
        binding: ProjectIntegrationBinding?,
        accountsById: Map<String, CloudAccount>
    ): Map<String, McpServerItem?> {
        val updates = LinkedHashMap<String, McpServerItem?>()

        val sb = binding?.supabase?.takeIf { it.syncMcp }
        val sbAcc = sb?.let { accountsById[it.accountId] }?.takeIf { it.provider == CloudProvider.SUPABASE }
        updates[MCP_KEY_SUPABASE] = if (sb != null && sbAcc != null) {
            McpServerItem(
                name = MCP_KEY_SUPABASE,
                url = "https://mcp.supabase.com/mcp?project_ref=${sb.projectRef}",
                headers = mapOf("Authorization" to "Bearer ${sbAcc.token}"),
                source = "Project",
                isRemote = true,
                isEnabled = true
            )
        } else {
            null
        }

        val vb = binding?.vercel?.takeIf { it.syncMcp }
        val vbAcc = vb?.let { accountsById[it.accountId] }?.takeIf { it.provider == CloudProvider.VERCEL }
        updates[MCP_KEY_VERCEL] = if (vb != null && vbAcc != null) {
            McpServerItem(
                name = MCP_KEY_VERCEL,
                url = "https://mcp.vercel.com",
                headers = mapOf("Authorization" to "Bearer ${vbAcc.token}"),
                source = "Project",
                isRemote = true,
                isEnabled = true
            )
        } else {
            null
        }

        val enabledCfAccounts = binding?.cloudflareBindings
            .orEmpty()
            .filter { it.syncMcp }
            .distinctBy { it.accountId }
            .mapNotNull { cf ->
                val acc = accountsById[cf.accountId]?.takeIf { it.provider == CloudProvider.CLOUDFLARE && it.token.isNotBlank() }
                if (acc != null) cf to acc else null
            }

        updates[MCP_KEY_CLOUDFLARE] = enabledCfAccounts.firstOrNull()?.let { (_, cfAcc) ->
            McpServerItem(
                name = MCP_KEY_CLOUDFLARE,
                url = "https://bindings.mcp.cloudflare.com/mcp",
                headers = mapOf("Authorization" to "Bearer ${cfAcc.token}"),
                source = "Project",
                isRemote = true,
                isEnabled = true
            )
        }

        for (slot in 2..5) {
            val key = "$MCP_KEY_CLOUDFLARE-$slot"
            val entry = enabledCfAccounts.getOrNull(slot - 1)
            updates[key] = entry?.let { (_, cfAcc) ->
                McpServerItem(
                    name = key,
                    url = "https://bindings.mcp.cloudflare.com/mcp",
                    headers = mapOf("Authorization" to "Bearer ${cfAcc.token}"),
                    source = "Project",
                    isRemote = true,
                    isEnabled = true
                )
            }
        }

        return updates
    }

    suspend fun syncActiveWorkspaceMcp(context: Context, workspacePath: String?) {
        val binding = getBindingForProject(context, workspacePath)
        val accountsById = CloudAccountVault.getAccounts(context).associateBy { it.id }
        val managed = buildManagedMcpServersFromBinding(binding, accountsById)
        McpConfigService.upsertManagedServers(context, managed)
    }
}
