package tech.medo.datasetgovernance.recordruntimedatasetapproval

import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import tech.medo.datasetgovernance.recordruntimedatasetapproval.RecordRuntimeDatasetApprovalCommand
import java.util.UUID
import java.time.LocalDateTime
import org.springframework.format.annotation.DateTimeFormat
import com.fasterxml.jackson.annotation.JsonFormat

@SpringBootTest(properties = [
    "spring.docker.compose.enabled=false",
    "spring.flyway.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:record-runtime-dataset-approval-integration-test;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "axon.axonserver.enabled=false",
    "axon.axonserver.event-store.enabled=false",
    "medol.axon.event-storage=inmemory"
])
class RecordRuntimeDatasetApprovalIntegrationTest(
    @Autowired private val commandGateway: CommandGateway
) {

    @Test
    fun Recordapprovalrevocation() {
        val command = RecordRuntimeDatasetApprovalCommand(
            reportId = UUID.nameUUIDFromBytes("report-1".toByteArray()),
            organizationId = java.util.UUID.randomUUID(),
            sourceOccurredAt = java.time.LocalDateTime.now(),
            sourceSequence = "1",
            datasetId = java.util.UUID.randomUUID(),
            approvalStatus = "ApprovalRevoked"
        )

        commandGateway.send(command).getResultMessage().join()
    }
}
