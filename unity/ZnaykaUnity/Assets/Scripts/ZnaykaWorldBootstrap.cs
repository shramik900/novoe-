using System.Collections.Generic;
using UnityEngine;
using UnityEngine.EventSystems;
using UnityEngine.UI;

namespace Znayka.UnityWorld
{
    public sealed class ZnaykaWorldBootstrap : MonoBehaviour
    {
        public static ZnaykaWorldBootstrap Instance { get; private set; }

        private readonly List<Transform> swayingTrees = new List<Transform>();
        private Transform worldRoot;
        private Transform player;
        private Transform robot;
        private Transform cityCenter;
        private ZnaykaWorldCamera cameraController;
        private Text destinationStatus;
        private GameObject menuPanel;
        private float animationClock;

        private static readonly Color SkyTop = new Color(0.055f, 0.20f, 0.47f);
        private static readonly Color Grass = new Color(0.20f, 0.55f, 0.39f);

        private void Awake()
        {
            Instance = this;
            Application.targetFrameRate = 60;
            QualitySettings.vSyncCount = 0;
            QualitySettings.antiAliasing = 2;
            QualitySettings.shadowDistance = 48f;
            QualitySettings.shadows = ShadowQuality.All;
            BuildEnvironment();
            BuildIsland();
            BuildPaths();
            BuildLandmarks();
            BuildDestinations();
            BuildExplorer();
            BuildCamera();
            BuildHud();
            SelectDestination("central_city");
        }

        private void Update()
        {
            animationClock += Time.deltaTime;
            if (robot != null)
            {
                Vector3 p = robot.localPosition;
                p.y = 0.06f + Mathf.Sin(animationClock * 2.4f) * 0.07f;
                robot.localPosition = p;
            }
            foreach (Transform tree in swayingTrees)
            {
                if (tree != null)
                    tree.localRotation = Quaternion.Euler(0f, 0f, Mathf.Sin(animationClock * 0.8f + tree.position.x) * 2.2f);
            }
        }

        private Material Mat(Color color, float metallic = 0.04f, float smoothness = 0.35f, bool glow = false)
        {
            Shader shader = Shader.Find("Standard");
            Material material = new Material(shader);
            material.color = color;
            material.SetFloat("_Metallic", metallic);
            material.SetFloat("_Glossiness", smoothness);
            if (glow)
            {
                material.EnableKeyword("_EMISSION");
                material.SetColor("_EmissionColor", color * 0.45f);
            }
            return material;
        }

        private void BuildEnvironment()
        {
            Camera camera = Camera.main;
            if (camera == null)
            {
                GameObject cameraObject = new GameObject("WorldCamera");
                camera = cameraObject.AddComponent<Camera>();
                camera.tag = "MainCamera";
            }
            camera.clearFlags = CameraClearFlags.Skybox;
            camera.backgroundColor = SkyTop;
            RenderSettings.ambientMode = UnityEngine.Rendering.AmbientMode.Trilight;
            RenderSettings.ambientSkyColor = new Color(0.48f, 0.62f, 0.82f);
            RenderSettings.ambientEquatorColor = new Color(0.62f, 0.72f, 0.78f);
            RenderSettings.ambientGroundColor = new Color(0.24f, 0.30f, 0.34f);
            RenderSettings.ambientIntensity = 1.0f;
            RenderSettings.fog = true;
            RenderSettings.fogMode = FogMode.ExponentialSquared;
            RenderSettings.fogColor = new Color(0.39f, 0.57f, 0.72f);
            RenderSettings.fogDensity = 0.008f;

            GameObject sunObject = new GameObject("WarmKeyLight");
            Light sun = sunObject.AddComponent<Light>();
            sun.type = LightType.Directional;
            sun.color = new Color(1f, 0.88f, 0.72f);
            sun.intensity = 1.35f;
            sun.shadows = LightShadows.Soft;
            sun.shadowStrength = 0.72f;
            sunObject.transform.rotation = Quaternion.Euler(48f, -32f, 0f);

            GameObject fillObject = new GameObject("CoolFillLight");
            Light fill = fillObject.AddComponent<Light>();
            fill.type = LightType.Point;
            fill.color = new Color(0.25f, 0.60f, 1f);
            fill.intensity = 3.2f;
            fill.range = 28f;
            fillObject.transform.position = new Vector3(0f, 9f, 0f);
        }

