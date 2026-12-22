import cz.lbenda.games.marias.server.service.EngineGameService
import cz.lbenda.games.marias.server.dto.*
import org.junit.jupiter.api.Test
import kotlinx.serialization.json.*
import kotlinx.serialization.encodeToString
import java.io.File

class ReferenceTest {
 @Test fun replay() {
   val rows = mutableListOf<JsonObject>()
   for(seed in listOf(1L,42L,127L,1700123456789L,2L,3L,4L,5L,6L,7L,8L,9L,10L,11L,12L,13L,14L)) {
     val service = EngineGameService()
     var state = service.create(EngineCreateGameRequest("marias:three-player:v1",seed,listOf(EnginePlayerRequest("a")))).state!!
     for (i in 0..55) {
       val view = state.toEngineResponse()
       val actor = view.awaiting?.playerId ?: if(i==0) "b" else "c"
       val action = if(seed in listOf(8L,9L,11L) && i==4) view.allowedActions.first() else view.allowedActions.lastOrNull()
       val p = action?.params
       val ids = p?.get("availableCardIds")?.jsonArray
       val cards = ids?.let { if(seed>=12L) it.takeLast(p["minCount"]!!.jsonPrimitive.int) else it.take(p["minCount"]!!.jsonPrimitive.int) }
       val options = p?.get("availableVariants")?.jsonArray
       val preferred = when(action?.id) {
         "doubling" -> if(seed==11L && i==9) "DOUBLE" else "PASS"
         "cutTheDeck" -> if(seed>=12L) "BOTTOM" else if(seed in 2L..10L) "MIDDLE" else "TOP"
         "binding" -> if(seed==9L) "MISERE" else "SLAM"
         "binding-response" -> if(seed==10L && i==5) "DECLINE" else "ACCEPT"
         "trump-game-declaration" -> when(seed) {2L -> "SEVEN"; 3L -> "HUNDRED"; 4L -> "HUNDRED_SEVEN"; else -> "NOTHING"}
         "trump-game-defense-choice" -> when(seed) {2L -> "DOUBLE_SEVEN";3L -> "DECLARE_SEVEN";4L -> "DOUBLE_BOTH";5L -> "DECLARE_HUNDRED_SEVEN";6L,7L -> "DOUBLE_GAME";else -> "PASS"}
         "trump-game-commitment-choice" -> when {seed==7L -> "DOUBLE_MAIN"; seed==5L && i==9 -> "PASS_MAIN_DOUBLE_SEVEN";seed==4L && i==9 -> "DOUBLE_MAIN"; else -> "PASS_ALL"}
         else -> ""
       }
       val variant=options?.firstOrNull { it.jsonPrimitive.content==preferred } ?: options?.firstOrNull()
       val params = buildJsonObject {
         if (cards!=null) put("cardIds",JsonArray(cards))
         if (variant!=null) put("variant",variant)
         if(i<2) put("playerId",actor)
       }
       rows += buildJsonObject {
         put("seed",seed); put("step",i); put("actions",JsonArray(view.allowedActions.map { JsonPrimitive(it.id) })); put("phase",view.phase); put("actor",actor)
         put("id",action?.id); put("params",params)
         put("options",p?.get("availableCardIds") ?: p?.get("availableVariants") ?: JsonNull)
         if(action==null) put("result",Json.encodeToJsonElement(view.customState))
       }
       if(action==null) break
       state=service.dispatch(view.id,actor,EngineActionRequest(actionId=action.id,params=params)).state!!
     }
   }
   val fixture = File("../src/replay.json")
   val output = rows.joinToString(",\n","[","]")
   if (System.getenv("REGENERATE_REPLAY") == "1") fixture.writeText(output)
   else kotlin.test.assertEquals(fixture.readText().replace("\r\n","\n").trim(),output)
 }
}
