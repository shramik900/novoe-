extends Node3D
class_name ZnaykaCameraRig

@export var follow_smoothing: float = 8.0
@export var rotation_sensitivity: float = 0.008
@export var zoom_step: float = 1.0
@export var min_zoom: float = 3.0
@export var max_zoom: float = 9.0

var target: Node3D
var spring_arm: SpringArm3D
var camera: Camera3D
var yaw: float = 0.0
var pitch: float = deg_to_rad(-13.0)
var zoom_distance: float = 5.5
var top_view := false
var _dragging := false
var _last_pointer := Vector2.ZERO
var _pinch_distance := 0.0
var _touch_points: Dictionary = {}
var _target_position := Vector3.ZERO

func _ready() -> void:
    spring_arm = SpringArm3D.new()
    spring_arm.name = "SpringArm3D"
    spring_arm.spring_length = zoom_distance
    spring_arm.margin = 0.2
    add_child(spring_arm)
    camera = Camera3D.new()
    camera.name = "Camera3D"
    camera.current = true
    camera.fov = 68.0
    spring_arm.add_child(camera)
    camera.position = Vector3.ZERO
    camera.make_current()

func set_target(node: Node3D) -> void:
    target = node
    if target != null:
        global_position = target.global_position + Vector3(0, 1.1, 0)
        spring_arm.add_excluded_object(target.get_rid())

func set_top_view(enabled: bool) -> void:
    top_view = enabled

func _process(delta: float) -> void:
    if target == null:
        return
    var desired := target.global_position + Vector3(0, 1.15, 0)
    global_position = global_position.lerp(desired, min(follow_smoothing * delta, 1.0))
    if top_view:
        spring_arm.spring_length = lerp(spring_arm.spring_length, 15.0, min(5.0 * delta, 1.0))
        pitch = lerp(pitch, deg_to_rad(-78.0), min(4.0 * delta, 1.0))
    else:
        spring_arm.spring_length = lerp(spring_arm.spring_length, zoom_distance, min(5.0 * delta, 1.0))
        pitch = lerp(pitch, deg_to_rad(-13.0), min(4.0 * delta, 1.0))
    rotation = Vector3(pitch, yaw, 0.0)
    if target.has_method("set_camera_yaw"):
        target.set_camera_yaw(yaw)

func _unhandled_input(event: InputEvent) -> void:
    if event is InputEventScreenTouch:
        if event.pressed:
            _touch_points[event.index] = event.position
            _dragging = _touch_points.size() == 1 and event.position.x > get_viewport().get_visible_rect().size.x * 0.42
            _last_pointer = event.position
            if _touch_points.size() == 2:
                var points: Array = _touch_points.values()
                _pinch_distance = points[0].distance_to(points[1])
        else:
            _touch_points.erase(event.index)
            _dragging = false
            _pinch_distance = 0.0
    elif event is InputEventScreenDrag:
        if _touch_points.has(event.index):
            _touch_points[event.index] = event.position
        if _touch_points.size() >= 2:
            var points: Array = _touch_points.values()
            var distance: float = points[0].distance_to(points[1])
            if _pinch_distance > 0.0:
                zoom_distance = clamp(zoom_distance + (_pinch_distance - distance) * 0.025, min_zoom, max_zoom)
            _pinch_distance = distance
        elif _dragging:
            yaw -= event.relative.x * rotation_sensitivity
            if not top_view:
                pitch = clamp(pitch - event.relative.y * rotation_sensitivity, deg_to_rad(-35), deg_to_rad(8))
    elif event is InputEventMouseButton:
        if event.button_index == MOUSE_BUTTON_LEFT:
            _dragging = event.pressed
            _last_pointer = event.position
        elif event.pressed and event.button_index == MOUSE_BUTTON_WHEEL_UP:
            zoom_distance = clamp(zoom_distance - zoom_step, min_zoom, max_zoom)
        elif event.pressed and event.button_index == MOUSE_BUTTON_WHEEL_DOWN:
            zoom_distance = clamp(zoom_distance + zoom_step, min_zoom, max_zoom)
    elif event is InputEventMouseMotion and _dragging:
        yaw -= event.relative.x * rotation_sensitivity
        if not top_view:
            pitch = clamp(pitch - event.relative.y * rotation_sensitivity, deg_to_rad(-35), deg_to_rad(8))