        private void BuildIsland()
        {
            worldRoot = new GameObject("ZnaykaWorldRoot").transform;
            cityCenter = new GameObject("CityCenter").transform;
            cityCenter.SetParent(worldRoot, false);

            GameObject island = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            island.name = "FloatingIsland";
            island.transform.SetParent(worldRoot, false);
            island.transform.localPosition = new Vector3(0f, -1.5f, 0f);
            island.transform.localScale = new Vector3(25f, 3.0f, 25f);
            island.GetComponent<Renderer>().material = Mat(new Color(0.12f, 0.40f, 0.34f), 0f, 0.15f);

            GameObject top = GameObject.CreatePrimitive(PrimitiveType.Plane);
            top.name = "IslandGrass";
            top.transform.SetParent(worldRoot, false);
            top.transform.localPosition = new Vector3(0f, -0.05f, 0f);
            top.transform.localScale = new Vector3(4.2f, 1f, 4.2f);
            top.GetComponent<Renderer>().material = Mat(Grass, 0f, 0.1f);

            for (int i = 0; i < 5; i++)
            {
                GameObject rock = GameObject.CreatePrimitive(PrimitiveType.Sphere);
                rock.name = "FloatingRockLayer_" + i;
                rock.transform.SetParent(worldRoot, false);
                rock.transform.localPosition = new Vector3(0f, -3.2f - i * 0.65f, 0f);
                float s = 8.0f - i * 0.75f;
                rock.transform.localScale = new Vector3(s, 1.6f + i * 0.2f, s * 0.82f);
                rock.GetComponent<Renderer>().material = Mat(Color.Lerp(new Color(0.19f, 0.34f, 0.48f), Color.black, i * 0.075f));
                Destroy(rock.GetComponent<Collider>());
            }
            Destroy(island.GetComponent<Collider>());
            Destroy(top.GetComponent<Collider>());
        }

        private void BuildPaths()
        {
            AddBox("MainEastWestPath", new Vector3(0f, 0.03f, 0f), new Vector3(30f, 0.10f, 2.3f), new Color(0.86f, 0.82f, 0.70f));
            AddBox("MainNorthSouthPath", new Vector3(0f, 0.04f, 0f), new Vector3(2.3f, 0.11f, 30f), new Color(0.86f, 0.82f, 0.70f));
            AddBox("WestCrossPath", new Vector3(-7f, 0.045f, -5f), new Vector3(2f, 0.12f, 13f), new Color(0.67f, 0.81f, 0.88f));
            AddBox("EastCrossPath", new Vector3(7f, 0.045f, 5f), new Vector3(2f, 0.12f, 13f), new Color(0.67f, 0.81f, 0.88f));
            AddBox("NorthCrossPath", new Vector3(0f, 0.05f, -11f), new Vector3(13f, 0.12f, 1.8f), new Color(0.67f, 0.81f, 0.88f));
            AddBox("SouthCrossPath", new Vector3(0f, 0.05f, 11f), new Vector3(13f, 0.12f, 1.8f), new Color(0.67f, 0.81f, 0.88f));
        }

        private void BuildLandmarks()
        {
            AddCylinder("FountainPlinth", new Vector3(0f, 0.15f, 0f), new Vector3(6.4f, 0.42f, 6.4f), new Color(0.94f, 0.76f, 0.38f), 3.0f);
            AddCylinder("FountainWater", new Vector3(0f, 0.44f, 0f), new Vector3(4.5f, 0.12f, 4.5f), new Color(0.12f, 0.72f, 0.93f), 2.25f, true);
            GameObject fountain = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            fountain.name = "FountainGlow";
            fountain.transform.SetParent(worldRoot, false);
            fountain.transform.localPosition = new Vector3(0f, 1.1f, 0f);
            fountain.transform.localScale = new Vector3(1.0f, 1.15f, 1.0f);
            fountain.GetComponent<Renderer>().material = Mat(new Color(0.36f, 0.86f, 1f), 0.25f, 0.8f, true);
            Destroy(fountain.GetComponent<Collider>());
            for (int i = 0; i < 6; i++)
            {
                Vector3 p = new Vector3((i % 3 - 1) * 12f, 0f, (i / 3 == 0 ? -13f : 13f));
                AddTree(p);
            }
            Vector3[] lamps = {
                new Vector3(-4f,0f,-3f), new Vector3(4f,0f,-3f),
                new Vector3(-4f,0f,3f), new Vector3(4f,0f,3f)
            };
            foreach (Vector3 p in lamps)
            {
                AddCylinder("LanternPost", p + Vector3.up * 0.9f, new Vector3(0.3f, 1.8f, 0.3f), new Color(0.30f, 0.43f, 0.68f), 0.15f);
                AddSphere("LanternGlow", p + Vector3.up * 1.95f, Vector3.one * 0.5f, new Color(1f, 0.84f, 0.35f), true);
            }
            AddFountainParticles();
        }

