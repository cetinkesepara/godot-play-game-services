@icon("res://addons/GodotPlayGameServices/assets/icons/snapshots_client.svg")
class_name PlayGamesImagesClient extends Node
## Client that loads Google's images on request.
##
## The data returned by the other clients holds image URIs (for example
## [member PlayGamesLeaderboardScore.score_holder_icon_image_uri]): nothing is downloaded
## automatically. Use [method load_image] for the images you want to show.

## Signal emitted after an image requested with [method load_image] is saved to the device.
## Nothing is emitted if the image cannot be loaded.[br]
## [br]
## [param file_path]: The absolute path to the stored PNG file.
signal image_stored(file_path: String)

func _ready() -> void:
	_connect_signals()

func _connect_signals() -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().imageStored.connect(func(file_path: String):
			image_stored.emit(file_path)
		)

## Loads one image and saves it as a PNG into the app's cache folder (the system may
## clear it when storage is low).[br]
## [br]
## The method emits the [signal image_stored] signal.[br]
## [br]
## [param image_uri]: An image URI from the returned data.[br]
## [param file_name]: The file name to save the image as. Only the name part is used, so
## the file never leaves the cache folder. The same URI can always use the same name.
func load_image(image_uri: String, file_name: String) -> void:
	if PlayGamesPlugin.android_plugin():
		PlayGamesPlugin.android_plugin().loadImage(image_uri, file_name)