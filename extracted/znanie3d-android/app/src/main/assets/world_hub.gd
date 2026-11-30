extends Node3D

# Знайка: premium cartoon 3D world hub.
# Navigation is represented by interactive world objects, not a flat side menu.
const SAVE_PATH := "user://world_hub.cfg"
const WORLD_LIMIT := 34.0

var player: CharacterBody3D
var camera: Camera3D
var camera_mode := "isometric"
var move_axis := Vector2.ZERO
var selected_destination := "central_city"
var destination_label: Label
var destinations: Dictionary = {}
var touch_origin := Vector2.ZERO
var orbit_yaw := 0.0
var orbit_pitch := -0.22
var camera_distance := 9.0
var world_root: Node3D

func _ready() -> void:
    _build_environment()
    _build_island()
    _build_paths()
    _build_world_landmarks()
    _build_destinations()
    _build_character()
    _build_camera()
    _build_hud()
    _load_state()
    _set_camera_mode(camera_mode)
    _update_destination_label()

func _material(color: Color, roughness := 0.48, metallic := 0.0, glow := false) -> StandardMaterial3D:
    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    mat.roughness = roughness
    mat.metallic = metallic
    if glow:
        mat.emission_enabled = true
        mat.emission = color
        mat.emission_energy_multiplier = 0.55
    return mat

func _mesh(parent: Node, mesh: Mesh, at: Vector3, mat: Material, scale := Vector3.ONE) -> MeshInstance3D:
    var node := MeshInstance3D.new()
    node.mesh = mesh
    node.position = at
    node.scale = scale
    node.material_override = mat
    node.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
    parent.add_child(node)
    return node

func _build_environment() -> void:
    var env_node := WorldEnvironment.new()
    var env := Environment.new()
    env.background_mode = Environment.BG_SKY
    var sky := Sky.new()
    var sky_material := ProceduralSkyMaterial.new()
    sky_material.sky_top_color = Color(0.055, 0.24, 0.62)
    sky_material.sky_horizon_color = Color(0.30, 0.68, 0.96)
    sky_material.ground_bottom_color = Color(0.08, 0.13, 0.28)
    sky_material.ground_horizon_color = Color(0.32, 0.62, 0.84)
    sky.sky_material = sky_material
    env.sky = sky
    env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
    env.ambient_light_color = Color(0.72, 0.83, 1.0)
    env.ambient_light_energy = 0.78
    env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
    env_node.environment = env
    add_child(env_node)

    var sun := DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-48, -32, 0)
    sun.light_color = Color(1.0, 0.91, 0.76)
    sun.light_energy = 1.35
    sun.shadow_enabled = true
    sun.directional_shadow_mode = DirectionalLight3D.SHADOW_PARALLEL_4_SPLITS
    add_child(sun)

    var fill := OmniLight3D.new()
    fill.position = Vector3(0, 8, 0)
    fill.light_color = Color(0.24, 0.62, 1.0)
    fill.light_energy = 1.1
    fill.omni_range = 30.0
    add_child(fill)

func _build_island() -> void:
    var island := MeshInstance3D.new()
    var sphere := SphereMesh.new()
    sphere.radius = 24.0
    sphere.height = 9.0
    island.mesh = sphere
    island.scale = Vector3(1.0, 0.28, 1.0)
    island.position = Vector3(0, -1.45, 0)
    island.material_override = _material(Color(0.12, 0.48, 0.36), 0.94)
    add_child(island)

    var top := MeshInstance3D.new()
    var plane := PlaneMesh.new()
    plane.size = Vector2(42, 42)
    top.mesh = plane
    top.position.y = -0.12
    top.material_override = _material(Color(0.31, 0.67, 0.48), 0.96)
    add_child(top)

    var floor_body := StaticBody3D.new()
    floor_body.position.y = -0.28
    var floor_shape := CollisionShape3D.new()
    var floor_box := BoxShape3D.new()
    floor_box.size = Vector3(42, 0.3, 42)
    floor_shape.shape = floor_box
    floor_body.add_child(floor_shape)
    add_child(floor_body)

    # Floating rock layers under the island create a readable 3D silhouette.
    for i in range(5):
        var rock := MeshInstance3D.new()
        var rock_mesh := SphereMesh.new()
        rock_mesh.radius = 1.0
        rock_mesh.height = 2.0
        rock.mesh = rock_mesh
        rock.scale = Vector3(4.0 - i * 0.42, 1.0 + i * 0.12, 3.2 - i * 0.28)
        rock.position = Vector3(0, -3.2 - i * 0.62, 0)
        rock.material_override = _material(Color(0.19, 0.34, 0.48).darkened(i * 0.055), 0.9)
        add_child(rock)

