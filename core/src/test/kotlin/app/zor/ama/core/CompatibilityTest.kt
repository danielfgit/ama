package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Golden games and a golden save, taken before the large boards of version 3.0. A 3x3 game of 5 pieces must stay the
 * same: the same seed gives the same game, and the same save text loads and is written back unchanged.
 */
class CompatibilityTest {

    private fun text(game: Game): String = buildString {
        append(game.pieces.joinToString("") { it.letter.toString() }).append(' ').append(game.color)
        append(" | ").append(game.challenges.first().start)
        for (c in game.challenges) append(" | ").append(c.target).append(" =").append(c.minMoves)
    }

    private val games: List<Pair<String, () -> Game>> = listOf(
        "easy 7, seed 2" to { GameGenerator.generate(2L, GeneratorConfig.forLevel(Difficulty.EASY, 7)) },
        "normal 7, seed 3" to { GameGenerator.generate(3L, GeneratorConfig.forLevel(Difficulty.NORMAL, 7)) },
        "hard 10, seed 4" to { GameGenerator.generate(4L, GeneratorConfig.forLevel(Difficulty.HARD, 10)) },
        "expert 10 with pawns, seed 5" to { GameGenerator.generate(5L, GeneratorConfig.forLevel(Difficulty.EXPERT, 10, GeneratorConfig.WITH_PAWNS)) },
        "easy 20, seed 6" to { GameGenerator.generate(6L, GeneratorConfig.forLevel(Difficulty.EASY, 20)) },
        "daily 29-11-2026" to { DailyChallenge.game(DayDate(2026, 11, 29)) },
    )

    /** A save with every event of the history and every optional field a version 1 save can have today. */
    private fun sampleSave(): SavedGame {
        val session = GameSession.start(GameGenerator.generate(1L), TimeLimit.NORMAL, "Prueba")
        val from = BoardShape.SMALL.squares.first { session.board.legalMoves(it).isNotEmpty() }
        session.play(from, session.board.legalMoves(from).first())
        session.undo()
        session.redo()
        session.restart()
        session.addTime(1_500)
        while (session.status == GameStatus.PLAYING) session.hint()
        session.next()
        session.hint()
        session.addTime(2_500)
        return session.toSaved().copy(challengeFrom = "Otra")
    }

    @Test
    fun `GUIA 5 golden games of every level, pawns, 20 challenges and the daily challenge never change`() {
        for ((name, game) in games) assertEquals(GOLDEN.getValue(name), text(game()), name)
    }

    @Test
    fun `GUIA 8 a version 1 save is written as before`() {
        assertEquals(GOLDEN_SAVE, SaveFormat.encode(sampleSave()))
    }

    @Test
    fun `GUIA 8 a version 1 save loads and keeps its progress`() {
        val saved = SaveFormat.decode(GOLDEN_SAVE)
        val session = GameSession.resume(saved)
        assertEquals(2, session.challengeNumber)
        assertEquals(1, session.hintCount)
        assertEquals("Aa1 Tb3 Cc1 Dc2 Cc3", session.board.toString())
        assertEquals(listOf(1500L, 2500L), session.elapsedMillis)
        assertEquals(sampleSave(), saved)
    }

