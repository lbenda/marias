package cz.lbenda.games.marias.engine.action

import cz.lbenda.games.engine.actions.AffectZoneGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.actions.VariantsGameAction
import cz.lbenda.games.engine.model.ActionInteraction
import cz.lbenda.games.engine.model.GameAction
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameActionKind
import cz.lbenda.games.engine.model.PlayerInstanceId
import cz.lbenda.games.engine.model.ValidationResult
import cz.lbenda.games.engine.model.ZonePath

// @Serializable
object MariashGameAction {

    data class CutDeck(override val id: GameActionInstanceId,
                       override val kind: GameActionKind = CommonGameActionKinds.ShuffleDeck,
                       override val playerId : PlayerInstanceId,
                       override val zone: ZonePath,
                       override val variant: CutDeckVariants?,
                       val availableVariants: List<CutDeckVariants> = emptyList(),
        ) : GameAction, AffectZoneGameAction, VariantsGameAction<CutDeckVariants?> {
        override val interaction: ActionInteraction = ActionInteraction.ChooseVariant
        override fun setParam(name: String, value: Any?): GameAction {
            return when (name) {
                "variant" -> {
                    val variant = CutDeckVariants.entries.find { it.name == value?.toString() }
                    copy(variant = variant)
                }
                else -> this
            }
        }

        override fun getParam(name: String): Any? {
            return when (name) {
                "zone" -> zone.value
                "variant" -> variant?.name
                "availableVariants" -> availableVariants.map { it.name }
                else -> null
            }
        }

        override fun allParams(): Map<String, Any?> {
            return mapOf(
                "zone" to zone.value,
                "variant" to variant?.name,
                "availableVariants" to availableVariants.map { it.name }
            )
        }

        override fun validate(): ValidationResult {
            if (variant == null) {
                return ValidationResult.error("variantRequired", "Variant must be selected")
            }
            if (availableVariants.isNotEmpty() && !availableVariants.contains(variant)) {
                return ValidationResult.error("invalidVariant", "Selected variant is not available", mapOf("variant" to variant!!.name))
            }
            return ValidationResult.OK
        }
    }

    enum class CutDeckVariants(val from : Int) {
        TOP(3),
        UNDER_TOP(7),
        OVER_MIDDLE(11),
        MIDDLE(14),
        UNDER_MIDDLE(17),
        OVER_BOTTOM(21),
        BOTTOM(25),
    }

    data class BindingChoice(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = MariashGameActionKinds.Binding,
        override val playerId : PlayerInstanceId,
        override val variant: BindingVariants?,
        val availableVariants: List<BindingVariants> = emptyList(),
    ) : GameAction, VariantsGameAction<BindingVariants?> {
        override val interaction: ActionInteraction = ActionInteraction.ChooseVariant
        override fun setParam(name: String, value: Any?): GameAction {
            return when (name) {
                "variant" -> {
                    val variant = BindingVariants.entries.find { it.name == value?.toString() }
                    copy(variant = variant)
                }
                else -> this
            }
        }

        override fun getParam(name: String): Any? {
            return when (name) {
                "variant" -> variant?.name
                "availableVariants" -> availableVariants.map { it.name }
                else -> null
            }
        }

        override fun allParams(): Map<String, Any?> {
            return mapOf(
                "variant" to variant?.name,
                "availableVariants" to availableVariants.map { it.name }
            )
        }

        override fun validate(): ValidationResult {
            if (variant == null) {
                return ValidationResult.error("variantRequired", "Variant must be selected")
            }
            if (availableVariants.isNotEmpty() && !availableVariants.contains(variant)) {
                return ValidationResult.error("invalidVariant", "Selected variant is not available", mapOf("variant" to variant!!.name))
            }
            return ValidationResult.OK
        }
    }

    enum class BindingVariants {
        TRUMP_GAME,
        SLAM,
        MISERE,
    }