func _build_paths() -> void:
    _add_path(Vector3(0, 0.015, 0), Vector3(30, 0.08, 2.3), Color(0.86, 0.82, 0.70))
    _add_path(Vector3(0, 0.02, 0), Vector3(2.3, 0.09, 30), Color(0.86, 0.82, 0.70))
    _add_path(Vector3(-7.0, 0.025, -5.0), Vector3(2.0, 0.08, 13.0), Color(0.67, 0.81, 0.88))
    _add_path(Vector3(7.0, 0.025, 5.0), Vector3(2.0, 0.08, 13.0), Color(0.67, 0.81, 0.88))
    _add_path(Vector3(0, 0.03, -11.0), Vector3(13.0, 0.08, 1.8), Color(0.67, 0.81, 0.88))
    _add_path(Vector3(0, 0.03, 11.0), Vector3(13.0, 0.08, 1.8), Color(0.67, 0.81, 0.88))

func _add_path(at: Vector3, size: Vector3, color: Color) -> void:
    var mesh := BoxMesh.new()
    mesh.size = size
    _mesh(self, mesh, at, _material(color, 0.86))

func _build_world_landmarks() -> void:
    # Central plaza and fountain.
    var plinth := CylinderMesh.new()
    plinth.top_radius = 3.0
    plinth.bottom_radius = 3.2
    plinth.height = 0.42
    _mesh(self, plinth, Vector3(0, 0.15, 0), _material(Color(0.94, 0.76, 0.38), 0.32, 0.25))
    var water := CylinderMesh.new()
    water.top_radius = 2.25
    water.bottom_radius = 2.25
    water.height = 0.12
    _mesh(self, water, Vector3(0, 0.43, 0), _material(Color(0.12, 0.72, 0.93), 0.18, 0.25, true))
    var fountain := SphereMesh.new()
    fountain.radius = 0.55
    fountain.height = 1.1
    _mesh(self, fountain, Vector3(0, 1.05, 0), _material(Color(0.36, 0.86, 1.0), 0.2, 0.25, true))

    # Decorative trees and glowing lanterns make the hub feel inhabited.
    for p in [Vector3(-15, 0, -13), Vector3(15, 0, -13), Vector3(-15, 0, 13), Vector3(15, 0, 13), Vector3(-3, 0, 16), Vector3(3, 0, -16)]:
        _add_tree(p)
    for p in [Vector3(-4, 0, -3), Vector3(4, 0, -3), Vector3(-4, 0, 3), Vector3(4, 0, 3)]:
        var post := CylinderMesh.new()
        post.top_radius = 0.12
        post.bottom_radius = 0.16
        post.height = 1.8
        _mesh(self, post, p + Vector3(0, 0.9, 0), _material(Color(0.30, 0.43, 0.68), 0.4, 0.3))
        var lamp := SphereMesh.new()
        lamp.radius = 0.28
        lamp.height = 0.56
        _mesh(self, lamp, p + Vector3(0, 1.9, 0), _material(Color(1.0, 0.84, 0.35), 0.2, 0.0, true))

func _add_tree(at: Vector3) -> void:
    var trunk := CylinderMesh.new()
    trunk.top_radius = 0.18
    trunk.bottom_radius = 0.28
    trunk.height = 1.5
    _mesh(self, trunk, at + Vector3(0, 0.75, 0), _material(Color(0.40, 0.22, 0.12)))
    for i in range(3):
        var crown := SphereMesh.new()
        crown.radius = 0.95 - i * 0.12
        crown.height = 1.8 - i * 0.18
        _mesh(self, crown, at + Vector3(0, 1.65 + i * 0.42, 0), _material([Color(0.15, 0.58, 0.34), Color(0.22, 0.69, 0.40), Color(0.36, 0.78, 0.47)][i], 0.82))
        
