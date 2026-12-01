extends Node3D

# Additive city layer for the existing Znayka world.
# The original world_hub.gd, player, destinations and save data remain intact.

func _ready() -> void:
    print("[Znayka] CityExpansion: старт построения города")
    _build_subject_buildings()
    _build_central_plaza()
    _build_crosswalks_and_road_markings()
    _build_street_furniture()
    _build_mascots()
    print("[Znayka] CityExpansion: город создан")

func _material(color: Color, roughness: float = 0.72, metallic: float = 0.0, glow: bool = false) -> StandardMaterial3D:
    var material := StandardMaterial3D.new()
    material.albedo_color = color
    material.roughness = roughness
    material.metallic = metallic
    if glow:
        material.emission_enabled = true
        material.emission = color
        material.emission_energy_multiplier = 0.35
    return material

func _box(parent: Node3D, node_name: String, size: Vector3, at: Vector3, color: Color, roughness: float = 0.72) -> MeshInstance3D:
    var instance := MeshInstance3D.new()
    instance.name = node_name
    var mesh := BoxMesh.new()
    mesh.size = size
    instance.mesh = mesh
    instance.visibility_range_end = 85.0
    instance.material_override = _material(color, roughness)
    instance.position = at
    parent.add_child(instance)
    return instance

func _cylinder(parent: Node3D, node_name: String, radius: float, height: float, at: Vector3, color: Color) -> MeshInstance3D:
    var instance := MeshInstance3D.new()
    instance.name = node_name
    var mesh := CylinderMesh.new()
    mesh.top_radius = radius
    mesh.bottom_radius = radius
    mesh.height = height
    mesh.radial_segments = 12
    instance.mesh = mesh
    instance.visibility_range_end = 85.0
    instance.material_override = _material(color)
    instance.position = at
    parent.add_child(instance)
    return instance

func _sphere(parent: Node3D, node_name: String, radius: float, at: Vector3, color: Color) -> MeshInstance3D:
    var instance := MeshInstance3D.new()
    instance.name = node_name
    var mesh := SphereMesh.new()
    mesh.radius = radius
    mesh.height = radius * 2.0
    mesh.radial_segments = 16
    mesh.rings = 8
    instance.mesh = mesh
    instance.visibility_range_end = 85.0
    instance.material_override = _material(color, 0.42)
    instance.position = at
    parent.add_child(instance)
    return instance

func _build_subject_buildings() -> void:
    _add_subject_building("russian", "РУССКИЙ ЯЗЫК", Vector3(-15.0, 0.0, -15.0), Color(0.94, 0.43, 0.39))
    _add_subject_building("physics", "ФИЗИКА", Vector3(15.0, 0.0, -15.0), Color(0.30, 0.65, 0.94))
    _add_subject_building("chemistry", "ХИМИЯ", Vector3(-15.0, 0.0, 15.0), Color(0.30, 0.76, 0.62))
    _add_subject_building("informatics", "ИНФОРМАТИКА", Vector3(15.0, 0.0, 15.0), Color(0.60, 0.48, 0.91))
    _add_subject_building("biology", "БИОЛОГИЯ", Vector3(0.0, 0.0, -17.0), Color(0.37, 0.72, 0.43))
    _add_subject_building("geography", "ГЕОГРАФИЯ", Vector3(0.0, 0.0, 17.0), Color(0.24, 0.68, 0.77))
    _add_subject_building("tatar", "ТАТАРСКИЙ ЯЗЫК", Vector3(-17.0, 0.0, 0.0), Color(0.88, 0.62, 0.28))
    _add_subject_building("literature", "ТАТАРСКАЯ ЛИТЕРАТУРА", Vector3(17.0, 0.0, 0.0), Color(0.82, 0.48, 0.68))

