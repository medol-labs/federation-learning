package tech.medo.identityaccessmanagement.useraccountcatalogs

import org.axonframework.messaging.eventhandling.annotation.EventHandler
import org.axonframework.messaging.eventhandling.EventMessage
import org.axonframework.messaging.core.annotation.Namespace
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tech.medo.shared.application.metadata.ProjectionMetadata


import tech.medo.identityaccessmanagement.events.UserAccountRegisteredEvent
import tech.medo.identityaccessmanagement.events.UserAccountDeactivatedEvent
import tech.medo.identityaccessmanagement.events.UserAccountReactivatedEvent
import tech.medo.identityaccessmanagement.events.UserAccountLoginPasswordGeneratedEvent
import tech.medo.identityaccessmanagement.events.UserAccountProfileUpdatedEvent
import tech.medo.identityaccessmanagement.events.UserAccountPasswordChangedEvent
import tech.medo.identityaccessmanagement.domain.states.UserAccountStateEnum


interface UserAccountCatalogReadModelProjectionUpdater {
    fun update(
        event: UserAccountRegisteredEvent,
        message: EventMessage
    )

    fun update(
        event: UserAccountDeactivatedEvent,
        message: EventMessage
    )

    fun update(
        event: UserAccountReactivatedEvent,
        message: EventMessage
    )

    fun update(
        event: UserAccountLoginPasswordGeneratedEvent,
        message: EventMessage
    )

    fun update(
        event: UserAccountProfileUpdatedEvent,
        message: EventMessage
    )

    fun update(
        event: UserAccountPasswordChangedEvent,
        message: EventMessage
    )
}

open class DefaultUserAccountCatalogReadModelProjectionUpdater(
    private val repository: UserAccountCatalogReadModelRepository
) : UserAccountCatalogReadModelProjectionUpdater {
    @Transactional
    open override fun update(
        event: UserAccountRegisteredEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.userAccountId) ?: UserAccountCatalogReadModelProjection().apply {
                this.userAccountId = event.userAccountId
        }
            entity.userAccountId = event.userAccountId
            entity.username = event.username
            event.providerSubject?.let { entity.providerSubject = it }
            event.userSource?.let { entity.userSource = it }
            event.passwordHash?.let { entity.passwordHash = it }
            entity.state = UserAccountStateEnum.Active
            entity.active = true
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: UserAccountDeactivatedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.userAccountId) ?: UserAccountCatalogReadModelProjection().apply {
                this.userAccountId = event.userAccountId
        }
            entity.userAccountId = event.userAccountId
            entity.state = UserAccountStateEnum.Deactivated
            entity.active = false
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: UserAccountReactivatedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.userAccountId) ?: UserAccountCatalogReadModelProjection().apply {
                this.userAccountId = event.userAccountId
        }
            entity.userAccountId = event.userAccountId
            entity.state = UserAccountStateEnum.Active
            entity.active = true
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: UserAccountLoginPasswordGeneratedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.userAccountId) ?: UserAccountCatalogReadModelProjection().apply {
                this.userAccountId = event.userAccountId
        }
            entity.userAccountId = event.userAccountId
            entity.passwordHash = event.passwordHash
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: UserAccountProfileUpdatedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.userAccountId) ?: UserAccountCatalogReadModelProjection().apply {
                this.userAccountId = event.userAccountId
        }
            entity.userAccountId = event.userAccountId
            event.displayName?.let { entity.displayName = it }
            event.contactEmail?.let { entity.contactEmail = it }
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

    @Transactional
    open override fun update(
        event: UserAccountPasswordChangedEvent,
        message: EventMessage
    ) {

        val entity = repository.findProjectionById(event.userAccountId) ?: UserAccountCatalogReadModelProjection().apply {
                this.userAccountId = event.userAccountId
        }
            entity.userAccountId = event.userAccountId
            entity.passwordHash = event.passwordHash
            ProjectionMetadata.assign(entity, message)
        repository.save(entity)

    }

}

@Configuration(proxyBeanMethods = false)
class UserAccountCatalogReadModelProjectionUpdaterConfiguration {
    @Bean
    @ConditionalOnMissingBean(UserAccountCatalogReadModelProjectionUpdater::class)
    fun defaultUserAccountCatalogReadModelProjectionUpdater(
        repository: UserAccountCatalogReadModelRepository
    ): UserAccountCatalogReadModelProjectionUpdater =
        DefaultUserAccountCatalogReadModelProjectionUpdater(repository)
}

@Namespace("readmodel-user-account-catalog")
@Component
class UserAccountCatalogReadModelProjector(
    private val updater: UserAccountCatalogReadModelProjectionUpdater
) {
    @EventHandler
    fun on(
        event: UserAccountRegisteredEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: UserAccountDeactivatedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: UserAccountReactivatedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: UserAccountLoginPasswordGeneratedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: UserAccountProfileUpdatedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }

    @EventHandler
    fun on(
        event: UserAccountPasswordChangedEvent,
        message: EventMessage
    ) {
        updater.update(event, message)
    }
}
