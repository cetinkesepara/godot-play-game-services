@icon("res://addons/GodotPlayGameServices/assets/icons/snapshots_client.svg")
class_name PlayGamesSnapshotsClient extends Node
## Client with save and load games functionality.
##
## This autoload exposes methods and signals to save and load games in the Google cloud of the player.

## Signal emitted after calling the [method save_game] method, once the snapshot was committed ([code]false[/code] on
## any failure). If a conflict has to be resolved, [signal conflict_emitted] is emitted instead.[br]
## [br]
## [param is_saved]: Wheter if the game was saved or not.[br]
## [param save_data_name]: The save file name.[br]
## [param save_data_description]: The save file description.
signal game_saved(is_saved: bool, save_data_name: String, save_data_description: String)

## Signal emitted after calling the [method load_game] method or after selecting
## a saved game in the window presented after calling the [method show_saved_games]
## method.[br]
## [br]
## [param snapshot]: The loaded snapshot, or null if the snapshot wasn't found.
signal game_loaded(snapshot: PlayGamesSnapshot)

## Signal emitted after saving or loading a game, if a conflict is found.[br]
## [br]
## [param conflict]: The conflict containing and id and both conflicting snapshots.
signal conflict_emitted(conflict: PlayGamesSnapshotConflict)

## Signal emitted after calling the [method resolve_conflict] method. If another device changed the snapshot
## meanwhile, [signal conflict_emitted] is emitted again instead (origin [code]"RESOLVE"[/code]).[br]
## [br]
## [param is_resolved]: Whether the conflict was resolved.[br]
## [param conflict_id]: The id of the conflict.
signal conflict_resolved(is_resolved: bool, conflict_id: String)

## Signal emitted after calling the [method load_snapshots] method.[br]
## [br]
## [param snapshots]: The list of snapshots for the current signed in player.
signal snapshots_loaded(snapshots: Array[PlayGamesSnapshotMetadata])

## Signal emitted after calling the [method load_game] method when the snapshot could not be read (network or
## server error, or unreadable data). Not emitted when the snapshot does not exist: [signal game_loaded] is then
## emitted with null.[br]
## [br]
## [param file_name]: The save file name.
signal game_load_failed(file_name: String)

## Signal emitted after calling the [method load_snapshots] method when the snapshots could not be loaded, right
## before [signal snapshots_loaded] is emitted with an empty array.
signal snapshots_load_failed

## Signal emitted after calling the [method delete_snapshot] method.[br]
## [br]
## [param is_deleted]: Whether the snapshot was deleted.[br]
## [param snapshot_id]: The snapshot identifier.
signal snapshot_deleted(is_deleted: bool, snapshot_id: String)

## How Google resolves a conflict between two versions of a snapshot (Google's [code]RESOLUTION_POLICY_[/code]
## constants). With [constant MANUAL] nothing is chosen for you: [signal conflict_emitted] is emitted and the
## conflict must be resolved with [method resolve_conflict], otherwise the snapshot stays in conflict.
enum ResolutionPolicy {
	MANUAL = -1, ## Emit [signal conflict_emitted] and let the game choose.
	LONGEST_PLAYTIME = 1, ## Keep the version with the longest played time.
	LAST_KNOWN_GOOD = 2, ## Keep the last known good version from the server.
	MOST_RECENTLY_MODIFIED = 3, ## Keep the most recently modified version.
	HIGHEST_PROGRESS = 4, ## Keep the version with the highest progress value.
}

func _ready() -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().gameSaved.connect(
			func(is_saved: bool, save_data_name: String, save_data_description: String):
				game_saved.emit(is_saved, save_data_name, save_data_description)
		)
		PlayGamesPlugin.android_plugin().gameLoaded.connect(func(json_data: String):
			var safe_dictionary := PlayGamesPlugin.json_marshaller.safe_parse_dictionary(json_data)
			if safe_dictionary.is_empty():
				game_loaded.emit(null)
			else:
				game_loaded.emit(PlayGamesSnapshot.new(safe_dictionary))
		)
		PlayGamesPlugin.android_plugin().gameLoadFailed.connect(func(file_name: String) -> void:
			game_load_failed.emit(file_name)
		)
		PlayGamesPlugin.android_plugin().conflictEmitted.connect(func(json_data: String):
			var safe_dictionary := PlayGamesPlugin.json_marshaller.safe_parse_dictionary(json_data)
			conflict_emitted.emit(PlayGamesSnapshotConflict.new(safe_dictionary))
		)
		PlayGamesPlugin.android_plugin().conflictResolved.connect(func(is_resolved: bool, conflict_id: String) -> void:
			conflict_resolved.emit(is_resolved, conflict_id)
		)
		PlayGamesPlugin.android_plugin().snapshotsLoaded.connect(func(json_data: String):
			var safe_array := PlayGamesPlugin.json_marshaller.safe_parse_array(json_data)
			var snapshots: Array[PlayGamesSnapshotMetadata] = []
			for dictionary: Dictionary in safe_array:
				snapshots.append(PlayGamesSnapshotMetadata.new(dictionary))
			snapshots_loaded.emit(snapshots)
		)
		PlayGamesPlugin.android_plugin().snapshotsLoadFailed.connect(func() -> void:
			snapshots_load_failed.emit()
		)
		PlayGamesPlugin.android_plugin().snapshotDeleted.connect(func(is_deleted: bool, snapshot_id: String) -> void:
			snapshot_deleted.emit(is_deleted, snapshot_id)
		)