func _build_destinations() -> void:
    _add_building("school", "ШКОЛА", "Уроки и школьные предметы", Vector3(-9, 0, -7), Color(0.25, 0.53, 0.98), "⌂")
    _add_building("olympiads", "АРЕНА", "Олимпиады и конкурсы", Vector3(9, 0, -7), Color(0.98, 0.56, 0.23), "★")
    _add_building("games", "ИГРОВОЙ ПАРК", "Обучающие 3D-игры", Vector3(-9, 0, 7), Color(0.30, 0.76, 0.58), "✦")
    _add_building("tickets", "БИБЛИОТЕКА", "Карточки, задания и билеты", Vector3(9, 0, 7), Color(0.62, 0.42, 0.91), "▤")
    _add_planet("math", "МАТЕМАТИКА", Vector3(0, 2.4, -15), Color(1.0, 0.69, 0.25), "∑")
    _add_planet("science", "НАУКА", Vector3(-16, 2.4, 0), Color(0.20, 0.79, 0.78), "⚗")
    _add_planet("language", "ЯЗЫКИ", Vector3(16, 2.4, 0), Color(0.72, 0.53, 0.98), "АБ")
    _add_planet("history", "ИСТОРИЯ", Vector3(0, 2.4, 15), Color(0.96, 0.43, 0.40), "⌛")
    _add_landmark("progress", "ДОСТИЖЕНИЯ", Vector3(-15, 0, 15), Color(1.0, 0.78, 0.22), "🏆")
    _add_landmark("profile", "ПРОФИЛЬ", Vector3(15, 0, 15), Color(0.25, 0.70, 0.98), "☺")
    _add_landmark("settings", "НАСТРОЙКИ", Vector3(0, 0, 19), Color(0.50, 0.62, 0.76), "⚙")

func _add_building(id: String, title: String, subtitle: String, at: Vector3, color: Color, symbol: String) -> void:
    var body := StaticBody3D.new()
    body.position = at
    body.set_meta("destination_id", id)
    var base := BoxMesh.new()
    base.size = Vector3(5.2, 2.7, 4.5)
    _mesh(body, base, Vector3(0, 1.35, 0), _material(color, 0.42, 0.08))
    var roof := PrismMesh.new()
    roof.size = Vector3(5.8, 1.65, 5.0)
    _mesh(body, roof, Vector3(0, 3.45, 0), _material(color.lightened(0.24), 0.36, 0.08))
    var door := BoxMesh.new()
    door.size = Vector3(1.15, 1.8, 0.12)
    _mesh(body, door, Vector3(0, 0.92, 2.27), _material(Color(0.08, 0.18, 0.36), 0.3, 0.1))
    var sign_ring := TorusMesh.new()
    sign_ring.inner_radius = 0.52
    sign_ring.outer_radius = 0.66
    var ring_node := _mesh(body, sign_ring, Vector3(0, 4.45, 0), _material(Color(1, 0.91, 0.62), 0.24, 0.2, true))
    ring_node.rotation_degrees = Vector3(90, 0, 0)
    var sign := Label3D.new()
    sign.text = symbol
    sign.font_size = 82
    sign.position = Vector3(0, 4.45, 0.08)
    sign.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    sign.modulate = Color.WHITE
    body.add_child(sign)
    var collision := CollisionShape3D.new()
    var shape := BoxShape3D.new()
    shape.size = Vector3(5.8, 5.0, 5.0)
    collision.shape = shape
    collision.position = Vector3(0, 2.4, 0)
    body.add_child(collision)
    add_child(body)
    _add_label(title, at + Vector3(0, 5.35, 0), 30)
    _add_label(subtitle, at + Vector3(0, 4.85, 0), 18)
    destinations[id] = body

