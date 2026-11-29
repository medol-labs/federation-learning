package tech.medo.infrastructure.secondary.trainingorchestration.traininground.starttraininground

import java.util.UUID
import org.springframework.stereotype.Repository
import tech.jhipster.service.filter.Filter
import tech.jhipster.service.filter.IntegerFilter
import tech.jhipster.service.filter.StringFilter
import tech.medo.shared.application.access.ReadModelAccessPolicy
import tech.medo.shared.application.access.ReadModelAccessPolicyFilter
import tech.medo.trainingorchestration.domain.states.TrainingRoundStateEnum
import tech.medo.trainingorchestration.infrastructure.secondary.persistence.trainingroundprogressreadmodel.SpringDataTrainingRoundProgressReadModelRepository
import tech.medo.trainingorchestration.infrastructure.secondary.persistence.trainingroundprogressreadmodel.TrainingRoundProgressReadModelEntity
import tech.medo.trainingorchestration.infrastructure.secondary.persistence.trainingroundprogressreadmodel.TrainingRoundProgressReadModelQueryService
import tech.medo.trainingorchestration.trainingroundprogress.TrainingRoundProgressReadModelCriteria

@Repository
class TrainingRoundSlotLookup(
    private val rounds: SpringDataTrainingRoundProgressReadModelRepository,
    private val queryService: TrainingRoundProgressReadModelQueryService,
    private val accessPolicy: ReadModelAccessPolicyFilter,
) {
    fun hasStarted(trainingJobId: UUID, round: Int): Boolean {
        val criteria = TrainingRoundProgressReadModelCriteria().apply {
            this.trainingJobId = StringFilter().apply { equals = trainingJobId.toString() }
            roundNumber = IntegerFilter().apply { equals = round }
            state = Filter<TrainingRoundStateEnum>().apply {
                `in` = listOf(
                    TrainingRoundStateEnum.Running,
                    TrainingRoundStateEnum.EvaluatingGlobalModel,
                    TrainingRoundStateEnum.Completed,
                )
            }
        }
        return rounds.exists(queryService.createSpecification(criteria).and(
            accessPolicy.specification<TrainingRoundProgressReadModelEntity>(
                contextName = "TrainingOrchestration",
                readModelName = "TrainingRoundProgress",
                policy = ReadModelAccessPolicy(name = null),
            ),
        ))
    }
}
