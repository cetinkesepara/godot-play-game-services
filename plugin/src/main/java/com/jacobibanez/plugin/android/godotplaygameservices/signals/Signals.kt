package com.jacobibanez.plugin.android.godotplaygameservices.signals

import org.godotengine.godot.Dictionary
import org.godotengine.godot.plugin.SignalInfo

/** @suppress */
fun getSignals(): MutableSet<SignalInfo> = mutableSetOf(
    SignInSignals.userAuthenticated,
    SignInSignals.serverSideAccessRequested,

    AchievementsSignals.achievementUnlocked,
    AchievementsSignals.achievementsLoaded,
    AchievementsSignals.achievementRevealed,
    AchievementsSignals.achievementUpdated,
    AchievementsSignals.achievementsLoadFailed,

    LeaderboardSignals.scoreSubmitted,
    LeaderboardSignals.scoreLoaded,
    LeaderboardSignals.playerCenteredScoresLoaded,
    LeaderboardSignals.topScoresLoaded,
    LeaderboardSignals.allLeaderboardsLoaded,
    LeaderboardSignals.leaderboardLoaded,

    PlayerSignals.friendsLoaded,
    PlayerSignals.playerSearched,
    PlayerSignals.currentPlayerLoaded,

    SnapshotSignals.gameSaved,
    SnapshotSignals.gameLoaded,
    SnapshotSignals.gameLoadFailed,
    SnapshotSignals.conflictEmitted,
    SnapshotSignals.conflictResolved,
    SnapshotSignals.snapshotsLoaded,
    SnapshotSignals.snapshotsLoadFailed,
    SnapshotSignals.snapshotDeleted,
    EventsSignals.eventsLoaded,
    EventsSignals.eventsLoadedByIds,

    HelperSignals.imageStored,
)

/**
 * Signals emitted by Sign In methods.
 */
object SignInSignals {
    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.isAuthenticated]
     * and [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.signIn] methods.
     *
     * @return `true` if the user is authenticated. `false` otherwise.
     */
    val userAuthenticated = SignalInfo("userAuthenticated", Boolean::class.javaObjectType)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.requestServerSideAccess] method.
     *
     * @return An OAuth 2.0 authorization code as a string.
     */
    var serverSideAccessRequested = SignalInfo("serverSideAccessRequested", String::class.java)
}

/**
 * Signals emitted by Achievements methods.
 */
object AchievementsSignals {
    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.incrementAchievement],
     * [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.unlockAchievement]
     * or [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.setAchievementSteps] methods.
     *
     * @return `true` if the achievement is unlocked. `false` otherwise, which includes a failed request
     * (use [achievementUpdated] to tell them apart). Also returns the id of the achievement.
     */
    val achievementUnlocked =
        SignalInfo("achievementUnlocked", Boolean::class.javaObjectType, String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadAchievements] method.
     *
     * @return A JSON with a list of [com.google.android.gms.games.achievement.Achievement](https://developers.google.com/android/reference/com/google/android/gms/games/achievement/Achievement).
     */
    val achievementsLoaded = SignalInfo("achievementsLoaded", String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.revealAchievement] method.
     *
     * @return `true` if the achievement is revealed. `false` otherwise. Also returns the id of the achievement.
     */
    val achievementRevealed =
        SignalInfo("achievementRevealed", Boolean::class.javaObjectType, String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.incrementAchievement],
     * [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.unlockAchievement]
     * or [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.setAchievementSteps] methods,
     * together with [achievementUnlocked]. Unlike [achievementUnlocked], it tells a failed request apart from an
     * accepted one that did not unlock the achievement.
     *
     * @return `true` if the server accepted the update, `false` if the request failed. `true` if the achievement
     * is now unlocked, `false` otherwise (always `false` when the request failed). Also returns the id of the achievement.
     */
    val achievementUpdated = SignalInfo(
        "achievementUpdated",
        Boolean::class.javaObjectType,
        Boolean::class.javaObjectType,
        String::class.java
    )

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadAchievements]
     * method and the achievements could not be loaded, right before [achievementsLoaded] is emitted with an empty list.
     * It tells a failed load apart from a game with no achievements.
     */
    val achievementsLoadFailed = SignalInfo("achievementsLoadFailed")
}

/**
 * Signals emitted by Leaderboards methods.
 */