func _add_planet(id: String, title: String, at: Vector3, color: Color, symbol: String) -> void:
    var body := StaticBody3D.new()
    body.position = at
    body.set_meta("destination_id", id)
    var plinth := CylinderMesh.new()
    plinth.top_radius = 1.65
    plinth.bottom_radius = 1.85
    plinth.height = 0.48
    _mesh(body, plinth, Vector3(0, -1.15, 0), _material(Color(0.82, 0.88, 0.96), 0.28, 0.28))
    var sphere := SphereMesh.new()
    sphere.radius = 1.15
    sphere.height = 2.3
    _mesh(body, sphere, Vector3.ZERO, _material(color, 0.26, 0.18, true))
    var ring := TorusMesh.new()
    ring.inner_radius = 1.32
    ring.outer_radius = 1.48
    var ring_node := _mesh(body, ring, Vector3.ZERO, _material(color.lightened(0.28), 0.2, 0.3, true))
    ring_node.rotation_degrees = Vector3(68, 0, 18)
    var label := Label3D.new()
    label.text = symbol
    label.font_size = 54
    label.position = Vector3(0, 0, 1.05)
    label.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    body.add_child(label)
    var collision := CollisionShape3D.new()
    var sphere_shape := SphereShape3D.new()
    sphere_shape.radius = 1.8
    collision.shape = sphere_shape
    body.add_child(collision)
    add_child(body)
    _add_label(title, at + Vector3(0, 2.15, 0), 24)
    destinations[id] = body

func _add_landmark(id: String, title: String, at: Vector3, color: Color, symbol: String) -> void:
    var body := StaticBody3D.new()
    body.position = at
    body.set_meta("destination_id", id)
    var pedestal := CylinderMesh.new()
    pedestal.top_radius = 1.25
    pedestal.bottom_radius = 1.45
    pedestal.height = 0.7
    _mesh(body, pedestal, Vector3(0, 0.35, 0), _material(Color(0.86, 0.90, 0.98), 0.3, 0.2))
    var icon := SphereMesh.new()
    icon.radius = 0.92
    icon.height = 1.84
    _mesh(body, icon, Vector3(0, 1.6, 0), _material(color, 0.22, 0.15, true))
    var label := Label3D.new()
    label.text = symbol
    label.font_size = 58
    label.position = Vector3(0, 1.6, 0.9)
    label.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    body.add_child(label)
    var collision := CollisionShape3D.new()
    var sphere_shape := SphereShape3D.new()
    sphere_shape.radius = 1.45
    collision.shape = sphere_shape
    collision.position.y = 1.2
    body.add_child(collision)
    add_child(body)
    _add_label(title, at + Vector3(0, 2.9, 0), 24)
    destinations[id] = body

func _add_label(value: String, at: Vector3, font_size := 28) -> void:
    var label := Label3D.new()
    label.text = value
    label.position = at
    label.font_size = font_size
    label.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    label.modulate = Color(0.97, 0.99, 1.0)
    label.outline_size = 8
    label.outline_modulate = Color(0.07, 0.15, 0.30, 0.92)
    add_child(label)

