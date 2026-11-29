extends Node
## 极简 BGM 管理：按顺序查找 assets/audio/bgm/<id>.(ogg|wav|mp3)，有就循环播放，没有则静默停止。

const EXTS := ["ogg", "wav", "mp3"]

var current_id: String = ""
var _player: AudioStreamPlayer

func _ready() -> void:
	_player = AudioStreamPlayer.new()
	_player.volume_db = -8.0
	_player.finished.connect(_on_finished)
	add_child(_player)

func play(id: String) -> void:
	if id == "":
		return
	if current_id == id and _player.playing:
		return
	var path := _resolve_path(id)
	if path != "":
		var stream = load(path)
		if stream is AudioStream:
			current_id = id
			_player.stream = stream
			_player.play()
			return
	stop()

func _resolve_path(id: String) -> String:
	for ext in EXTS:
		var path := "res://assets/audio/bgm/%s.%s" % [id, ext]
		if ResourceLoader.exists(path):
			return path
	return ""

func _on_finished() -> void:
	if current_id != "" and _player.stream != null:
		_player.play()

func stop() -> void:
	current_id = ""
	_player.stop()

func current_track() -> String:
	return current_id
