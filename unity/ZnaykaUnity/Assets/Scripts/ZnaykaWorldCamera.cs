using UnityEngine;
using UnityEngine.EventSystems;

namespace Znayka.UnityWorld
{
    public sealed class ZnaykaWorldCamera : MonoBehaviour
    {
        [SerializeField] private Camera worldCamera;
        [SerializeField] private Transform player;
        [SerializeField] private Transform cityCenter;
        [SerializeField] private bool isometric = true;

        private float yaw = 45f;
        private float pitch = 38f;
        private float distance = 31f;
        private float orthoSize = 25f;
        private Vector2 touchStart;
        private Vector2 previousTouch;
        private bool dragging;
        private bool beganOverUi;
        private bool movedBeyondTap;
        private float pinchStart;
        private float pinchDistanceStart;
        private const float TapSlop = 22f;

        public bool Isometric => isometric;

        public void Configure(Camera camera, Transform playerTransform, Transform center)
        {
            worldCamera = camera;
            player = playerTransform;
            cityCenter = center;
            ApplyProjection();
            UpdateCameraPose();
        }

        public void SetMode(bool useIsometric)
        {
            isometric = useIsometric;
            if (isometric)
            {
                pitch = 38f;
                distance = 31f;
                orthoSize = Mathf.Clamp(orthoSize, 19f, 35f);
            }
            else
            {
                pitch = 18f;
                distance = 12f;
            }
            ApplyProjection();
            UpdateCameraPose();
        }

        public void MovePlayer(Vector2 axis)
        {
            if (player == null) return;
            Vector3 direction = new Vector3(axis.x, 0f, axis.y);
            if (direction.sqrMagnitude > 1f) direction.Normalize();
            direction = Quaternion.Euler(0f, yaw, 0f) * direction;
            player.position += direction * 1.15f;
            player.position = new Vector3(
                Mathf.Clamp(player.position.x, -30f, 30f),
                player.position.y,
                Mathf.Clamp(player.position.z, -30f, 30f));
        }

        private void Update()
        {
            if (worldCamera == null) return;
            HandleTouch();
            HandleMouseEditor();
            UpdateCameraPose();
        }

        private void HandleTouch()
        {
            if (Input.touchCount >= 2)
            {
                Touch a = Input.GetTouch(0);
                Touch b = Input.GetTouch(1);
                float currentDistance = Vector2.Distance(a.position, b.position);
                if (a.phase == TouchPhase.Began || b.phase == TouchPhase.Began || pinchStart <= 0f)
                {
                    pinchStart = currentDistance;
                    pinchDistanceStart = isometric ? orthoSize : distance;
                }
                else if (pinchStart > 0f)
                {
                    float scale = pinchStart / Mathf.Max(1f, currentDistance);
                    if (isometric) orthoSize = Mathf.Clamp(pinchDistanceStart * scale, 14f, 42f);
                    else distance = Mathf.Clamp(pinchDistanceStart * scale, 7f, 24f);
                }
                movedBeyondTap = true;
                dragging = false;
                return;
            }
            pinchStart = 0f;
            if (Input.touchCount != 1) return;

            Touch touch = Input.GetTouch(0);
            if (touch.phase == TouchPhase.Began)
            {
                touchStart = previousTouch = touch.position;
                dragging = false;
                movedBeyondTap = false;
                beganOverUi = EventSystem.current != null &&
                    EventSystem.current.IsPointerOverGameObject(touch.fingerId);
            }
            else if (touch.phase == TouchPhase.Moved)
            {
                Vector2 total = touch.position - touchStart;
                if (total.magnitude > TapSlop) movedBeyondTap = true;
                if (movedBeyondTap && !beganOverUi)
                {
                    dragging = true;
                    yaw -= touch.deltaPosition.x * 0.22f;
                    pitch = Mathf.Clamp(pitch - touch.deltaPosition.y * 0.12f, 12f, 72f);
                }
                previousTouch = touch.position;
            }
            else if (touch.phase == TouchPhase.Ended || touch.phase == TouchPhase.Canceled)
            {
                if (!movedBeyondTap && !beganOverUi && touch.phase == TouchPhase.Ended)
                    Pick(touch.position);
                dragging = false;
            }
        }

        private void HandleMouseEditor()
        {
            if (Input.touchCount > 0) return;
            if (Input.GetMouseButtonDown(0))
            {
                touchStart = Input.mousePosition;
                dragging = false;
                movedBeyondTap = false;
                beganOverUi = EventSystem.current != null && EventSystem.current.IsPointerOverGameObject();
            }
            if (Input.GetMouseButton(0))
            {
                Vector2 current = Input.mousePosition;
                Vector2 delta = current - touchStart;
                if (delta.magnitude > TapSlop) movedBeyondTap = true;
                if (movedBeyondTap && !beganOverUi)
                {
                    dragging = true;
                    yaw -= Input.GetAxis("Mouse X") * 4f;
                    pitch = Mathf.Clamp(pitch + Input.GetAxis("Mouse Y") * 4f, 12f, 72f);
                    touchStart = current;
                }
            }
            if (Input.GetMouseButtonUp(0) && !movedBeyondTap && !beganOverUi)
                Pick(Input.mousePosition);
            float scroll = Input.mouseScrollDelta.y;
            if (Mathf.Abs(scroll) > 0.01f)
            {
                if (isometric) orthoSize = Mathf.Clamp(orthoSize - scroll * 1.2f, 14f, 42f);
                else distance = Mathf.Clamp(distance - scroll, 7f, 24f);
            }
        }

        private void Pick(Vector2 screenPosition)
        {
            Ray ray = worldCamera.ScreenPointToRay(screenPosition);
            if (Physics.Raycast(ray, out RaycastHit hit, 150f))
            {
                ZnaykaDestination destination = hit.collider.GetComponentInParent<ZnaykaDestination>();
                if (destination != null)
                {
                    ZnaykaWorldBootstrap.Instance?.SelectDestination(destination.Route);
                }
            }
        }

        private void ApplyProjection()
        {
            if (worldCamera == null) return;
            worldCamera.orthographic = isometric;
            if (isometric) worldCamera.orthographicSize = orthoSize;
            else worldCamera.fieldOfView = 54f;
        }

        private void UpdateCameraPose()
        {
            if (worldCamera == null) return;
            Vector3 pivot = isometric || player == null
                ? (cityCenter != null ? cityCenter.position : Vector3.zero)
                : player.position + Vector3.up * 1.2f;
            Quaternion rotation = Quaternion.Euler(pitch, yaw, 0f);
            Vector3 offset = rotation * new Vector3(0f, 0f, -distance);
            worldCamera.transform.position = pivot + offset;
            worldCamera.transform.rotation = rotation;
            worldCamera.transform.LookAt(pivot, Vector3.up);
            if (isometric) worldCamera.orthographicSize = orthoSize;
        }
    }
}