## Opens a new window to display the saved games for the current player. If you select
## a saved game, the [signal game_loaded] signal will be emitted.[br]
## [br]
## [param title]: The title to display in the action bar of the returned Activity.[br]
## [param allow_add_button]: Whether or not to display a "create new snapshot" option in the selection UI.[br]
## [param allow_delete]: Whether or not to provide a delete overflow menu option for each snapshot in the selection UI.[br]
## [param max_snapshots]: The maximum number of snapshots to display in the UI. Use [constant DISPLAY_LIMIT_NONE] to display all snapshots.
func show_saved_games(
	title: String,
	allow_add_button: bool,
	allow_delete: bool,
	max_snapshots: int
) -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().showSavedGames(title, allow_add_button, allow_delete, max_snapshots)

## Saves game data to the Google Cloud.[br]
## [br]
## This method emits the [signal game_saved] signal.[br]
## [br]
## [param file_name]: The name of the save file. Must be between 1 and 100 non-URL-reserved characters (a-z, A-Z, 0-9, or the symbols "-", ".", "_", or "~").[br]
## [param description]: The description of the save, shown in the window of [method show_saved_games].[br]
## [param save_data]: The saved data of the game, as bytes.[br]
## [param played_time_millis]: Optional. The played time of this snapshot in milliseconds.[br]
## [param progress_value]: Optional. The progress value for this snapshot.[br]
## [param resolution_policy]: Optional. How a conflict is resolved, [enum ResolutionPolicy]. With
## [constant ResolutionPolicy.MANUAL] a conflict emits [signal conflict_emitted] instead of [signal game_saved].
func save_game(
	file_name: String,
	description: String,
	save_data: PackedByteArray,
	played_time_millis: int = 0,
	progress_value: int = 0,
	resolution_policy := ResolutionPolicy.HIGHEST_PROGRESS,
) -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().saveGameWithPolicy(
			file_name, description, save_data, played_time_millis, progress_value, resolution_policy
		)

## Loads game data from the Google Cloud.[br]
## [br]
## This method emits the [signal game_loaded] signal.[br]
## [br]
## [param file_name]: The name of the save file. Must be between 1 and 100 non-URL-reserved characters (a-z, A-Z, 0-9, or the symbols "-", ".", "_", or "~").[br]
## [param create_if_not_found]: False by default. If true, the snapshot will be created if one cannot be found.[br]
## [param resolution_policy]: Optional. How a conflict is resolved, [enum ResolutionPolicy]. With
## [constant ResolutionPolicy.MANUAL] a conflict emits [signal conflict_emitted] instead of [signal game_loaded].
func load_game(
	file_name: String,
	create_if_not_found := false,
	resolution_policy := ResolutionPolicy.MOST_RECENTLY_MODIFIED,
) -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().loadGameWithPolicy(file_name, create_if_not_found, resolution_policy)

## Resolves a conflict received with [signal conflict_emitted] by keeping one of its two snapshots whole.[br]
## [br]
## This method emits the [signal conflict_resolved] signal, or [signal conflict_emitted] again if another device
## changed the snapshot meanwhile.[br]
## [br]
## [param conflict_id]: The id of the conflict ([member PlayGamesSnapshotConflict.conflict_id]).[br]
## [param use_server_snapshot]: True keeps [member PlayGamesSnapshotConflict.server_snapshot], false keeps
## [member PlayGamesSnapshotConflict.conflicting_snapshot].
func resolve_conflict(conflict_id: String, use_server_snapshot: bool) -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().resolveConflict(conflict_id, use_server_snapshot)

## Loads the list of [SnapshotMetadata] of the current signed in player.[br]
## [br]
## This method emits the [signal snapshots_loaded] signal.[br]
## [br]
## [param force_reload]: If true, this call will clear any locally cached 
## data and attempt to fetch the latest data from the server. Send it set to [code]true[/code]
## the first time, and [code]false[/code] in subsequent calls, or when you want
## to clear the cache.
func load_snapshots(force_reload: bool) -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().loadSnapshots(force_reload)

## Deletes a snapshot. This will delete the data of the snapshot locally and on the server.[br]
## [br]
## This method emits the [signal snapshot_deleted] signal.[br]
## [br]
## [param snapshot_id]: The snapshot identifier.
func delete_snapshot(snapshot_id: String) -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().deleteSnapshot(snapshot_id)
