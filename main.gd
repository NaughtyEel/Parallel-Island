extends Node
## 主路由：标题 / 游戏 / 分支树 三个界面互相切换。

const TitleScreen = preload("res://ui/title_screen.gd")
const GameScreen = preload("res://ui/game_screen.gd")
const BranchTreeScreen = preload("res://ui/branch_tree_screen.gd")
const ArchiveScreen = preload("res://ui/archive_screen.gd")
const SettingsScreen = preload("res://ui/settings_screen.gd")

var screen: Control = null

func _ready() -> void:
	Game.router = self
	show_title()

func _input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		var is_f11: bool = (event.keycode == KEY_F11 or event.physical_keycode == KEY_F11)
		var is_alt_enter: bool = event.alt_pressed and (event.keycode == KEY_ENTER or event.keycode == KEY_KP_ENTER or event.physical_keycode == KEY_ENTER or event.physical_keycode == KEY_KP_ENTER)
		if is_f11 or is_alt_enter:
			Settings.toggle_fullscreen()
			get_viewport().set_input_as_handled()

func _clear() -> void:
	if screen != null and is_instance_valid(screen):
		screen.queue_free()
	screen = null

func show_title() -> void:
	_clear()
	screen = TitleScreen.new()
	add_child(screen)

func show_game(snapshot: Dictionary = {}) -> void:
	_clear()
	var g := GameScreen.new()
	g.pending_snapshot = snapshot
	add_child(g)
	screen = g

func show_archive() -> void:
	_clear()
	screen = ArchiveScreen.new()
	add_child(screen)
	screen = screen

func show_branch_tree() -> void:
	_clear()
	screen = BranchTreeScreen.new()
	add_child(screen)

func show_settings(on_return: Callable = Callable()) -> void:
	_clear()
	var s := SettingsScreen.new()
	s.on_return = on_return
	add_child(s)
	screen = s
