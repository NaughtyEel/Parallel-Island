extends Control
## 独立设置页面（参考 Galgame CONFIG 双栏布局，沿用平行之岛深蓝暖金配色）。

const Kit = preload("res://ui/kit.gd")

var on_return: Callable = Callable()

var _memo_label: Label
var _speed_slider: HSlider
var _speed_val: Label
var _auto_slider: HSlider
var _auto_val: Label
var _size_slider: HSlider
var _size_val: Label
var _opacity_slider: HSlider
var _opacity_val: Label

var _preview_box: PanelContainer
var _preview_text: RichTextLabel
var _preview_acc := 0.0
var _preview_hold := 0.0
var _preview_typing := true

var _toggle_refs: Array = [] # [{on_btn, off_btn, getter}]
var _syncing := false

const DEFAULT_MEMO := "将鼠标悬停在任意选项上可查看说明；按 Esc 或右键可快速返回上一页。"
const PREVIEW_SAMPLE := "「文字显示速度示例、文本框背景透明度示例。」\n　　　　～ 平行之岛 ～"

func _ready() -> void:
	Kit.full(self)
	mouse_filter = Control.MOUSE_FILTER_STOP
	_build()
	_sync_from_settings()
	_reset_preview()
	if not Settings.changed.is_connected(_on_settings_changed):
		Settings.changed.connect(_on_settings_changed)

func _exit_tree() -> void:
	if Settings.changed.is_connected(_on_settings_changed):
		Settings.changed.disconnect(_on_settings_changed)

func _input(event: InputEvent) -> void:
	if not is_visible_in_tree():
		return
	if event is InputEventKey and event.pressed and not event.echo and event.keycode == KEY_ESCAPE:
		get_viewport().set_input_as_handled()
		_go_back()
	elif event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_RIGHT:
		get_viewport().set_input_as_handled()
		_go_back()

func _process(delta: float) -> void:
	if _preview_text == null:
		return
	var total := _preview_text.get_total_character_count()
	if _preview_typing:
		_preview_acc += delta * 55.0 * Settings.text_speed
		_preview_text.visible_characters = int(min(_preview_acc, total))
		if _preview_text.visible_characters >= total:
			_preview_typing = false
			_preview_hold = 0.0
	else:
		_preview_hold += delta
		if _preview_hold >= maxf(0.8, Settings.auto_delay):
			_reset_preview()

func _reset_preview() -> void:
	if _preview_text == null:
		return
	_preview_text.text = PREVIEW_SAMPLE
	_preview_text.visible_characters = 0
	_preview_acc = 0.0
	_preview_hold = 0.0
	_preview_typing = true

