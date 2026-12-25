package devpaul.business.piensarapido.activities.detaildashboard.game

class LevelActivity : PracticeGameActivity() {
    override val operation: GameOperation
        get() = when {
            intent.getStringExtra("div") == "/" -> GameOperation.DIV
            intent.getStringExtra("sum") == "+" -> GameOperation.SUM
            intent.getStringExtra("rest") == "-" -> GameOperation.REST
            else -> GameOperation.MULT
        }
}
