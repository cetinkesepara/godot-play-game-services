package com.jacobibanez.plugin.android.godotplaygameservices.snapshots

import android.app.Activity
import android.content.Intent
import android.util.Log
import androidx.core.app.ActivityCompat
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.SnapshotsClient
import com.google.android.gms.games.SnapshotsClient.EXTRA_SNAPSHOT_METADATA
import com.google.android.gms.games.SnapshotsClient.RESOLUTION_POLICY_HIGHEST_PROGRESS
import com.google.android.gms.games.SnapshotsClient.RESOLUTION_POLICY_LAST_KNOWN_GOOD
import com.google.android.gms.games.SnapshotsClient.RESOLUTION_POLICY_LONGEST_PLAYTIME
import com.google.android.gms.games.SnapshotsClient.RESOLUTION_POLICY_MANUAL
import com.google.android.gms.games.SnapshotsClient.RESOLUTION_POLICY_MOST_RECENTLY_MODIFIED
import com.jacobibanez.plugin.android.godotplaygameservices.signals.SnapshotSignals.conflictResolved
import com.google.android.gms.games.SnapshotsClient.SnapshotConflict
import com.google.android.gms.games.snapshot.SnapshotMetadata
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import com.google.gson.Gson
import com.jacobibanez.plugin.android.godotplaygameservices.BuildConfig.GODOT_PLUGIN_NAME
import com.jacobibanez.plugin.android.godotplaygameservices.signals.SnapshotSignals.conflictEmitted
import com.jacobibanez.plugin.android.godotplaygameservices.signals.SnapshotSignals.snapshotDeleted
import com.jacobibanez.plugin.android.godotplaygameservices.signals.SnapshotSignals.gameLoaded
import com.jacobibanez.plugin.android.godotplaygameservices.signals.SnapshotSignals.gameSaved
import com.jacobibanez.plugin.android.godotplaygameservices.signals.SnapshotSignals.snapshotsLoaded
import com.jacobibanez.plugin.android.godotplaygameservices.signals.SnapshotSignals.gameLoadFailed
import com.jacobibanez.plugin.android.godotplaygameservices.signals.SnapshotSignals.snapshotsLoadFailed
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import org.godotengine.godot.Dictionary
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin.emitSignal

private enum class Origin {
    SAVE, LOAD, RESOLVE
}