func _build() -> void:
	var bg := Kit.vgrad(Kit.c("#0a0f18"), Kit.c("#141e30"))
	add_child(bg)
	Kit.full(bg)

	# 顶部居中标题：CONFIG / 设置
	var header := VBoxContainer.new()
	header.set_anchors_and_offsets_preset(Control.PRESET_TOP_WIDE)
	header.offset_top = 18
	header.offset_bottom = 104
	header.alignment = BoxContainer.ALIGNMENT_CENTER
	header.add_theme_constant_override("separation", 0)
	header.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(header)

	var h_en := Kit.label("CONFIG", 44, Kit.c("#f0d9a0"))
	h_en.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	h_en.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.7))
	h_en.add_theme_constant_override("shadow_offset_x", 2)
	h_en.add_theme_constant_override("shadow_offset_y", 2)
	header.add_child(h_en)

	var h_cn := Kit.label("设 置", 18, Kit.c("#8fa0ba"))
	h_cn.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	header.add_child(h_cn)

	# 主体大外框
	var outer := Kit.panel(Kit.c("#131c2c", 0.96), Kit.c("#3b5070"), 18)
	outer.position = Vector2(140, 114)
	outer.size = Vector2(1700, 836)
	outer.custom_minimum_size = Vector2(1700, 836)
	add_child(outer)

	# 左侧分类标签（目前先做 TEXT，后续可扩展 SYSTEM / SOUND / GUIDE）
	var tab_rail := VBoxContainer.new()
	tab_rail.position = Vector2(72, 190)
	tab_rail.custom_minimum_size = Vector2(240, 0)
	tab_rail.add_theme_constant_override("separation", 18)
	add_child(tab_rail)
	tab_rail.add_child(_make_tab("TEXT", "文本设置", true, "调整文本显示速度、自动播放、字号、对话框透明度及快进模式。"))

	# 主内容内卡片（双栏）
	var inner := Kit.panel(Kit.c("#0c121d", 0.98), Kit.c("#2c3c57"), 14)
	inner.position = Vector2(326, 136)
	inner.size = Vector2(1488, 792)
	inner.custom_minimum_size = Vector2(1488, 792)
	add_child(inner)

	var pad := Kit.padded(inner, 56, 34)
	var cols := HBoxContainer.new()
	cols.add_theme_constant_override("separation", 68)
	pad.add_child(cols)

	# ── 左栏：4 组滑块 + 实时预览框 ─────────────────────────
	var left_col := VBoxContainer.new()
	left_col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	left_col.size_flags_vertical = Control.SIZE_EXPAND_FILL
	left_col.add_theme_constant_override("separation", 16)
	cols.add_child(left_col)

	var speed_row := _make_slider_block(
		"文本显示速度", 50, 300, 10,
		"调整对白逐字打字机显示的速度，向右越快。",
		func(v: float) -> void:
			if _syncing:
				return
			Settings.text_speed = v / 100.0
			_speed_val.text = "%d%%" % int(round(v))
			Settings.save_settings()
			_reset_preview()
	)
	_speed_slider = speed_row.slider
	_speed_val = speed_row.val
	left_col.add_child(speed_row.root)

	var auto_row := _make_slider_block(
		"自动播放间隔", 0.8, 4.0, 0.1,
		"开启自动播放后，每句台词停留并自动翻页的等待时间。",
		func(v: float) -> void:
			if _syncing:
				return
			Settings.auto_delay = snappedf(v, 0.1)
			_auto_val.text = "%.1f 秒" % Settings.auto_delay
			Settings.save_settings()
	)
	_auto_slider = auto_row.slider
	_auto_val = auto_row.val
	left_col.add_child(auto_row.root)

	var size_row := _make_slider_block(
		"字幕字体大小", 20, 48, 1,
		"调整游戏对话框正文字号（默认 32 px）。",
		func(v: float) -> void:
			if _syncing:
				return
			Settings.font_size = int(v)
			_size_val.text = "%d px" % Settings.font_size
			Settings.save_settings()
			_refresh_preview_style()
	)
	_size_slider = size_row.slider
	_size_val = size_row.val
	left_col.add_child(size_row.root)

	var op_row := _make_slider_block(
		"文本框背景透明度", 0, 100, 1,
		"调整对话框背景不透明度（默认 75% 半透明，0% 为完全透明，100% 为纯实底）。",
		func(v: float) -> void:
			if _syncing:
				return
			Settings.box_opacity = clampf(v / 100.0, 0.0, 1.0)
			_opacity_val.text = "%d%%" % int(round(v))
			Settings.save_settings()
			_refresh_preview_style()
	)
	_opacity_slider = op_row.slider
	_opacity_val = op_row.val
	left_col.add_child(op_row.root)

	# 左下实时预览区（带模拟背景，可直观看出半透明效果）
	var preview_frame := PanelContainer.new()
	preview_frame.custom_minimum_size = Vector2(0, 178)
	preview_frame.size_flags_vertical = Control.SIZE_EXPAND_FILL
	var pfb := StyleBoxFlat.new()
	pfb.bg_color = Kit.c("#1a273d")
	pfb.border_color = Kit.c("#394c6b")
	pfb.set_border_width_all(1)
	pfb.set_corner_radius_all(12)
	pfb.set_content_margin_all(1)
	preview_frame.add_theme_stylebox_override("panel", pfb)
	preview_frame.clip_children = CanvasItem.CLIP_CHILDREN_AND_DRAW
	_bind_memo(preview_frame, "实时预览当前的文字显示速度、字号与对话框半透明效果。")
	left_col.add_child(preview_frame)

	var preview_bg := Kit.vgrad(Kit.c("#5f9cd6"), Kit.c("#b7d8f7"))
	preview_frame.add_child(preview_bg)
	Kit.full(preview_bg)

	# 背景装饰字，便于肉眼直观感受透明度变化
	var wm := Kit.label("PARALLEL ISLAND · 场景底图透视预览", 22, Kit.c("#1c3b5e", 0.45))
	wm.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	wm.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	preview_frame.add_child(wm)
	Kit.full(wm)

	var pv_pad := Kit.padded(preview_frame, 18, 16, true)
	_preview_box = Kit.panel(Kit.c("#0d1119", Settings.box_opacity), Kit.c("#39465e", Settings.box_opacity), 12)
	_preview_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	pv_pad.add_child(_preview_box)

	var pv_inner := Kit.padded(_preview_box, 20, 14, true)
	_preview_text = RichTextLabel.new()
	_preview_text.bbcode_enabled = false
	_preview_text.fit_content = false
	_preview_text.scroll_active = false
	_preview_text.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_preview_text.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_preview_text.add_theme_color_override("default_color", Kit.c("#e8eef8"))
	_preview_text.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.65))
	_preview_text.add_theme_constant_override("shadow_offset_x", 1)
	_preview_text.add_theme_constant_override("shadow_offset_y", 2)
	_preview_text.add_theme_constant_override("line_separation", 6)
	_preview_text.mouse_filter = Control.MOUSE_FILTER_IGNORE
	pv_inner.add_child(_preview_text)

	# ── 右栏：ON / OFF 胶囊双按钮开关 ────────────────────────
	var right_col := VBoxContainer.new()
	right_col.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	right_col.size_flags_vertical = Control.SIZE_EXPAND_FILL
	right_col.add_theme_constant_override("separation", 34)
	cols.add_child(right_col)

	right_col.add_child(_make_toggle_block(
		"Ctrl 键强制快进", "ON", "OFF",
		"开启后，游戏内按住 Ctrl 键即可快速跳过对话。",
		func() -> bool: return Settings.ctrl_skip,
		func(val: bool) -> void:
			Settings.ctrl_skip = val
			Settings.save_settings()
	))

	right_col.add_child(_make_toggle_block(
		"选择分支后保持快进", "ON", "OFF",
		"开启后，在选项做出选择并继续剧情时自动延续之前的快进状态。",
		func() -> bool: return Settings.keep_skip_after_choice,
		func(val: bool) -> void:
			Settings.keep_skip_after_choice = val
			Settings.save_settings()
	))

	right_col.add_child(_make_toggle_block(
		"选择分支后保持自动模式", "ON", "OFF",
		"开启后，做出选项后自动继续保持自动播放，无需重新开启。",
		func() -> bool: return Settings.keep_auto_after_choice,
		func(val: bool) -> void:
			Settings.keep_auto_after_choice = val
			Settings.save_settings()
	))

	right_col.add_child(_make_toggle_block(
		"显示模式", "全屏", "窗口",
		"在 1920×1080 无边框全屏与窗口模式间切换（快捷键 F11 / Alt+Enter）。",
		func() -> bool: return Settings.is_fullscreen(),
		func(val: bool) -> void:
			Settings.set_fullscreen(val)
	))

	# ── 底部功能栏：HELP MEMO / RESET / EXIT / RETURN ───────
	var sep := ColorRect.new()
	sep.color = Kit.c("#2c3c57")
	sep.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_WIDE)
	sep.offset_top = -108
	sep.offset_bottom = -106
	sep.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(sep)

	var footer := HBoxContainer.new()
	footer.set_anchors_and_offsets_preset(Control.PRESET_BOTTOM_WIDE)
	footer.offset_left = 88
	footer.offset_right = -88
	footer.offset_top = -88
	footer.offset_bottom = -24
	footer.add_theme_constant_override("separation", 24)
	add_child(footer)

	# HELP MEMO 提示栏
	var memo_bar := Kit.panel(Kit.c("#101724", 0.96), Kit.c("#3c5170"), 26)
	var mb_sb: StyleBoxFlat = memo_bar.get_theme_stylebox("panel")
	mb_sb.content_margin_right = 22
	memo_bar.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	memo_bar.custom_minimum_size = Vector2(720, 56)
	footer.add_child(memo_bar)

	var memo_hb := HBoxContainer.new()
	memo_hb.add_theme_constant_override("separation", 18)
	memo_bar.add_child(memo_hb)

	var memo_tag := PanelContainer.new()
	var mt_sb := StyleBoxFlat.new()
	mt_sb.bg_color = Kit.c("#e0b85a")
	mt_sb.set_corner_radius_all(24)
	mt_sb.content_margin_left = 22
	mt_sb.content_margin_right = 22
	mt_sb.content_margin_top = 8
	mt_sb.content_margin_bottom = 8
	memo_tag.add_theme_stylebox_override("panel", mt_sb)
	memo_hb.add_child(memo_tag)
	memo_tag.add_child(Kit.label("HELP MEMO", 20, Kit.c("#141b28")))

	_memo_label = Kit.label(DEFAULT_MEMO, 20, Kit.c("#b8c7dc"))
	_memo_label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	_memo_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_memo_label.clip_text = true
	memo_hb.add_child(_memo_label)

	# 右下功能键
	var btn_reset := _make_footer_btn("RESET", "恢复默认", "将所有文本与界面设置恢复为初始默认值。")
	btn_reset.pressed.connect(func() -> void:
		Settings.reset_defaults()
		_sync_from_settings()
		_reset_preview()
		_set_memo("已恢复全部默认设置（默认对话框不透明度 75%、字号 32 px）。")
	)
	footer.add_child(btn_reset)

	var btn_exit := _make_footer_btn("EXIT", "结束游戏", "立即关闭并退出《平行之岛》。")
	btn_exit.pressed.connect(func() -> void: get_tree().quit())
	footer.add_child(btn_exit)

	var btn_ret := _make_footer_btn("RETURN", "返回上一页", "保存当前设置并返回上一个画面（快捷键 Esc / 鼠标右键）。")
	btn_ret.pressed.connect(_go_back)
	footer.add_child(btn_ret)