    data class TrumpGameDeclaration(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = MariashGameActionKinds.TrumpGameDeclaration,
        override val playerId : PlayerInstanceId,
        override val variant: TrumpGameDeclarationVariants?,
        val availableVariants: List<TrumpGameDeclarationVariants> = TrumpGameDeclarationVariants.entries,
    ) : GameAction, VariantsGameAction<TrumpGameDeclarationVariants?> {
        override val interaction: ActionInteraction = ActionInteraction.ChooseVariant
        override fun setParam(name: String, value: Any?): GameAction = when (name) {
            "variant" -> copy(variant = TrumpGameDeclarationVariants.entries.find { it.name == value?.toString() })
            else -> this
        }
        override fun getParam(name: String): Any? = when (name) {
            "variant" -> variant?.name
            "availableVariants" -> availableVariants.map { it.name }
            else -> null
        }
        override fun allParams(): Map<String, Any?> = mapOf(
            "variant" to variant?.name,
            "availableVariants" to availableVariants.map { it.name }
        )
        override fun validate(): ValidationResult {
            if (variant == null) return ValidationResult.error("variantRequired", "Variant must be selected")
            if (availableVariants.isNotEmpty() && !availableVariants.contains(variant)) {
                return ValidationResult.error("invalidVariant", "Selected variant is not available")
            }
            return ValidationResult.OK
        }
    }

    enum class TrumpGameDeclarationVariants {
        NOTHING,
        HUNDRED,
        SEVEN,
        HUNDRED_SEVEN,
    }

    data class TrumpGameDefenseChoice(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = MariashGameActionKinds.TrumpGameDefenseChoice,
        override val playerId: PlayerInstanceId,
        override val variant: TrumpGameDefenseChoiceVariants?,
        val availableVariants: List<TrumpGameDefenseChoiceVariants> = emptyList(),
    ) : GameAction, VariantsGameAction<TrumpGameDefenseChoiceVariants?> {
        override val interaction: ActionInteraction = ActionInteraction.ChooseVariant
        override fun setParam(name: String, value: Any?): GameAction = when (name) {
            "variant" -> copy(variant = TrumpGameDefenseChoiceVariants.entries.find { it.name == value?.toString() })
            else -> this
        }
        override fun getParam(name: String): Any? = when (name) {
            "variant" -> variant?.name
            "availableVariants" -> availableVariants.map { it.name }
            else -> null
        }
        override fun allParams(): Map<String, Any?> = mapOf(
            "variant" to variant?.name,
            "availableVariants" to availableVariants.map { it.name }
        )
        override fun validate(): ValidationResult {
            if (variant == null) return ValidationResult.error("variantRequired", "Variant must be selected")
            if (availableVariants.isNotEmpty() && !availableVariants.contains(variant)) {
                return ValidationResult.error("invalidVariant", "Selected variant is not available")
            }
            return ValidationResult.OK
        }
    }

    enum class TrumpGameDefenseChoiceVariants {
        PASS,
        DECLARE_HUNDRED,
        DECLARE_SEVEN,
        DECLARE_HUNDRED_SEVEN,
        DOUBLE_GAME,
        DOUBLE_SEVEN,
        DOUBLE_BOTH,
    }

    data class TrumpGameCommitmentChoice(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = MariashGameActionKinds.TrumpGameCommitmentChoice,
        override val playerId: PlayerInstanceId,
        override val variant: TrumpGameCommitmentChoiceVariants?,
        val availableVariants: List<TrumpGameCommitmentChoiceVariants> = emptyList(),
    ) : GameAction, VariantsGameAction<TrumpGameCommitmentChoiceVariants?> {
        override val interaction: ActionInteraction = ActionInteraction.ChooseVariant
        override fun setParam(name: String, value: Any?): GameAction = when (name) {
            "variant" -> copy(variant = TrumpGameCommitmentChoiceVariants.entries.find { it.name == value?.toString() })
            else -> this
        }
        override fun getParam(name: String): Any? = when (name) {
            "variant" -> variant?.name
            "availableVariants" -> availableVariants.map { it.name }
            else -> null
        }
        override fun allParams(): Map<String, Any?> = mapOf(
            "variant" to variant?.name,
            "availableVariants" to availableVariants.map { it.name }
        )
        override fun validate(): ValidationResult {
            if (variant == null) return ValidationResult.error("variantRequired", "Variant must be selected")
            if (availableVariants.isNotEmpty() && !availableVariants.contains(variant)) {
                return ValidationResult.error("invalidVariant", "Selected variant is not available")
            }
            return ValidationResult.OK
        }
    }

