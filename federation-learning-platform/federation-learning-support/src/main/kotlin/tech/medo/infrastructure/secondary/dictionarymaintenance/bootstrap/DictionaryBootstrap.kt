package tech.medo.infrastructure.secondary.dictionarymaintenance.bootstrap

import com.fasterxml.jackson.databind.ObjectMapper
import java.security.MessageDigest
import java.time.Duration
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.axonframework.eventsourcing.eventstore.EventStorageEngine
import org.axonframework.eventsourcing.eventstore.SourcingCondition
import org.axonframework.eventsourcing.eventstore.TerminalEventMessage
import org.axonframework.messaging.commandhandling.gateway.CommandGateway
import org.axonframework.messaging.core.Metadata
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import org.springframework.core.io.ClassPathResource
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Component
import tech.medo.dictionarymaintenance.adddictionaryvalue.AddDictionaryValueCommand
import tech.medo.dictionarymaintenance.domain.types.DictionaryCode
import tech.medo.dictionarymaintenance.domain.types.DictionaryValueCode
import tech.medo.dictionarymaintenance.domain.types.DisplayOrder
import tech.medo.dictionarymaintenance.domain.types.LocaleCode
import tech.medo.dictionarymaintenance.events.DictionaryRegisteredEvent
import tech.medo.dictionarymaintenance.events.DictionaryValueAddedEvent
import tech.medo.dictionarymaintenance.events.DictionaryValueTranslationSetEvent
import tech.medo.dictionarymaintenance.infrastructure.secondary.persistence.dictionarycatalogreadmodel.SpringDataDictionaryCatalogReadModelRepository
import tech.medo.dictionarymaintenance.infrastructure.secondary.persistence.dictionaryvaluecatalogreadmodel.SpringDataDictionaryValueCatalogReadModelRepository
import tech.medo.dictionarymaintenance.infrastructure.secondary.persistence.dictionaryvaluetranslationcatalogreadmodel.SpringDataDictionaryValueTranslationCatalogReadModelRepository
import tech.medo.dictionarymaintenance.registerdictionary.RegisterDictionaryCommand
import tech.medo.dictionarymaintenance.setdictionaryvaluetranslation.SetDictionaryValueTranslationCommand
import tech.medo.iam.infrastructure.security.IamAdminSetupInitializer

