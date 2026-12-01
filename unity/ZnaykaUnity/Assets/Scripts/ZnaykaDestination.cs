using UnityEngine;

namespace Znayka.UnityWorld
{
    [DisallowMultipleComponent]
    public sealed class ZnaykaDestination : MonoBehaviour
    {
        [SerializeField] private string route = "school";
        public string Route => route;
        public void SetRoute(string value) => route = value;
    }
}
