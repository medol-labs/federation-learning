package tech.medo.dictionarymaintenance.dictionaryvalue

import org.axonframework.eventsourcing.annotation.EventCriteriaBuilder
import org.axonframework.eventsourcing.annotation.EventSourcingHandler
import org.axonframework.eventsourcing.annotation.reflection.EntityCreator
import org.axonframework.extension.spring.stereotype.EventSourced
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import tech.medo.dictionarymaintenance.events.DictionaryValueDictionaryCodeValueCodeReservedEvent
import java.util.UUID;


@EventSourced(idType = DictionaryValueDictionaryCodeValueCodeSelection::class)
class DictionaryValueDictionaryCodeValueCodeReservationState @EntityCreator constructor() {

    var reserved: Boolean = false
    var dictionaryValueId: UUID? = null

    companion object {
        @JvmStatic
        @EventCriteriaBuilder
        fun resolveCriteria(selection: DictionaryValueDictionaryCodeValueCodeSelection): EventCriteria = EventCriteria.havingTags(
                Tag.of(DictionaryValueDictionaryCodeValueCodeReservationTags.DICTIONARY_CODE, selection.normalizedDictionaryCode),
                Tag.of(DictionaryValueDictionaryCodeValueCodeReservationTags.VALUE_CODE, selection.normalizedValueCode)
        )
    }

    @EventSourcingHandler
    fun evolve(event: DictionaryValueDictionaryCodeValueCodeReservedEvent): DictionaryValueDictionaryCodeValueCodeReservationState = apply {
        reserved = true
        dictionaryValueId = event.dictionaryValueId
    }
}
