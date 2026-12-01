using UnityEngine;

namespace Znayka.UnityWorld
{
    public static class ZnaykaRouteBridge
    {
        public static void Open(string route)
        {
            if (string.IsNullOrWhiteSpace(route)) return;
            route = route.Trim().Replace(" ", "%20");
            Application.OpenURL("znayka://open/" + route);
        }
    }
}
