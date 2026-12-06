extends Control
const SUBJECTS = ["Математика","Русский язык","Физика","Химия","Биология","История","География","Информатика","Татарский язык","Татарская литература"]
const ICONS = ["icon_01.png","","icon_03.png","icon_04.png","icon_05.png","icon_06.png","icon_07.png","icon_08.png","icon_09.png","icon_10.png"]
const GAMES = ["3D-рогатка знаний","Волшебные весы","Алхимик Элементов","Дробный Слайсер","Магнитные поля","3D-башня слов/формул"]
const GAME_SCENES = ["slingshot","balance","alchemist","slicer","magnets","tower"]
var selected_class := 1
var grid: GridContainer
func _ready():
	_apply_theme()
	_build()
	_load_progress()
	get_viewport().size_changed.connect(_resize)
	_resize()
func _apply_theme():
	var t = Theme.new()
	t.default_font_size = 24
	var fp = "res://assets/fonts/znayka_cyrillic_tatar.ttf"
	if ResourceLoader.exists(fp): t.default_font = load(fp)
	theme = t
func _build():
	var bg = TextureRect.new()
	bg.texture = load("res://assets/background/bg.png")
	bg.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	bg.stretch_mode = TextureRect.STRETCH_SCALE
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(bg)
	var shade = ColorRect.new()
	shade.color = Color(0.91,0.96,1,0.48)
	shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(shade)
	var root = VBoxContainer.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	root.add_theme_constant_override("separation",10)
	root.add_theme_constant_override("margin_left",18)
	root.add_theme_constant_override("margin_right",18)
	root.add_theme_constant_override("margin_top",14)
	root.add_theme_constant_override("margin_bottom",14)
	add_child(root)
	var title = Label.new()
	title.text = "ЗНАЙКА"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_size_override("font_size",48)
	title.add_theme_color_override("font_color",Color("#174D80"))
	root.add_child(title)
	var row = HBoxContainer.new()
	row.alignment = BoxContainer.ALIGNMENT_CENTER
	root.add_child(row)
	var lbl = Label.new()
	lbl.text = "Класс:"
	row.add_child(lbl)
	var selector = OptionButton.new()
	selector.add_item("Дошкольники (3–6 лет)",0)
	for n in range(1,12): selector.add_item("%d класс" % n,n)
	selector.select(1)
	selector.item_selected.connect(_class_changed)
	row.add_child(selector)
	grid = GridContainer.new()
	grid.size_flags_vertical = Control.SIZE_EXPAND_FILL
	grid.add_theme_constant_override("h_separation",10)
	grid.add_theme_constant_override("v_separation",10)
	root.add_child(grid)
	for i in range(10):
		var card = Button.new()
		card.custom_minimum_size = Vector2(0,112)
		card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		card.text = SUBJECTS[i]
		card.add_theme_font_size_override("font_size",20)
		card.add_theme_color_override("font_color",Color("#174D80"))
		card.add_theme_stylebox_override("normal",_style(Color.WHITE))
		card.add_theme_stylebox_override("pressed",_style(Color("#D6ECFF")))
		var ip = "res://assets/icons/"+ICONS[i]
		if ICONS[i] != "" and ResourceLoader.exists(ip): card.icon = load(ip)
		card.pressed.connect(_spring.bind(card))
		grid.add_child(card)
	var gt = Label.new()
	gt.text = "3D-игры с физикой"
	gt.add_theme_font_size_override("font_size",24)
	root.add_child(gt)
	var games = GridContainer.new()
	games.columns = 2
	root.add_child(games)
	for i in range(GAMES.size()):
		var b = Button.new()
		b.text = GAMES[i]
		b.custom_minimum_size = Vector2(0,58)
		b.add_theme_font_size_override("font_size",16)
		b.pressed.connect(_open_game.bind(i))
		games.add_child(b)
	var bottom = HBoxContainer.new()
	root.add_child(bottom)
	for i in range(3):
		var b = Button.new()
		b.text = ["Питомец и магазин","Работа над ошибками","Родительский пульт"][i]
		b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		var p = "res://assets/ui/F%d_clean.png" % (i+1)
		if ResourceLoader.exists(p): b.icon = load(p)
		b.pressed.connect(_spring.bind(b))
		bottom.add_child(b)
func _style(c):
	var s = StyleBoxFlat.new()
	s.bg_color = c
	s.set_corner_radius_all(20)
	s.shadow_color = Color(0.08,0.2,0.4,0.18)
	s.shadow_size = 7
	return s
func _resize():
	if grid: grid.columns = 5 if get_viewport_rect().size.x > get_viewport_rect().size.y else 2
func _spring(node):
	var tw = create_tween()
	tw.set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT)
	tw.tween_property(node,"scale",Vector2(0.94,0.94),0.12)
	tw.tween_property(node,"scale",Vector2.ONE,0.42)
func _class_changed(index):
	selected_class = index
	var c = ConfigFile.new()
	c.set_value("progress","selected_class",index)
	c.save("user://progress.cfg")
	if index == 0:
		var voices = DisplayServer.tts_get_voices()
		if voices.size() > 0: DisplayServer.tts_speak("Привет! Давай учиться и играть.",voices[0])
func _load_progress():
	var c = ConfigFile.new()
	if c.load("user://progress.cfg") == OK: selected_class = int(c.get_value("progress","selected_class",1))
func _open_game(index):
	get_tree().change_scene_to_file("res://scenes/games/"+GAME_SCENES[index]+".tscn")