        private void AddFountainParticles()
        {
            GameObject particleObject = new GameObject("FountainParticles");
            particleObject.transform.SetParent(worldRoot, false);
            particleObject.transform.localPosition = new Vector3(0f, 0.7f, 0f);
            ParticleSystem particles = particleObject.AddComponent<ParticleSystem>();
            var main = particles.main;
            main.loop = true;
            main.startLifetime = 1.0f;
            main.startSpeed = 1.2f;
            main.startSize = 0.08f;
            main.startColor = new Color(0.58f, 0.91f, 1f, 0.8f);
            main.maxParticles = 80;
            var emission = particles.emission;
            emission.rateOverTime = 22f;
            var shape = particles.shape;
            shape.shapeType = ParticleSystemShapeType.Circle;
            shape.radius = 1.2f;
        }

        private void AddTree(Vector3 position)
        {
            GameObject tree = new GameObject("AnimatedTree");
            tree.transform.SetParent(worldRoot, false);
            tree.transform.localPosition = position;
            swayingTrees.Add(tree.transform);
            AddCylinderChild(tree.transform, "TreeTrunk", new Vector3(0f, 0.75f, 0f), new Vector3(0.5f, 1.5f, 0.5f), new Color(0.40f, 0.22f, 0.12f));
            Color[] greens = { new Color(0.15f, 0.58f, 0.34f), new Color(0.22f, 0.69f, 0.40f), new Color(0.36f, 0.78f, 0.47f) };
            for (int i = 0; i < 3; i++)
                AddSphereChild(tree.transform, "TreeCrown_" + i, new Vector3(0f, 1.65f + i * 0.42f, 0f), Vector3.one * (1.75f - i * 0.18f), greens[i]);
        }

        private void BuildDestinations()
        {
            AddBuilding("school", "ШКОЛА", "Уроки и школьные предметы", new Vector3(-9f, 0f, -7f), new Color(0.25f, 0.53f, 0.98f), "⌂");
            AddBuilding("olympiads", "АРЕНА", "Олимпиады и конкурсы", new Vector3(9f, 0f, -7f), new Color(0.98f, 0.56f, 0.23f), "★");
            AddBuilding("games", "ИГРОВОЙ ПАРК", "Обучающие 3D-игры", new Vector3(-9f, 0f, 7f), new Color(0.30f, 0.76f, 0.58f), "✦");
            AddBuilding("tickets", "БИБЛИОТЕКА", "Карточки, задания и билеты", new Vector3(9f, 0f, 7f), new Color(0.62f, 0.42f, 0.91f), "▤");
            AddPlanet("subject-math", "МАТЕМАТИКА", new Vector3(0f, 2.4f, -15f), new Color(1f, 0.69f, 0.25f), "∑", "math");
            AddPlanet("subject-science", "НАУКА", new Vector3(-16f, 2.4f, 0f), new Color(0.20f, 0.79f, 0.78f), "⚗", "science");
            AddPlanet("subject-language", "ЯЗЫКИ", new Vector3(16f, 2.4f, 0f), new Color(0.72f, 0.53f, 0.98f), "АБ", "language");
            AddPlanet("subject-history", "ИСТОРИЯ", new Vector3(0f, 2.4f, 15f), new Color(0.96f, 0.43f, 0.40f), "⌛", "history");
            AddLandmark("progress", "ДОСТИЖЕНИЯ", new Vector3(-15f, 0f, 15f), new Color(1f, 0.78f, 0.22f), "🏆");
            AddLandmark("profile", "ПРОФИЛЬ", new Vector3(15f, 0f, 15f), new Color(0.25f, 0.70f, 0.98f), "☺");
            AddLandmark("settings", "НАСТРОЙКИ", new Vector3(0f, 0f, 19f), new Color(0.50f, 0.62f, 0.76f), "⚙");
        }

