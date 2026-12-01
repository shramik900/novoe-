extends CharacterBody3D
class_name ZnaykaPlayer

@export var walk_speed: float = 4.2
@export var run_speed: float = 7.0
@export var jump_velocity: float = 5.2
@export var turn_smoothing: float = 11.0
@export var gravity: float = 18.0

const CHARACTER_SCENE_PATH := "res://models/znayka_boy.glb"
const LOOPING_ANIMATIONS := ["idle", "walk", "run", "fall", "wave", "cheer", "dance"]

var mobile_axis := Vector2.ZERO
var camera_yaw := 0.0
var is_running := false
var _jump_requested := false
var _animation_tree: AnimationTree
var _playback: AnimationNodeStateMachinePlayback
var _visual: Node3D
var _animation_player: AnimationPlayer

func _ready() -> void:
    name = "ZnaykaPlayer"
    _build_collision()
    _load_character_model()
    floor_snap_length = 0.3
    floor_max_angle = deg_to_rad(48.0)

func _build_collision() -> void:
    var collision := get_node_or_null("CollisionShape3D") as CollisionShape3D
    if collision == null:
        collision = CollisionShape3D.new()
        collision.name = "CollisionShape3D"
        add_child(collision)

    if collision.shape == null:
        var capsule := CapsuleShape3D.new()
        capsule.radius = 0.34
        capsule.height = 1.72
        collision.shape = capsule
    collision.position = Vector3(0.0, 0.86, 0.0)

func _load_character_model() -> void:
    var packed_model := load(CHARACTER_SCENE_PATH) as PackedScene
    if packed_model == null:
        push_error("Знайка: не удалось загрузить 3D-модель мальчика: " + CHARACTER_SCENE_PATH)
        return

    _visual = packed_model.instantiate() as Node3D
    if _visual == null:
        push_error("Знайка: GLB-модель не содержит корневой Node3D.")
        return

    _visual.name = "CharacterVisual"
    _visual.position = Vector3.ZERO
    _visual.scale = Vector3.ONE
    add_child(_visual)

    _animation_player = _visual.find_child("AnimationPlayer", true, false) as AnimationPlayer
    if _animation_player == null:
        push_error("Знайка: в GLB-модели не найден AnimationPlayer.")
        return

    for animation_name in LOOPING_ANIMATIONS:
        if _animation_player.has_animation(animation_name):
            _animation_player.get_animation(animation_name).loop_mode = Animation.LOOP_LINEAR

    if _animation_player.has_animation("jump"):
        _animation_player.get_animation("jump").loop_mode = Animation.LOOP_NONE
    else:
        push_error("Знайка: в модели отсутствует анимация jump.")

    _build_animation_tree()

func _build_animation_tree() -> void:
    var state_machine := AnimationNodeStateMachine.new()
    for state_name in ["idle", "walk", "run", "jump"]:
        if not _animation_player.has_animation(state_name):
            push_error("Знайка: отсутствует анимация " + state_name)
            return
        var animation_state := AnimationNodeAnimation.new()
        animation_state.animation = state_name
        state_machine.add_node(state_name, animation_state)

    for from_state in ["idle", "walk", "run", "jump"]:
        for to_state in ["idle", "walk", "run", "jump"]:
            if from_state == to_state:
                continue
            var transition := AnimationNodeStateMachineTransition.new()
            transition.xfade_time = 0.14
            state_machine.add_transition(from_state, to_state, transition)

    _animation_tree = AnimationTree.new()
    _animation_tree.name = "AnimationTree"
    _animation_tree.tree_root = state_machine
    add_child(_animation_tree)
    _animation_tree.anim_player = _animation_tree.get_path_to(_animation_player)
    _animation_tree.active = true
    _playback = _animation_tree.get("parameters/playback") as AnimationNodeStateMachinePlayback
    if _playback != null:
        _playback.start("idle")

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

    var started_jump := false
    if not is_on_floor():
        velocity.y -= gravity * delta
    elif _jump_requested or Input.is_action_just_pressed("jump"):
        velocity.y = jump_velocity
        started_jump = true
    else:
        velocity.y = -0.12

    _jump_requested = false
    move_and_slide()

    if _playback == null:
        return
    if started_jump:
        _playback.travel("jump")
    elif is_on_floor():
        if direction.length_squared() < 0.01:
            _playback.travel("idle")
        elif target_speed > walk_speed + 0.1:
            _playback.travel("run")
        else:
            _playback.travel("walk")
