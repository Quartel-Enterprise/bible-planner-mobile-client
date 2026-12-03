package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/*
 * Why: the study of Genesis 1-3 the seed's fake get-day-study function answers with (StoreScreenshotsServer), in the
 * shape the function's complete event carries. The words are the Play study shots' sample data, written by hand rather than
 * captured from the model, which the team accepted for the store listing as representative.
 */
internal object StoreScreenshotsStudy {
    private const val MODEL = "store-screenshots"
    private const val PROMPT_VERSION = 1
    private const val UPDATED_AT = "2026-07-20T12:00:00Z"
    private const val CACHE_TOKEN = "store-screenshots"

    fun createResponse(language: Language): JsonObject = buildJsonObject {
        put(
            key = "content",
            element = createContent(language),
        )
        put(
            key = "model",
            value = MODEL,
        )
        put(
            key = "prompt_version",
            value = PROMPT_VERSION,
        )
        put(
            key = "updated_at",
            value = UPDATED_AT,
        )
        put(
            key = "is_pro",
            value = true,
        )
        put(
            key = "client_cache_token",
            value = CACHE_TOKEN,
        )
    }

    private fun createContent(language: Language): JsonObject = when (language) {
        Language.ENGLISH -> createContent(
            passageLabel = "Genesis 1-3",
            overview = "The Bible opens by speaking a world into order and then watching trust break " +
                "inside it. Six days end with a verdict that everything is good; by the third chapter " +
                "a question about God's motive has been answered wrongly, and the garden closes " +
                "behind the man and the woman.",
            chapterSummaries = listOf(
                "Chapter 1 — Order out of the formless" to
                    "God speaks and the world takes shape day by day: light, sky, land, lights, " +
                    "creatures. Each day ends with the same verdict, and the sixth adds humanity, " +
                    "made in God's image and handed the world to look after.",
                "Chapter 2 — The garden and the first limit" to
                    "The account narrows from the cosmos to one garden, one man and one tree. " +
                    "Work, a boundary and companionship arrive together, and being alone is the " +
                    "first thing the story calls not good.",
                "Chapter 3 — What the question cost" to
                    "The serpent reframes the one command as something withheld, and the couple " +
                    "eats. What follows is not a thunderbolt but a chain of consequences — shame, " +
                    "blame, pain, thorns, and the way back barred.",
            ),
            takeaways = listOf(
                "The world is spoken into order, not fought into it.",
                "The first freedom arrived with the first limit.",
                "The fall begins as a question about God's motive.",
            ),
            contextBody = "Genesis opens the Torah for readers who knew exile first-hand. Its account " +
                "answers the origin stories around it, where the world is made out of a battle " +
                "and people are made to do the gods' work.",
            facts = listOf(
                "Period" to "Origins",
                "Place" to "Eden",
                "Genre" to "Narrative prologue",
            ),
            questions = listOf(
                "Are the six days meant as calendar days?" to
                    "The chapter is built as a week and reads like a liturgy. Readers have " +
                    "taken the days literally and figuratively since long before the modern " +
                    "argument, and the text's own concern is who made the world.",
                "Why are there two creation accounts?" to
                    "Chapter 1 moves from the cosmos inward and chapter 2 from one garden " +
                    "outward. They are two angles on the same beginning, and the second is what " +
                    "sets up the third.",
                "What is the serpent?" to
                    "Genesis calls it a creature of the field and says no more. Later " +
                    "tradition identifies it with the accuser, but chapter 3 keeps the weight on " +
                    "the choice the couple make.",
            ),
        )

        Language.PORTUGUESE_BRAZIL -> createContent(
            passageLabel = "Gênesis 1-3",
            overview = "A Bíblia começa falando um mundo em ordem e depois vendo a confiança se " +
                "romper dentro dele. Seis dias terminam com o veredito de que tudo é bom; no terceiro " +
                "capítulo uma pergunta sobre a intenção de Deus é respondida errado, e o jardim se " +
                "fecha atrás do homem e da mulher.",
            chapterSummaries = listOf(
                "Capítulo 1 — Ordem a partir do informe" to
                    "Deus fala e o mundo toma forma dia a dia: luz, céu, terra, luminares, " +
                    "criaturas. Cada dia termina com o mesmo veredito, e o sexto acrescenta a " +
                    "humanidade, feita à imagem de Deus e encarregada de cuidar do mundo.",
                "Capítulo 2 — O jardim e o primeiro limite" to
                    "O relato se estreita do cosmos para um jardim, um homem e uma árvore. " +
                    "Trabalho, fronteira e companhia chegam juntos, e estar sozinho é a primeira " +
                    "coisa que a história chama de não boa.",
                "Capítulo 3 — O preço da pergunta" to
                    "A serpente reapresenta a única ordem como algo negado, e o casal come. O " +
                    "que vem depois não é um raio, mas uma sequência de consequências — vergonha, " +
                    "acusação, dor, espinhos e o caminho de volta fechado.",
            ),
            takeaways = listOf(
                "O mundo é falado em ordem, não conquistado à força.",
                "A primeira liberdade veio junto com o primeiro limite.",
                "A queda começa como dúvida sobre a intenção de Deus.",
            ),
            contextBody = "Gênesis abre a Torá para leitores que conheciam o exílio de perto. Seu relato " +
                "responde às histórias de origem ao redor, em que o mundo nasce de uma batalha e " +
                "as pessoas são feitas para o trabalho dos deuses.",
            facts = listOf(
                "Período" to "Origens",
                "Lugar" to "Éden",
                "Gênero" to "Prólogo narrativo",
            ),
            questions = listOf(
                "Os seis dias são dias de calendário?" to
                    "O capítulo é construído como uma semana e soa como uma liturgia. " +
                    "Leitores tomaram os dias ao pé da letra e em sentido figurado muito antes da " +
                    "discussão moderna, e a preocupação do texto é quem fez o mundo.",
                "Por que existem dois relatos da criação?" to
                    "O capítulo 1 vai do cosmos para dentro e o capítulo 2 vai de um jardim " +
                    "para fora. São dois ângulos do mesmo começo, e o segundo é o que prepara o " +
                    "terceiro.",
                "O que é a serpente?" to
                    "Gênesis a chama de animal do campo e não diz mais. A tradição posterior " +
                    "a identifica com o acusador, mas o capítulo 3 mantém o peso sobre a escolha " +
                    "do casal.",
            ),
        )

        Language.SPANISH -> createContent(
            passageLabel = "Génesis 1-3",
            overview = "La Biblia empieza hablando un mundo en orden y luego viendo cómo la confianza " +
                "se rompe dentro de él. Seis días terminan con el veredicto de que todo es bueno; en " +
                "el tercer capítulo una pregunta sobre la intención de Dios se responde mal, y el " +
                "jardín se cierra detrás del hombre y la mujer.",
            chapterSummaries = listOf(
                "Capítulo 1 — Orden a partir de lo informe" to
                    "Dios habla y el mundo toma forma día a día: luz, cielo, tierra, lumbreras, " +
                    "criaturas. Cada día termina con el mismo veredicto, y el sexto añade a la " +
                    "humanidad, hecha a imagen de Dios y encargada de cuidar el mundo.",
                "Capítulo 2 — El jardín y el primer límite" to
                    "El relato se estrecha del cosmos a un jardín, un hombre y un árbol. El " +
                    "trabajo, el límite y la compañía llegan juntos, y estar solo es lo primero " +
                    "que la historia llama no bueno.",
                "Capítulo 3 — Lo que costó la pregunta" to
                    "La serpiente presenta el único mandato como algo negado, y la pareja come. " +
                    "Lo que sigue no es un rayo, sino una cadena de consecuencias — vergüenza, " +
                    "acusación, dolor, espinos y el camino de vuelta cerrado.",
            ),
            takeaways = listOf(
                "El mundo se habla en orden, no se conquista a la fuerza.",
                "La primera libertad llegó junto con el primer límite.",
                "La caída empieza como duda sobre la intención de Dios.",
            ),
            contextBody = "Génesis abre la Torá para lectores que conocían el exilio de cerca. Su relato " +
                "responde a las historias de origen de alrededor, donde el mundo nace de una " +
                "batalla y las personas se hacen para el trabajo de los dioses.",
            facts = listOf(
                "Período" to "Orígenes",
                "Lugar" to "Edén",
                "Género" to "Prólogo narrativo",
            ),
            questions = listOf(
                "¿Los seis días son días de calendario?" to
                    "El capítulo está construido como una semana y suena a liturgia. Hubo " +
                    "lectores que tomaron los días al pie de la letra y en sentido figurado mucho " +
                    "antes del debate moderno, y lo que al texto le importa es quién hizo el mundo.",
                "¿Por qué hay dos relatos de la creación?" to
                    "El capítulo 1 va del cosmos hacia dentro y el capítulo 2 va de un jardín " +
                    "hacia fuera. Son dos ángulos del mismo comienzo, y el segundo es el que " +
                    "prepara el tercero.",
                "¿Qué es la serpiente?" to
                    "Génesis la llama animal del campo y no dice más. La tradición posterior " +
                    "la identifica con el acusador, pero el capítulo 3 mantiene el peso sobre la " +
                    "elección de la pareja.",
            ),
        )
    }