        private void AddBuilding(string route, string title, string subtitle, Vector3 position, Color color, string symbol)
        {
            GameObject root = new GameObject("Destination_" + route);
            root.transform.SetParent(worldRoot, false);
            root.transform.localPosition = position;
            root.AddComponent<ZnaykaDestination>().SetRoute(route);
            BoxCollider collider = root.AddComponent<BoxCollider>();
            collider.center = new Vector3(0f, 2.35f, 0f);
            collider.size = new Vector3(6.2f, 5.2f, 5.5f);
            AddBoxChild(root.transform, "BuildingBody", new Vector3(0f, 1.35f, 0f), new Vector3(5.2f, 2.7f, 4.5f), color);
            AddRoof(root.transform, new Vector3(0f, 3.55f, 0f), new Vector3(5.8f, 1.6f, 5f), color * 1.18f);
            AddBoxChild(root.transform, "Door", new Vector3(0f, 0.92f, 2.27f), new Vector3(1.15f, 1.8f, 0.12f), new Color(0.08f, 0.18f, 0.36f));
            AddSphereChild(root.transform, "GoldenSign", new Vector3(0f, 4.55f, 0f), Vector3.one * 0.62f, new Color(1f, 0.82f, 0.35f), true);
            AddWorldLabel(title + "\n" + subtitle, position + Vector3.up * 5.25f, 0.52f);
            AddWorldLabel(symbol, position + Vector3.up * 4.45f + Vector3.forward * 0.2f, 0.7f);
        }

        private void AddRoof(Transform parent, Vector3 position, Vector3 scale, Color color)
        {
            GameObject roof = GameObject.CreatePrimitive(PrimitiveType.Cube);
            roof.name = "RoundedStyleRoof";
            roof.transform.SetParent(parent, false);
            roof.transform.localPosition = position;
            roof.transform.localScale = scale;
            roof.transform.localRotation = Quaternion.Euler(0f, 45f, 0f);
            roof.GetComponent<Renderer>().material = Mat(color, 0.12f, 0.42f);
            Destroy(roof.GetComponent<Collider>());
        }

        private void AddPlanet(string route, string title, Vector3 position, Color color, string symbol, string nativeSubject)
        {
            GameObject root = new GameObject("Destination_" + route);
            root.transform.SetParent(worldRoot, false);
            root.transform.localPosition = position;
            root.AddComponent<ZnaykaDestination>().SetRoute(nativeSubject);
            SphereCollider collider = root.AddComponent<SphereCollider>();
            collider.radius = 1.8f;
            AddCylinderChild(root.transform, "PlanetPedestal", new Vector3(0f, -1.15f, 0f), new Vector3(3.5f, 0.48f, 3.5f), new Color(0.82f, 0.88f, 0.96f), true);
            AddSphereChild(root.transform, "SubjectPlanet", Vector3.zero, Vector3.one * 2.3f, color, true);
            AddSphereChild(root.transform, "PlanetGlow", new Vector3(0f, 0f, 1.05f), Vector3.one * 0.28f, Color.white, true);
            AddWorldLabel(title, position + Vector3.up * 2.1f, 0.48f);
            AddWorldLabel(symbol, position + Vector3.up * 0.1f + Vector3.forward * 1.1f, 0.58f);
        }

        private void AddLandmark(string route, string title, Vector3 position, Color color, string symbol)
        {
            GameObject root = new GameObject("Destination_" + route);
            root.transform.SetParent(worldRoot, false);
            root.transform.localPosition = position;
            root.AddComponent<ZnaykaDestination>().SetRoute(route);
            SphereCollider collider = root.AddComponent<SphereCollider>();
            collider.center = new Vector3(0f, 1.1f, 0f);
            collider.radius = 1.4f;
            AddCylinderChild(root.transform, "LandmarkPedestal", new Vector3(0f, 0.35f, 0f), new Vector3(2.6f, 0.7f, 2.6f), new Color(0.86f, 0.90f, 0.98f), true);
            AddSphereChild(root.transform, "LandmarkOrb", new Vector3(0f, 1.6f, 0f), Vector3.one * 1.8f, color, true);
            AddWorldLabel(title + "  " + symbol, position + Vector3.up * 2.9f, 0.46f);
        }