func _add_subject_building(id: String, title: String, at: Vector3, color: Color) -> void:
    var building := StaticBody3D.new()
    building.name = "Subject_" + id
    building.position = at
    building.set_meta("destination_id", id)
    add_child(building)

    _box(building, "PavedFoundation", Vector3(4.0, 0.24, 4.0), Vector3(0, 0.12, 0), Color(0.78, 0.83, 0.88))
    _box(building, "MainBuilding", Vector3(3.1, 2.55, 3.1), Vector3(0, 1.52, 0), color)
    _box(building, "FrontTrim", Vector3(3.22, 0.16, 0.12), Vector3(0, 2.72, 1.58), color.lightened(0.28))
    _box(building, "Door", Vector3(0.72, 1.42, 0.12), Vector3(0, 0.83, 1.58), Color(0.22, 0.28, 0.39))
    _sphere(building, "DoorHandle", 0.055, Vector3(0.22, 0.84, 1.67), Color(1.0, 0.79, 0.32))

    for side in [-1.0, 1.0]:
        _box(building, "Window", Vector3(0.72, 0.68, 0.10), Vector3(side * 0.88, 1.88, 1.59), Color(0.70, 0.91, 1.0), 0.25)
        _box(building, "WindowFrameTop", Vector3(0.82, 0.07, 0.13), Vector3(side * 0.88, 2.25, 1.62), Color(0.96, 0.98, 1.0))
        _box(building, "WindowFrameBottom", Vector3(0.82, 0.07, 0.13), Vector3(side * 0.88, 1.51, 1.62), Color(0.96, 0.98, 1.0))

    var roof := MeshInstance3D.new()
    roof.name = "ColorfulRoof"
    var roof_mesh := PrismMesh.new()
    roof_mesh.size = Vector3(3.65, 0.9, 3.65)
    roof.mesh = roof_mesh
    roof.material_override = _material(color.darkened(0.12), 0.66)
    roof.position = Vector3(0, 3.18, 0)
    building.add_child(roof)

    _box(building, "EntranceStep", Vector3(1.15, 0.16, 0.55), Vector3(0, 0.08, 1.95), Color(0.88, 0.90, 0.94))

    var collision := CollisionShape3D.new()
    var shape := BoxShape3D.new()
    shape.size = Vector3(3.15, 2.7, 3.15)
    collision.shape = shape
    collision.position = Vector3(0, 1.45, 0)
    building.add_child(collision)

    var building_label := Label3D.new()
    building_label.name = "BuildingSign"
    building_label.text = title
    building_label.position = Vector3(0, 4.05, 0)
    building_label.font_size = 27
    building_label.outline_size = 7
    building_label.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    building_label.modulate = Color(0.98, 0.99, 1.0)
    building.add_child(building_label)

func _build_central_plaza() -> void:
    var plaza := Node3D.new()
    plaza.name = "CentralPlazaDecor"
    add_child(plaza)
    var fountain_body := StaticBody3D.new()
    fountain_body.name = "FountainCollision"
    var fountain_shape := CollisionShape3D.new()
    var fountain_cylinder := CylinderShape3D.new()
    fountain_cylinder.radius = 1.72
    fountain_cylinder.height = 0.45
    fountain_shape.shape = fountain_cylinder
    fountain_shape.position.y = 0.22
    fountain_body.add_child(fountain_shape)
    plaza.add_child(fountain_body)

    var base := MeshInstance3D.new()
    var base_mesh := CylinderMesh.new()
    base_mesh.top_radius = 1.75
    base_mesh.bottom_radius = 1.9
    base_mesh.height = 0.22
    base_mesh.radial_segments = 32
    base.mesh = base_mesh
    base.material_override = _material(Color(0.83, 0.88, 0.94))
    base.position = Vector3(0, 0.05, 0)
    plaza.add_child(base)

    var water := MeshInstance3D.new()
    var water_mesh := CylinderMesh.new()
    water_mesh.top_radius = 1.35
    water_mesh.bottom_radius = 1.35
    water_mesh.height = 0.08
    water_mesh.radial_segments = 32
    water.mesh = water_mesh
    water.material_override = _material(Color(0.24, 0.76, 0.94), 0.18, 0.32, true)
    water.position = Vector3(0, 0.22, 0)
    plaza.add_child(water)

    _cylinder(plaza, "FountainColumn", 0.24, 0.9, Vector3(0, 0.68, 0), Color(0.93, 0.96, 1.0))
    _sphere(plaza, "FountainTop", 0.32, Vector3(0, 1.18, 0), Color(0.43, 0.84, 1.0))
    _add_fountain_particles(plaza)

    for angle_index in range(8):
        var angle := TAU * float(angle_index) / 8.0
        var flower_position := Vector3(cos(angle) * 2.25, 0.24, sin(angle) * 2.25)
        _sphere(plaza, "Flower_" + str(angle_index), 0.18, flower_position, [Color(1.0, 0.55, 0.62), Color(1.0, 0.82, 0.35), Color(0.65, 0.58, 0.96)][angle_index % 3])

