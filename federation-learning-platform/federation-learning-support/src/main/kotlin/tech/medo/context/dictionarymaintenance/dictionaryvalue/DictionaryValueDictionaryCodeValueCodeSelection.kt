package tech.medo.dictionarymaintenance.dictionaryvalue

data class DictionaryValueDictionaryCodeValueCodeSelection(
    val normalizedDictionaryCode: String,
    val normalizedValueCode: String
)

object DictionaryValueDictionaryCodeValueCodeReservationTags {
    const val DICTIONARY_CODE = "dictionaryCode"
    const val VALUE_CODE = "valueCode"
}
