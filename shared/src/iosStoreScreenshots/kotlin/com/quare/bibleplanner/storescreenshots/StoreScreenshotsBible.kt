package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.provider.supabase.testing.FakeStorageBible
import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: the Bible versions the seed's fake Storage serves (StoreScreenshotsServer), one per listing language, named as
 * the Play reader shot names them. The app downloads its versions, so no verse text ships in this repo: Genesis
 * 1:1-12 is transcribed from public-domain translations (World English Bible, Almeida 1911, Reina-Valera 1909), as in
 * the Play reader shot's sample data, which the team accepted for the store listing. Every other chapter is a stand-in no
 * screen shows.
 */
internal object StoreScreenshotsBible {
    private const val SAMPLE_BOOK_DIRECTORY = "Gn"
    private const val SAMPLE_CHAPTER = 1

    fun versionIdOf(language: Language): String = when (language) {
        Language.ENGLISH -> "WEB"
        Language.PORTUGUESE_BRAZIL -> "ACF"
        Language.SPANISH -> "RVR"
    }

    val bibles: List<FakeStorageBible> = listOf(
        FakeStorageBible(
            id = "WEB",
            name = "World English Bible",
            language = "en",
            country = "US",
        ),
        FakeStorageBible(
            id = "ACF",
            name = "Almeida Corrigida Fiel",
            language = "pt",
            country = "BR",
        ),
        FakeStorageBible(
            id = "RVR",
            name = "Reina-Valera",
            language = "es",
            country = "ES",
        ),
    )

    // Why: Genesis 1 in the version's language, and one stand-in verse in every other chapter, which no screen shows.
    fun versesOf(
        versionId: String,
        bookDirectory: String,
        chapter: Int,
    ): List<String> = if (bookDirectory == SAMPLE_BOOK_DIRECTORY && chapter == SAMPLE_CHAPTER) {
        sampleVersesOf(versionId)
    } else {
        listOf("$bookDirectory $chapter:1")
    }

    private fun sampleVersesOf(versionId: String): List<String> = when (versionId) {
        "ACF" -> portugueseVerses
        "RVR" -> spanishVerses
        else -> englishVerses
    }

    private val englishVerses = listOf(
        "In the beginning, God created the heavens and the earth.",
        "The earth was formless and empty. Darkness was on the surface of the deep and God's " +
            "Spirit was hovering over the surface of the waters.",
        "God said, \"Let there be light,\" and there was light.",
        "God saw the light, and saw that it was good. God divided the light from the darkness.",
        "God called the light \"day\", and the darkness he called \"night\". There was evening and " +
            "there was morning, the first day.",
        "God said, \"Let there be an expanse in the middle of the waters, and let it divide the " +
            "waters from the waters.\"",
        "God made the expanse, and divided the waters which were under the expanse from the waters " +
            "which were above the expanse; and it was so.",
        "God called the expanse \"sky\". There was evening and there was morning, a second day.",
        "God said, \"Let the waters under the sky be gathered together to one place, and let the " +
            "dry land appear;\" and it was so.",
        "God called the dry land \"earth\", and the gathering together of the waters he called " +
            "\"seas\". God saw that it was good.",
        "God said, \"Let the earth yield grass, herbs yielding seeds, and fruit trees bearing " +
            "fruit after their kind, with their seeds in it, on the earth;\" and it was so.",
        "The earth yielded grass, herbs yielding seed after their kind, and trees bearing fruit, " +
            "with their seeds in it, after their kind; and God saw that it was good.",
    )

    private val portugueseVerses = listOf(
        "No princípio criou Deus os céus e a terra.",
        "E a terra era sem forma e vazia; e havia trevas sobre a face do abismo; e o Espírito de " +
            "Deus se movia sobre a face das águas.",
        "E disse Deus: Haja luz; e houve luz.",
        "E viu Deus que era boa a luz; e fez Deus separação entre a luz e as trevas.",
        "E Deus chamou à luz Dia; e às trevas chamou Noite. E foi a tarde e a manhã, o dia primeiro.",
        "E disse Deus: Haja uma expansão no meio das águas, e haja separação entre águas e águas.",
        "E fez Deus a expansão, e fez separação entre as águas que estavam debaixo da expansão e " +
            "as águas que estavam sobre a expansão; e assim foi.",
        "E chamou Deus à expansão Céus; e foi a tarde e a manhã, o dia segundo.",
        "E disse Deus: Ajuntem-se as águas debaixo dos céus num lugar; e apareça a porção seca; e " +
            "assim foi.",
        "E chamou Deus à porção seca Terra; e ao ajuntamento das águas chamou Mares; e viu Deus " +
            "que era bom.",
        "E disse Deus: Produza a terra erva verde, erva que dê semente, árvore frutífera que dê " +
            "fruto segundo a sua espécie, cuja semente esteja nela sobre a terra; e assim foi.",
        "E a terra produziu erva, erva dando semente conforme a sua espécie, e a árvore frutífera, " +
            "cuja semente está nela conforme a sua espécie; e viu Deus que era bom.",
    )

    private val spanishVerses = listOf(
        "En el principio creó Dios los cielos y la tierra.",
        "Y la tierra estaba desordenada y vacía, y las tinieblas estaban sobre la faz del abismo, " +
            "y el Espíritu de Dios se movía sobre la faz de las aguas.",
        "Y dijo Dios: Sea la luz; y fue la luz.",
        "Y vio Dios que la luz era buena; y apartó Dios la luz de las tinieblas.",
        "Y llamó Dios a la luz Día, y a las tinieblas llamó Noche; y fue la tarde y la mañana un día.",
        "Y dijo Dios: Haya expansión en medio de las aguas, y separe las aguas de las aguas.",
        "E hizo Dios la expansión, y apartó las aguas que estaban debajo de la expansión, de las " +
            "aguas que estaban sobre la expansión; y fue así.",
        "Y llamó Dios a la expansión Cielos; y fue la tarde y la mañana el día segundo.",
        "Y dijo Dios: Júntense las aguas que están debajo de los cielos en un lugar, y descúbrase " +
            "lo seco; y fue así.",
        "Y llamó Dios a lo seco Tierra, y a la reunión de las aguas llamó Mares; y vio Dios que " +
            "era bueno.",
        "Y dijo Dios: Produzca la tierra hierba verde, hierba que dé simiente; árbol de fruto que " +
            "dé fruto según su género, que su simiente esté en él, sobre la tierra; y fue así.",
        "Y produjo la tierra hierba verde, hierba que da simiente según su naturaleza, y árbol que " +
            "da fruto, cuya simiente está en él, según su género; y vio Dios que era bueno.",
    )
}
