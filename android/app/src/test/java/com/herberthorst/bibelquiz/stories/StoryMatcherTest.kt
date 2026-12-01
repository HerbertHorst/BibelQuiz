package com.herberthorst.bibelquiz.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryMatcherTest {

    private val babel = KeywordFormat.parse(
        """
        Turm* (Turmbau, Hochhaus, Wolkenkratzer)
        Sprache (Sprachen, sprechen, Sprachverwirrung)
        Babel* (Babylon)
        Ziegel (Backstein, Lehm)
        verwirren (durcheinander, nicht verstehen)
        zerstreuen (verstreut, Himmelsrichtungen, zogen weg)
        """.trimIndent(),
    )

    private fun words(input: String, keywords: List<Keyword> = babel) =
        StoryMatcher.matches(keywords, input).sorted().map { keywords[it].word }

    @Test
    fun `keyword text is parsed and written back`() {
        assertEquals(6, babel.size)
        assertEquals(Keyword("Turm", listOf("Turmbau", "Hochhaus", "Wolkenkratzer"), core = true), babel[0])
        assertEquals(listOf("verwirren", "zerstreuen"), babel.drop(4).map { it.word })
        assertEquals(babel, KeywordFormat.parse(KeywordFormat.format(babel)))
        assertEquals(babel, KeywordFormat.parse(KeywordFormat.format(babel, "; ")))
        // Semikolon, Stern hinter der Klammer, Zeilenumbruch in der Klammer.
        assertEquals(
            listOf(Keyword("Wal", listOf("Fisch"), core = true), Keyword("Ninive")),
            KeywordFormat.parse("Wal (Fisch)*; Ninive"),
        )
        assertEquals(listOf(Keyword("Arche", listOf("Schiff", "Boot"))), KeywordFormat.parse("Arche (Schiff,\nBoot)"))
    }

    @Test
    fun `inflections, compounds, typos and umlauts match`() {
        assertEquals(listOf("Turm", "Babel"), words("Turmbau zu Babel"))
        assertEquals(listOf("Sprache", "verwirren"), words("Gott hat die Sprachen verwirrt"))
        assertEquals(listOf("Sprache", "verwirren"), words("die sprachverwirrung"))
        assertEquals(listOf("Turm", "Ziegel"), words("sie bauten aus Lehmziegeln ein Hochhaus"))
        assertEquals(listOf("Babel"), words("Babbel"))
        assertEquals(listOf("Turm"), words("Turm bau"))
        assertEquals(listOf("verwirren", "zerstreuen"), words("keiner konnte den anderen verstehen und alle zogen weg"))
        val koenig = KeywordFormat.parse("König (Herrscher)")
        for (input in listOf("König", "koenig", "konig", "Königin", "die Könige")) assertEquals(input, listOf("König"), words(input, koenig))
        val nebukadnezar = KeywordFormat.parse("Nebukadnezar")
        assertEquals(listOf("Nebukadnezar"), words("Nebukadnezer", nebukadnezar))
        assertEquals(listOf("Nebukadnezar"), words("nebukadnezzar", nebukadnezar))
    }

    @Test
    fun `small spelling mistakes are forgiven`() {
        assertEquals(listOf("Sprache"), words("Sprahce"))
        assertEquals(listOf("Babel"), words("Babilon"))
        assertEquals(listOf("Ziegel"), words("Zigel"))
        assertEquals(listOf("Ziegel"), words("Zeigel"))
        assertEquals(listOf("verwirren"), words("verwiren"))
        assertEquals(listOf("zerstreuen"), words("zerstreun"))
        val goliat = KeywordFormat.parse("Goliat* (Goliath, Riese); Philister; Schleuder")
        assertEquals(listOf("Goliat", "Philister", "Schleuder"), words("Golliath, Filister, Schleudr", goliat))
        // Kurze Wörter: nur eine Nachbartaste auf der Tastatur (m/n, e/w), sonst bleiben sie streng.
        assertEquals(listOf("Turm"), words("Turn"))
        assertEquals(listOf("Babel"), words("Babwl"))
        assertEquals(emptyList<String>(), words("Wurm Tura Babol"))
    }

    @Test
    fun `unrelated words and filler words do not match`() {
        assertEquals(emptyList<String>(), words("Wurm"))
        assertEquals(emptyList<String>(), words("der die das und ein Mann"))
        assertEquals(emptyList<String>(), words("Ein Fisch verschluckt einen Propheten"))
        val mann = KeywordFormat.parse("Mann; Manna (Himmelsbrot)")
        assertEquals(listOf("Manna"), words("Manna", mann))
        assertEquals(listOf("Mann"), words("ein Mann", mann))
        // Ganze Sätze mit einem Stichwort darin.
        val leiter = KeywordFormat.parse("Himmelsleiter* (Treppe)")
        assertEquals(listOf("Himmelsleiter"), words("er sah eine Leiter", leiter))
    }

    @Test
    fun `recognized from three points, core words count double`() {
        fun recognized(input: String) = StoryMatcher.recognized(babel, StoryMatcher.matches(babel, input))
        assertTrue(recognized("Turmbau zu Babel"))
        assertTrue(recognized("Ziegel, Sprachen, alle zogen weg"))
        assertFalse(recognized("Babel"))
        assertFalse(recognized("Ziegel und Sprache"))
        assertTrue(recognized("Babel und Ziegel"))
        // Wenige Stichwörter: alle zusammen reichen.
        val one = KeywordFormat.parse("Ninive")
        assertEquals(1, StoryMatcher.needed(one))
        assertTrue(StoryMatcher.recognized(one, StoryMatcher.matches(one, "Ninive")))
    }

    @Test
    fun `stories without keywords take nouns from title and summary`() {
        val auto = StoryMatcher.autoKeywords(
            "Der Turmbau zu Babel",
            "Die Menschen wollten eine Stadt mit einem Turm bauen. Gott verwirrte ihre Sprache, sodass keiner mehr den anderen verstand.",
        )
        assertEquals(listOf("Turmbau", "Babel", "Stadt", "Turm", "Sprache"), auto.map { it.word })
        assertTrue(auto[0].core && auto[1].core && !auto[2].core)
    }

    @Test
    fun `references and descriptions are told apart`() {
        for (input in listOf("Jona 2", "1. Mose 11", "Jona", "Apg 3", "Mose 3", "Rut")) assertTrue(input, StoryGame.isReference(input))
        for (input in listOf("Jakob", "Turm", "Daniel in der Löwengrube", "ein Mann namens Jona wird verschluckt", "Mose")) {
            assertFalse(input, StoryGame.isReference(input))
        }
    }

    @Test
    fun `stemmer reduces german word forms`() {
        assertEquals(GermanStemmer.stem("Ziegel"), GermanStemmer.stem("Ziegeln"))
        assertEquals(GermanStemmer.stem("verwirren"), GermanStemmer.stem("verwirrt"))
        assertEquals(GermanStemmer.stem("Könige"), GermanStemmer.stem("König"))
        assertEquals("bett", GermanStemmer.stem("Betten"))
    }
}

