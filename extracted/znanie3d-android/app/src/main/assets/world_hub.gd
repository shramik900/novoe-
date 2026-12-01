extends Node3D

const SAVE_PATH := "user://world_prototype.cfg"

var player: CharacterBody3D
var camera: Camera3D
var camera_mode := "isometric"
var move_axis := Vector2.ZERO
var selected_destination := "central_city"
var destination_label: Label
var joystick_knob: Panel
var camera_rig: Node3D
var zone_button: Button
var current_zone := ""
var destinations: Dictionary = {}

func _ready() -> void:
    _setup_input_actions()
    _build_environment()
    _build_ground()
    _build_player()
    _build_city_destinations()
    _build_planets()
    _build_ui()
    _load_state()
    _set_camera_mode(camera_mode)
    _update_destination_label()

func _build_environment() -> void:
    var world_env := WorldEnvironment.new()
    var env := Environment.new()
    env.background_mode = Environment.BG_SKY
    var sky := Sky.new()
    var sky_material := ProceduralSkyMaterial.new()
    sky_material.sky_top_color = Color(0.12, 0.30, 0.58)
    sky_material.sky_horizon_color = Color(0.68, 0.82, 0.96)
    sky_material.ground_bottom_color = Color(0.12, 0.17, 0.22)
    sky_material.ground_horizon_color = Color(0.46, 0.55, 0.63)
    sky_material.sun_angle_max = 18.0
    sky.sky_material = sky_material
    env.sky = sky
    env.ambient_light_source = Environment.AMBIENT_SOURCE_SKY
    env.ambient_light_energy = 0.85
    env.reflected_light_source = Environment.REFLECTION_SOURCE_SKY
    env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
    env.fog_enabled = true
    env.fog_light_color = Color(0.62, 0.73, 0.84)
    env.fog_density = 0.006
    world_env.environment = env
    add_child(world_env)

    var sun := DirectionalLight3D.new()
    sun.name = "SunWithShadows"
    sun.rotation_degrees = Vector3(-48, -32, 0)
    sun.light_color = Color(1.0, 0.91, 0.78)
    sun.light_energy = 1.25
    sun.shadow_enabled = true
    sun.directional_shadow_max_distance = 35.0
    sun.directional_shadow_mode = DirectionalLight3D.SHADOW_ORTHOGONAL
    add_child(sun)

func _setup_input_actions() -> void:
    var actions := {
        "move_left": KEY_A,
        "move_right": KEY_D,
        "move_forward": KEY_W,
        "move_back": KEY_S,
        "run": KEY_SHIFT
    }
    for action_name in actions:
        if not InputMap.has_action(action_name):
            InputMap.add_action(action_name)
        var event := InputEventKey.new()
        event.keycode = actions[action_name]
        InputMap.action_add_event(action_name, event)
    if not InputMap.has_action("jump"):
        InputMap.add_action("jump")
    var jump_key := InputEventKey.new()
    jump_key.keycode = KEY_SPACE
    InputMap.action_add_event("jump", jump_key)

func _build_ground() -> void:
    var ground := MeshInstance3D.new()
    var plane := PlaneMesh.new()
    plane.size = Vector2(42, 42)
    ground.mesh = plane
    var material := StandardMaterial3D.new()
    material.albedo_color = Color(0.22, 0.34, 0.49)
    material.roughness = 0.92
    ground.material_override = material
    ground.position.y = -0.12
    add_child(ground)

    var floor_body := StaticBody3D.new()
    floor_body.position.y = -0.22
    var floor_shape := CollisionShape3D.new()
    var box := BoxShape3D.new()
    box.size = Vector3(42, 0.2, 42)
    floor_shape.shape = box
    floor_body.add_child(floor_shape)
    add_child(floor_body)

    _add_path(Vector3(0, -0.02, 0), Vector3(26, 0.06, 3.2), Color(0.49, 0.58, 0.72))
    _add_path(Vector3(0, -0.01, 0), Vector3(3.2, 0.06, 26), Color(0.49, 0.58, 0.72))

func _add_path(at: Vector3, size: Vector3, color: Color) -> void:
    var mesh_instance := MeshInstance3D.new()
    var mesh := BoxMesh.new()
    mesh.size = size
    mesh_instance.mesh = mesh
    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    mat.roughness = 0.8
    mesh_instance.material_override = mat
    mesh_instance.position = at
    add_child(mesh_instance)