func _build_character() -> void:
    player = CharacterBody3D.new()
    player.name = "ZnaykaExplorer"
    player.position = Vector3(0, 0.95, 4.8)
    var collision := CollisionShape3D.new()
    var capsule := CapsuleShape3D.new()
    capsule.radius = 0.42
    capsule.height = 1.9
    collision.shape = capsule
    player.add_child(collision)

    # Friendly stylized explorer avatar built from lightweight 3D primitives.
    var body := CapsuleMesh.new()
    body.radius = 0.38
    body.height = 1.0
    _mesh(player, body, Vector3(0, 0.78, 0), _material(Color(0.48, 0.22, 0.78), 0.34))
    var head := SphereMesh.new()
    head.radius = 0.42
    head.height = 0.84
    _mesh(player, head, Vector3(0, 1.52, 0), _material(Color(1.0, 0.72, 0.53), 0.42))
    var hair := SphereMesh.new()
    hair.radius = 0.45
    hair.height = 0.5
    _mesh(player, hair, Vector3(0, 1.82, -0.08), _material(Color(0.30, 0.13, 0.07), 0.48))
    var bow := SphereMesh.new()
    bow.radius = 0.19
    bow.height = 0.28
    _mesh(player, bow, Vector3(0.30, 2.02, 0.02), _material(Color(1.0, 0.12, 0.48), 0.28, 0.0, true))
    var face := Label3D.new()
    face.text = "•  •\n  ◡"
    face.font_size = 26
    face.position = Vector3(0, 1.50, 0.39)
    face.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    face.modulate = Color(0.12, 0.16, 0.28)
    player.add_child(face)

    # Companion robot follows the learner.
    var robot := Node3D.new()
    robot.name = "RobotCompanion"
    robot.position = Vector3(1.05, 0.0, 0.35)
    player.add_child(robot)
    var robot_body := BoxMesh.new()
    robot_body.size = Vector3(0.68, 0.72, 0.55)
    _mesh(robot, robot_body, Vector3(0, 0.75, 0), _material(Color(0.83, 0.92, 1.0), 0.22, 0.32))
    var robot_head := SphereMesh.new()
    robot_head.radius = 0.48
    robot_head.height = 0.96
    _mesh(robot, robot_head, Vector3(0, 1.38, 0), _material(Color(0.90, 0.97, 1.0), 0.2, 0.3))
    var visor := SphereMesh.new()
    visor.radius = 0.34
    visor.height = 0.18
    var visor_node := _mesh(robot, visor, Vector3(0, 1.42, 0.40), _material(Color(0.025, 0.10, 0.27), 0.16, 0.35))
    visor_node.scale = Vector3(1.0, 0.62, 0.42)
    var smile := Label3D.new()
    smile.text = "⌣"
    smile.font_size = 30
    smile.position = Vector3(0, 1.38, 0.55)
    smile.modulate = Color(0.0, 0.86, 1.0)
    robot.add_child(smile)
    add_child(player)

func _build_camera() -> void:
    camera = Camera3D.new()
    camera.name = "WorldCamera"
    camera.current = true
    camera.fov = 62
    camera.position = Vector3(18, 20, 18)
    add_child(camera)

func _build_hud() -> void:
    var layer := CanvasLayer.new()
    layer.layer = 5
    add_child(layer)
    var root := Control.new()
    root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    root.mouse_filter = Control.MOUSE_FILTER_PASS
    layer.add_child(root)

    var header := PanelContainer.new()
    header.anchor_left = 0.02
    header.anchor_right = 0.70
    header.anchor_top = 0.025
    header.anchor_bottom = 0.14
    header.add_theme_stylebox_override("panel", _panel_style(Color(0.035, 0.10, 0.24, 0.84), Color(0.40, 0.78, 1.0, 0.55)))
    root.add_child(header)
    var header_col := VBoxContainer.new()
    header_col.add_theme_constant_override("separation", 3)
    header.add_child(header_col)
    var title := Label.new()
    title.text = "✦  ЗНАЙКА — ГОРОД ЗНАНИЙ"
    title.add_theme_font_size_override("font_size", 19)
    title.add_theme_color_override("font_color", Color.WHITE)
    header_col.add_child(title)
    var hint := Label.new()
    hint.text = "Коснись здания или планеты, чтобы отправиться в раздел"
    hint.add_theme_font_size_override("font_size", 11)
    hint.add_theme_color_override("font_color", Color(0.75, 0.89, 1.0))
    header_col.add_child(hint)

    var camera_box := HBoxContainer.new()
    camera_box.anchor_left = 1.0
    camera_box.anchor_right = 1.0
    camera_box.anchor_top = 0.025
    camera_box.anchor_bottom = 0.13
    camera_box.offset_left = -212
    camera_box.offset_right = -12
    camera_box.add_theme_constant_override("separation", 6)
    root.add_child(camera_box)
    camera_box.add_child(_make_button("КАРТА", Vector2(96, 46), func(): _set_camera_mode("isometric")))
    camera_box.add_child(_make_button("3D", Vector2(96, 46), func(): _set_camera_mode("third_person")))

    destination_label = Label.new()
    destination_label.anchor_left = 0.02
    destination_label.anchor_right = 0.76
    destination_label.anchor_top = 0.155
    destination_label.anchor_bottom = 0.21
    destination_label.add_theme_font_size_override("font_size", 13)
    destination_label.add_theme_color_override("font_color", Color(0.92, 0.97, 1.0))
    root.add_child(destination_label)

    var controls := HBoxContainer.new()
    controls.anchor_left = 0.5
    controls.anchor_right = 0.5
    controls.anchor_top = 1.0
    controls.anchor_bottom = 1.0
    controls.offset_left = -118
    controls.offset_right = 118
    controls.offset_top = -66
    controls.offset_bottom = -8
    controls.alignment = BoxContainer.ALIGNMENT_CENTER
    controls.add_theme_constant_override("separation", 5)
    root.add_child(controls)
    controls.add_child(_make_hold_button("◀", Vector2(-1, 0)))
    controls.add_child(_make_hold_button("▲", Vector2(0, -1)))
    controls.add_child(_make_hold_button("▼", Vector2(0, 1)))
    controls.add_child(_make_hold_button("▶", Vector2(1, 0)))

    var back := _make_button("←  В ПРИЛОЖЕНИЕ", Vector2(178, 46), func(): OS.shell_open("znayka://open/home"))
    back.anchor_left = 1.0
    back.anchor_right = 1.0
    back.anchor_top = 1.0
    back.anchor_bottom = 1.0
    back.offset_left = -194
    back.offset_right = -12
    back.offset_top = -62
    back.offset_bottom = -12
    root.add_child(back)

