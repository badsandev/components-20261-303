package com.ud.riddle.data.repositories

import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.ud.riddle.dominio.models.Game
import com.ud.riddle.dominio.models.enums.GameStateEnum

class FirebaseGameDataSource : GameDataSource {
    private val database = Firebase.database
    private val gameRef = database.getReference("games")

    private var activeListener: ValueEventListener? = null
    private var activeCode: String? = null

    override fun createGame(playerId: String, word: String, clue: String, onComplete: (String) -> Unit) {
        val code = gameRef.push().key ?: return
        val game = Game(
            code = code,
            player1 = playerId,
            status = GameStateEnum.CREATING_PLAYERS,
            turnPlayerId = playerId,
            word = word,
            clue = clue
        )
        gameRef.child(code).setValue(game).addOnSuccessListener {
            onComplete(code)
        }
    }

    override fun joinGame(code: String, playerId: String, onComplete: () -> Unit) {
        gameRef.child(code).updateChildren(
            mapOf("player2" to playerId)
        ).addOnSuccessListener { onComplete() }
    }

    override fun listenGame(code: String, onUpdate: (Game?) -> Unit) {
        activeCode = code
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onUpdate(snapshot.getValue(Game::class.java))
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        activeListener = listener
        gameRef.child(code).addValueEventListener(listener)
    }

    override fun removeListener() {
        activeCode?.let { code ->
            activeListener?.let { listener ->
                gameRef.child(code).removeEventListener(listener)
            }
        }
        activeListener = null
        activeCode = null
    }
}