package tech.medo.infrastructure.secondary.runtimeagentoperations.roundexecution.startroundexecution

import tech.medo.runtimeagentoperations.startroundexecution.StartRoundExecutionInput

internal fun StartRoundExecutionInput.ciphertextOutput(root: String): Map<String,String> =
    if (secureAggregationRequired) mapOf("encryptedUpdate" to "$root/encrypted_update.json") else emptyMap()

internal fun StartRoundExecutionInput.protectionParameters(): Map<String,Any> =
    if (!secureAggregationRequired) mapOf("encryptMethod" to "plain", "loggerLevel" to "INFO")
    else {
        require(encryptionScheme == "PAILLIER")
        mapOf("encryptMethod" to "paillier", "sessionId" to requireNotNull(secureAggregationSessionId),
            "roundId" to roundId, "runtimeId" to runtimeId, "scale" to requireNotNull(encryptedParameterScale),
            "fingerprint" to requireNotNull(publicKeyVersion), "loggerLevel" to "INFO")
    }