func _build_player() -> void:
    player = get_node_or_null("Player") as CharacterBody3D
    if player == null:
        var player_script: Script = load("res://player.gd")
        if player_script != null:
            player = player_script.new() as CharacterBody3D
            if player != null:
                player.name = "Player"
                add_child(player)
    camera_rig = get_node_or_null("CameraRig")
    if camera_rig == null:
        var camera_script: Script = load("res://camera.gd")
        if camera_script != null:
            camera_rig = camera_script.new() as Node3D
            if camera_rig != null:
                camera_rig.name = "CameraRig"
                add_child(camera_rig)
    if player == null:
        push_error("Не удалось создать Player. Проверь наличие player.gd.")
        return
    player.position = Vector3(0, 0.12, 5)
    if camera_rig != null:
        camera_rig.call("set_target", player)
        camera = camera_rig.get("camera") as Camera3D

func _build_city_destinations() -> void:
    _add_building("academy", "АКАДЕМИЯ", Vector3(-7, 1.1, -5), Vector3(3.2, 2.2, 3.2), Color(0.34, 0.53, 0.95))
    _add_building("laboratory", "ЛАБОРАТОРИЯ", Vector3(7, 1.1, -5), Vector3(3.2, 2.2, 3.2), Color(0.26, 0.72, 0.68))
    _add_building("arena", "АРЕНА", Vector3(-7, 1.1, 6), Vector3(3.2, 2.2, 3.2), Color(0.91, 0.57, 0.29))
    _add_building("spaceport", "КОСМОПОРТ", Vector3(7, 1.1, 6), Vector3(3.2, 2.2, 3.2), Color(0.61, 0.43, 0.88))

func _add_building(id: String, title: String, at: Vector3, size: Vector3, color: Color) -> void:
    var body := StaticBody3D.new()
    body.position = at
    body.set_meta("destination_id", id)
    var mesh_node := MeshInstance3D.new()
    var mesh := BoxMesh.new()
    mesh.size = size
    mesh_node.mesh = mesh
    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    mat.roughness = 0.48
    mat.metallic = 0.06
    mesh_node.material_override = mat
    body.add_child(mesh_node)

    var roof := MeshInstance3D.new()
    var roof_mesh := PrismMesh.new()
    roof_mesh.size = Vector3(size.x * 1.12, 0.9, size.z * 1.12)
    roof.mesh = roof_mesh
    var roof_mat := StandardMaterial3D.new()
    roof_mat.albedo_color = color.lightened(0.22)
    roof.material_override = roof_mat
    roof.position.y = size.y * 0.65
    body.add_child(roof)

    var collision := CollisionShape3D.new()
    var box := BoxShape3D.new()
    box.size = size
    collision.shape = box
    body.add_child(collision)
    add_child(body)
    _add_label(title, at + Vector3(0, size.y * 0.95, 0))
    destinations[id] = body
    var zone := Area3D.new()
    zone.name = "EntryZone_" + id
    zone.position = at
    zone.collision_layer = 0
    zone.collision_mask = 1
    var zone_shape := CollisionShape3D.new()
    var zone_sphere := SphereShape3D.new()
    zone_sphere.radius = 2.8
    zone_shape.shape = zone_sphere
    zone_shape.position.y = 1.0
    zone.add_child(zone_shape)
    zone.body_entered.connect(_on_zone_entered.bind(id, title))
    zone.body_exited.connect(_on_zone_exited.bind(id))
    add_child(zone)

func _build_planets() -> void:
    _add_planet("math", "ПЛАНЕТА МАТЕМАТИКИ", Vector3(0, 2.4, -11), Color(0.97, 0.68, 0.25))
    _add_planet("science", "ПЛАНЕТА НАУКИ", Vector3(-11, 2.4, 0), Color(0.27, 0.78, 0.73))
    _add_planet("language", "ПЛАНЕТА ЯЗЫКА", Vector3(11, 2.4, 0), Color(0.69, 0.53, 0.95))
    _add_planet("history", "ПЛАНЕТА ИСТОРИИ", Vector3(0, 2.4, 11), Color(0.91, 0.48, 0.42))