/** Prüft die mitgelieferten Stichwörter: jede Geschichte erkennbar, kaum Verwechslungen. */
class BundledKeywordsTest {

    private val stories = StoryImport.parse(java.io.File("src/main/assets/stories/raetsel-geschichten.xlsx").readBytes()).stories

    private fun recognizes(story: Story, input: String): Boolean {
        val keywords = StoryGame.keywords(story)
        return StoryMatcher.recognized(keywords, StoryMatcher.matches(keywords, input))
    }

    @Test
    fun `every bundled story has keywords and is recognized by its title or summary`() {
        assertEquals(120, stories.size)
        for (story in stories) {
            assertTrue(story.title, story.keywords.size in 5..10)
            assertTrue(story.title, story.keywords.any { it.core })
            assertTrue("Zusammenfassung: ${story.title}", recognizes(story, story.summary))
        }
        val byTitle = stories.count { recognizes(it, it.title) }
        println("Erkannt allein am Titel: $byTitle von ${stories.size}")
    }

    @Test
    fun `summaries of other stories rarely count as recognized`() {
        val unique = stories.distinctBy { it.title }
        val confusions = mutableListOf<String>()
        for (playing in unique) for (other in unique) {
            if (other.title != playing.title && recognizes(playing, other.summary)) {
                confusions += "${playing.title} <- ${other.title}: " + StoryMatcher.explain(StoryGame.keywords(playing), other.summary).values
            }
        }
        println("Verwechslungen (${confusions.size} von ${unique.size * (unique.size - 1)}):\n" + confusions.joinToString("\n"))
        // Ganze Zusammenfassungen sind viel länger als eine Beschreibung; verwandte Geschichten
        // (Josef und der Becher, Petrus auf dem See und der Fischfang) dürfen sich ähneln.
        assertTrue(confusions.joinToString("\n"), confusions.size * 100 <= unique.size * (unique.size - 1))
    }

