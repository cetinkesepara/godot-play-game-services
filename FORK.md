# Fork changes

Changes are listed per fork version, newest first.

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