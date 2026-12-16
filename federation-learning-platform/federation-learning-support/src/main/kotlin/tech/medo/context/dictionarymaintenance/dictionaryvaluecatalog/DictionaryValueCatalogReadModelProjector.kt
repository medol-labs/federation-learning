package tech.medo.dictionarymaintenance.dictionaryvaluecatalog

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata

import tech.medo.shared.application.outbox.MedolOutboxAppender

import tech.medo.dictionarymaintenance.events.DictionaryValueAddedEvent
import tech.medo.dictionarymaintenance.events.DictionaryValueDisabledEvent
import tech.medo.dictionarymaintenance.events.DictionaryValueEnabledEvent
import tech.medo.dictionarymaintenance.domain.states.DictionaryValueStateEnum
import java.time.LocalDateTime
import java.time.ZoneOffset


interface DictionaryValueCatalogReadModelProjectionUpdater {
    fun update(
        event: DictionaryValueAddedEvent,
        message: EventMessage
    )

    fun update(
        event: DictionaryValueDisabledEvent,
        message: EventMessage
    )

    fun update(
        event: DictionaryValueEnabledEvent,
        message: EventMessage
    )
}

open class DefaultDictionaryValueCatalogReadModelProjectionUpdater(
    private val repository: DictionaryValueCatalogReadModelRepository,
    private val outbox: MedolOutboxAppender
) : DictionaryValueCatalogReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: DictionaryValueAddedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dictionaryValueId) ?: DictionaryValueCatalogReadModelProjection().apply {
                this.dictionaryValueId = event.dictionaryValueId
        }
            entity.dictionaryValueId = event.dictionaryValueId
            entity.dictionaryId = event.dictionaryId
            entity.dictionaryCode = event.dictionaryCode.value
            entity.valueCode = event.valueCode.value
            entity.defaultDisplayName = event.defaultDisplayName
            event.displayOrder?.let { entity.displayOrder = it.value }
            event.description?.let { entity.description = it }
            entity.active = event.active
            entity.state = DictionaryValueStateEnum.Active
            entity.addedAt = eventTime(message)
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

        outbox.appendReadModel(
            sourceContext = "DictionaryMaintenance",
            sourceReadModel = "DictionaryValueCatalog",
            readModelKey = event.dictionaryValueId.toString(),
            operation = "UPSERT",
            payload = entity.toReadModel(),
            message = message
        )
    }

    @Transactional
    open override fun update(
        event: DictionaryValueDisabledEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dictionaryValueId) ?: DictionaryValueCatalogReadModelProjection().apply {
                this.dictionaryValueId = event.dictionaryValueId
        }
            entity.dictionaryValueId = event.dictionaryValueId
            entity.disabledReason = event.disabledReason
            entity.state = DictionaryValueStateEnum.Disabled
            entity.updatedAt = eventTime(message)
            entity.disabledAt = eventTime(message)
            entity.active = false
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

        outbox.appendReadModel(
            sourceContext = "DictionaryMaintenance",
            sourceReadModel = "DictionaryValueCatalog",
            readModelKey = event.dictionaryValueId.toString(),
            operation = "UPSERT",
            payload = entity.toReadModel(),
            message = message
        )
    }

    @Transactional
    open override fun update(
        event: DictionaryValueEnabledEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.dictionaryValueId) ?: DictionaryValueCatalogReadModelProjection().apply {
                this.dictionaryValueId = event.dictionaryValueId
        }
            entity.dictionaryValueId = event.dictionaryValueId
            entity.state = DictionaryValueStateEnum.Active
            entity.updatedAt = eventTime(message)
            entity.enabledAt = eventTime(message)
            entity.active = true
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

        outbox.appendReadModel(
            sourceContext = "DictionaryMaintenance",
            sourceReadModel = "DictionaryValueCatalog",
            readModelKey = event.dictionaryValueId.toString(),
            operation = "UPSERT",
            payload = entity.toReadModel(),
            message = message
        )
    }

    private fun eventTime(message: EventMessage): LocalDateTime =
        LocalDateTime.ofInstant(message.timestamp(), ZoneOffset.UTC)

}

@Configuration(proxyBeanMethods = false)
class DictionaryValueCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(DictionaryValueCatalogReadModelProjectionUpdater::class)
    fun defaultDictionaryValueCatalogReadModelProjectionUpdater(
        repository: DictionaryValueCatalogReadModelRepository,
        outbox: MedolOutboxAppender
    ): DictionaryValueCatalogReadModelProjectionUpdater =
        DefaultDictionaryValueCatalogReadModelProjectionUpdater(repository, outbox)
}

@Namespace("readmodel-dictionary-value-catalog")
@Component
class DictionaryValueCatalogReadModelProjector(
    private val updater: DictionaryValueCatalogReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: DictionaryValueAddedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DictionaryValueDisabledEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: DictionaryValueEnabledEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