# ── 组件构造辅助 ──────────────────────────────────────────

func _make_tab(en: String, cn: String, active: bool, memo: String) -> PanelContainer:
	var p := PanelContainer.new()
	p.custom_minimum_size = Vector2(240, 92)
	var sb := StyleBoxFlat.new()
	sb.bg_color = Kit.c("#e0b85a") if active else Kit.c("#1a2436")
	sb.border_color = Kit.c("#ffe4a0") if active else Kit.c("#394b68")
	sb.set_border_width_all(2)
	sb.corner_radius_top_left = 10
	sb.corner_radius_bottom_left = 10
	sb.corner_radius_top_right = 28
	sb.corner_radius_bottom_right = 28
	p.add_theme_stylebox_override("panel", sb)

	var vb := VBoxContainer.new()
	vb.alignment = BoxContainer.ALIGNMENT_CENTER
	vb.add_theme_constant_override("separation", 2)
	p.add_child(vb)

	var l1 := Kit.label(en, 30, Kit.c("#141b28") if active else Kit.c("#d8e3f2"))
	l1.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(l1)

	var l2 := Kit.label(cn, 17, Kit.c("#332914") if active else Kit.c("#8fa0ba"))
	l2.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(l2)

	_bind_memo(p, memo)
	return p

func _make_slider_block(title: String, min_v: float, max_v: float, step_v: float, memo: String, on_change: Callable) -> Dictionary:
	var root := VBoxContainer.new()
	root.add_theme_constant_override("separation", 8)
	_bind_memo(root, memo)

	var head := HBoxContainer.new()
	root.add_child(head)

	var title_l := Kit.label(title, 23, Kit.c("#e8eef8"))
	title_l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	head.add_child(title_l)

	var val_l := Kit.label("", 23, Kit.c("#f0d9a0"))
	head.add_child(val_l)

	var line := ColorRect.new()
	line.color = Kit.c("#2c3c57")
	line.custom_minimum_size = Vector2(0, 2)
	line.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(line)

	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 14)
	root.add_child(row)

	var min_l := Kit.label("min", 17, Kit.c("#7d8ea6"))
	row.add_child(min_l)

	var s := HSlider.new()
	s.min_value = min_v
	s.max_value = max_v
	s.step = step_v
	s.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	s.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	s.custom_minimum_size = Vector2(0, 34)
	s.focus_mode = Control.FOCUS_NONE
	s.value_changed.connect(on_change)
	_bind_memo(s, memo)
	row.add_child(s)

	var max_l := Kit.label("max", 17, Kit.c("#7d8ea6"))
	row.add_child(max_l)

	return {"root": root, "slider": s, "val": val_l}