class SnapshotsProxy(
    private val godot: Godot,
    private val snapshotsClient: SnapshotsClient = PlayGames.getSnapshotsClient(godot.getActivity()!!)
) {
    private val tag = SnapshotsProxy::class.java.simpleName

    private val showSavedGamesRequestCode = 9010
    private val snapshotNotFoundCode = 26570

    private val pendingConflicts = ConcurrentHashMap<String, SnapshotConflict>()

    private val resolutionPolicies = setOf(
        RESOLUTION_POLICY_MANUAL,
        RESOLUTION_POLICY_LONGEST_PLAYTIME,
        RESOLUTION_POLICY_LAST_KNOWN_GOOD,
        RESOLUTION_POLICY_MOST_RECENTLY_MODIFIED,
        RESOLUTION_POLICY_HIGHEST_PROGRESS
    )

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == showSavedGamesRequestCode && resultCode == Activity.RESULT_OK) {
            data?.let { intent ->
                if (intent.hasExtra(EXTRA_SNAPSHOT_METADATA)) {
                    val snapshotMetadata = intent.extras
                        ?.get(EXTRA_SNAPSHOT_METADATA) as SnapshotMetadata
                    loadGame(snapshotMetadata.uniqueName, false, RESOLUTION_POLICY_MOST_RECENTLY_MODIFIED)
                }
            }
        }
    }

    fun showSavedGames(
        title: String,
        allowAddButton: Boolean,
        allowDelete: Boolean,
        maxSnapshots: Int
    ) {
        Log.d(tag, "Showing save games")
        snapshotsClient.getSelectSnapshotIntent(title, allowAddButton, allowDelete, maxSnapshots)
            .addOnSuccessListener { intent ->
                ActivityCompat.startActivityForResult(
                    godot.getActivity()!!, intent,
                    showSavedGamesRequestCode, null
                )
            }
    }

    fun saveGame(
        fileName: String,
        description: String,
        saveData: ByteArray,
        playedTimeMillis: Long,
        progressValue: Long,
        resolutionPolicy: Int
    ) {
        Log.d(tag, "Saving game data with name $fileName and description ${description}.")
        if (resolutionPolicy !in resolutionPolicies) {
            Log.e(tag, "Unknown resolution policy $resolutionPolicy for saving $fileName.")
            emitSaveResult(false, fileName, description)
            return
        }
        snapshotsClient.open(fileName, true, resolutionPolicy)
            .addOnSuccessListener { dataOrConflict ->
                if (dataOrConflict.isConflict) {
                    handleConflict(Origin.SAVE, dataOrConflict.conflict) {
                        emitSaveResult(false, fileName, description)
                    }
                    return@addOnSuccessListener
                }
                val snapshot = dataOrConflict.data
                if (snapshot == null) {
                    Log.e(tag, "Snapshot $fileName opened without data.")
                    emitSaveResult(false, fileName, description)
                    return@addOnSuccessListener
                }
                if (!snapshot.snapshotContents.writeBytes(saveData)) {
                    Log.e(tag, "Could not write the data of snapshot $fileName.")
                    snapshotsClient.discardAndClose(snapshot)
                    emitSaveResult(false, fileName, description)
                    return@addOnSuccessListener
                }
                val metadata = SnapshotMetadataChange.Builder().apply {
                    setDescription(description)
                    setPlayedTimeMillis(playedTimeMillis)
                    setProgressValue(progressValue)
                }.build()

                snapshotsClient.commitAndClose(snapshot, metadata)
                    .addOnCompleteListener { task ->
                        if (!task.isSuccessful) {
                            Log.e(tag, "Failed to commit snapshot $fileName. Cause: ${task.exception}")
                        }
                        emitSaveResult(task.isSuccessful, fileName, description)
                    }
            }
            .addOnFailureListener { exception ->
                Log.e(tag, "Failed to open snapshot $fileName for saving. Cause: $exception")
                emitSaveResult(false, fileName, description)
            }
    }

    private fun emitSaveResult(isSaved: Boolean, fileName: String, description: String) {
        emitSignal(godot, GODOT_PLUGIN_NAME, gameSaved, isSaved, fileName, description)
    }

    fun loadGame(fileName: String, createIfNotFound: Boolean, resolutionPolicy: Int) {
        Log.d(tag, "Loading snapshot with name $fileName.")
        if (resolutionPolicy !in resolutionPolicies) {
            Log.e(tag, "Unknown resolution policy $resolutionPolicy for loading $fileName.")
            emitSignal(godot, GODOT_PLUGIN_NAME, gameLoadFailed, fileName)
            return
        }
        snapshotsClient.open(fileName, createIfNotFound, resolutionPolicy)
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    val exception = task.exception
                    if (exception is ApiException && exception.statusCode == snapshotNotFoundCode) {
                        Log.d(tag, "Snapshot $fileName not found.")
                        emitSignal(godot, GODOT_PLUGIN_NAME, gameLoaded, Gson().toJson(null))
                    } else {
                        Log.e(tag, "Error while opening Snapshot $fileName for loading. Cause: $exception")
                        emitSignal(godot, GODOT_PLUGIN_NAME, gameLoadFailed, fileName)
                    }
                    return@addOnCompleteListener
                }
                val dataOrConflict = task.result
                if (dataOrConflict.isConflict) {
                    handleConflict(Origin.LOAD, dataOrConflict.conflict) {
                        emitSignal(godot, GODOT_PLUGIN_NAME, gameLoadFailed, fileName)
                    }
                    return@addOnCompleteListener
                }
                val snapshot = dataOrConflict.data
                if (snapshot == null) {
                    Log.e(tag, "Snapshot $fileName opened without data.")
                    emitSignal(godot, GODOT_PLUGIN_NAME, gameLoadFailed, fileName)
                    return@addOnCompleteListener
                }
                val json = try {
                    Gson().toJson(fromSnapshot(godot, snapshot))
                } catch (exception: IOException) {
                    Log.e(tag, "Could not read the data of snapshot $fileName. Cause: $exception")
                    null
                } finally {
                    snapshotsClient.discardAndClose(snapshot)
                }
                if (json == null) {
                    emitSignal(godot, GODOT_PLUGIN_NAME, gameLoadFailed, fileName)
                } else {
                    emitSignal(godot, GODOT_PLUGIN_NAME, gameLoaded, json)
                }
            }
    }

    fun resolveConflict(conflictId: String, useServerSnapshot: Boolean) {
        val conflict = pendingConflicts.remove(conflictId)
        if (conflict == null) {
            Log.e(tag, "No open conflict with id $conflictId.")
            emitSignal(godot, GODOT_PLUGIN_NAME, conflictResolved, false, conflictId)
            return
        }
        val chosen = if (useServerSnapshot) conflict.snapshot else conflict.conflictingSnapshot
        Log.d(tag, "Resolving conflict $conflictId (server snapshot: $useServerSnapshot).")
        snapshotsClient.resolveConflict(conflictId, chosen)
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Log.e(tag, "Failed to resolve conflict $conflictId. Cause: ${task.exception}")
                    emitSignal(godot, GODOT_PLUGIN_NAME, conflictResolved, false, conflictId)
                    return@addOnCompleteListener
                }
                val dataOrConflict = task.result
                if (dataOrConflict.isConflict) {
                    handleConflict(Origin.RESOLVE, dataOrConflict.conflict) {
                        emitSignal(godot, GODOT_PLUGIN_NAME, conflictResolved, false, conflictId)
                    }
                    return@addOnCompleteListener
                }
                dataOrConflict.data?.let { snapshotsClient.discardAndClose(it) }
                emitSignal(godot, GODOT_PLUGIN_NAME, conflictResolved, true, conflictId)
            }
    }

    fun loadSnapshots(forceReload: Boolean) {
        Log.d(tag, "Loading snapshots")
        snapshotsClient.load(forceReload).addOnCompleteListener { task ->
            val buffer = if (task.isSuccessful) task.result.get() else null
            if (buffer == null) {
                Log.e(tag, "Failed to load snapshots. Cause: ${task.exception}", task.exception)
                emitSignal(godot, GODOT_PLUGIN_NAME, snapshotsLoadFailed)
                emitSignal(godot, GODOT_PLUGIN_NAME, snapshotsLoaded, Gson().toJson(null))
                return@addOnCompleteListener
            }
            Log.d(tag, "Snapshots loaded successfully. Data is stale? ${task.result.isStale}")
            val result: List<Dictionary> = buffer.map { snapshotMetadata ->
                fromSnapshotMetadata(godot, snapshotMetadata)
            }.toList()
            buffer.release()
            emitSignal(godot, GODOT_PLUGIN_NAME, snapshotsLoaded, Gson().toJson(result))
        }
    }

    fun deleteSnapshot(snapshotId: String) {
        Log.d(tag, "Attempting to delete snapshot with id: $snapshotId")
        snapshotsClient.load(true)
            .addOnSuccessListener { annotatedData ->
                val buffer = annotatedData.get()
                if (buffer == null) {
                    Log.e(tag, "Snapshot list came back empty before deleting $snapshotId")
                    emitDeleteResult(false, snapshotId)
                    return@addOnSuccessListener
                }
                val snapshotMetadata = buffer.firstOrNull { it.snapshotId == snapshotId }?.freeze()
                buffer.release()
                if (snapshotMetadata != null) {
                    performDelete(snapshotMetadata)
                } else {
                    Log.w(tag, "Snapshot with id $snapshotId not found")
                    emitDeleteResult(false, snapshotId)
                }
            }
            .addOnFailureListener { e ->
                Log.e(tag, "Failed to load snapshots before delete", e)
                emitDeleteResult(false, snapshotId)
            }
    }

    private fun performDelete(metadata: SnapshotMetadata) {
        snapshotsClient.delete(metadata)
            .addOnSuccessListener { deletedSnapshotId ->
                Log.d(tag, "Successfully deleted snapshot: $deletedSnapshotId")
                emitDeleteResult(true, deletedSnapshotId)
            }
            .addOnFailureListener { e ->
                Log.e(tag, "Failed to delete snapshot ${metadata.snapshotId}", e)
                emitDeleteResult(false, metadata.snapshotId)
            }
    }

    private fun emitDeleteResult(success: Boolean, snapshotId: String) {
        emitSignal(
            godot,
            GODOT_PLUGIN_NAME,
            snapshotDeleted,
            success,
            snapshotId
        )
    }

    private fun handleConflict(origin: Origin, conflict: SnapshotConflict?, onUnreadable: () -> Unit) {
        if (conflict == null) {
            Log.e(tag, "A conflict was reported without its data (${origin.name}).")
            onUnreadable()
            return
        }
        val json = try {
            Gson().toJson(fromConflict(godot, origin.name, conflict))
        } catch (exception: IOException) {
            Log.e(tag, "Could not read the snapshots of conflict ${conflict.conflictId}. Cause: $exception")
            null
        }
        if (json == null) {
            onUnreadable()
            return
        }
        pendingConflicts[conflict.conflictId] = conflict
        Log.w(
            tag, "Conflict ${conflict.conflictId} on snapshot " +
                    "${conflict.snapshot.metadata.uniqueName} (${origin.name})."
        )
        emitSignal(godot, GODOT_PLUGIN_NAME, conflictEmitted, json)
    }
}
