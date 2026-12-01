extends Node3D

const SAVE_PATH := "user://world_prototype.cfg"

var player: CharacterBody3D
var camera: Camera3D
var camera_mode := "isometric"
var move_axis := Vector2.ZERO
var selected_destination := "central_city"
var destination_label: Label
var destinations: Dictionary = {}

func _ready() -> void:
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
    env.background_mode = Environment.BG_COLOR
    env.background_color = Color(0.035, 0.055, 0.11)
    env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
    env.ambient_light_color = Color(0.72, 0.79, 1.0)
    env.ambient_light_energy = 0.72
    world_env.environment = env
    add_child(world_env)

    var sun := DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-52, -32, 0)
    sun.light_energy = 1.35
    sun.shadow_enabled = true
    add_child(sun)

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
    player = CharacterBody3D.new()
    player.name = "ZnaykaExplorer"
    player.position = Vector3(0, 0.9, 5)

    var shape_node := CollisionShape3D.new()
    var capsule_shape := CapsuleShape3D.new()
    capsule_shape.radius = 0.36
    capsule_shape.height = 1.65
    shape_node.shape = capsule_shape
    player.add_child(shape_node)

    var avatar := MeshInstance3D.new()
    var capsule := CapsuleMesh.new()
    capsule.radius = 0.36
    capsule.height = 1.65
    avatar.mesh = capsule
    var avatar_mat := StandardMaterial3D.new()
    avatar_mat.albedo_color = Color(0.22, 0.72, 0.95)
    avatar_mat.metallic = 0.12
    avatar_mat.roughness = 0.28
    avatar.material_override = avatar_mat
    player.add_child(avatar)
    add_child(player)

    camera = Camera3D.new()
    camera.name = "WorldCamera"
    camera.current = true
    camera.fov = 58
    add_child(camera)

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
    add_child(layer)
    var root := Control.new()
    root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    layer.add_child(root)

    var title := Label.new()
    title.text = "ЗНАЙКА  •  ЦЕНТРАЛЬНЫЙ ГОРОД"
    title.position = Vector2(18, 72)
    title.add_theme_font_size_override("font_size", 22)
    title.add_theme_color_override("font_color", Color(0.96, 0.98, 1.0))
    root.add_child(title)

    destination_label = Label.new()
    destination_label.position = Vector2(18, 104)
    destination_label.add_theme_font_size_override("font_size", 15)
    destination_label.add_theme_color_override("font_color", Color(0.72, 0.88, 1.0))
    root.add_child(destination_label)

    var camera_buttons := HBoxContainer.new()
    camera_buttons.anchor_left = 1.0
    camera_buttons.anchor_right = 1.0
    camera_buttons.offset_left = -228
    camera_buttons.offset_right = -12
    camera_buttons.offset_top = 70
    camera_buttons.offset_bottom = 120
    camera_buttons.add_child(_make_button("Карта", Vector2(100, 46), func(): _set_camera_mode("isometric")))
    camera_buttons.add_child(_make_button("3-е лицо", Vector2(108, 46), func(): _set_camera_mode("third_person")))
    root.add_child(camera_buttons)

    var movement := HBoxContainer.new()
    movement.anchor_left = 0.5
    movement.anchor_right = 0.5
    movement.anchor_top = 1.0
    movement.anchor_bottom = 1.0
    movement.offset_left = -118
    movement.offset_right = 118
    movement.offset_top = -66
    movement.offset_bottom = -8
    movement.add_child(_make_hold_button("←", Vector2(-1, 0)))
    movement.add_child(_make_hold_button("↑", Vector2(0, -1)))
    movement.add_child(_make_hold_button("↓", Vector2(0, 1)))
    movement.add_child(_make_hold_button("→", Vector2(1, 0)))
    root.add_child(movement)

func _make_button(caption: String, size: Vector2, action: Callable) -> Button:
    var button := Button.new()
    button.text = caption
    button.custom_minimum_size = size
    button.add_theme_font_size_override("font_size", 15)
    button.pressed.connect(action)
    return button

func _make_hold_button(caption: String, axis: Vector2) -> Button:
    var button := Button.new()
    button.text = caption
    button.custom_minimum_size = Vector2(54, 54)
    button.add_theme_font_size_override("font_size", 20)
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
        camera.size = 32
        camera.position = Vector3(17, 20, 17)
        camera.look_at(Vector3.ZERO, Vector3.UP)
    else:
        camera.projection = Camera3D.PROJECTION_PERSPECTIVE
        camera.fov = 62
        camera.position = player.global_position + Vector3(0, 4.2, 7.5)
        camera.look_at(player.global_position + Vector3(0, 1, 0), Vector3.UP)
    camera.make_current()

func _physics_process(delta: float) -> void:
    if player == null:
        return
    var direction := Vector3(move_axis.x, 0, move_axis.y)
    if direction.length() > 1.0:
        direction = direction.normalized()
    player.velocity.x = direction.x * 4.2
    player.velocity.z = direction.z * 4.2
    if not player.is_on_floor():
        player.velocity.y -= 9.8 * delta
    else:
        player.velocity.y = -0.15
    player.move_and_slide()

func _process(_delta: float) -> void:
    if camera_mode == "third_person" and camera != null and player != null:
        var target := player.global_position + Vector3(0, 4.2, 7.5)
        camera.global_position = camera.global_position.lerp(target, 0.12)
        camera.look_at(player.global_position + Vector3(0, 1, 0), Vector3.UP)

func _unhandled_input(event: InputEvent) -> void:
    if event is InputEventScreenTouch and event.pressed:
        _pick_destination(event.position)
    elif event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
        _pick_destination(event.position)

func _pick_destination(screen_position: Vector2) -> void:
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
    var saved_position = config.get_value("world", "player_position", player.global_position)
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