    enum class TrumpGameCommitmentChoiceVariants {
        PASS_ALL,
        DOUBLE_MAIN,
        DOUBLE_SEVEN,
        DOUBLE_BOTH,
        PASS_MAIN_DOUBLE_SEVEN,
        PASS_SEVEN_DOUBLE_MAIN,
    }

    data class BindingResponse(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = MariashGameActionKinds.BindingResponse,
        override val playerId: PlayerInstanceId,
        override val variant: BindingResponseVariants?,
        val availableVariants: List<BindingResponseVariants> = BindingResponseVariants.entries,
    ) : GameAction, VariantsGameAction<BindingResponseVariants?> {
        override val interaction: ActionInteraction = ActionInteraction.ChooseVariant
        override fun setParam(name: String, value: Any?): GameAction {
            return when (name) {
                "variant" -> {
                    val variant = BindingResponseVariants.entries.find { it.name == value?.toString() }
                    copy(variant = variant)
                }
                else -> this
            }
        }

        override fun getParam(name: String): Any? = when (name) {
            "variant" -> variant?.name
            "availableVariants" -> availableVariants.map { it.name }
            else -> null
        }

        override fun allParams(): Map<String, Any?> = mapOf(
            "variant" to variant?.name,
            "availableVariants" to availableVariants.map { it.name }
        )

        override fun validate(): ValidationResult {
            if (variant == null) return ValidationResult.error("variantRequired", "Variant must be selected")
            return ValidationResult.OK
        }
    }

    enum class BindingResponseVariants {
        ACCEPT,
        DECLINE,
    }

    data class Doubling(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = MariashGameActionKinds.Doubling,
        override val playerId: PlayerInstanceId,
        override val variant: DoublingVariants?,
        val availableVariants: List<DoublingVariants> = emptyList(),
    ) : GameAction, VariantsGameAction<DoublingVariants?> {
        override val interaction: ActionInteraction = ActionInteraction.ChooseVariant
        override fun setParam(name: String, value: Any?): GameAction = when (name) {
            "variant" -> copy(variant = DoublingVariants.entries.find { it.name == value?.toString() })
            else -> this
        }
        override fun getParam(name: String): Any? = when (name) {
            "variant" -> variant?.name
            "availableVariants" -> availableVariants.map { it.name }
            else -> null
        }
        override fun allParams(): Map<String, Any?> = mapOf(
            "variant" to variant?.name,
            "availableVariants" to availableVariants.map { it.name }
        )
        override fun validate(): ValidationResult {
            if (variant == null) return ValidationResult.error("variantRequired", "Variant must be selected")
            if (availableVariants.isNotEmpty() && !availableVariants.contains(variant)) {
                return ValidationResult.error("invalidVariant", "Selected variant is not available")
            }
            return ValidationResult.OK
        }
    }

    enum class DoublingVariants {
        PASS,
        DOUBLE,
        REDOUBLE,
        RAISE,
        RERAISE,
        SURGE,
        RESURGE,
    }
}

object MariashGameActionKinds {
    val TrumpSelection = GameActionKind("mariash:trumpSelection")
    val TalonSelection = GameActionKind("mariash:talonSelection")
    val Binding = GameActionKind("mariash:binding")
    val TrumpGameDeclaration = GameActionKind("mariash:trumpGameDeclaration")
    val TrumpGameDefenseChoice = GameActionKind("mariash:trumpGameDefenseChoice")
    val TrumpGameCommitmentChoice = GameActionKind("mariash:trumpGameCommitmentChoice")
    val BindingResponse = GameActionKind("mariash:bindingResponse")
    val Doubling = GameActionKind("mariash:doubling")
}