func _panel_style(fill: Color, border: Color) -> StyleBoxFlat:
    var style := StyleBoxFlat.new()
    style.bg_color = fill
    style.border_color = border
    style.set_border_width_all(1)
    style.set_corner_radius_all(18)
    style.content_margin_left = 12
    style.content_margin_right = 12
    style.content_margin_top = 8
    style.content_margin_bottom = 8
    return style

func _make_button(caption: String, size: Vector2, action: Callable) -> Button:
    var button := Button.new()
    button.text = caption
    button.custom_minimum_size = size
    button.add_theme_font_size_override("font_size", 12)
    button.add_theme_color_override("font_color", Color.WHITE)
    button.add_theme_color_override("font_hover_color", Color.WHITE)
    button.add_theme_stylebox_override("normal", _panel_style(Color(0.08, 0.24, 0.48, 0.92), Color(0.38, 0.75, 1.0, 0.8)))
    button.add_theme_stylebox_override("hover", _panel_style(Color(0.12, 0.39, 0.67, 0.96), Color(0.66, 0.91, 1.0, 1.0)))
    button.add_theme_stylebox_override("pressed", _panel_style(Color(0.16, 0.48, 0.72, 1.0), Color(1.0, 0.84, 0.38, 1.0)))
    button.pressed.connect(action)
    return button

func _make_hold_button(caption: String, axis: Vector2) -> Button:
    var button := _make_button(caption, Vector2(52, 52), func(): _set_move_axis(axis))
    button.button_down.connect(_set_move_axis.bind(axis))
    button.button_up.connect(_set_move_axis.bind(Vector2.ZERO))
    return button

func _set_move_axis(axis: Vector2) -> void:
    move_axis = axis

func _set_camera_mode(mode: String) -> void:
    camera_mode = mode
    if camera == null or player == null:
        return
    if mode == "isometric":
        camera.projection = Camera3D.PROJECTION_ORTHOGONAL
        camera.size = 37
        camera.position = Vector3(25, 29, 25)
        camera.look_at(Vector3(0, 0, 0), Vector3.UP)
    else:
        camera.projection = Camera3D.PROJECTION_PERSPECTIVE
        camera.fov = 66
        orbit_yaw = 0.0
        orbit_pitch = -0.22
        _update_follow_camera()
    camera.make_current()

func _update_follow_camera() -> void:
    if camera == null or player == null:
        return
    var target := player.global_position + Vector3(0, 1.25, 0)
    var offset := Vector3(sin(orbit_yaw) * camera_distance, 3.0 + orbit_pitch * 5.0, cos(orbit_yaw) * camera_distance)
    camera.global_position = target + offset
    camera.look_at(target, Vector3.UP)