func _make_toggle_block(title: String, on_txt: String, off_txt: String, memo: String, getter: Callable, setter: Callable) -> VBoxContainer:
	var root := VBoxContainer.new()
	root.add_theme_constant_override("separation", 12)
	_bind_memo(root, memo)

	var title_l := Kit.label(title, 24, Kit.c("#e8eef8"))
	title_l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	root.add_child(title_l)

	var line := ColorRect.new()
	line.color = Kit.c("#2c3c57")
	line.custom_minimum_size = Vector2(0, 2)
	line.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(line)

	var hb := HBoxContainer.new()
	hb.add_theme_constant_override("separation", 24)
	root.add_child(hb)

	var b_on := _make_pill_btn(on_txt)
	var b_off := _make_pill_btn(off_txt)
	_bind_memo(b_on, memo)
	_bind_memo(b_off, memo)

	var entry := {"on_btn": b_on, "off_btn": b_off, "getter": getter}
	_toggle_refs.append(entry)

	b_on.pressed.connect(func() -> void:
		setter.call(true)
		_refresh_toggles()
	)
	b_off.pressed.connect(func() -> void:
		setter.call(false)
		_refresh_toggles()
	)

	hb.add_child(b_on)
	hb.add_child(b_off)
	return root

func _make_pill_btn(txt: String) -> Button:
	var b := Button.new()
	b.text = txt
	b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	b.custom_minimum_size = Vector2(0, 58)
	b.focus_mode = Control.FOCUS_NONE
	b.add_theme_font_size_override("font_size", 24)
	return b