func _add_fountain_particles(parent: Node3D) -> void:
    var particles := GPUParticles3D.new()
    particles.name = "FountainWaterParticles"
    particles.amount = 56
    particles.lifetime = 1.1
    particles.position = Vector3(0, 0.78, 0)
    var process_material := ParticleProcessMaterial.new()
    process_material.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_SPHERE
    process_material.emission_sphere_radius = 0.18
    process_material.direction = Vector3(0, 1, 0)
    process_material.spread = 22.0
    process_material.initial_velocity_min = 1.2
    process_material.initial_velocity_max = 2.4
    process_material.gravity = Vector3(0, -3.2, 0)
    process_material.scale_min = 0.035
    process_material.scale_max = 0.075
    process_material.color = Color(0.48, 0.86, 1.0, 0.82)
    particles.process_material = process_material
    var droplet := SphereMesh.new()
    droplet.radius = 0.055
    droplet.height = 0.11
    var droplet_material := StandardMaterial3D.new()
    droplet_material.albedo_color = Color(0.55, 0.88, 1.0, 0.9)
    droplet_material.roughness = 0.22
    droplet.material = droplet_material
    particles.draw_pass_1 = droplet
    parent.add_child(particles)

func _build_crosswalks_and_road_markings() -> void:
    for side in [-1.0, 1.0]:
        for stripe_index in range(6):
            var offset := (float(stripe_index) - 2.5) * 0.42
            _box(self, "CrosswalkHorizontal", Vector3(0.22, 0.025, 2.65), Vector3(side * 3.45 + offset, 0.035, 0), Color(0.96, 0.98, 1.0))
            _box(self, "CrosswalkVertical", Vector3(2.65, 0.025, 0.22), Vector3(0, 0.035, side * 3.45 + offset), Color(0.96, 0.98, 1.0))

    for dash in [-10.0, -7.0, 7.0, 10.0]:
        _box(self, "RoadCenterDash", Vector3(1.0, 0.025, 0.075), Vector3(dash, 0.035, 0), Color(1.0, 0.82, 0.36))
        _box(self, "RoadCenterDash", Vector3(0.075, 0.025, 1.0), Vector3(0, 0.035, dash), Color(1.0, 0.82, 0.36))

func _build_street_furniture() -> void:
    var tree_positions := [
        Vector3(-11.5, 0, -17.5), Vector3(11.5, 0, -17.5),
        Vector3(-11.5, 0, 17.5), Vector3(11.5, 0, 17.5),
        Vector3(-18.5, 0, -9.0), Vector3(18.5, 0, -9.0),
        Vector3(-18.5, 0, 9.0), Vector3(18.5, 0, 9.0)
    ]
    for index in range(tree_positions.size()):
        _add_tree(tree_positions[index], index)

    var lamp_positions := [
        Vector3(-5.0, 0, -5.0), Vector3(5.0, 0, -5.0),
        Vector3(-5.0, 0, 5.0), Vector3(5.0, 0, 5.0),
        Vector3(-13.0, 0, 0), Vector3(13.0, 0, 0),
        Vector3(0, 0, -13.0), Vector3(0, 0, 13.0)
    ]
    for index in range(lamp_positions.size()):
        _add_lamp(lamp_positions[index], index)

    _add_bench(Vector3(-3.3, 0, -3.1), -0.5)
    _add_bench(Vector3(3.3, 0, -3.1), 0.5)
    _add_bench(Vector3(-3.3, 0, 3.1), 0.5)
    _add_bench(Vector3(3.3, 0, 3.1), -0.5)

