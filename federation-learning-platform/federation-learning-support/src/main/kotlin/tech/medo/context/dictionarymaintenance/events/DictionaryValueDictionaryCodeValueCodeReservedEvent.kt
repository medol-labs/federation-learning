package tech.medo.dictionarymaintenance.events

import org.axonframework.eventsourcing.annotation.EventTag
import org.axonframework.messaging.eventhandling.annotation.Event
import java.util.UUID;
import tech.medo.dictionarymaintenance.domain.types.DictionaryCode;
import tech.medo.dictionarymaintenance.domain.types.DictionaryValueCode;


@Event
data class DictionaryValueDictionaryCodeValueCodeReservedEvent(
    val dictionaryValueId: UUID,
    val dictionaryCode: DictionaryCode,
    val valueCode: DictionaryValueCode,
    @EventTag(key = "dictionaryCode")
    val normalizedDictionaryCode: String,
    @EventTag(key = "valueCode")
    val normalizedValueCode: String
)
