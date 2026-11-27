extends Node
## Optional autoload of the plugin.
##
## Kept for projects that already use [code]GodotPlayGameServices[/code]. Everything
## is forwarded to [PlayGamesPlugin], which works without this autoload. The autoload
## is added only when the project setting [code]godot_play_game_services/add_autoload[/code]
## is on.

## Signal emitted after an image requested with [code]loadImage[/code] is saved to the device.[br]
## [br]
## [param file_path]: The absolute path to the stored file.
signal image_stored(file_path: String)

enum PlayGamesPluginError {
	OK = 0,
	PLUGIN_NOT_FOUND = 1
}

## Main entry point to the android plugin (see [method PlayGamesPlugin.android_plugin]).
var android_plugin: Object:
	get:
		return PlayGamesPlugin.android_plugin()

## A helper JSON marshaller to safely access JSON data from the plugin.
var json_marshaller: JsonMarshaller:
	get:
		return PlayGamesPlugin.json_marshaller

## Initializes the plugin. Optional: the clients initialize it themselves when needed.[br]
## [br]
## Returns [PlayGamesPluginError.OK] if the plugin is available, or
## [PlayGamesPluginError.PLUGIN_NOT_FOUND] otherwise.
func initialize() -> PlayGamesPluginError:
	if PlayGamesPlugin.initialize() != PlayGamesPlugin.PlayGamesPluginError.OK:
		return PlayGamesPluginError.PLUGIN_NOT_FOUND
	if not android_plugin.imageStored.is_connected(_on_image_stored):
		android_plugin.imageStored.connect(_on_image_stored)
	return PlayGamesPluginError.OK

## Displays the given image in the given texture rectangle (see
## [method PlayGamesPlugin.display_image_in_texture_rect]).
func display_image_in_texture_rect(texture_rect: TextureRect, file_path: String) -> void:
	PlayGamesPlugin.display_image_in_texture_rect(texture_rect, file_path)

func _on_image_stored(file_path: String) -> void:
	image_stored.emit(file_path)