func _add_planet(id: String, title: String, at: Vector3, color: Color) -> void:
    var body := StaticBody3D.new()
    body.position = at
    body.set_meta("destination_id", id)
    var sphere_node := MeshInstance3D.new()
    var sphere := SphereMesh.new()
    sphere.radius = 1.05
    sphere.height = 2.1
    sphere_node.mesh = sphere
    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    mat.metallic = 0.14
    mat.roughness = 0.3
    sphere_node.material_override = mat
    body.add_child(sphere_node)

    var ring_node := MeshInstance3D.new()
    var ring := TorusMesh.new()
    ring.inner_radius = 1.18
    ring.outer_radius = 1.34
    ring_node.mesh = ring
    var ring_mat := StandardMaterial3D.new()
    ring_mat.albedo_color = color.lightened(0.28)
    ring_mat.metallic = 0.3
    ring_node.material_override = ring_mat
    ring_node.rotation_degrees = Vector3(68, 0, 18)
    body.add_child(ring_node)

    var collision := CollisionShape3D.new()
    var sphere_shape := SphereShape3D.new()
    sphere_shape.radius = 1.2
    collision.shape = sphere_shape
    body.add_child(collision)
    add_child(body)
    _add_label(title, at + Vector3(0, 1.65, 0))
    destinations[id] = body

    var entry_zone := Area3D.new()
    entry_zone.name = "PlanetEntryZone_" + id
    entry_zone.position = at
    entry_zone.collision_layer = 0
    entry_zone.collision_mask = 1
    var entry_shape := CollisionShape3D.new()
    var entry_sphere := SphereShape3D.new()
    entry_sphere.radius = 3.2
    entry_shape.shape = entry_sphere
    entry_shape.position.y = 1.0
    entry_zone.add_child(entry_shape)
    entry_zone.body_entered.connect(_on_zone_entered.bind(id, title))
    entry_zone.body_exited.connect(_on_zone_exited.bind(id))
    add_child(entry_zone)

func _add_label(value: String, at: Vector3) -> void:
    var label_3d := Label3D.new()
    label_3d.text = value
    label_3d.position = at
    label_3d.font_size = 34
    label_3d.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    label_3d.modulate = Color(0.96, 0.98, 1.0)
    add_child(label_3d)

func _build_ui() -> void:
    var layer := CanvasLayer.new()
    layer.layer = 5
    add_child(layer)
    var root := Control.new()
    root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    root.mouse_filter = Control.MOUSE_FILTER_PASS
    layer.add_child(root)

    var top_panel := Panel.new()
    top_panel.position = Vector2(16, 16)
    top_panel.size = Vector2(280, 82)
    top_panel.add_theme_stylebox_override("panel", _panel_style(Color(0.035, 0.075, 0.15, 0.86), 22, Color(0.42, 0.72, 1.0, 0.55)))
    root.add_child(top_panel)

    var title := Label.new()
    title.text = "ЗНАЙКА"
    title.position = Vector2(18, 12)
    title.add_theme_font_size_override("font_size", 23)
    title.add_theme_color_override("font_color", Color(1.0, 1.0, 1.0))
    top_panel.add_child(title)

    destination_label = Label.new()
    destination_label.position = Vector2(19, 44)
    destination_label.size = Vector2(245, 26)
    destination_label.add_theme_font_size_override("font_size", 13)
    destination_label.add_theme_color_override("font_color", Color(0.72, 0.88, 1.0))
    top_panel.add_child(destination_label)

    var camera_panel := Panel.new()
    camera_panel.anchor_left = 1.0
    camera_panel.anchor_right = 1.0
    camera_panel.offset_left = -206
    camera_panel.offset_right = -14
    camera_panel.offset_top = 18
    camera_panel.offset_bottom = 72
    camera_panel.add_theme_stylebox_override("panel", _panel_style(Color(0.035, 0.075, 0.15, 0.86), 18, Color(0.42, 0.72, 1.0, 0.45)))
    root.add_child(camera_panel)

    var camera_buttons := HBoxContainer.new()
    camera_buttons.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    camera_buttons.add_theme_constant_override("separation", 6)
    camera_panel.add_child(camera_buttons)
    camera_buttons.add_child(_make_ui_button("Карта", func(): _set_camera_mode("isometric")))
    camera_buttons.add_child(_make_ui_button("От 3-го лица", func(): _set_camera_mode("third_person")))

    var joystick_base := Panel.new()
    joystick_base.name = "VirtualJoystick"
    joystick_base.position = Vector2(24, -174)
    joystick_base.anchor_top = 1.0
    joystick_base.anchor_bottom = 1.0
    joystick_base.size = Vector2(150, 150)
    joystick_base.mouse_filter = Control.MOUSE_FILTER_STOP
    joystick_base.add_theme_stylebox_override("panel", _panel_style(Color(0.10, 0.19, 0.31, 0.68), 75, Color(0.75, 0.88, 1.0, 0.8), 3))
    root.add_child(joystick_base)

    joystick_knob = Panel.new()
    joystick_knob.name = "JoystickKnob"
    joystick_knob.position = Vector2(48, 48)
    joystick_knob.size = Vector2(54, 54)
    joystick_knob.mouse_filter = Control.MOUSE_FILTER_IGNORE
    joystick_knob.add_theme_stylebox_override("panel", _panel_style(Color(0.28, 0.67, 1.0, 0.96), 27, Color(1.0, 1.0, 1.0, 0.95), 2))
    joystick_base.add_child(joystick_knob)
    joystick_base.gui_input.connect(_on_joystick_gui_input)

    var hint := Label.new()
    hint.text = "ДВИЖЕНИЕ"
    hint.position = Vector2(39, -22)
    hint.anchor_top = 1.0
    hint.anchor_bottom = 1.0
    hint.add_theme_font_size_override("font_size", 11)
    hint.add_theme_color_override("font_color", Color(0.9, 0.95, 1.0, 0.9))
    root.add_child(hint)

    var touch_jump := TouchScreenButton.new()
    touch_jump.name = "MobileJumpButton"
    touch_jump.action = "jump"
    touch_jump.texture_normal = _make_jump_texture(Color(0.12, 0.48, 0.82, 0.86))
    touch_jump.texture_pressed = _make_jump_texture(Color(0.24, 0.68, 1.0, 0.98))
    var jump_shape := CircleShape2D.new()
    jump_shape.radius = 48.0
    touch_jump.shape = jump_shape
    touch_jump.passby_press = true
    touch_jump.position = get_viewport().get_visible_rect().size - Vector2(88, 88)
    layer.add_child(touch_jump)
    var jump_label := Label.new()
    jump_label.text = "ПРЫЖОК"
    jump_label.position = get_viewport().get_visible_rect().size - Vector2(137, 34)
    jump_label.add_theme_font_size_override("font_size", 12)
    jump_label.add_theme_color_override("font_color", Color(1.0, 1.0, 1.0, 0.96))
    root.add_child(jump_label)
    zone_button = _make_ui_button("ВОЙТИ", _enter_current_zone)
    zone_button.anchor_left = 0.5
    zone_button.anchor_right = 0.5
    zone_button.anchor_top = 1.0
    zone_button.anchor_bottom = 1.0
    zone_button.offset_left = -72
    zone_button.offset_right = 72
    zone_button.offset_top = -108
    zone_button.offset_bottom = -58
    zone_button.visible = false
    root.add_child(zone_button)