    private fun createContent(
        passageLabel: String,
        overview: String,
        chapterSummaries: List<Pair<String, String>>,
        takeaways: List<String>,
        contextBody: String,
        facts: List<Pair<String, String>>,
        questions: List<Pair<String, String>>,
    ): JsonObject = buildJsonObject {
        put(
            key = "passageLabel",
            value = passageLabel,
        )
        put(
            key = "overview",
            value = overview,
        )
        put(
            key = "chapterSummaries",
            element = buildJsonArray {
                chapterSummaries.forEach { (title, body) ->
                    add(
                        buildJsonObject {
                            put(
                                key = "title",
                                value = title,
                            )
                            put(
                                key = "body",
                                value = body,
                            )
                        },
                    )
                }
            },
        )
        put(
            key = "takeaways",
            element = buildJsonArray { takeaways.forEach { takeaway -> add(JsonPrimitive(takeaway)) } },
        )
        put(
            key = "context",
            element = buildJsonObject {
                put(
                    key = "body",
                    value = contextBody,
                )
                put(
                    key = "facts",
                    element = buildJsonArray {
                        facts.forEach { (label, value) ->
                            add(
                                buildJsonObject {
                                    put(
                                        key = "label",
                                        value = label,
                                    )
                                    put(
                                        key = "value",
                                        value = value,
                                    )
                                },
                            )
                        }
                    },
                )
            },
        )
        put(
            key = "commonQuestions",
            element = buildJsonArray {
                questions.forEach { (question, answer) ->
                    add(
                        buildJsonObject {
                            put(
                                key = "question",
                                value = question,
                            )
                            put(
                                key = "answer",
                                value = answer,
                            )
                        },
                    )
                }
            },
        )
    }
}