        private void BuildExplorer()
        {
            player = new GameObject("ZnaykaExplorer").transform;
            player.SetParent(worldRoot, false);
            player.localPosition = new Vector3(0f, 0f, 4.8f);
            AddCapsuleChild(player, "ExplorerBody", new Vector3(0f, 0.78f, 0f), new Vector3(0.76f, 1f, 0.76f), new Color(0.48f, 0.22f, 0.78f));
            AddSphereChild(player, "ExplorerHead", new Vector3(0f, 1.52f, 0f), new Vector3(0.84f, 0.84f, 0.84f), new Color(1f, 0.72f, 0.53f));
            AddSphereChild(player, "ExplorerHair", new Vector3(0f, 1.82f, -0.08f), new Vector3(0.9f, 0.5f, 0.8f), new Color(0.30f, 0.13f, 0.07f));
            AddSphereChild(player, "ExplorerBow", new Vector3(0.30f, 2.02f, 0.02f), Vector3.one * 0.35f, new Color(1f, 0.12f, 0.48f), true);

            robot = new GameObject("RobotCompanion").transform;
            robot.SetParent(player, false);
            robot.localPosition = new Vector3(1.05f, 0.05f, 0.35f);
            AddBoxChild(robot, "RobotBody", new Vector3(0f, 0.75f, 0f), new Vector3(0.68f, 0.72f, 0.55f), new Color(0.83f, 0.92f, 1f));
            AddSphereChild(robot, "RobotHead", new Vector3(0f, 1.38f, 0f), Vector3.one * 0.92f, new Color(0.90f, 0.97f, 1f));
            AddSphereChild(robot, "RobotVisor", new Vector3(0f, 1.42f, 0.40f), new Vector3(0.68f, 0.35f, 0.2f), new Color(0.025f, 0.10f, 0.27f), true);
        }

        private void BuildCamera()
        {
            Camera camera = Camera.main;
            cameraController = camera.gameObject.GetComponent<ZnaykaWorldCamera>();
            if (cameraController == null) cameraController = camera.gameObject.AddComponent<ZnaykaWorldCamera>();
            cameraController.Configure(camera, player, cityCenter);
        }

        private void BuildHud()
        {
            if (FindObjectOfType<EventSystem>() == null)
            {
                GameObject eventSystem = new GameObject("EventSystem");
                eventSystem.AddComponent<EventSystem>();
                eventSystem.AddComponent<StandaloneInputModule>();
            }
            GameObject canvasObject = new GameObject("ZnaykaHUD");
            Canvas canvas = canvasObject.AddComponent<Canvas>();
            canvas.renderMode = RenderMode.ScreenSpaceOverlay;
            CanvasScaler scaler = canvasObject.AddComponent<CanvasScaler>();
            scaler.uiScaleMode = CanvasScaler.ScaleMode.ScaleWithScreenSize;
            scaler.referenceResolution = new Vector2(1280f, 720f);
            scaler.matchWidthOrHeight = 0.5f;
            canvasObject.AddComponent<GraphicRaycaster>();

            RectTransform header = Panel(canvas.transform, "Header", new Vector2(0f, 1f), new Vector2(0f, 1f), new Vector2(0f, 1f), new Vector2(490f, 78f), new Vector2(18f, -18f), new Color(0.035f, 0.10f, 0.24f, 0.90f));
            Button menuButton = Button(header, "☰", new Vector2(58f, 58f), new Vector2(0f, 0.5f), new Vector2(8f, 0f), () => ToggleMenu());
            Text(header, "✦  ЗНАЙКА\nГОРОД ЗНАНИЙ", 23, TextAnchor.MiddleLeft, new Vector2(315f, 62f), new Vector2(76f, 0f), Color.white);

            RectTransform cameraPanel = Panel(canvas.transform, "CameraPanel", new Vector2(1f, 1f), new Vector2(1f, 1f), new Vector2(1f, 1f), new Vector2(230f, 64f), new Vector2(-248f, -20f), new Color(0.035f, 0.10f, 0.24f, 0.90f));
            Button map = Button(cameraPanel, "КАРТА", new Vector2(100f, 48f), new Vector2(0f, 0.5f), new Vector2(8f, 0f), () => cameraController.SetMode(true));
            Button view3d = Button(cameraPanel, "3D", new Vector2(100f, 48f), new Vector2(0f, 0.5f), new Vector2(118f, 0f), () => cameraController.SetMode(false));

            destinationStatus = Text(canvas.transform, "Ты в центральном городе • выбери здание или планету", 20, TextAnchor.MiddleLeft, new Vector2(800f, 42f), new Vector2(20f, -112f), new Color(0.96f, 0.98f, 1f));
            destinationStatus.rectTransform.anchorMin = new Vector2(0f, 1f);
            destinationStatus.rectTransform.anchorMax = new Vector2(0f, 1f);
            destinationStatus.rectTransform.pivot = new Vector2(0f, 1f);

            AddMoveButton(canvas.transform, "◀", new Vector2(-112f, 28f), new Vector2(-1f, 0f));
            AddMoveButton(canvas.transform, "▲", new Vector2(-56f, 82f), new Vector2(0f, 1f));
            AddMoveButton(canvas.transform, "▼", new Vector2(-56f, 28f), new Vector2(0f, -1f));
            AddMoveButton(canvas.transform, "▶", new Vector2(0f, 28f), new Vector2(1f, 0f));
            Button back = Button(canvas.transform, "←  В ПРИЛОЖЕНИЕ", new Vector2(220f, 54f), new Vector2(1f, 0f), new Vector2(-128f, 30f), () => ZnaykaRouteBridge.Open("home"));
            back.GetComponent<RectTransform>().anchorMin = back.GetComponent<RectTransform>().anchorMax = new Vector2(1f, 0f);
        }