func _on_zone_entered(body: Node3D, zone_id: String, zone_title: String) -> void:
    if body != player:
        return
    current_zone = zone_id
    if destination_label != null:
        destination_label.text = zone_title
    if zone_button != null:
        zone_button.visible = true

func _on_zone_exited(body: Node3D, zone_id: String) -> void:
    if body != player or current_zone != zone_id:
        return
    current_zone = ""
    if zone_button != null:
        zone_button.visible = false

func _enter_current_zone() -> void:
    if current_zone != "":
        selected_destination = current_zone
        _update_destination_label()
        _save_state()

func _make_jump_texture(color: Color) -> Texture2D:
    var image := Image.create(112, 112, false, Image.FORMAT_RGBA8)
    image.fill(Color(0, 0, 0, 0))
    for y in range(112):
        for x in range(112):
            var distance := Vector2(x - 56, y - 56).length()
            if distance <= 52.0:
                var edge: float = clampf((52.0 - distance) / 4.0, 0.0, 1.0)
                image.set_pixel(x, y, Color(color.r, color.g, color.b, color.a * edge))
    return ImageTexture.create_from_image(image)

func _panel_style(bg: Color, radius: int, border: Color, border_width: int = 1) -> StyleBoxFlat:
    var style := StyleBoxFlat.new()
    style.bg_color = bg
    style.border_color = border
    style.set_border_width_all(border_width)
    style.set_corner_radius_all(radius)
    style.content_margin_left = 8
    style.content_margin_right = 8
    style.content_margin_top = 5
    style.content_margin_bottom = 5
    return style

func _make_ui_button(caption: String, action: Callable) -> Button:
    var button := Button.new()
    button.text = caption
    button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
    button.size_flags_vertical = Control.SIZE_EXPAND_FILL
    button.add_theme_font_size_override("font_size", 13)
    button.add_theme_color_override("font_color", Color.WHITE)
    button.add_theme_stylebox_override("normal", _panel_style(Color(0.12, 0.31, 0.52, 0.92), 14, Color(0.5, 0.78, 1.0, 0.8)))
    button.add_theme_stylebox_override("hover", _panel_style(Color(0.18, 0.43, 0.68, 0.98), 14, Color.WHITE))
    button.add_theme_stylebox_override("pressed", _panel_style(Color(0.08, 0.22, 0.4, 1.0), 14, Color(0.65, 0.86, 1.0)))
    button.pressed.connect(action)
    return button

