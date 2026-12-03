package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.provider.room.dao.ChatDao
import com.quare.bibleplanner.core.provider.room.entity.ChatConversationEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageEntity
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration.Companion.minutes

/*
 * Why: one exchange about Genesis 1-3, the Compose chat fixture's, stored as the day's own thread, which the chat
 * opens by itself. It is written to the database rather than answered by the fake server: asking needs a signed-in
 * account, and signing the seed in would sync it with a real one. The thread stops at the answer, since a trailing
 * unanswered question would read as a chat that broke.
 */
internal class StoreScreenshotsChat(
    private val chatDao: ChatDao,
) {
    suspend fun seed(
        language: Language,
        now: Long,
    ) {
        val (question, answer) = getExchange(language)
        chatDao.upsertConversations(
            listOf(
                ChatConversationEntity(
                    id = CONVERSATION_ID,
                    title = question,
                    preview = answer,
                    contextLabel = getContextLabel(language),
                    dayNumber = SAMPLE_DAY,
                    weekNumber = SAMPLE_WEEK,
                    readingPlanType = ReadingPlanType.BOOKS.name,
                    updatedAtEpochMillis = now,
                ),
            ),
        )
        chatDao.upsertMessages(
            listOf(
                ChatMessageEntity(
                    id = QUESTION_ID,
                    conversationId = CONVERSATION_ID,
                    isFromUser = true,
                    content = question,
                    isFailed = false,
                    createdAtEpochMillis = now - 2.minutes.inWholeMilliseconds,
                ),
                ChatMessageEntity(
                    id = ANSWER_ID,
                    conversationId = CONVERSATION_ID,
                    isFromUser = false,
                    content = answer,
                    isFailed = false,
                    createdAtEpochMillis = now - 1.minutes.inWholeMilliseconds,
                ),
            ),
        )
    }

    private fun getContextLabel(language: Language): String = when (language) {
        Language.ENGLISH -> "Genesis 1-3"
        Language.PORTUGUESE_BRAZIL -> "Gênesis 1-3"
        Language.SPANISH -> "Génesis 1-3"
    }

    private fun getExchange(language: Language): Pair<String, String> = when (language) {
        Language.ENGLISH ->
            "If everything God made was good, where did the serpent come from?" to
                "Genesis introduces the serpent without explaining it. Chapter 3 calls it the most " +
                "crafty of the wild animals God had made, and says nothing at all about where it came " +
                "from.\n\nThat silence is deliberate. The chapter is far more interested in what the " +
                "couple does with the question the serpent asks than in the creature asking it — the " +
                "weight falls on the choice, not on the tempter."

        Language.PORTUGUESE_BRAZIL ->
            "Se tudo o que Deus fez era bom, de onde veio a serpente?" to
                "Gênesis apresenta a serpente sem explicá-la. O capítulo 3 a chama de o mais astuto " +
                "dos animais do campo que Deus tinha feito, e não diz absolutamente nada sobre de onde " +
                "ela veio.\n\nEsse silêncio é proposital. O capítulo se interessa muito mais pelo que o " +
                "casal faz com a pergunta da serpente do que pela criatura que pergunta — o peso está na " +
                "escolha, não no tentador."

        Language.SPANISH ->
            "Si todo lo que Dios hizo era bueno, ¿de dónde salió la serpiente?" to
                "Génesis presenta a la serpiente sin explicarla. El capítulo 3 la llama la más astuta " +
                "de los animales del campo que Dios había hecho, y no dice nada sobre de dónde " +
                "salió.\n\nEse silencio es deliberado. Al capítulo le importa mucho más lo que la pareja " +
                "hace con la pregunta de la serpiente que la criatura que la formula — el peso está en la " +
                "elección, no en el tentador."
    }

    private companion object {
        const val CONVERSATION_ID = "store-screenshots-conversation"
        const val QUESTION_ID = "store-screenshots-question"
        const val ANSWER_ID = "store-screenshots-answer"
    }
}