    @Test
    fun `book names without number reveal part of the book`() {
        val babel = stories.first { it.title == "Der Turmbau zu Babel" } // 1. Mose 11
        for (input in listOf("Mose", "mose 3", "Mos", "die Geschichte steht bei Mose", "2. Mose 3")) assertEquals(input, "Mose", StoryGame.bookFamily(babel, input))
        for (input in listOf("Jona", "Samuel", "Moses Bruder")) assertEquals(input, null, StoryGame.bookFamily(babel, input))
        val jona = stories.first { it.title == "Jona und der große Fisch" }
        assertEquals(null, StoryGame.bookFamily(jona, "Mose"))
    }

    @Test
    fun `typical player descriptions are recognized`() {
        val cases = mapOf(
            "Der Turmbau zu Babel" to "die bauen einen riesen turm und dann versteht keiner mehr den anderen",
            "Esau verkauft sein Erstgeburtsrecht" to "Esau verkauft für eine Linsensuppe sein Erstgeburtsrecht",
            "Jakobs Traum von der Himmelsleiter" to "jakob träumt von einer leiter mit engeln",
            "Lots Frau schaut zurück" to "die frau dreht sich um und wird zur salzsäule",
            "Mose am brennenden Dornbusch" to "ein busch brennt aber verbrennt nicht",
            "David und Goliath" to "David besiegt den Riesen mit einer Steinschleuder",
            "Salomos weises Urteil" to "zwei frauen streiten um ein baby und der könig will es teilen",
            "Daniel in der Löwengrube" to "daniel in der löwengrube",
            "Jona und der große Fisch" to "der prophet wird von einem wal verschluckt",
            "Die Hochzeit zu Kana" to "wasser wird zu wein auf einer hochzeit",
            "Zachäus auf dem Baum" to "ein kleiner zöllner klettert auf einen baum",
            "Petrus verleugnet Jesus" to "Petrus sagt dreimal er kennt ihn nicht und dann kräht der hahn",
            "Simson und Delila" to "simson verliert seine kraft weil delila ihm die haare abschneidet",
            "Die Mauern Jerichos fallen" to "sie laufen um die stadt und blasen trompeten bis die mauern einstürzen",
            "Elia wird von Raben versorgt" to "raben bringen ihm brot und fleisch am bach",
            "Naaman wird geheilt" to "der aussätzige feldherr taucht siebenmal im jordan unter",
            "Paulus und die Schlange auf Malta" to "nach dem schiffbruch beißt ihn eine schlange",
            "Eutychus fällt aus dem Fenster" to "einer schläft bei der langen predigt ein und fällt aus dem fenster",
            "Der zweifelnde Thomas" to "thomas will die wunden anfassen",
            "Die zehn Aussätzigen" to "zehn werden geheilt aber nur einer kommt zurück und bedankt sich",
            "Jeremia in der Zisterne" to "jeremia wird in einen brunnen voller schlamm geworfen",
            "Jiftachs Gelübde" to "er verspricht das erste zu opfern das aus dem haus kommt und dann ist es seine tochter",
            "Die Emmausjünger" to "zwei jünger gehen nach emmaus und erkennen ihn beim brot brechen",
            "Der Becher in Benjamins Sack" to "der silberbecher wird in benjamins sack versteckt",
            // Mit Tippfehlern.
            "David und Goliath" to "Dafid besiegt den Riessen Goliat mit einer Steinschleuda",
            "Zachäus auf dem Baum" to "zachaus der zölner klettert auf einen baum",
            "Daniel in der Löwengrube" to "danile wird in die lowengrube geworfen weil er gebetet hat",
            "Der Turmbau zu Babel" to "sie bauen einen turn in babilon und dann gibt es sprachverwirung",
        )
        val missed = cases.filter { (title, input) -> !recognizes(stories.first { it.title == title }, input) }
        assertTrue("Nicht erkannt:\n" + missed.entries.joinToString("\n") { (t, i) ->
            val s = stories.first { it.title == t }
            "$t: \"$i\" -> " + StoryMatcher.matches(StoryGame.keywords(s), i).map { StoryGame.keywords(s)[it].word }
        }, missed.isEmpty())
    }
}
