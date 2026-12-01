extends CharacterBody3D
class_name ZnaykaPlayer

@export var walk_speed: float = 4.2
@export var run_speed: float = 7.0
@export var jump_velocity: float = 5.2
@export var turn_smoothing: float = 11.0
@export var gravity: float = 18.0

var mobile_axis := Vector2.ZERO
var camera_yaw := 0.0
var is_running := false
var _jump_requested := false
var _animation_tree: AnimationTree
var _playback: AnimationNodeStateMachinePlayback
var _visual: Node3D

func _ready() -> void:
    name = "ZnaykaPlayer"
    _build_collision()
    _build_articulated_avatar()
    _build_animation_graph()
    floor_snap_length = 0.3
    floor_max_angle = deg_to_rad(48.0)

func _build_collision() -> void:
    var collision := CollisionShape3D.new()
    var capsule := CapsuleShape3D.new()
    capsule.radius = 0.34
    capsule.height = 1.72
    collision.shape = capsule
    collision.position.y = 0.86
    add_child(collision)

func _mat(color: Color, roughness: float = 0.55, metallic: float = 0.0) -> StandardMaterial3D:
    var m := StandardMaterial3D.new()
    m.albedo_color = color
    m.roughness = roughness
    m.metallic = metallic
    return m

func _part(parent: Node3D, name_part: String, mesh: PrimitiveMesh, at: Vector3, color: Color) -> MeshInstance3D:
    var node := MeshInstance3D.new()
    node.name = name_part
    node.mesh = mesh
    node.position = at
    node.material_override = _mat(color)
    parent.add_child(node)
    return node

func _build_articulated_avatar() -> void:
    _visual = Node3D.new()
    _visual.name = "AvatarRig"
    add_child(_visual)

    var skeleton := Skeleton3D.new()
    skeleton.name = "Skeleton3D"
    _visual.add_child(skeleton)
    var bone_names := ["Root", "Spine", "Head", "LeftArm", "RightArm", "LeftLeg", "RightLeg"]
    for bone_name in bone_names:
        skeleton.add_bone(bone_name)
    skeleton.set_bone_parent(1, 0)
    skeleton.set_bone_parent(2, 1)
    skeleton.set_bone_parent(3, 1)
    skeleton.set_bone_parent(4, 1)
    skeleton.set_bone_parent(5, 0)
    skeleton.set_bone_parent(6, 0)
    skeleton.set_bone_rest(0, Transform3D(Basis.IDENTITY, Vector3.ZERO))
    skeleton.set_bone_rest(1, Transform3D(Basis.IDENTITY, Vector3(0, 1.02, 0)))
    skeleton.set_bone_rest(2, Transform3D(Basis.IDENTITY, Vector3(0, 0.60, 0)))
    skeleton.set_bone_rest(3, Transform3D(Basis.IDENTITY, Vector3(-0.39, 0.02, 0)))
    skeleton.set_bone_rest(4, Transform3D(Basis.IDENTITY, Vector3(0.39, 0.02, 0)))
    skeleton.set_bone_rest(5, Transform3D(Basis.IDENTITY, Vector3(-0.17, 0.39, 0)))
    skeleton.set_bone_rest(6, Transform3D(Basis.IDENTITY, Vector3(0.17, 0.39, 0)))

    var torso_mesh := CapsuleMesh.new()
    torso_mesh.radius = 0.32
    torso_mesh.height = 0.78
    _part(_visual, "Torso", torso_mesh, Vector3(0, 1.02, 0), Color(0.12, 0.43, 0.88))

    var head_mesh := SphereMesh.new()
    head_mesh.radius = 0.27
    head_mesh.height = 0.54
    _bone_part(skeleton, "Head", "HeadMesh", head_mesh, Vector3.ZERO, Color(0.96, 0.73, 0.57))

    var hair_mesh := SphereMesh.new()
    hair_mesh.radius = 0.28
    hair_mesh.height = 0.26
    _bone_part(skeleton, "Head", "Hair", hair_mesh, Vector3(0, 0.17, -0.035), Color(0.18, 0.12, 0.09))

    var eye_mesh := SphereMesh.new()
    eye_mesh.radius = 0.035
    eye_mesh.height = 0.07
    _bone_part(skeleton, "Head", "EyeL", eye_mesh, Vector3(-0.095, 0.03, 0.235), Color(0.04, 0.06, 0.1))
    _bone_part(skeleton, "Head", "EyeR", eye_mesh, Vector3(0.095, 0.03, 0.235), Color(0.04, 0.06, 0.1))

    var arm_mesh := CapsuleMesh.new()
    arm_mesh.radius = 0.105
    arm_mesh.height = 0.58
    _bone_part(skeleton, "LeftArm", "LeftArmMesh", arm_mesh, Vector3(0, -0.29, 0), Color(0.96, 0.73, 0.57))
    _bone_part(skeleton, "RightArm", "RightArmMesh", arm_mesh, Vector3(0, -0.29, 0), Color(0.96, 0.73, 0.57))

    var leg_mesh := CapsuleMesh.new()
    leg_mesh.radius = 0.13
    leg_mesh.height = 0.62
    _bone_part(skeleton, "LeftLeg", "LeftLegMesh", leg_mesh, Vector3(0, -0.29, 0), Color(0.12, 0.18, 0.34))
    _bone_part(skeleton, "RightLeg", "RightLegMesh", leg_mesh, Vector3(0, -0.29, 0), Color(0.12, 0.18, 0.34))

    var shoe_mesh := BoxMesh.new()
    shoe_mesh.size = Vector3(0.27, 0.13, 0.4)
    _bone_part(skeleton, "LeftLeg", "LeftShoe", shoe_mesh, Vector3(0, -0.57, 0.08), Color(0.96, 0.97, 1.0))
    _bone_part(skeleton, "RightLeg", "RightShoe", shoe_mesh, Vector3(0, -0.57, 0.08), Color(0.96, 0.97, 1.0))