func _add_tree(at: Vector3, index: int) -> void:
    var tree := StaticBody3D.new()
    tree.name = "CityTree_" + str(index)
    tree.position = at
    add_child(tree)
    _cylinder(tree, "Trunk", 0.22, 1.5, Vector3(0, 0.75, 0), Color(0.42, 0.25, 0.14))
    _sphere(tree, "LeavesLower", 0.95, Vector3(0, 1.75, 0), Color(0.20, 0.57, 0.34))
    _sphere(tree, "LeavesUpper", 0.72, Vector3(0, 2.45, 0), Color(0.30, 0.70, 0.42))
    var tree_collision := CollisionShape3D.new()
    var tree_shape := CapsuleShape3D.new()
    tree_shape.radius = 0.48
    tree_shape.height = 3.0
    tree_collision.shape = tree_shape
    tree_collision.position.y = 1.5
    tree.add_child(tree_collision)

func _add_lamp(at: Vector3, index: int) -> void:
    var lamp := StaticBody3D.new()
    lamp.name = "StreetLamp_" + str(index)
    lamp.position = at
    add_child(lamp)
    _cylinder(lamp, "Pole", 0.075, 3.1, Vector3(0, 1.55, 0), Color(0.20, 0.27, 0.38))
    _cylinder(lamp, "Base", 0.22, 0.22, Vector3(0, 0.11, 0), Color(0.33, 0.40, 0.52))
    _sphere(lamp, "LampGlow", 0.25, Vector3(0, 3.18, 0), Color(1.0, 0.88, 0.56))
    var lamp_collision := CollisionShape3D.new()
    var lamp_shape := CylinderShape3D.new()
    lamp_shape.radius = 0.16
    lamp_shape.height = 3.2
    lamp_collision.shape = lamp_shape
    lamp_collision.position.y = 1.6
    lamp.add_child(lamp_collision)

func _add_bench(at: Vector3, rotation_y: float) -> void:
    var bench := StaticBody3D.new()
    bench.name = "PlazaBench"
    bench.position = at
    bench.rotation.y = rotation_y
    add_child(bench)
    _box(bench, "Seat", Vector3(1.5, 0.14, 0.48), Vector3(0, 0.62, 0), Color(0.60, 0.36, 0.20))
    _box(bench, "Back", Vector3(1.5, 0.72, 0.14), Vector3(0, 1.0, -0.18), Color(0.66, 0.42, 0.24))
    for x in [-0.58, 0.58]:
        _box(bench, "Leg", Vector3(0.12, 0.62, 0.12), Vector3(x, 0.31, 0), Color(0.22, 0.28, 0.36))
    var bench_collision := CollisionShape3D.new()
    var bench_shape := BoxShape3D.new()
    bench_shape.size = Vector3(1.55, 1.1, 0.52)
    bench_collision.shape = bench_shape
    bench_collision.position.y = 0.58
    bench.add_child(bench_collision)

func _build_mascots() -> void:
    _add_robot(Vector3(4.5, 0.0, 1.8))
    _add_child_mascot(Vector3(-4.6, 0.0, 2.0), Color(0.22, 0.55, 0.95), Color(0.24, 0.16, 0.12))
    _add_child_mascot(Vector3(5.8, 0.0, 4.8), Color(0.96, 0.48, 0.66), Color(0.34, 0.20, 0.12))