func _physics_process(delta: float) -> void:
    if player == null:
        return
    var direction := Vector3(move_axis.x, 0, move_axis.y)
    if direction.length() > 1.0:
        direction = direction.normalized()
    if camera_mode == "third_person":
        direction = direction.rotated(Vector3.UP, orbit_yaw)
    player.velocity.x = direction.x * 4.4
    player.velocity.z = direction.z * 4.4
    if not player.is_on_floor():
        player.velocity.y -= 9.8 * delta
    else:
        player.velocity.y = -0.12
    player.move_and_slide()
    player.global_position.x = clamp(player.global_position.x, -WORLD_LIMIT, WORLD_LIMIT)
    player.global_position.z = clamp(player.global_position.z, -WORLD_LIMIT, WORLD_LIMIT)

func _process(delta: float) -> void:
    if camera_mode == "third_person":
        _update_follow_camera()
    if player != null:
        var companion := player.get_node_or_null("RobotCompanion")
        if companion != null:
            companion.position.y = 0.05 + sin(Time.get_ticks_msec() * 0.004) * 0.07
        var bow_node := player.get_child(4) if player.get_child_count() > 4 else null
        if bow_node is MeshInstance3D:
            bow_node.rotation.y += delta * 0.8

func _unhandled_input(event: InputEvent) -> void:
    if event is InputEventScreenTouch:
        if event.pressed:
            touch_origin = event.position
            _pick_destination(event.position)
        elif camera_mode == "third_person":
            touch_origin = Vector2.ZERO
    elif event is InputEventScreenDrag and camera_mode == "third_person":
        if event.position.y < get_viewport().get_visible_rect().size.y * 0.72:
            orbit_yaw -= event.relative.x * 0.006
            orbit_pitch = clamp(orbit_pitch - event.relative.y * 0.003, -0.7, 0.25)
    elif event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
        _pick_destination(event.position)

func _pick_destination(screen_position: Vector2) -> void:
    if camera == null:
        return
    var origin := camera.project_ray_origin(screen_position)
    var direction := camera.project_ray_normal(screen_position)
    var query := PhysicsRayQueryParameters3D.create(origin, origin + direction * 100.0)
    query.collide_with_areas = true
    var hit := get_world_3d().direct_space_state.intersect_ray(query)
    if hit.is_empty():
        return
    var collider = hit.get("collider")
    if collider is Node and collider.has_meta("destination_id"):
        var id := str(collider.get_meta("destination_id"))
        _select_destination(id)

func _select_destination(id: String) -> void:
    selected_destination = id
    _update_destination_label()
    _save_state()
    if id in ["school", "olympiads", "games", "tickets", "progress", "profile", "settings"]:
        var route := id
        OS.shell_open("znayka://open/" + route)
    else:
        # Subject planets open the matching subject area in the existing Android curriculum.
        var route := "subject-" + id
        OS.shell_open("znayka://open/" + route)

func _update_destination_label() -> void:
    if destination_label == null:
        return
    var names := {
        "central_city": "Ты в центральном городе • выбери здание или планету",
        "school": "Школа • уроки, классы 1–11 и школьные предметы",
        "olympiads": "Арена • олимпиады и конкурсы",
        "games": "Игровой парк • обучающие игры",
        "tickets": "Библиотека • карточки, задания, вопросы и билеты",
        "math": "Планета математики • уравнения, геометрия и практика",
        "science": "Планета науки • физика, химия и биология",
        "language": "Планета языков • русский и татарский языки",
        "history": "Планета истории • события и открытия",
        "progress": "Достижения • баллы, уровни и результаты",
        "profile": "Профиль ученика",
        "settings": "Настройки приложения"
    }
    destination_label.text = names.get(selected_destination, "Место выбрано")

func _save_state() -> void:
    var config := ConfigFile.new()
    config.set_value("world", "destination", selected_destination)
    config.set_value("world", "camera_mode", camera_mode)
    config.save(SAVE_PATH)

func _load_state() -> void:
    var config := ConfigFile.new()
    if config.load(SAVE_PATH) != OK:
        return
    selected_destination = str(config.get_value("world", "destination", "central_city"))
    camera_mode = str(config.get_value("world", "camera_mode", "isometric"))