func _bone_part(skeleton: Skeleton3D, bone: String, part_name: String, mesh: PrimitiveMesh, offset: Vector3, color: Color) -> MeshInstance3D:
    var attachment := BoneAttachment3D.new()
    attachment.name = part_name + "Attachment"
    attachment.bone_name = bone
    skeleton.add_child(attachment)
    var instance := MeshInstance3D.new()
    instance.name = part_name
    instance.mesh = mesh
    instance.position = offset
    instance.material_override = _mat(color)
    attachment.add_child(instance)
    return instance

func _build_animation_graph() -> void:
    var animation_player := AnimationPlayer.new()
    animation_player.name = "AnimationPlayer"
    add_child(animation_player)

    var library := AnimationLibrary.new()
    library.add_animation("idle", _make_cycle_animation(0.0))
    library.add_animation("walk", _make_cycle_animation(0.65))
    library.add_animation("run", _make_cycle_animation(1.0))
    library.add_animation("jump", _make_jump_animation())
    animation_player.add_animation_library("", library)

    var state_machine := AnimationNodeStateMachine.new()
    for state_name in ["idle", "walk", "run", "jump"]:
        var state := AnimationNodeAnimation.new()
        state.animation = state_name
        state_machine.add_node(state_name, state)
    for from_state in ["idle", "walk", "run", "jump"]:
        for to_state in ["idle", "walk", "run", "jump"]:
            if from_state != to_state:
                var transition := AnimationNodeStateMachineTransition.new()
                transition.xfade_time = 0.12
                state_machine.add_transition(from_state, to_state, transition)
    _animation_tree = AnimationTree.new()
    _animation_tree.name = "AnimationTree"
    _animation_tree.anim_player = NodePath("../AnimationPlayer")
    _animation_tree.tree_root = state_machine
    add_child(_animation_tree)
    _animation_tree.active = true
    _playback = _animation_tree.get("parameters/playback")
    _playback.start("idle")

