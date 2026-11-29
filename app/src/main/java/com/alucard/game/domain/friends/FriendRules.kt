package com.alucard.game.domain.friends

/** Relación ya guardada entre dos jugadores, vista desde quien envía la solicitud. */
enum class ExistingRelation { NONE, FRIENDS, I_SENT_PENDING, THEY_SENT_PENDING }

/** Qué hacer con una solicitud nueva. */
sealed interface RequestDecision {
    data object CreateRequest : RequestDecision
    data object AcceptTheirs : RequestDecision
    data class Reject(val error: FriendError) : RequestDecision
}

/** Reglas de amistad, independientes de la base de datos para poder probarlas. */
object FriendRules {

    fun decide(senderId: Long, targetId: Long?, relation: ExistingRelation): RequestDecision = when {
        targetId == null -> RequestDecision.Reject(FriendError.NOT_FOUND)
        targetId == senderId -> RequestDecision.Reject(FriendError.SELF)
        relation == ExistingRelation.FRIENDS -> RequestDecision.Reject(FriendError.ALREADY_FRIENDS)
        relation == ExistingRelation.I_SENT_PENDING -> RequestDecision.Reject(FriendError.ALREADY_SENT)
        relation == ExistingRelation.THEY_SENT_PENDING -> RequestDecision.AcceptTheirs
        else -> RequestDecision.CreateRequest
    }

    /** Admite minúsculas y espacios: " alu-7kq3mx " → "ALU-7KQ3MX". */
    fun normalizePlayerId(input: String): String = input.trim().uppercase()
}
