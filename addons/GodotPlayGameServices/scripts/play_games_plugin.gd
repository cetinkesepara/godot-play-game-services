class_name PlayGamesPlugin extends RefCounted
## Entry point to the Android plugin, without an autoload.
##
## The clients reach the Android plugin through this class. The plugin is found and
## initialized the first time it is needed, so calling [method initialize] yourself is
## optional (it is still useful to check whether the plugin is available).

## Name of the Android plugin singleton.
const PLUGIN_NAME := "GodotPlayGameServices"

enum PlayGamesPluginError {
	OK = 0,
	PLUGIN_NOT_FOUND = 1
}

## A helper JSON marshaller to safely access JSON data from the plugin.
static var json_marshaller := JsonMarshaller.new()

static var _android_plugin: Object
static var _searched := false

## Returns the Android plugin, initializing it the first time it is needed.[br]
## [br]
## Returns [code]null[/code] if the plugin is not available (for example in the
## editor or on other platforms).
static func android_plugin() -> Object:
	if not _searched:
		initialize()
	return _android_plugin

## Finds and initializes the Android plugin (only once).[br]
## [br]
## Returns [PlayGamesPluginError.OK] if the plugin is available, or
## [PlayGamesPluginError.PLUGIN_NOT_FOUND] otherwise.
static func initialize() -> PlayGamesPluginError:
	if _android_plugin == null and not _searched:
		_searched = true
		if Engine.has_singleton(PLUGIN_NAME):
			_android_plugin = Engine.get_singleton(PLUGIN_NAME)
			_android_plugin.initialize()
			print("GodotPlayGameServices plugin initialized successfully.")
		else:
			printerr("GodotPlayGameServices not found. Google Play Games Services will not work.")
	if _android_plugin == null:
		return PlayGamesPluginError.PLUGIN_NOT_FOUND
	return PlayGamesPluginError.OK

## Displays the given image in the given texture rectangle.[br]
## [br]
## [param texture_rect]: The texture rectangle control to display the image.[br]
## [param file_path]: The file path of the image.
static func display_image_in_texture_rect(texture_rect: TextureRect, file_path: String) -> void:
	if FileAccess.file_exists(file_path):
		var image := Image.load_from_file(file_path)
		texture_rect.texture = ImageTexture.create_from_image(image)
	else:
		print("File %s does not exist." % file_path)