object LeaderboardSignals {
    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.submitScore] method.
     *
     * @return `true` if the score is submitted. `false` otherwise. Also returns the id of the leaderboard.
     */
    val scoreSubmitted =
        SignalInfo("scoreSubmitted", Boolean::class.javaObjectType, String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadPlayerScore] method.
     *
     * @return The leaderboard id and a JSON with a [com.google.android.gms.games.leaderboard.LeaderboardScore](https://developers.google.com/android/reference/com/google/android/gms/games/leaderboard/LeaderboardScore).
     */
    val scoreLoaded = SignalInfo("scoreLoaded", String::class.java, String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadPlayerCenteredScores] method.
     *
     * @return The leaderboard id and a JSON with a [com.google.android.gms.games.LeaderboardsClient.LeaderboardScores](https://developers.google.com/android/reference/com/google/android/gms/games/LeaderboardsClient.LeaderboardScores).
     */
    val playerCenteredScoresLoaded =
        SignalInfo("playerCenteredScoresLoaded", String::class.java, String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadTopScores] method.
     *
     * @return The leaderboard id and a JSON with a [com.google.android.gms.games.LeaderboardsClient.LeaderboardScores](https://developers.google.com/android/reference/com/google/android/gms/games/LeaderboardsClient.LeaderboardScores).
     */
    val topScoresLoaded = SignalInfo("topScoresLoaded", String::class.java, String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadAllLeaderboards] method.
     *
     * @return A JSON with a list of [com.google.android.gms.games.leaderboard.Leaderboard](https://developers.google.com/android/reference/com/google/android/gms/games/leaderboard/Leaderboard).
     */
    val allLeaderboardsLoaded = SignalInfo("allLeaderboardsLoaded", String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadLeaderboard] method.
     *
     * @return A JSON with a [com.google.android.gms.games.leaderboard.Leaderboard](https://developers.google.com/android/reference/com/google/android/gms/games/leaderboard/Leaderboard).
     */
    val leaderboardLoaded = SignalInfo("leaderboardLoaded", String::class.java)
}

/**
 * Signals emitted by Players methods.
 */
object PlayerSignals {
    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadFriends] method.
     *
     * @return A JSON with a list of [com.google.android.gms.games.Player](https://developers.google.com/android/reference/com/google/android/gms/games/Player).
     */
    val friendsLoaded = SignalInfo("friendsLoaded", String::class.java)

    /**
     * This signal is emitted when selecting a player in the search window that is being displayed after
     * calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.searchPlayer] method.
     *
     * @return A JSON with a [com.google.android.gms.games.Player](https://developers.google.com/android/reference/com/google/android/gms/games/Player).
     */
    val playerSearched = SignalInfo("playerSearched", String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadCurrentPlayer] method.
     *
     * @return A JSON with a [com.google.android.gms.games.Player](https://developers.google.com/android/reference/com/google/android/gms/games/Player).
     */
    val currentPlayerLoaded = SignalInfo("currentPlayerLoaded", String::class.java)
}

object SnapshotSignals {
    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.saveGame]
     * or [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.saveGameWithPolicy] method, after the
     * snapshot was committed. On any failure it is emitted with false. If a conflict has to be resolved,
     * [conflictEmitted] is emitted instead.
     *
     * @return A boolean indicating if the game was saved or not, and the name and description of the save file.
     */
    val gameSaved = SignalInfo(
        "gameSaved",
        Boolean::class.javaObjectType,
        String::class.java,
        String::class.java
    )

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadGame] method
     * or after selecting a saved game in the window opened by the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.showSavedGames] method.
     *
     * @return A [Dictionary] representing a [com.google.android.gms.games.snapshot.Snapshot](https://developers.google.com/android/reference/com/google/android/gms/games/snapshot/Snapshot) or null if the Snapshot wasn't found.
     */
    val gameLoaded = SignalInfo("gameLoaded", String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadGame] method
     * and the snapshot could not be read (network or server error, or unreadable data). Not emitted when the snapshot
     * does not exist: [gameLoaded] is then emitted with null.
     *
     * @return The name of the save file.
     */
    val gameLoadFailed = SignalInfo("gameLoadFailed", String::class.java)

    /**
     * This signal is emitted when saving or loading a game, whenever a conflict occurs.
     *
     * @return A [Dictionary] representing a [com.google.android.gms.games.SnapshotsClient.SnapshotConflict](https://developers.google.com/android/reference/com/google/android/gms/games/SnapshotsClient.SnapshotConflict), with an additional field `origin` which indicates whether the `SAVE` or `LOAD` method triggered this conflict.
     */
    val conflictEmitted = SignalInfo("conflictEmitted", String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.resolveConflict] method.
     * If another device changed the snapshot meanwhile, [conflictEmitted] is emitted again instead (origin `RESOLVE`).
     *
     * @return Whether the conflict was resolved, and the conflict id.
     */
    val conflictResolved = SignalInfo(
        "conflictResolved",
        Boolean::class.javaObjectType,
        String::class.java
    )

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadSnapshots] method.
     *
     * @return A [List] of [com.google.android.gms.games.snapshot.SnapshotMetadata](https://developers.google.com/android/reference/com/google/android/gms/games/snapshot/SnapshotMetadata).
     */
    val snapshotsLoaded = SignalInfo("snapshotsLoaded", String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadSnapshots]
     * method and the snapshots could not be loaded, right before [snapshotsLoaded] is emitted with null.
     */
    val snapshotsLoadFailed = SignalInfo("snapshotsLoadFailed")

    /**
     * This signal is emitted when calling the [deleteSnapshot] method.
     *
     * @return
     * - delete status: success (true or false)
     * - snapshotId: of deleted snapshot
     */
    val snapshotDeleted = SignalInfo(
        "snapshotDeleted",
        Boolean::class.javaObjectType,
        String::class.java
    )
}

/**
 * Signals emitted by Events methods.
 */
object EventsSignals {
    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadEvents] method.
     *
     * @return A JSON with the list of [com.google.android.gms.games.event.Event](https://developers.google.com/android/reference/com/google/android/gms/games/event/Event).
     */
    val eventsLoaded = SignalInfo("eventsLoaded", String::class.java)

    /**
     * This signal is emitted when calling the [com.jacobibanez.plugin.android.godotplaygameservices.GodotAndroidPlugin.loadEventsByIds] method.
     *
     * @return A JSON with the list of [com.google.android.gms.games.event.Event](https://developers.google.com/android/reference/com/google/android/gms/games/event/Event).
     */
    val eventsLoadedByIds = SignalInfo("eventsLoadedByIds", String::class.java)
}

object HelperSignals {
    /**
     * Fork: emitted when an image requested with loadImage is saved to the app's cache directory.
     *
     * @return The stored file's absolute path.
     */
    val imageStored = SignalInfo("imageStored", String::class.java)
}
