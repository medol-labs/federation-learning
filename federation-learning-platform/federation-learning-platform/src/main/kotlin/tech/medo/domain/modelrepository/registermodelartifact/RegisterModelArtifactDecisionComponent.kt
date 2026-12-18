package tech.medo.domain.modelrepository.registermodelartifact

import org.springframework.stereotype.Component
import tech.medo.modelrepository.events.ModelArtifactRegisteredEvent
import tech.medo.modelrepository.registermodelartifact.RegisterModelArtifactCommand
import tech.medo.modelrepository.registermodelartifact.RegisterModelArtifactDecision
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

fun interface UploadedModelMetadata {
    data class File(val size: Int, val sha256: String)
    fun read(id: java.util.UUID): File
}

@Component
class RegisterModelArtifactDecisionComponent(private val uploads: UploadedModelMetadata) : RegisterModelArtifactDecision {
    override fun decide(command: RegisterModelArtifactCommand): List<Any> {
        val modelFormat = tech.medo.domain.trainingorchestration.modelArtifactFormat(command.modelPlugin, command.modelFormat)
        val registryRef = command.modelName
        val artifactUri = if (command.sourceType.equals("BUILT_IN", ignoreCase = true)) {
            "builtin://runtime-engine/model/${command.modelName}:${command.modelVersion}"
        } else {
            command.fileId?.let { "file://$it" }
                ?: error("fileId is required when registering a non built-in model artifact.")
        }

        val file = if (artifactUri.startsWith("file://")) uploads.read(requireNotNull(command.fileId)) else null
        val digest = file?.sha256 ?: sha256Hex("${command.modelName}:${command.modelVersion}:$artifactUri")
        return listOf(
            ModelArtifactRegisteredEvent(
                modelId = command.modelId,
                modelName = command.modelName,
                modelPlugin = command.modelPlugin,
                modelVersion = command.modelVersion,
                modelDescription = command.modelDescription,
                sourceType = command.sourceType,
                modelArtifactUri = artifactUri,
                modelRegistryRef = registryRef,
                modelFormat = modelFormat,
                modelArtifactDigest = "sha256:$digest",
                modelSignatureUri = null,
                modelSizeBytes = file?.size,
            ),
        )
    }

    private fun sha256Hex(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
