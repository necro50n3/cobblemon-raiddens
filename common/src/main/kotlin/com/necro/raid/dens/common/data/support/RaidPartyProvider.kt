package com.necro.raid.dens.common.data.support

import com.bedrockk.molang.runtime.MoLangRuntime
import com.bedrockk.molang.runtime.value.DoubleValue
import com.bedrockk.molang.runtime.value.StringValue
import com.cobblemon.mod.common.Cobblemon
import com.cobblemon.mod.common.api.molang.MoLangFunctions.asMoLangValue
import com.cobblemon.mod.common.api.molang.MoLangFunctions.setup
import com.cobblemon.mod.common.api.npc.NPCPartyProvider
import com.cobblemon.mod.common.api.scripting.CobblemonScripts
import com.cobblemon.mod.common.api.storage.party.NPCPartyStore
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore
import com.cobblemon.mod.common.battles.BattleRegistry
import com.cobblemon.mod.common.entity.npc.NPCEntity
import com.cobblemon.mod.common.util.asIdentifierDefaultingNamespace
import com.cobblemon.mod.common.util.cobblemonResource
import com.cobblemon.mod.common.util.party
import com.cobblemon.mod.common.util.toProperties
import com.cobblemon.mod.common.util.withQueryValue
import com.google.gson.JsonElement
import com.necro.raid.dens.common.util.IRaidBattle
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import kotlin.math.min

class RaidPartyProvider : NPCPartyProvider {
    companion object {
        val TYPE = cobblemonResource("raid")

        fun init() {
            NPCPartyProvider.types[TYPE] = ::RaidPartyProvider
        }

        fun calculateLevel(playerParty: PlayerPartyStore, maxLevel: Int): Int {
            return min((playerParty.maxOf { it.level } * 0.8).toInt(), maxLevel)
        }
    }

    override val type = TYPE
    override var isStatic: Boolean = false
    var script: ResourceLocation = cobblemonResource("dummy")

    override fun loadFromJSON(json: JsonElement) {
        script = json.asJsonObject.get("script").asString.asIdentifierDefaultingNamespace()
    }

    override fun provide(npc: NPCEntity, level: Int, players: List<ServerPlayer>): NPCPartyStore {
        val runtime = MoLangRuntime().setup().withQueryValue("npc", npc.struct)

        val player = players.first()
        runtime.withQueryValue("player", player.asMoLangValue())

        val npcParty = NPCPartyStore(npc)
        runtime.withQueryValue("party", npcParty.struct)

        if (!CobblemonScripts.scripts.containsKey(script)) {
            Cobblemon.LOGGER.error("Script $script not found in script registry.")
            npcParty.add("magikarp".toProperties().create())
            return npcParty
        }

        val battle = BattleRegistry.getBattleByParticipatingPlayer(player) ?: return finalize(runtime, npcParty)
        val raid = (battle as IRaidBattle).crd_getRaidSession() ?: return finalize(runtime, npcParty)
        val activeLevel = raid.active?.bossEntity?.pokemon?.level ?: 100
        runtime.withQueryValue("level", DoubleValue(calculateLevel(player.party(), activeLevel)))

        runtime.withQueryValue("tier", DoubleValue(raid.boss().tier.ordinal + 1))
        runtime.withQueryValue("type", StringValue(raid.boss().type.serializedName))
        runtime.withQueryValue("feature", StringValue(raid.boss().feature))
        runtime.withQueryValue("party_size", DoubleValue(raid.boss().raidPartySize))
        return finalize(runtime, npcParty)
    }

    private fun finalize(runtime: MoLangRuntime, npcParty: NPCPartyStore): NPCPartyStore {
        CobblemonScripts.run(identifier = script, runtime = runtime)
        return npcParty
    }
}