        private void AddMoveButton(Transform parent, string caption, Vector2 offset, Vector2 axis)
        {
            Button button = Button(parent, caption, new Vector2(54f, 50f), new Vector2(0.5f, 0f), offset, () => cameraController.MovePlayer(axis));
            button.GetComponentInChildren<Text>().fontSize = 24;
        }

        private void ToggleMenu()
        {
            if (menuPanel != null)
            {
                Destroy(menuPanel);
                menuPanel = null;
                return;
            }
            Canvas canvas = FindObjectOfType<Canvas>();
            menuPanel = new GameObject("WorldMenuPanel", typeof(RectTransform), typeof(Image));
            menuPanel.transform.SetParent(canvas.transform, false);
            RectTransform listRoot = menuPanel.GetComponent<RectTransform>();
            listRoot.anchorMin = new Vector2(0f, 0f);
            listRoot.anchorMax = new Vector2(0f, 1f);
            listRoot.pivot = new Vector2(0f, 1f);
            listRoot.sizeDelta = new Vector2(350f, -120f);
            listRoot.anchoredPosition = new Vector2(18f, -102f);
            menuPanel.GetComponent<Image>().color = new Color(0.035f, 0.09f, 0.19f, 0.97f);
            Text(listRoot, "РАЗДЕЛЫ ГОРОДА ЗНАНИЙ", 20, TextAnchor.MiddleLeft, new Vector2(310f, 46f), new Vector2(18f, -28f), Color.white);

            GameObject viewportObject = new GameObject("MenuViewport", typeof(RectTransform), typeof(Image), typeof(Mask), typeof(ScrollRect));
            viewportObject.transform.SetParent(listRoot, false);
            RectTransform viewport = viewportObject.GetComponent<RectTransform>();
            viewport.anchorMin = Vector2.zero;
            viewport.anchorMax = Vector2.one;
            viewport.offsetMin = new Vector2(12f, 12f);
            viewport.offsetMax = new Vector2(-12f, -82f);
            viewportObject.GetComponent<Image>().color = new Color(1f, 1f, 1f, 0.015f);
            viewportObject.GetComponent<Mask>().showMaskGraphic = false;

            GameObject contentObject = new GameObject("MenuItems", typeof(RectTransform), typeof(VerticalLayoutGroup), typeof(ContentSizeFitter));
            contentObject.transform.SetParent(viewport, false);
            RectTransform content = contentObject.GetComponent<RectTransform>();
            content.anchorMin = new Vector2(0f, 1f);
            content.anchorMax = new Vector2(1f, 1f);
            content.pivot = new Vector2(0.5f, 1f);
            content.anchoredPosition = Vector2.zero;
            content.sizeDelta = new Vector2(0f, 0f);
            VerticalLayoutGroup layout = contentObject.GetComponent<VerticalLayoutGroup>();
            layout.spacing = 6f;
            layout.padding = new RectOffset(4, 4, 4, 4);
            layout.childControlWidth = true;
            layout.childControlHeight = true;
            layout.childForceExpandWidth = true;
            layout.childForceExpandHeight = false;
            ContentSizeFitter fitter = contentObject.GetComponent<ContentSizeFitter>();
            fitter.verticalFit = ContentSizeFitter.FitMode.PreferredSize;
            ScrollRect scroll = viewportObject.GetComponent<ScrollRect>();
            scroll.viewport = viewport;
            scroll.content = content;
            scroll.horizontal = false;
            scroll.vertical = true;
            string[,] items = {
                {"Главная","home"}, {"Школьные предметы","school"}, {"Обучающие карточки 3D","games"},
                {"Бот-фармер","botFarmer"}, {"Физическая лаборатория","physicsLab"}, {"Химическая лаборатория","chemistryLab"},
                {"Предметы и тренажёры","learn"}, {"Олимпиады","olympiads"}, {"Школьная программа","school"},
                {"Домашние задания","homework"}, {"Блокнот ошибок","notebook"}, {"ИИ-помощник","tutor"},
                {"Мой прогресс","progress"}, {"Знайка Premium","premium"}, {"Чат с родителем","familyChat"},
                {"Профиль и настройки","profile"}
            };
            for (int i = 0; i < items.GetLength(0); i++)
            {
                string route = items[i, 1];
                Button item = Button(content, items[i, 0], new Vector2(300f, 44f), new Vector2(0.5f, 1f), Vector2.zero, () =>
                {
                    Destroy(menuPanel);
                    menuPanel = null;
                    ZnaykaRouteBridge.Open(route);
                });
                RectTransform itemRect = item.GetComponent<RectTransform>();
                itemRect.anchorMin = new Vector2(0f, 1f);
                itemRect.anchorMax = new Vector2(1f, 1f);
                itemRect.pivot = new Vector2(0.5f, 1f);
                itemRect.sizeDelta = new Vector2(0f, 44f);
                item.GetComponentInChildren<Text>().alignment = TextAnchor.MiddleLeft;
                item.GetComponentInChildren<Text>().fontSize = 17;
            }
        }

