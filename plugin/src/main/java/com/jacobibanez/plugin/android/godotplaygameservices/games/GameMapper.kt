package com.jacobibanez.plugin.android.godotplaygameservices.games

import com.google.android.gms.games.Game
import org.godotengine.godot.Dictionary
import org.godotengine.godot.Godot

fun fromGame(godot: Godot, game: Game) = Dictionary().apply {
    put("areSnapshotsEnabled", game.areSnapshotsEnabled())
    put("achievementTotalCount", game.achievementTotalCount)
    put("applicationId", game.applicationId)
    put("description", game.description)
    put("developerName", game.developerName)
    put("displayName", game.displayName)
    put("leaderboardCount", game.leaderboardCount)
    game.primaryCategory?.let { put("primaryCategory", it) }
    game.secondaryCategory?.let { put("secondaryCategory", it) }
    put("themeColor", game.themeColor)
    put("hasGamepadSupport", game.hasGamepadSupport())
    game.hiResImageUri?.let {
        put(
            "hiResImageUri",
            it.toString()
        )
    }
    game.iconImageUri?.let {
        put(
            "iconImageUri",
            it.toString()
        )
    }
    game.featuredImageUri?.let {
        put(
            "featuredImageUri",
            it.toString()
        )
    }
}