@Component
class DictionaryBootstrap(
    private val gateway: CommandGateway,
    private val eventStorage: EventStorageEngine,
    private val mapper: ObjectMapper,
    private val dictionaries: SpringDataDictionaryCatalogReadModelRepository,
    private val values: SpringDataDictionaryValueCatalogReadModelRepository,
    private val translations: SpringDataDictionaryValueTranslationCatalogReadModelRepository,
) : IamAdminSetupInitializer {
    override fun initialize(metadata: Metadata) {
        val seed = ClassPathResource("dictionary/bootstrap/dictionary-seed.json").inputStream.use {
            mapper.readerFor(Seed::class.java)
                .without(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .readValue<Seed>(it)
        }
        require(seed.dictionaries.isNotEmpty()) { "System dictionary seed must not be empty." }
        for (dictionary in seed.dictionaries) {
            val code = dictionary.dictionaryCode
            val key = mapOf("dictionaryCode" to code)
            val dictionaryId = ensure(code, { dictionaries.findOne(matching(key)).orElse(null)?.dictionaryId }) {
                if (!hasEvent(DictionaryRegisteredEvent::class.java, key)) {
                    send(RegisterDictionaryCommand(stableId("dictionary:$code"), DictionaryCode(code), dictionary.dictionaryName, dictionary.description), metadata)
                }
            }
            for (value in dictionary.values) {
                val valueCode = value.valueCode
                val valueKey = key + ("valueCode" to valueCode)
                val valueId = ensure("$code.$valueCode", { values.findOne(matching(valueKey)).orElse(null)?.dictionaryValueId }) {
                    if (!hasEvent(DictionaryValueAddedEvent::class.java, valueKey)) {
                        send(AddDictionaryValueCommand(
                            stableId("dictionary-value:$code:$valueCode"), dictionaryId, DictionaryCode(code),
                            DictionaryValueCode(valueCode), value.defaultDisplayName ?: valueCode.lowercase(Locale.ROOT)
                                .split('_').joinToString(" ") { it.replaceFirstChar(Char::titlecase) },
                            value.displayOrder?.let(::DisplayOrder), value.description, value.active,
                        ), metadata)
                    }
                }
                val localized = (value.translations + listOfNotNull(value.displayName?.let { Translation("zh-CN", it, value.description) }))
                    .distinctBy { it.locale.lowercase(Locale.ROOT) }
                for (translation in localized) {
                    val locale = translation.locale
                    val translationKey = valueKey + ("locale" to locale)
                    ensure("$code.$valueCode.$locale", {
                        translations.findOne(matching(translationKey)).orElse(null)?.dictionaryValueTranslationId
                    }) {
                        if (!hasEvent(DictionaryValueTranslationSetEvent::class.java, translationKey)) {
                            send(SetDictionaryValueTranslationCommand(
                                stableId("dictionary-value-translation:$code:$valueCode:$locale"), valueId, DictionaryCode(code),
                                DictionaryValueCode(valueCode), LocaleCode(locale), translation.displayName, translation.description,
                            ), metadata)
                        }
                    }
                }
            }
        }
    }

    // A previous attempt may have committed a command before its projection caught up.
    private fun hasEvent(type: Class<*>, keys: Map<String, String>): Boolean {
        val criteria = EventCriteria.havingTags(*keys.map { (key, value) -> Tag.of(key, value) }.toTypedArray())
            .andBeingOneOfTypes(type.name)
        val stream = eventStorage.source(SourcingCondition.conditionFor(criteria))
        return try {
            stream.filter { it.message() !is TerminalEventMessage }
                .first().asCompletableFuture().orTimeout(15, TimeUnit.SECONDS).join() != null
        } finally {
            stream.close()
        }
    }

    private fun send(command: Any, metadata: Metadata) {
        gateway.send(command, metadata).resultMessage.orTimeout(30, TimeUnit.SECONDS).join()
    }

    private fun ensure(key: String, lookup: () -> UUID?, create: () -> Unit): UUID {
        lookup()?.let { return it }
        create()
        val started = System.nanoTime()
        while (System.nanoTime() - started < Duration.ofSeconds(15).toNanos()) {
            lookup()?.let { return it }
            Thread.sleep(100)
        }
        error("Dictionary seed entry $key is not visible in the read model yet. Retry administrator setup.")
    }

    private fun <T> matching(fields: Map<String, String>): Specification<T> = Specification { root, _, builder ->
        builder.and(*fields.map { (key, value) ->
            builder.equal(builder.lower(builder.trim(root.get<String>(key))), value.trim().lowercase(Locale.ROOT))
        }.toTypedArray())
    }

    // Match the IDs used by the legacy dictionary initializer.
    private fun stableId(key: String): UUID {
        val bytes = MessageDigest.getInstance("SHA-1").digest(key.toByteArray(Charsets.UTF_8))
        bytes[6] = ((bytes[6].toInt() and 0x0f) or 0x50).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3f) or 0x80).toByte()
        val buffer = java.nio.ByteBuffer.wrap(bytes)
        return UUID(buffer.long, buffer.long)
    }

    data class Seed(val dictionaries: List<Dictionary>)
    data class Dictionary(val dictionaryCode: String, val dictionaryName: String, val description: String?, val values: List<Value>)
    data class Value(
        val valueCode: String,
        val displayName: String?,
        val defaultDisplayName: String?,
        val displayOrder: Int?,
        val description: String?,
        val active: Boolean = true,
        val translations: List<Translation> = emptyList(),
    )
    data class Translation(val locale: String, val displayName: String, val description: String?)
}