        public void SelectDestination(string route)
        {
            string[] labels = {
                "Ты в центральном городе • выбери здание или планету",
                "Школа • уроки, классы 1–11 и школьные предметы",
                "Арена • олимпиады и конкурсы",
                "Игровой парк • обучающие игры",
                "Библиотека • карточки, задания, вопросы и билеты",
                "Планета математики • уравнения, геометрия и практика",
                "Планета науки • физика, химия и биология",
                "Планета языков • русский и татарский языки",
                "Планета истории • события и открытия",
                "Достижения • баллы, уровни и результаты",
                "Профиль ученика",
                "Настройки приложения"
            };
            string[] keys = { "central_city", "school", "olympiads", "games", "tickets", "math", "science", "language", "history", "progress", "profile", "settings" };
            int index = System.Array.IndexOf(keys, route);
            if (destinationStatus != null) destinationStatus.text = index >= 0 ? labels[index] : "Раздел выбран";
            if (route != "central_city") ZnaykaRouteBridge.Open(route);
        }

        private GameObject AddBox(string name, Vector3 position, Vector3 scale, Color color)
        {
            GameObject obj = GameObject.CreatePrimitive(PrimitiveType.Cube);
            obj.name = name;
            obj.transform.SetParent(worldRoot, false);
            obj.transform.localPosition = position;
            obj.transform.localScale = scale;
            obj.GetComponent<Renderer>().material = Mat(color);
            Destroy(obj.GetComponent<Collider>());
            return obj;
        }

        private void AddCylinder(string name, Vector3 position, Vector3 scale, Color color, float radius, bool glow = false)
        {
            GameObject obj = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
            obj.name = name;
            obj.transform.SetParent(worldRoot, false);
            obj.transform.localPosition = position;
            obj.transform.localScale = scale;
            obj.GetComponent<Renderer>().material = Mat(color, 0.18f, 0.6f, glow);
            Destroy(obj.GetComponent<Collider>());
        }

        private void AddSphere(string name, Vector3 position, Vector3 scale, Color color, bool glow = false)
        {
            GameObject obj = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            obj.name = name;
            obj.transform.SetParent(worldRoot, false);
            obj.transform.localPosition = position;
            obj.transform.localScale = scale;
            obj.GetComponent<Renderer>().material = Mat(color, 0.12f, 0.55f, glow);
            Destroy(obj.GetComponent<Collider>());
        }

        private void AddBoxChild(Transform parent, string name, Vector3 position, Vector3 scale, Color color)
        {
            GameObject obj = GameObject.CreatePrimitive(PrimitiveType.Cube);
            obj.name = name;
            obj.transform.SetParent(parent, false);
            obj.transform.localPosition = position;
            obj.transform.localScale = scale;
            obj.GetComponent<Renderer>().material = Mat(color, 0.08f, 0.4f);
            Destroy(obj.GetComponent<Collider>());
        }

        private void AddSphereChild(Transform parent, string name, Vector3 position, Vector3 scale, Color color, bool glow = false)
        {
            GameObject obj = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            obj.name = name;
            obj.transform.SetParent(parent, false);
            obj.transform.localPosition = position;
            obj.transform.localScale = scale;
            obj.GetComponent<Renderer>().material = Mat(color, 0.14f, 0.6f, glow);
            Destroy(obj.GetComponent<Collider>());
        }

