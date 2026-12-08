extends Control

const Kit = preload("res://ui/kit.gd")
## 标题 / 新游戏 / 继续 / 分支树 / 设置。

var _overlay: Control = null

func _ready() -> void:
	Kit.full(self)
	_build()
	Audio.play("bgm_title")

func _build() -> void:
	var bg := Kit.vgrad(Kit.c("#0a0f18"), Kit.c("#1a2333"))
	add_child(bg)
	Kit.full(bg)

	var red := ColorRect.new()
	red.color = Color(0.72, 0.16, 0.16, 0.10)
	red.mouse_filter = Control.MOUSE_FILTER_IGNORE
	red.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_WIDE)
	red.offset_top = -330
	add_child(red)

	var title := Kit.label("平行之岛", 98, Kit.c("#f2e6d8"))
	title.position = Vector2(144, 210)
	add_child(title)

	var sub := Kit.label("PARALLEL ISLAND — a veridical paradox", 30, Kit.c("#9fb0c8"))
	sub.position = Vector2(152, 336)
	add_child(sub)

	var tag := Kit.label("恋爱 × 悬疑 ｜ 一周目必死 ｜ 二周目回环 ｜ 三周目破局", 24, Kit.c("#7d8ea6"))
	tag.position = Vector2(156, 392)
	add_child(tag)

	var loop_label := Kit.label("已回溯：第 %d 周目" % (Saves.loop_count + 1), 22, Kit.c("#c9a86a"))
	loop_label.position = Vector2(156, 438)
	add_child(loop_label)

	var box := VBoxContainer.new()
	box.position = Vector2(156, 504)
	box.custom_minimum_size = Vector2(450, 0)
	box.add_theme_constant_override("separation", 18)
	add_child(box)

	var b_new := Kit.button("开 始 新 游 戏")
	b_new.pressed.connect(_on_new)
	box.add_child(b_new)

	var b_cont := Kit.button("继 续 游 戏")
	b_cont.disabled = not (Saves.has_slot(0) or Saves.has_slot(1) or Saves.has_slot(2))
	b_cont.pressed.connect(_on_continue)
	box.add_child(b_cont)

	var b_tree := Kit.button("分 支 树")
	b_tree.pressed.connect(func() -> void: Game.router.show_branch_tree())
	box.add_child(b_tree)

	var b_archive := Kit.button("设 定 档 案")
	b_archive.pressed.connect(func() -> void: Game.router.show_archive())
	box.add_child(b_archive)

	var b_set := Kit.button("设 置")
	b_set.pressed.connect(func() -> void: Game.router.show_settings())
	box.add_child(b_set)

	var b_quit := Kit.button("退 出")
	b_quit.pressed.connect(func() -> void: get_tree().quit())
	box.add_child(b_quit)

	var foot := Kit.label("v0.1 · 骨架演示（序章）· Godot 4.6", 20, Kit.c("#5f6f86"))
	foot.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_LEFT)
	foot.offset_left = 156
	foot.offset_right = 900
	foot.offset_top = -64
	foot.offset_bottom = -28
	add_child(foot)

func _on_new() -> void:
	_open_name_dialog()

func _open_name_dialog() -> void:
	_close_overlay()
	_overlay = Control.new()
	Kit.full(_overlay)
	add_child(_overlay)

	var bg_black := ColorRect.new()
	bg_black.color = Color(0, 0, 0, 1.0)
	bg_black.mouse_filter = Control.MOUSE_FILTER_STOP
	_overlay.add_child(bg_black)
	Kit.full(bg_black)

	var panel := Kit.panel(Kit.c("#141b28"), Kit.c("#33415c"))
	panel.custom_minimum_size = Vector2(810, 380)
	Kit.centered(_overlay, panel)

	var margin := Kit.padded(panel, 36, 32)

	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 20)
	margin.add_child(vb)

	vb.add_child(Kit.label("自定义主角名字", 36, Kit.c("#f2e6d8")))
	vb.add_child(Kit.label("请输入你的名字（留空则默认显示「我」，之后也会沿用此名字）：", 22, Kit.c("#9fb0c8")))

	var input := LineEdit.new()
	input.placeholder_text = "输入名字（默认：我）"
	input.text = Saves.player_name if Saves.player_name != "我" else ""
	input.max_length = 16
	input.custom_minimum_size = Vector2(660, 62)
	input.add_theme_font_size_override("font_size", 26)
	input.add_theme_color_override("font_color", Kit.c("#e8eef8"))
	input.add_theme_color_override("font_placeholder_color", Kit.c("#667790"))
	var sb := StyleBoxFlat.new()
	sb.bg_color = Kit.c("#0c111b")
	sb.border_color = Kit.c("#4c6082")
	sb.set_border_width_all(1)
	sb.set_corner_radius_all(8)
	sb.content_margin_left = 18
	sb.content_margin_right = 18
	input.add_theme_stylebox_override("normal", sb)
	var sb_focus := sb.duplicate()
	sb_focus.border_color = Kit.c("#8fb6e8")
	input.add_theme_stylebox_override("focus", sb_focus)
	vb.add_child(input)

	var start_game := func() -> void:
		var chosen := input.text.strip_edges()
		if chosen == "":
			chosen = "我"
		Saves.player_name = chosen
		Saves.save_meta()
		_close_overlay()
		Game.reset()
		Game.router.show_game()

	input.text_submitted.connect(func(_t: String) -> void: start_game.call())

	var hb := HBoxContainer.new()
	hb.add_theme_constant_override("separation", 18)
	vb.add_child(hb)

	var ok := Kit.button("确 定 开 始", 24)
	ok.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	ok.pressed.connect(start_game)
	hb.add_child(ok)

	var cancel := Kit.button("取 消", 24)
	cancel.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	cancel.pressed.connect(_close_overlay)
	hb.add_child(cancel)

	input.call_deferred("grab_focus")

func _on_continue() -> void:
	_close_overlay()
	_overlay = Control.new()
	Kit.full(_overlay)
	add_child(_overlay)
	_overlay.add_child(Kit.dimmer())

	var panel := Kit.panel(Kit.c("#141b28"), Kit.c("#33415c"))
	panel.custom_minimum_size = Vector2(780, 460)
	Kit.centered(_overlay, panel)

	var margin := Kit.padded(panel, 32, 28)
	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 16)
	margin.add_child(vb)

	vb.add_child(Kit.label("读取存档", 36))
	for i in Saves.SLOT_COUNT:
		var info := Saves.slot_info(i)
		var txt := "空槽位 %d" % (i + 1)
		if not info.is_empty():
			txt = "槽 %d ｜ %s" % [i + 1, str(info.get("label", ""))]
		var b := Kit.button(txt, 24)
		b.disabled = info.is_empty()
		var idx := i
		b.pressed.connect(func() -> void:
			var d := Saves.load_slot(idx)
			if not d.is_empty():
				_close_overlay()
				Game.router.show_game(d.get("snapshot", {}))
		)
		vb.add_child(b)

	var back := Kit.button("取消", 24)
	back.pressed.connect(_close_overlay)
	vb.add_child(back)

func _close_overlay() -> void:
	if _overlay != null and is_instance_valid(_overlay):
		_overlay.queue_free()
	_overlay = null
