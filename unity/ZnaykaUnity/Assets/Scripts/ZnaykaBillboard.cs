using UnityEngine;

namespace Znayka.UnityWorld
{
    public sealed class ZnaykaBillboard : MonoBehaviour
    {
        private Camera targetCamera;
        private void LateUpdate()
        {
            if (targetCamera == null) targetCamera = Camera.main;
            if (targetCamera != null) transform.rotation = Quaternion.LookRotation(
                transform.position - targetCamera.transform.position, Vector3.up);
        }
    }
}