func _make_cycle_animation(amount: float) -> Animation:
    var anim := Animation.new()
    anim.length = 0.8
    anim.loop_mode = Animation.LOOP_LINEAR
    _add_bone_rotation_track(anim, 3, deg_to_rad(-18) * amount, deg_to_rad(18) * amount)
    _add_bone_rotation_track(anim, 4, deg_to_rad(18) * amount, deg_to_rad(-18) * amount)
    _add_bone_rotation_track(anim, 5, deg_to_rad(22) * amount, deg_to_rad(-22) * amount)
    _add_bone_rotation_track(anim, 6, deg_to_rad(-22) * amount, deg_to_rad(22) * amount)
    return anim

func _add_bone_rotation_track(anim: Animation, bone_index: int, first_angle: float, last_angle: float) -> void:
    var track := anim.add_track(Animation.TYPE_VALUE)
    anim.track_set_path(track, NodePath("AvatarRig/Skeleton3D:bones/" + str(bone_index) + "/rotation"))
    anim.track_insert_key(track, 0.0, Quaternion(Vector3.RIGHT, first_angle))
    anim.track_insert_key(track, 0.4, Quaternion(Vector3.RIGHT, last_angle))
    anim.track_insert_key(track, 0.8, Quaternion(Vector3.RIGHT, first_angle))

func _make_jump_animation() -> Animation:
    var anim := Animation.new()
    anim.length = 0.55
    anim.loop_mode = Animation.LOOP_NONE
    var track := anim.add_track(Animation.TYPE_VALUE)
    anim.track_set_path(track, NodePath("AvatarRig:position"))
    anim.track_insert_key(track, 0.0, Vector3.ZERO)
    anim.track_insert_key(track, 0.25, Vector3(0, 0.12, 0))
    anim.track_insert_key(track, 0.55, Vector3.ZERO)
    return anim

func _add_rotation_track(anim: Animation, path: String, first: Vector3, last: Vector3) -> void:
    var track := anim.add_track(Animation.TYPE_VALUE)
    anim.track_set_path(track, NodePath(path + ":rotation"))
    anim.track_insert_key(track, 0.0, first)
    anim.track_insert_key(track, 0.4, last)
    anim.track_insert_key(track, 0.8, first)

func set_mobile_axis(axis: Vector2) -> void:
    mobile_axis = axis.limit_length(1.0)

func request_jump() -> void:
    _jump_requested = true

func set_camera_yaw(value: float) -> void:
    camera_yaw = value

func _physics_process(delta: float) -> void:
    var keyboard := Input.get_vector("move_left", "move_right", "move_forward", "move_back")
    var input_axis := mobile_axis if mobile_axis.length() > 0.08 else keyboard
    var right := Vector3(cos(camera_yaw), 0.0, sin(camera_yaw))
    var forward := Vector3(sin(camera_yaw), 0.0, -cos(camera_yaw))
    var direction := (right * input_axis.x + forward * -input_axis.y).normalized()
    var target_speed := run_speed if is_running or Input.is_action_pressed("run") else walk_speed
    velocity.x = direction.x * target_speed
    velocity.z = direction.z * target_speed

    if direction.length_squared() > 0.001:
        var target_angle := atan2(direction.x, direction.z)
        rotation.y = lerp_angle(rotation.y, target_angle, min(turn_smoothing * delta, 1.0))

    if not is_on_floor():
        velocity.y -= gravity * delta
    elif _jump_requested or Input.is_action_just_pressed("jump"):
        velocity.y = jump_velocity
        if _playback != null:
            _playback.travel("jump")
    else:
        velocity.y = -0.12
    _jump_requested = false
    move_and_slide()

    if _playback != null and is_on_floor():
        if direction.length_squared() < 0.01:
            _playback.travel("idle")
        elif target_speed > walk_speed + 0.1:
            _playback.travel("run")
        else:
            _playback.travel("walk")
