extends Node3D
class_name ZnaykaPhysicsGame
@export var game_title := "3D-игра"
@export var use_hinge := false
@export var block_count := 8
func _ready():
	_environment()
	_floor()
	_blocks()
	if use_hinge: _hinge()
func _environment():
	var w = WorldEnvironment.new()
	var e = Environment.new()
	e.background_mode = Environment.BG_SKY
	var sky = Sky.new()
	var m = ProceduralSkyMaterial.new()
	m.sky_top_color = Color("#5596D0")
	m.sky_horizon_color = Color("#DCEEFF")
	sky.sky_material = m
	e.sky = sky
	e.glow_enabled = true
	e.glow_intensity = 0.35
	w.environment = e
	add_child(w)
	var sun = DirectionalLight3D.new()
	sun.rotation_degrees = Vector3(-48,-28,0)
	sun.shadow_enabled = true
	add_child(sun)
	var cam = Camera3D.new()
	cam.position = Vector3(0,3.2,8.5)
	cam.look_at(Vector3.ZERO)
	cam.current = true
	add_child(cam)
func _floor():
	var b = StaticBody3D.new()
	b.position.y = -1.1
	var c = CollisionShape3D.new()
	var s = BoxShape3D.new()
	s.size = Vector3(12,0.3,8)
	c.shape = s
	b.add_child(c)
	add_child(b)
func _blocks():
	for i in range(block_count):
		var b = RigidBody3D.new()
		b.position = Vector3((i%4-1.5)*0.72,0.1+floori(i/4.0)*0.72,0)
		var c = CollisionShape3D.new()
		var s = BoxShape3D.new()
		s.size = Vector3(0.65,0.65,0.65)
		c.shape = s
		b.add_child(c)
		var mesh = MeshInstance3D.new()
		var cube = BoxMesh.new()
		cube.size = s.size
		mesh.mesh = cube
		b.add_child(mesh)
		add_child(b)
func _hinge():
	var a = StaticBody3D.new()
	a.position = Vector3(0,0.4,0)
	add_child(a)
	var b = RigidBody3D.new()
	b.position = Vector3(0,0.4,0)
	var c = CollisionShape3D.new()
	var s = BoxShape3D.new()
	s.size = Vector3(3,0.14,0.35)
	c.shape = s
	b.add_child(c)
	add_child(b)
	var h = HingeJoint3D.new()
	h.node_a = a.get_path()
	h.node_b = b.get_path()
	add_child(h)