        private void AddCylinderChild(Transform parent, string name, Vector3 position, Vector3 scale, Color color, bool glow = false)
        {
            GameObject obj = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
            obj.name = name;
            obj.transform.SetParent(parent, false);
            obj.transform.localPosition = position;
            obj.transform.localScale = scale;
            obj.GetComponent<Renderer>().material = Mat(color, 0.1f, 0.55f, glow);
            Destroy(obj.GetComponent<Collider>());
        }

        private void AddCapsuleChild(Transform parent, string name, Vector3 position, Vector3 scale, Color color)
        {
            GameObject obj = GameObject.CreatePrimitive(PrimitiveType.Capsule);
            obj.name = name;
            obj.transform.SetParent(parent, false);
            obj.transform.localPosition = position;
            obj.transform.localScale = scale;
            obj.GetComponent<Renderer>().material = Mat(color, 0.05f, 0.45f);
            Destroy(obj.GetComponent<Collider>());
        }

        private void AddWorldLabel(string value, Vector3 position, float size)
        {
            GameObject label = new GameObject("WorldLabel_" + value);
            label.transform.SetParent(worldRoot, false);
            label.transform.localPosition = position;
            TextMesh text = label.AddComponent<TextMesh>();
            text.text = value;
            text.fontSize = 54;
            text.characterSize = size * 0.06f;
            text.anchor = TextAnchor.MiddleCenter;
            text.alignment = TextAlignment.Center;
            text.color = Color.white;
            label.transform.LookAt(Camera.main.transform);
            label.transform.Rotate(0f, 180f, 0f);
        }

        private RectTransform Panel(Transform parent, string name, Vector2 anchorMin, Vector2 anchorMax, Vector2 pivot, Vector2 size, Vector2 position, Color color)
        {
            GameObject obj = new GameObject(name, typeof(RectTransform), typeof(Image));
            obj.transform.SetParent(parent, false);
            RectTransform rect = obj.GetComponent<RectTransform>();
            rect.anchorMin = anchorMin;
            rect.anchorMax = anchorMax;
            rect.pivot = pivot;
            rect.sizeDelta = size;
            rect.anchoredPosition = position;
            obj.GetComponent<Image>().color = color;
            return rect;
        }

        private Text Text(Transform parent, string value, int fontSize, TextAnchor alignment, Vector2 size, Vector2 position, Color color)
        {
            GameObject obj = new GameObject("Text_" + value, typeof(RectTransform), typeof(Text));
            obj.transform.SetParent(parent, false);
            RectTransform rect = obj.GetComponent<RectTransform>();
            rect.anchorMin = rect.anchorMax = new Vector2(0f, 0.5f);
            rect.pivot = new Vector2(0f, 0.5f);
            rect.sizeDelta = size;
            rect.anchoredPosition = position;
            Text text = obj.GetComponent<Text>();
            text.text = value;
            text.font = Resources.GetBuiltinResource<Font>("Arial.ttf");
            text.fontSize = fontSize;
            text.alignment = alignment;
            text.color = color;
            text.horizontalOverflow = HorizontalWrapMode.Wrap;
            text.verticalOverflow = VerticalWrapMode.Overflow;
            return text;
        }

        private Button Button(Transform parent, string caption, Vector2 size, Vector2 anchor, Vector2 position, UnityEngine.Events.UnityAction action)
        {
            GameObject obj = new GameObject("Button_" + caption, typeof(RectTransform), typeof(Image), typeof(Button));
            obj.transform.SetParent(parent, false);
            RectTransform rect = obj.GetComponent<RectTransform>();
            rect.anchorMin = rect.anchorMax = anchor;
            rect.pivot = anchor;
            rect.sizeDelta = size;
            rect.anchoredPosition = position;
            Image image = obj.GetComponent<Image>();
            image.color = new Color(0.12f, 0.30f, 0.50f, 0.96f);
            Button button = obj.GetComponent<Button>();
            button.targetGraphic = image;
            button.onClick.AddListener(action);
            GameObject labelObject = new GameObject("Label", typeof(RectTransform), typeof(Text));
            labelObject.transform.SetParent(obj.transform, false);
            RectTransform labelRect = labelObject.GetComponent<RectTransform>();
            labelRect.anchorMin = Vector2.zero;
            labelRect.anchorMax = Vector2.one;
            labelRect.offsetMin = Vector2.zero;
            labelRect.offsetMax = Vector2.zero;
            Text label = labelObject.GetComponent<Text>();
            label.font = Resources.GetBuiltinResource<Font>("Arial.ttf");
            label.text = caption;
            label.fontSize = 18;
            label.alignment = TextAnchor.MiddleCenter;
            label.color = Color.white;
            return button;
        }
    }
}
