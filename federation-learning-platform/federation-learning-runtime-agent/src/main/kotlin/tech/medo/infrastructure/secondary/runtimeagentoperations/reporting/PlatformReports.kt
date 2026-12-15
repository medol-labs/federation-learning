package tech.medo.infrastructure.secondary.runtimeagentoperations.reporting

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import java.util.UUID
import org.axonframework.messaging.eventhandling.EventMessage
import org.slf4j.LoggerFactory
import org.springframework.cloud.openfeign.FeignClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import tech.medo.shared.application.outbox.MedolOutboxAppender
import tech.medo.shared.application.outbox.MedolOutboxQueue
import tech.medo.shared.security.MedolFeignSecurityConfiguration

private const val CHANNEL = "participant.status"
private const val APPROVAL = "RuntimeDatasetApproval"
private const val EXECUTION = "ParticipantExecutionStatus"

@FeignClient(
    name = "participantStatusReporting",
    url = "\${runtime-agent.local-model-update-submission.platform-url:http://localhost:8080}",
    configuration = [MedolFeignSecurityConfiguration::class],
)
interface PlatformReportClient {
    @PostMapping("/runtimedatasetapprovalreport/recordruntimedatasetapproval")
    fun approval(@RequestBody report: ObjectNode)

    @PostMapping("/participantexecutionstatusreport/recordparticipantexecutionstatus")
    fun execution(@RequestBody report: ObjectNode)
}

@Component
class PlatformReports(private val outbox: MedolOutboxAppender) {
    fun approval(message: EventMessage, organization: UUID, dataset: UUID, status: String) {
        outbox.append(
            CHANNEL, "RuntimeAgentOperations", APPROVAL, dataset.toString(), status,
            mapOf("organizationId" to organization, "datasetId" to dataset, "approvalStatus" to status), message,
        )
    }

    fun execution(
        message: EventMessage, organization: UUID, job: UUID, round: UUID, number: Int,
        runtime: UUID, plan: UUID, execution: UUID, status: String, engineJob: String?, reason: String?,
    ) {
        outbox.append(
            CHANNEL, "RuntimeAgentOperations", EXECUTION, execution.toString(), status,
            mapOf(
                "organizationId" to organization, "trainingJobId" to job, "roundId" to round,
                "roundNumber" to number, "runtimeId" to runtime, "executionPlanId" to plan,
                "roundExecutionId" to execution, "executionStatus" to status,
                "runtimeEngineJobId" to engineJob, "failureReason" to reason,
            ), message,
        )
    }
}

@Component
class PlatformReportDelivery(
    private val queue: MedolOutboxQueue,
    private val mapper: ObjectMapper,
    private val client: PlatformReportClient,
) {
    private val worker = UUID.randomUUID().toString()
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(fixedDelayString = "\${runtime-agent.reporting.delay-ms:2000}")
    fun deliver() {
        for (item in queue.claimAvailable(CHANNEL, worker, 20)) {
            val sequence = checkNotNull(item.sequence)
            try {
                val report = mapper.readTree(item.payloadJson) as ObjectNode
                report.put("reportId", UUID.nameUUIDFromBytes(item.eventId.toByteArray()).toString())
                report.put("sourceOccurredAt", checkNotNull(item.occurredAt).toString())
                report.put("sourceSequence", sequence.toString())
                when (item.sourceName) {
                    APPROVAL -> client.approval(report)
                    EXECUTION -> client.execution(report)
                    else -> error("Unknown report ${item.sourceName}")
                }
                queue.markProcessed(sequence)
            } catch (e: Exception) {
                log.warn("Platform report failed sequence={} kind={} error={}", sequence, item.sourceName, e.message)
                queue.markFailed(sequence, e.message, maxRetries = Int.MAX_VALUE)
            }
        }
    }
}
