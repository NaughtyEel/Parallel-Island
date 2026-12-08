extends Node
## 全局设置：字幕大小 / 文本速度 / 自动播放间隔 / 对话框透明度 / 快进与自动开关 / 窗口模式，存 user://settings.json。

signal changed

const PATH := "user://settings.json"
const SETTINGS_VERSION := 2

const DEFAULT_FONT_SIZE := 32
const DEFAULT_TEXT_SPEED := 1.0
const DEFAULT_AUTO_DELAY := 1.8
const DEFAULT_BOX_OPACITY := 0.75
const DEFAULT_CTRL_SKIP := true
const DEFAULT_KEEP_SKIP := false
const DEFAULT_KEEP_AUTO := false

var font_size: int = DEFAULT_FONT_SIZE
var text_speed: float = DEFAULT_TEXT_SPEED
var auto_delay: float = DEFAULT_AUTO_DELAY
var box_opacity: float = DEFAULT_BOX_OPACITY
var ctrl_skip: bool = DEFAULT_CTRL_SKIP
var keep_skip_after_choice: bool = DEFAULT_KEEP_SKIP
var keep_auto_after_choice: bool = DEFAULT_KEEP_AUTO
var fullscreen: bool = false

func _ready() -> void:
	load_settings()
	if fullscreen:
		call_deferred("apply_window_mode")

func load_settings() -> void:
	if not FileAccess.file_exists(PATH):
		return
	var f := FileAccess.open(PATH, FileAccess.READ)
	if f == null:
		return
	var d = JSON.parse_string(f.get_as_text())
	f.close()
	if d is Dictionary:
		var ver := int(d.get("version", 1))
		var loaded_size := int(d.get("font_size", font_size))
		if ver < SETTINGS_VERSION:
			loaded_size = int(round(loaded_size * 1.5))
		font_size = clampi(loaded_size, 20, 48)
		text_speed = clampf(float(d.get("text_speed", text_speed)), 0.5, 3.0)
		auto_delay = clampf(float(d.get("auto_delay", auto_delay)), 0.8, 4.0)
		box_opacity = clampf(float(d.get("box_opacity", box_opacity)), 0.0, 1.0)
		ctrl_skip = bool(d.get("ctrl_skip", ctrl_skip))
		keep_skip_after_choice = bool(d.get("keep_skip_after_choice", keep_skip_after_choice))
		keep_auto_after_choice = bool(d.get("keep_auto_after_choice", keep_auto_after_choice))
		fullscreen = bool(d.get("fullscreen", fullscreen))
		if ver < SETTINGS_VERSION:
			save_settings()

func save_settings() -> void:
	var f := FileAccess.open(PATH, FileAccess.WRITE)
	if f == null:
		return
	f.store_string(JSON.stringify({
		"version": SETTINGS_VERSION,
		"font_size": font_size,
		"text_speed": text_speed,
		"auto_delay": auto_delay,
		"box_opacity": snappedf(box_opacity, 0.01),
		"ctrl_skip": ctrl_skip,
		"keep_skip_after_choice": keep_skip_after_choice,
		"keep_auto_after_choice": keep_auto_after_choice,
		"fullscreen": fullscreen,
	}, "\t"))
	f.close()
	changed.emit()

func reset_defaults() -> void:
	font_size = DEFAULT_FONT_SIZE
	text_speed = DEFAULT_TEXT_SPEED
	auto_delay = DEFAULT_AUTO_DELAY
	box_opacity = DEFAULT_BOX_OPACITY
	ctrl_skip = DEFAULT_CTRL_SKIP
	keep_skip_after_choice = DEFAULT_KEEP_SKIP
	keep_auto_after_choice = DEFAULT_KEEP_AUTO
	fullscreen = false
	apply_window_mode()
	save_settings()

func is_fullscreen() -> bool:
	var w := get_window()
	if w == null:
		return fullscreen
	return w.mode == Window.MODE_FULLSCREEN or w.mode == Window.MODE_EXCLUSIVE_FULLSCREEN

func apply_window_mode() -> void:
	if DisplayServer.get_name() == "headless":
		return
	var w := get_window()
	if w == null:
		return
	w.mode = Window.MODE_FULLSCREEN if fullscreen else Window.MODE_WINDOWED

func toggle_fullscreen() -> void:
	set_fullscreen(not is_fullscreen())

func set_fullscreen(enabled: bool) -> void:
	fullscreen = enabled
	apply_window_mode()
	save_settings()
