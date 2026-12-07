package id.vern.antigravity.integrations

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectIntegrationsManagerTest {

    private val accountsById = mapOf(
        "v-acc" to CloudAccount("v-acc", CloudProvider.VERCEL, "Personal Vercel", "dev@v.test", "vercel_tok_1"),
        "s-acc" to CloudAccount("s-acc", CloudProvider.SUPABASE, "Personal Supabase", "org", "sbp_tok_1"),
        "c-acc" to CloudAccount("c-acc", CloudProvider.CLOUDFLARE, "Personal CF", "cf", "cf_tok_1")
    )

    @Test
    fun `bindings serialize and parse round-trip across all providers`() {
        val original = listOf(
            ProjectIntegrationBinding(
                projectPath = "/storage/emulated/0/Projects/app-a",
                github = GitHubProjectBinding("personal", "personal/app-a", "https://github.com/personal/app-a.git"),
                vercelBindings = listOf(VercelProjectBinding("v-acc", "team_1", "org_1", "prj_1", "app-a", injectEnv = true, syncMcp = true)),
                supabaseBindings = listOf(SupabaseProjectBinding("s-acc", "org_s", "ref_123", "app-a-db", "https://ref_123.supabase.co", "anon_abc", injectEnv = true, syncMcp = true)),
                cloudflareBindings = listOf(CloudflarePagesBinding("c-acc", "cf_acc_1", "Main CF", "app-a-pages", "app-a", injectEnv = true, syncMcp = false))
            ),
            ProjectIntegrationBinding(
                projectPath = "/storage/emulated/0/Projects/app-b",
                github = GitHubProjectBinding("personal", "personal/app-b", "https://github.com/personal/app-b.git")
            )
        )

        val json = ProjectIntegrationsManager.serializeBindingsJson(original)
        val parsed = ProjectIntegrationsManager.parseBindingsJson(json)

        assertEquals(2, parsed.size)
        assertEquals("personal", parsed[0].github?.accountLogin)
        assertEquals("personal/app-a", parsed[0].github?.repoFullName)
        assertEquals("prj_1", parsed[0].vercel?.projectId)
        assertEquals("ref_123", parsed[0].supabase?.projectRef)
        assertEquals("app-a-pages", parsed[0].cloudflare?.pagesProjectName)
        assertEquals("personal/app-b", parsed[1].github?.repoFullName)
        assertNull(parsed[1].vercel)
    }

    @Test
    fun `findBindingForPath isolates sibling projects and matches subdirectories`() {
        val bindings = listOf(
            ProjectIntegrationBinding(
                projectPath = "/projects/app-a",
                github = GitHubProjectBinding("acct-a", "acct-a/app-a")
            )
        )

        assertEquals("acct-a", ProjectIntegrationsManager.findBindingForPath(bindings, "/projects/app-a")?.github?.accountLogin)
        assertEquals("acct-a", ProjectIntegrationsManager.findBindingForPath(bindings, "/projects/app-a/packages/web")?.github?.accountLogin)
        assertNull(ProjectIntegrationsManager.findBindingForPath(bindings, "/projects/app-a-2"))
        assertNull(ProjectIntegrationsManager.findBindingForPath(bindings, "/projects/app-b"))
    }

    @Test
    fun `buildRuntimeEnvFromBinding injects only bound enabled providers`() {
        val binding = ProjectIntegrationBinding(
            projectPath = "/projects/app-a",
            vercelBindings = listOf(VercelProjectBinding("v-acc", "", "org_1", "prj_1", "app-a", injectEnv = true)),
            supabaseBindings = listOf(SupabaseProjectBinding("s-acc", "", "ref_123", "app-a-db", "https://ref_123.supabase.co", "anon_abc", injectEnv = false)),
            cloudflareBindings = listOf(CloudflarePagesBinding("c-acc", "cf_acc_1", "Main CF", "app-a-pages", "app-a", injectEnv = true))
        )

        val env = ProjectIntegrationsManager.buildRuntimeEnvFromBinding(binding, accountsById)
        assertEquals("vercel_tok_1", env["VERCEL_TOKEN"])
        assertEquals("prj_1", env["VERCEL_PROJECT_ID"])
        assertEquals("org_1", env["VERCEL_ORG_ID"])
        assertEquals("cf_tok_1", env["CLOUDFLARE_API_TOKEN"])
        assertEquals("cf_acc_1", env["CLOUDFLARE_ACCOUNT_ID"])
        assertEquals("app-a-pages", env["CF_PAGES_PROJECT_NAME"])
        assertTrue(!env.containsKey("SUPABASE_ACCESS_TOKEN"))
        assertTrue(!env.containsKey("VITE_SUPABASE_URL"))
        assertTrue(ProjectIntegrationsManager.buildRuntimeEnvFromBinding(null, accountsById).isEmpty())
    }

    @Test
    fun `buildManagedMcpServersFromBinding emits bearer headers only when syncMcp is enabled`() {
        val binding = ProjectIntegrationBinding(
            projectPath = "/projects/app-a",
            supabaseBindings = listOf(SupabaseProjectBinding("s-acc", "", "ref_123", "db", "https://ref_123.supabase.co", "", injectEnv = true, syncMcp = true)),
            vercelBindings = listOf(VercelProjectBinding("v-acc", "", "org_1", "prj_1", "app-a", injectEnv = true, syncMcp = false))
        )

        val servers = ProjectIntegrationsManager.buildManagedMcpServersFromBinding(binding, accountsById)
        val sb = servers[ProjectIntegrationsManager.MCP_KEY_SUPABASE]!!
        assertTrue(sb.isRemote)
        assertEquals("https://mcp.supabase.com/mcp?project_ref=ref_123", sb.url)
        assertEquals("Bearer sbp_tok_1", sb.headers["Authorization"])
        assertNull(servers[ProjectIntegrationsManager.MCP_KEY_VERCEL])
        assertNull(servers[ProjectIntegrationsManager.MCP_KEY_CLOUDFLARE])
    }

    @Test
    fun `multi-bindings round-trip and inject indexed env vars alongside active primary`() {
        val multiAccounts = accountsById + (
            "c-acc-2" to CloudAccount("c-acc-2", CloudProvider.CLOUDFLARE, "Second CF", "cf2", "cf_tok_2")
        )
        val original = ProjectIntegrationBinding(
            projectPath = "/projects/multi-saas",
            vercelBindings = listOf(
                VercelProjectBinding("v-acc", "", "org_1", "prj_1", "web", injectEnv = true),
                VercelProjectBinding("v-acc", "", "org_1", "prj_2", "admin", injectEnv = true)
            ),
            supabaseBindings = listOf(
                SupabaseProjectBinding("s-acc", "", "ref_1", "main-db", "https://ref_1.supabase.co", "anon_1", injectEnv = true),
                SupabaseProjectBinding("s-acc", "", "ref_2", "logs-db", "https://ref_2.supabase.co", "anon_2", injectEnv = true)
            ),
            cloudflareBindings = listOf(
                CloudflarePagesBinding("c-acc", "cf_acc_1", "Main CF", "travelhisab-pk-saas", "travelhisab-pk-saas.pages.dev", injectEnv = true),
                CloudflarePagesBinding("c-acc-2", "cf_acc_2", "Second CF", "travelhisab-admin", "travelhisab-admin", injectEnv = true)
            )
        )

        val json = ProjectIntegrationsManager.serializeBindingsJson(listOf(original))
        val parsed = ProjectIntegrationsManager.parseBindingsJson(json)
        assertEquals(1, parsed.size)
        assertEquals(2, parsed[0].vercelBindings.size)
        assertEquals(2, parsed[0].supabaseBindings.size)
        assertEquals(2, parsed[0].cloudflareBindings.size)
        assertEquals("travelhisab-pk-saas", parsed[0].cloudflare?.pagesProjectName)
        assertEquals("travelhisab-admin", parsed[0].cloudflareBindings[1].pagesProjectName)

        val env = ProjectIntegrationsManager.buildRuntimeEnvFromBinding(parsed[0], multiAccounts)
        assertEquals("cf_tok_1", env["CLOUDFLARE_API_TOKEN"])
        assertEquals("travelhisab-pk-saas", env["CF_PAGES_PROJECT_NAME"])
        assertEquals("travelhisab-pk-saas,travelhisab-admin", env["CF_PAGES_PROJECTS"])
        assertEquals("travelhisab-pk-saas", env["CF_PAGES_PROJECT_1_NAME"])
        assertEquals("cf_tok_1", env["CF_PAGES_PROJECT_1_TOKEN"])
        assertEquals("travelhisab-admin", env["CF_PAGES_PROJECT_2_NAME"])
        assertEquals("cf_tok_2", env["CF_PAGES_PROJECT_2_TOKEN"])
        assertEquals("web,admin", env["VERCEL_PROJECTS"])
        assertEquals("ref_1,ref_2", env["SUPABASE_PROJECTS"])
    }

    @Test
    fun `buildManagedMcpServersFromBinding emits distinct Cloudflare MCP entries for multiple tokens`() {
        val multiAccounts = accountsById + (
            "c-acc-2" to CloudAccount("c-acc-2", CloudProvider.CLOUDFLARE, "Second CF", "cf2", "cf_tok_2")
        )
        val binding = ProjectIntegrationBinding(
            projectPath = "/projects/multi-saas",
            cloudflareBindings = listOf(
                CloudflarePagesBinding("c-acc", "cf_acc_1", "Main CF", "site-a", "site-a", injectEnv = true, syncMcp = true),
                CloudflarePagesBinding("c-acc-2", "cf_acc_2", "Second CF", "site-b", "site-b", injectEnv = true, syncMcp = true)
            )
        )

        val servers = ProjectIntegrationsManager.buildManagedMcpServersFromBinding(binding, multiAccounts)
        assertEquals("Bearer cf_tok_1", servers[ProjectIntegrationsManager.MCP_KEY_CLOUDFLARE]?.headers?.get("Authorization"))
        assertEquals("Bearer cf_tok_2", servers["${ProjectIntegrationsManager.MCP_KEY_CLOUDFLARE}-2"]?.headers?.get("Authorization"))
        assertNull(servers["${ProjectIntegrationsManager.MCP_KEY_CLOUDFLARE}-3"])
    }

    @Test
    fun `describeAvailableEnvVarsFromKeys lists exported env names without token values`() {
        assertNull(ProjectIntegrationsManager.describeAvailableEnvVarsFromKeys(emptySet(), setOf("GIT_CONFIG_GLOBAL")))

        val hint = ProjectIntegrationsManager.describeAvailableEnvVarsFromKeys(
            runtimeEnvKeys = setOf("CLOUDFLARE_API_TOKEN", "CF_PAGES_PROJECT_1_TOKEN", "CF_PAGES_PROJECT_2_TOKEN"),
            gitEnvKeys = setOf("GIT_CONFIG_GLOBAL", "GITHUB_TOKEN", "GH_TOKEN")
        )!!
        assertTrue(hint.contains("GITHUB_TOKEN"))
        assertTrue(hint.contains("GH_TOKEN"))
        assertTrue(hint.contains("CLOUDFLARE_API_TOKEN"))
        assertTrue(hint.contains("CF_PAGES_PROJECT_2_TOKEN"))
        assertTrue(!hint.contains("GIT_CONFIG_GLOBAL"))
    }
}