func _style_pill(b: Button, active: bool) -> void:
	var sb := StyleBoxFlat.new()
	sb.bg_color = Kit.c("#e0b85a") if active else Kit.c("#162033")
	sb.border_color = Kit.c("#ffe4a0") if active else Kit.c("#3b4f6e")
	sb.set_border_width_all(2)
	sb.set_corner_radius_all(28)
	var sb_hover := sb.duplicate()
	sb_hover.bg_color = Kit.c("#ecc86d") if active else Kit.c("#1f2e48")
	b.add_theme_stylebox_override("normal", sb)
	b.add_theme_stylebox_override("hover", sb_hover)
	b.add_theme_stylebox_override("pressed", sb)
	var txt_col := Kit.c("#141b28") if active else Kit.c("#9fb0c8")
	b.add_theme_color_override("font_color", txt_col)
	b.add_theme_color_override("font_hover_color", Kit.c("#141b28") if active else Kit.c("#e8eef8"))
	b.add_theme_color_override("font_pressed_color", txt_col)

func _make_footer_btn(en: String, cn: String, memo: String) -> Button:
	var b := Button.new()
	b.text = "%s  %s" % [en, cn]
	b.custom_minimum_size = Vector2(215, 56)
	b.focus_mode = Control.FOCUS_NONE
	b.add_theme_font_size_override("font_size", 20)
	var sb := StyleBoxFlat.new()
	sb.bg_color = Kit.c("#162033")
	sb.border_color = Kit.c("#3c5170")
	sb.set_border_width_all(1)
	sb.set_corner_radius_all(10)
	var sb_h := sb.duplicate()
	sb_h.bg_color = Kit.c("#22324d")
	sb_h.border_color = Kit.c("#e0b85a")
	b.add_theme_stylebox_override("normal", sb)
	b.add_theme_stylebox_override("hover", sb_h)
	b.add_theme_stylebox_override("pressed", sb_h)
	b.add_theme_color_override("font_color", Kit.c("#e8eef8"))
	b.add_theme_color_override("font_hover_color", Kit.c("#ffe4a0"))
	_bind_memo(b, memo)
	return b

func _bind_memo(ctrl: Control, text: String) -> void:
	ctrl.mouse_entered.connect(func() -> void: _set_memo(text))

func _set_memo(text: String) -> void:
	if _memo_label != null:
		_memo_label.text = text

# ── 状态同步与返回 ────────────────────────────────────────

func _on_settings_changed() -> void:
	_sync_from_settings()

func _sync_from_settings() -> void:
	_syncing = true
	var speed_pct := int(round(Settings.text_speed * 100.0))
	_speed_slider.value = speed_pct
	_speed_val.text = "%d%%" % speed_pct

	_auto_slider.value = Settings.auto_delay
	_auto_val.text = "%.1f 秒" % Settings.auto_delay

	_size_slider.value = Settings.font_size
	_size_val.text = "%d px" % Settings.font_size

	var op_pct := int(round(Settings.box_opacity * 100.0))
	_opacity_slider.value = op_pct
	_opacity_val.text = "%d%%" % op_pct
	_syncing = false

	_refresh_toggles()
	_refresh_preview_style()

func _refresh_toggles() -> void:
	for entry in _toggle_refs:
		var is_on := bool(entry.getter.call())
		_style_pill(entry.on_btn, is_on)
		_style_pill(entry.off_btn, not is_on)

func _refresh_preview_style() -> void:
	if _preview_box != null:
		var sb := StyleBoxFlat.new()
		sb.bg_color = Kit.c("#0d1119", Settings.box_opacity)
		sb.border_color = Kit.c("#39465e", Settings.box_opacity)
		sb.set_border_width_all(1)
		sb.set_corner_radius_all(12)
		_preview_box.add_theme_stylebox_override("panel", sb)
	if _preview_text != null:
		_preview_text.add_theme_font_size_override("normal_font_size", Settings.font_size)

func _go_back() -> void:
	if on_return.is_valid():
		on_return.call()
	else:
		Game.router.show_title()
