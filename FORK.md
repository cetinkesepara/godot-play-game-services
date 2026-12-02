# Fork changes

Changes are listed per fork version, newest first.

## ck-v1.3.0
Builds on `ck-v1.2.0`.

### Saved games you can trust

#### Why
`save_game` emitted `game_saved(true)` right after starting the commit, before Google answered, and never emitted
`false`: a failed save looked saved, and a failure while opening the snapshot gave no answer at all. `load_game`
answered only "not found" and stayed silent on every other error, so a game could not tell "no save in the cloud"
from "the cloud could not be read". Opened snapshots were never closed. The contents travelled as a JSON array of
signed bytes. Conflicts were always resolved automatically (and differently for saving and loading), and a conflict
that reached the game could not be resolved: there was no method for it.

#### What changed
- **`game_saved` is emitted after the commit**, with `false` on any failure (opening, writing or committing).
- **New signal `game_load_failed(file_name)`**: `load_game` now has three answers: `game_loaded(snapshot)`,
  `game_loaded(null)` when the snapshot does not exist, and `game_load_failed` when it could not be read.
- **Snapshots are closed** after they are read (`discardAndClose`), as Google's API asks.
- **Contents travel as Base64.** `PlayGamesSnapshot.content` is still a `PackedByteArray`.
- **Choose how conflicts are resolved.** `save_game` and `load_game` take an optional `resolution_policy`
  (`PlayGamesSnapshotsClient.ResolutionPolicy`). The defaults are the old ones (`HIGHEST_PROGRESS` for saving,
  `MOST_RECENTLY_MODIFIED` for loading), so nothing changes unless you pass one. With `MANUAL`, every conflict
  emits `conflict_emitted` and must be resolved with the new `resolve_conflict(conflict_id, use_server_snapshot)`,
  which emits `conflict_resolved(is_resolved, conflict_id)` (or `conflict_emitted` again, origin `RESOLVE`, if
  another device changed the snapshot meanwhile). Conflicts that an automatic policy could not resolve can now be
  resolved too. On the Android side the old `saveGame` / `loadGame` keep their parameters; the new
  `saveGameWithPolicy` / `loadGameWithPolicy` take the policy.
- **New signal `snapshots_load_failed`**, emitted when `load_snapshots` fails, right before `snapshots_loaded` is
  emitted with an empty array (before, the plugin could also crash on an empty result).
- **`delete_snapshot` answers on the GDScript side**: new signal `snapshot_deleted(is_deleted, snapshot_id)` (the
  Android signal existed but the client never connected it). Every path answers, and the snapshot list is released.

> [!WARNING]
> With `ResolutionPolicy.MANUAL`, always resolve the conflicts you receive. An unresolved snapshot stays in conflict,
> and every later save of it emits `conflict_emitted` again instead of saving.

#### Example
```gdscript
@onready var snapshots: PlayGamesSnapshotsClient = $PlayGamesSnapshotsClient

func _ready() -> void:
	snapshots.game_loaded.connect(_on_game_loaded)
	snapshots.game_load_failed.connect(_on_game_load_failed)
	snapshots.conflict_emitted.connect(_on_conflict)
	snapshots.load_game("progress", false, PlayGamesSnapshotsClient.ResolutionPolicy.MANUAL)

func _on_game_loaded(snapshot: PlayGamesSnapshot) -> void:
	if snapshot == null:
		print("No save in the cloud yet.")
	else:
		print("Loaded %d bytes." % snapshot.content.size())

func _on_game_load_failed(_file_name: String) -> void:
	print("The cloud could not be read: try again later, never treat it as \"no save\".")

func _on_conflict(conflict: PlayGamesSnapshotConflict) -> void:
	# Look at both versions (conflict.server_snapshot, conflict.conflicting_snapshot) and keep one.
	snapshots.resolve_conflict(conflict.conflict_id, true)
```

## ck-v1.2.0
Builds on `ck-v1.1.0`.

### Achievement results you can trust

#### Why
`unlock_achievement`, `increment_achievement` and `set_achievement_steps` answer with `achievement_unlocked(is_unlocked, id)`.
`false` means both "the request failed" and "the steps were saved but the achievement is not unlocked yet", so a game
cannot tell a failed request from a successful one. In the same way, `load_achievements` answers a failed load with an
empty list, which looks like a game with no achievements.

#### What changed
- **New signal `achievement_updated(succeeded, is_unlocked, achievement_id)`** on `PlayGamesAchievementsClient`,
  emitted together with `achievement_unlocked` by the three methods above. `succeeded` is `true` when the server
  accepted the update; `is_unlocked` tells whether the achievement is now unlocked (`false` when the request failed).
  `achievement_unlocked` is unchanged.
- **New signal `achievements_load_failed`**, emitted when `load_achievements` fails, right before `achievements_loaded`
  is emitted with an empty array.
- **Data buffers are released.** The buffers returned by Google for achievements, all leaderboards and friends were
  never released; they are now released after use, as Google's API asks.
- **Errors are logged** when the achievements screen (and the leaderboard screens) cannot be opened. Before, nothing
  happened and nothing was logged.

#### Example
```gdscript
@onready var achievements: PlayGamesAchievementsClient = $PlayGamesAchievementsClient

func _ready() -> void:
	achievements.achievement_updated.connect(_on_achievement_updated)
	achievements.set_achievement_steps("CgkI...", 37)

func _on_achievement_updated(succeeded: bool, is_unlocked: bool, achievement_id: String) -> void:
	if not succeeded:
		return  # Not saved (offline, signed out...): try again later.
	print("%s saved, unlocked: %s" % [achievement_id, is_unlocked])
```