    private companion object {
        val GOLDEN: Map<String, String> = mapOf(
            "easy 7, seed 2" to
                "DAACC BLACK | Aa1 Aa2 Db3 Cc2 Cc3 | Aa1 Aa2 Cb1 Db3 Cc3 =2 | Aa2 Ca3 Cb1 Dc2 Ac3 =4 | Ca1 Da2 Cb1 Ab2 Ab3 =5 | Aa1 Db1 Ab3 Cc1 Cc2 =6 | Aa2 Aa3 Cc1 Dc2 Cc3 =7 | Ca1 Ca3 Ab1 Dc2 Ac3 =7 | Aa3 Db1 Ab3 Cc1 Cc2 =8",
            "normal 7, seed 3" to
                "RDTAC WHITE | Ra1 Aa3 Tb2 Dc1 Cc3 | Ab2 Rb3 Dc1 Tc2 Cc3 =4 | Aa1 Da3 Rb2 Cb3 Tc2 =6 | Da1 Ra2 Aa3 Cc1 Tc2 =6 | Da3 Rb2 Tb3 Ac1 Cc2 =8 | Ra1 Ca2 Ab2 Tb3 Dc2 =8 | Ta1 Da3 Cb3 Ac1 Rc2 =9 | Da2 Cb1 Ab2 Rc1 Tc2 =10",
            "hard 10, seed 4" to
                "RTACC WHITE | Ra2 Cb1 Cc1 Tc2 Ac3 | Ra2 Ta3 Ab2 Cb3 Cc1 =7 | Aa1 Ca2 Ta3 Rb3 Cc3 =7 | Ca1 Aa3 Cb1 Rb2 Tc3 =9 | Aa1 Ra3 Tb1 Cc1 Cc2 =10 | Ra1 Ta2 Aa3 Cb1 Cc3 =11 | Ca1 Ta2 Rb1 Cb3 Ac3 =11 | Ta2 Aa3 Cb1 Rb2 Cc3 =12 | Aa1 Ra3 Cb3 Cc1 Tc3 =12 | Ca3 Rb1 Tb2 Ac1 Cc2 =12 | Ta1 Ra3 Cb3 Cc1 Ac3 =12",
            "expert 10 with pawns, seed 5" to
                "TACCP WHITE | Aa1 Ca3 Tb1 Cc1 Pc3 | Aa1 Ta3 Cb1 Cc2 Pc3 =8 | Ta3 Cb3 Pc1 Cc2 Ac3 =10 | Ca3 Cb1 Tc1 Pc2 Ac3 =10 | Ca2 Ab2 Tb3 Cc1 Pc2 =10 | Ca3 Tb1 Ac1 Cc2 Pc3 =11 | Ca2 Ab2 Pc1 Tc2 Cc3 =12 | Ca1 Aa3 Tc1 Cc2 Pc3 =13 | Cb1 Ab2 Pc1 Tc2 Cc3 =13 | Ca1 Ab2 Cb3 Tc2 Pc3 =13 | Ca3 Cb1 Pc1 Tc2 Ac3 =13",
            "easy 20, seed 6" to
                "DTTCC WHITE | Da2 Tb1 Cb3 Tc1 Cc2 | Ca1 Tb1 Cb3 Tc1 Dc2 =2 | Ca1 Ta2 Cb3 Tc1 Dc2 =2 | Ca1 Tb1 Tb2 Cb3 Dc3 =3 | Ca1 Da2 Tb1 Cb3 Tc3 =4 | Ca1 Da3 Cb1 Tb2 Tc2 =7 | Ta1 Da2 Ta3 Cb1 Cc1 =7 | Ta1 Ta2 Ca3 Cc2 Dc3 =9 | Da1 Ca2 Ta3 Tc1 Cc3 =9 | Ta2 Db2 Cb3 Tc1 Cc2 =9 | Ta1 Cb1 Tb3 Dc1 Cc3 =9 | Ta2 Da3 Tb2 Cb3 Cc1 =9 | Ta1 Ca2 Ta3 Cb1 Db3 =9 | Ca1 Ta2 Ta3 Dc1 Cc2 =10 | Ca3 Db2 Tc1 Tc2 Cc3 =10 | Ca1 Ta2 Da3 Tb2 Cc2 =10 | Da1 Ta2 Ta3 Cb1 Cc3 =10 | Ca1 Ta3 Db1 Tb2 Cc2 =10 | Ta1 Ca2 Tb1 Db3 Cc3 =10 | Ca1 Ca3 Tb1 Tb3 Dc1 =10 | Ta1 Da2 Cb3 Cc1 Tc2 =10",
            "daily 29-11-2026" to
                "RDTTA BLACK | Ta1 Ta2 Ab1 Db2 Rc1 | Da1 Rb2 Tc1 Ac2 Tc3 =7 | Ta2 Ab1 Rb2 Dc1 Tc2 =7 | Ra1 Da2 Tb1 Ab3 Tc3 =8 | Ta2 Ra3 Db1 Tb2 Ac2 =8 | Aa2 Da3 Tb1 Tc1 Rc3 =9 | Ra1 Ta2 Ta3 Db1 Ac2 =10 | Aa2 Tb1 Rb3 Tc1 Dc3 =10",
        )

        val GOLDEN_SAVE = """{"formatVersion":1,"generatorVersion":1,"seed":1,"ranges":["2-3","2-4","3-5","4-6","4-7","5-8","6-9"],"color":"BLACK","firstBoard":"Aa1 Da2 Tb1 Cb3 Cc3","targets":["Aa1 Da2 Tb3 Cc1 Cc3","Ca2 Tb3 Cc1 Dc2 Ac3","Ca2 Ta3 Db2 Cb3 Ac1","Ta2 Cb1 Db2 Ac1 Cc3","Ca2 Ca3 Db3 Tc1 Ac3","Ca1 Ca3 Db2 Ac1 Tc2","Ca1 Da3 Tb2 Cb3 Ac3"],"minMoves":[2,3,5,6,7,8,8],"currentChallenge":2,"board":"Aa1 Tb3 Cc1 Dc2 Cc3","moves":[["a1-b2","<",">","!","b3-c1*","b1-b3*"],["a2-c2*"]],"timesMillis":[1500,2500],"timeLimit":"NORMAL","player":"Prueba","challengeFrom":"Otra"}"""
    }
}