func _add_robot(at: Vector3) -> void:
    var robot := StaticBody3D.new()
    robot.name = "ZnaykaWhiteRobot"
    robot.position = at
    add_child(robot)
    _box(robot, "RobotBody", Vector3(0.9, 1.05, 0.58), Vector3(0, 1.0, 0), Color(0.91, 0.95, 1.0), 0.28)
    _box(robot, "RobotHead", Vector3(0.92, 0.72, 0.68), Vector3(0, 1.95, 0), Color(0.98, 0.99, 1.0), 0.22)
    _box(robot, "FaceScreen", Vector3(0.72, 0.42, 0.045), Vector3(0, 1.96, 0.36), Color(0.08, 0.19, 0.30), 0.18)
    _sphere(robot, "LeftEye", 0.075, Vector3(-0.18, 2.0, 0.405), Color(0.34, 0.88, 1.0))
    _sphere(robot, "RightEye", 0.075, Vector3(0.18, 2.0, 0.405), Color(0.34, 0.88, 1.0))
    _cylinder(robot, "Antenna", 0.045, 0.34, Vector3(0, 2.5, 0), Color(0.78, 0.86, 0.96))
    _sphere(robot, "AntennaLight", 0.12, Vector3(0, 2.72, 0), Color(0.34, 0.88, 1.0))
    var dialog := Label3D.new()
    dialog.name = "NpcDialog"
    dialog.text = "Привет! Добро пожаловать в Знайку!"
    dialog.position = Vector3(0, 3.35, 0)
    dialog.font_size = 24
    dialog.outline_size = 6
    dialog.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    dialog.visible = false
    robot.add_child(dialog)
    var talk_zone := Area3D.new()
    talk_zone.name = "TalkZone"
    talk_zone.collision_layer = 0
    talk_zone.collision_mask = 1
    var talk_shape := CollisionShape3D.new()
    var talk_sphere := SphereShape3D.new()
    talk_sphere.radius = 2.7
    talk_shape.shape = talk_sphere
    talk_shape.position.y = 1.0
    talk_zone.add_child(talk_shape)
    talk_zone.body_entered.connect(_on_npc_body_entered.bind(dialog))
    talk_zone.body_exited.connect(_on_npc_body_exited.bind(dialog))
    robot.add_child(talk_zone)
    var bob := robot.create_tween()
    bob.set_loops()
    bob.tween_property(robot, "position:y", at.y + 0.10, 1.1).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
    bob.tween_property(robot, "position:y", at.y, 1.1).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
    _box(robot, "LeftArm", Vector3(0.22, 0.78, 0.24), Vector3(-0.62, 1.08, 0), Color(0.88, 0.93, 1.0))
    _box(robot, "RightArm", Vector3(0.22, 0.78, 0.24), Vector3(0.62, 1.08, 0), Color(0.88, 0.93, 1.0))
    _box(robot, "LeftFoot", Vector3(0.3, 0.18, 0.42), Vector3(-0.25, 0.08, 0.04), Color(0.28, 0.57, 0.82))
    _box(robot, "RightFoot", Vector3(0.3, 0.18, 0.42), Vector3(0.25, 0.08, 0.04), Color(0.28, 0.57, 0.82))
    var robot_collision := CollisionShape3D.new()
    var robot_shape := CapsuleShape3D.new()
    robot_shape.radius = 0.48
    robot_shape.height = 2.45
    robot_collision.shape = robot_shape
    robot_collision.position.y = 1.22
    robot.add_child(robot_collision)

func _on_npc_body_entered(body: Node3D, dialog: Label3D) -> void:
    if body is CharacterBody3D:
        dialog.visible = true

func _on_npc_body_exited(body: Node3D, dialog: Label3D) -> void:
    if body is CharacterBody3D:
        dialog.visible = false

func _add_child_mascot(at: Vector3, shirt_color: Color, hair_color: Color) -> void:
    var child := Node3D.new()
    child.name = "ZnaykaChildMascot"
    child.position = at
    add_child(child)
    _cylinder(child, "Body", 0.34, 0.9, Vector3(0, 0.95, 0), shirt_color)
    _sphere(child, "Head", 0.38, Vector3(0, 1.72, 0), Color(0.96, 0.76, 0.61))
    _sphere(child, "Hair", 0.39, Vector3(0, 1.94, -0.04), hair_color)
    _sphere(child, "LeftEye", 0.045, Vector3(-0.13, 1.75, 0.33), Color(0.12, 0.16, 0.22))
    _sphere(child, "RightEye", 0.045, Vector3(0.13, 1.75, 0.33), Color(0.12, 0.16, 0.22))
    _box(child, "LeftArm", Vector3(0.16, 0.62, 0.18), Vector3(-0.43, 1.02, 0), shirt_color)
    _box(child, "RightArm", Vector3(0.16, 0.62, 0.18), Vector3(0.43, 1.02, 0), shirt_color)
    _cylinder(child, "LeftLeg", 0.11, 0.52, Vector3(-0.16, 0.27, 0), Color(0.22, 0.30, 0.46))
    _cylinder(child, "RightLeg", 0.11, 0.52, Vector3(0.16, 0.27, 0), Color(0.22, 0.30, 0.46))
