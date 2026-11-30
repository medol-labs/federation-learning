package tech.medo.infrastructure.secondary.dictionarymaintenance.bootstrap

import org.axonframework.eventsourcing.eventstore.EventStorageEngine
import org.axonframework.eventsourcing.eventstore.SourcingCondition
import org.axonframework.eventsourcing.eventstore.TerminalEventMessage
import org.axonframework.messaging.eventstreaming.EventCriteria
import org.axonframework.messaging.eventstreaming.Tag
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import tech.medo.dictionarymaintenance.events.DictionaryValueAddedEvent
import tech.medo.dictionarymaintenance.infrastructure.secondary.persistence.dictionarycatalogreadmodel.SpringDataDictionaryCatalogReadModelRepository
import tech.medo.dictionarymaintenance.infrastructure.secondary.persistence.dictionaryvaluecatalogreadmodel.SpringDataDictionaryValueCatalogReadModelRepository
import tech.medo.dictionarymaintenance.infrastructure.secondary.persistence.dictionaryvaluetranslationcatalogreadmodel.SpringDataDictionaryValueTranslationCatalogReadModelRepository

@AutoConfigureMockMvc
@SpringBootTest(properties = [
    "spring.docker.compose.enabled=false",
    "spring.flyway.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:dictionary-bootstrap;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "axon.axonserver.enabled=false",
    "axon.axonserver.event-store.enabled=false",
    "medol.axon.event-storage=inmemory",
    "medol.axon.flow-logging.enabled=false",
    "medol.security.provider=local",
    "medol.security.admin-bootstrap.enabled=true",
    "medol.security.admin-bootstrap.setup-token=test-setup-token",
])
class DictionaryBootstrapTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val jdbc: JdbcTemplate,
    @Autowired private val eventStorage: EventStorageEngine,
    @Autowired private val dictionaries: SpringDataDictionaryCatalogReadModelRepository,
    @Autowired private val values: SpringDataDictionaryValueCatalogReadModelRepository,
    @Autowired private val translations: SpringDataDictionaryValueTranslationCatalogReadModelRepository,
) {
    @Test
    fun `first admin setup resumes after a partial dictionary failure`() {
        jdbc.execute("""
            create table iam_admin_setup (
                id int primary key, user_account_id uuid, username varchar(255),
                provider_subject varchar(255), user_source varchar(16),
                authorization_seeded_at timestamp with time zone, completed_at timestamp with time zone
            )
        """.trimIndent())
        jdbc.update("insert into iam_admin_setup (id) values (1)")
        assertEquals(0L, dictionaries.count())
        assertEquals(0L, values.count())

        jdbc.execute("alter table dictionary_value_catalog add constraint block_second_value check (value_code <> 'KUBERNETES')")
        try {
            setup("initial-admin").andExpect { status { isServiceUnavailable() } }
        } finally {
            jdbc.execute("alter table dictionary_value_catalog drop constraint block_second_value")
        }
        val parent = dictionaries.findAll().single()
        val firstValue = values.findAll().single { it.valueCode == "K3S" }
        assertEquals(1, secondValueEvents())
        mockMvc.get("/api/auth/admin-setup-status").andExpect { jsonPath("$.available") { value(true) } }
        setup("another-admin").andExpect { status { isBadRequest() } }
        setup("initial-admin").andExpect { status { isOk() } }

        assertEquals(21L, dictionaries.count())
        assertEquals(123L, values.count())
        assertEquals(123L, translations.count())
        val persisted = values.findById(firstValue.dictionaryValueId!!).orElseThrow()
        assertEquals(parent.dictionaryId, persisted.dictionaryId)
        assertEquals(firstValue.defaultDisplayName, persisted.defaultDisplayName)
        assertEquals(1, secondValueEvents())
        mockMvc.get("/api/auth/admin-setup-status").andExpect { jsonPath("$.available") { value(false) } }
    }

    private fun setup(username: String) = mockMvc.post("/api/auth/setup-admin") {
        contentType = MediaType.APPLICATION_JSON
        content = """{"setupToken":"test-setup-token","username":"$username","password":"test-password-123"}"""
    }

    private fun secondValueEvents(): Int {
        val criteria = EventCriteria.havingTags(Tag.of("dictionaryCode", "RUNTIME_ENVIRONMENT_TYPE"), Tag.of("valueCode", "KUBERNETES"))
            .andBeingOneOfTypes(DictionaryValueAddedEvent::class.java.name)
        val stream = eventStorage.source(SourcingCondition.conditionFor(criteria))
        return try {
            stream.reduce(0) { count, entry -> (count ?: 0) + if (entry.message() is TerminalEventMessage) 0 else 1 }.join() ?: 0
        } finally {
            stream.close()
        }
    }
}