func _on_joystick_gui_input(event: InputEvent) -> void:
    if event is InputEventScreenTouch:
        if event.pressed:
            _update_joystick(event.position)
        else:
            _reset_joystick()
    elif event is InputEventScreenDrag:
        _update_joystick(event.position)
    elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
        if event.pressed:
            _update_joystick(event.position)
        else:
            _reset_joystick()
    elif event is InputEventMouseMotion and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
        _update_joystick(event.position)

func _update_joystick(local_position: Vector2) -> void:
    if joystick_knob == null:
        return
    var center := Vector2(75, 75)
    var offset := local_position - center
    var radius := 42.0
    if offset.length() > radius:
        offset = offset.normalized() * radius
    joystick_knob.position = center + offset - joystick_knob.size * 0.5
    move_axis = Vector2(offset.x / radius, offset.y / radius)
    if player != null:
        player.call("set_mobile_axis", move_axis)

func _reset_joystick() -> void:
    move_axis = Vector2.ZERO
    if player != null:
        player.call("set_mobile_axis", Vector2.ZERO)
    if joystick_knob != null:
        joystick_knob.position = Vector2(48, 48)

func _jump_player() -> void:
    if player != null:
        player.call("request_jump")

func _set_camera_mode(mode: String) -> void:
    camera_mode = mode
    if camera_rig != null:
        camera_rig.call("set_top_view", mode == "isometric")
    if camera != null:
        camera.make_current()


func _unhandled_input(event: InputEvent) -> void:
    if event is InputEventScreenTouch and event.pressed:
        _pick_destination(event.position)
    elif event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
        _pick_destination(event.position)

func _pick_destination(screen_position: Vector2) -> void:
    if camera == null or player == null:
        return
    var origin := camera.project_ray_origin(screen_position)
    var direction := camera.project_ray_normal(screen_position)
    var query := PhysicsRayQueryParameters3D.create(origin, origin + direction * 80.0)
    var hit := get_world_3d().direct_space_state.intersect_ray(query)
    if hit.is_empty():
        return
    var collider = hit.get("collider")
    if collider is Node and collider.has_meta("destination_id"):
        selected_destination = str(collider.get_meta("destination_id"))
        var destination: Node3D = collider
        player.global_position = Vector3(destination.global_position.x, 0.9, destination.global_position.z + 2.6)
        _update_destination_label()
        _save_state()

func _update_destination_label() -> void:
    if destination_label == null:
        return
    var names := {
        "central_city": "Ты в центральном городе",
        "academy": "Академия • учебные миссии",
        "laboratory": "Лаборатория • эксперименты",
        "arena": "Арена • испытания",
        "spaceport": "Космопорт • путешествия",
        "math": "Планета математики • выбрана",
        "science": "Планета науки • выбрана",
        "language": "Планета языка • выбрана",
        "history": "Планета истории • выбрана",
        "russian": "Русский язык • учебный центр",
        "physics": "Физика • лаборатория экспериментов",
        "chemistry": "Химия • химическая лаборатория",
        "informatics": "Информатика • цифровая мастерская",
        "biology": "Биология • мир живой природы",
        "geography": "География • исследовательский центр",
        "tatar": "Татарский язык • учебный центр",
        "literature": "Татарская литература • библиотека"
    }
    destination_label.text = names.get(selected_destination, "Место выбрано")

func _load_state() -> void:
    var config := ConfigFile.new()
    if config.load(SAVE_PATH) != OK:
        return
    camera_mode = str(config.get_value("world", "camera_mode", "isometric"))
    selected_destination = str(config.get_value("world", "selected_destination", "central_city"))
    if player != null:
        var saved_position: Variant = config.get_value("world", "player_position", player.global_position)
        if saved_position is Vector3:
            player.global_position = saved_position

func _save_state() -> void:
    if player == null:
        return
    var config := ConfigFile.new()
    config.set_value("world", "camera_mode", camera_mode)
    config.set_value("world", "selected_destination", selected_destination)
    config.set_value("world", "player_position", player.global_position)
    config.save(SAVE_PATH)

func _notification(what: int) -> void:
    if what == NOTIFICATION_WM_CLOSE_REQUEST or what == NOTIFICATION_APPLICATION_PAUSED:
        _save_state()