## ck-v1.1.0
Builds on `ck-v1.0.0` (upstream `v3.4.0`).

### The autoload is optional

#### Why
The original plugin always adds the `GodotPlayGameServices` autoload, and every client reaches the Android plugin
through it. The autoload is stored in `project.godot`, which goes into every export. In a project that also exports
to another platform (for example iOS) and excludes this plugin's folder there, Godot reports an error at startup
because the autoload's script is missing.

#### What changed
- **New project setting `godot_play_game_services/add_autoload`** (Project Settings > General, on by default).
  Turn it off and the plugin removes the autoload; turn it on and it is added again. Nothing changes for projects
  that keep it on.

  ![The add_autoload project setting](docs/images/fork/add_autoload_setting.png)

- **New class `PlayGamesPlugin`.** The entry point to the Android plugin without an autoload:
  `PlayGamesPlugin.android_plugin()`, `PlayGamesPlugin.initialize()`, `PlayGamesPlugin.json_marshaller`,
  `PlayGamesPlugin.display_image_in_texture_rect()`. All clients use it, and the autoload forwards to it.
- **No manual initialization needed.** The Android plugin is found and initialized the first time a client needs it,
  so the clients work even if `initialize()` is never called. (Before, a client added before `initialize()` was
  called never connected its signals.)
- **New client `PlayGamesImagesClient`** with `load_image(image_uri, file_name)` and the `image_stored(file_path)`
  signal, the typed way to use `loadImage` from `ck-v1.0.0`.

  ![PlayGamesImagesClient in the Create Node dialog](docs/images/fork/images_client.png)

- **Safer Game ID export.** Only Android exports write the Game ID (other platforms no longer log a "Game id is
  empty" error), the strings file is opened with a `res://` based path (no longer depends on the working directory),
  and a clear error is shown if the Android build template is missing.

> [!TIP]
> With the autoload off, excluding `addons/GodotPlayGameServices/*` from another platform's export leaves no trace
> of the plugin in that package: Godot 4.7 also removes the excluded scripts' `class_name` entries from the
> exported global class list.

#### Migrating from the autoload
Only needed if you turn the autoload off; with it on, code using `GodotPlayGameServices` keeps working.

| Before | Now |
|---|---|
| `GodotPlayGameServices.android_plugin` | `PlayGamesPlugin.android_plugin()` |
| `GodotPlayGameServices.json_marshaller` | `PlayGamesPlugin.json_marshaller` |
| `GodotPlayGameServices.initialize()` | not needed (or `PlayGamesPlugin.initialize()`) |
| `GodotPlayGameServices.image_stored` | `PlayGamesImagesClient.image_stored` |

#### Example
```gdscript
@onready var _leaderboards: PlayGamesLeaderboardsClient = $PlayGamesLeaderboardsClient
@onready var _images: PlayGamesImagesClient = $PlayGamesImagesClient

func _ready() -> void:
	_leaderboards.top_scores_loaded.connect(_on_top_scores_loaded)
	_images.image_stored.connect(_on_image_stored)

func _on_top_scores_loaded(_leaderboard_id: String, scores: PlayGamesLeaderboardScores) -> void:
	for score: PlayGamesLeaderboardScore in scores.scores:
		var uri := score.score_holder_icon_image_uri
		if not uri.is_empty():
			_images.load_image(uri, "avatar_%s.png" % uri.md5_text())

func _on_image_stored(path: String) -> void:
	var texture := ImageTexture.create_from_image(Image.load_from_file(path))
	# Show the texture…
```

## ck-v1.0.0
Based on upstream `v3.4.0`.

### Images are loaded only on request

#### Why
In the original plugin, every call that returns data with images (leaderboard scores, players, achievements,
snapshots, events, games) downloads **all** of those images and writes them as PNG files into the app's
permanent `user://` folder. The files are never deleted and are downloaded again on every call.

For a single score row this can be up to 6 images (two avatar sizes and up to four profile images, including
banners). Reading a top-25 leaderboard can download more than a hundred files every time, even if the game
shows only small avatars or no images at all.

#### What changed
- **No automatic downloads.** Image fields in the returned JSON (`scoreHolderIconImageUri`, `iconImageUri`,
  `hiResImageUri`, `revealedImageUri`, `coverImageUri`, …) now contain Google's image **URI** instead of a
  `user://` file path. Nothing is downloaded or written until you ask for it.
- **New method `loadImage(uri: String, fileName: String)`.** Loads one image and saves it as a PNG into the app's
  **cache** folder (the system may clear it when storage is low). When the file is written, the existing
  `imageStored(path)` signal is emitted with the file's **absolute path**. If the image cannot be loaded, no
  signal is emitted. Only the name part of `fileName` is used, so files never leave the cache folder.

> [!NOTE]
> The plugin's GDScript wrappers were not changed: their image properties now hold URIs, and they have no
> `loadImage` helper. Call the Android plugin directly as shown below.

#### Example
```gdscript
var plugin := Engine.get_singleton("GodotPlayGameServices")

func _ready() -> void:
	plugin.connect("topScoresLoaded", _on_top_scores_loaded)
	plugin.connect("imageStored", _on_image_stored)

func _on_top_scores_loaded(_leaderboard_id: String, json: String) -> void:
	var data: Dictionary = JSON.parse_string(json)
	for score: Dictionary in data.get("scores", []):
		var uri: String = score.get("scoreHolderIconImageUri", "")
		if not uri.is_empty():
			# Request only the images you show; the same URI always gets the same file name.
			plugin.loadImage(uri, "avatar_%s.png" % uri.md5_text())

func _on_image_stored(path: String) -> void:
	var texture := ImageTexture.create_from_image(Image.load_from_file(path))
	# Show the texture…
```