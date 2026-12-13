package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import io.fabric8.kubernetes.client.KubernetesClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock

class KubernetesRuntimeEngineManagerTest {
    @Test
    fun `engine keeps artifact URLs from the execution plan instead of rewriting gateway paths`() {
        val client = mock(KubernetesClient::class.java)
        val properties = LocalRuntimeEngineProperties(kubernetesNamespace = "participant")
        val manager = KubernetesRuntimeEngineManager(properties, client, "test-token")
        val container = manager.engineContainer("example.test/engine:sklearn")
        assertEquals("example.test/engine:sklearn", container.image)
        val environment = container.env.associate { it.name to it.value }
        assertEquals("test-token", environment["MEDOL_SECURITY_INTERNAL_TOKEN"])
        assertFalse(environment.containsKey("RUNTIME_ENGINE_FILE_ACCESS_BASE_URL"))
        assertFalse(environment.containsKey("SSL_CERT_FILE"))
    }

    @Test
    fun `engine mounts configured CA bundle for HTTPS artifact downloads`() {
        val manager = KubernetesRuntimeEngineManager(
            LocalRuntimeEngineProperties(kubernetesCaSecret = "service-ca"), mock(KubernetesClient::class.java)
        )
        val container = manager.engineContainer("zot.example.com/fl/engine:sklearn")
        val environment = container.env.associate { it.name to it.value }
        assertEquals("/etc/runtime-ca/ca-bundle.pem", environment["SSL_CERT_FILE"])
        assertEquals("/etc/runtime-ca/ca-bundle.pem", environment["REQUESTS_CA_BUNDLE"])
        val mount = container.volumeMounts.single { it.name == "runtime-ca" }
        assertEquals("/etc/runtime-ca", mount.mountPath)
        assertEquals(true, mount.readOnly)
    }
}
