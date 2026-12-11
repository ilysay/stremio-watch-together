namespace StremioWT
{
    // Nouveautés montrées une fois après une mise à jour (Windows : WhatsNewForm, Linux et Mac : WhatsNewWindow).
    // La liste est à réécrire à chaque version publiée (textes traduits dans L.cs).
    static class WhatsNew
    {
        internal static (string Icon, string Title, string Body)[] Items => new[]
        {
            ("🔗", L.T("Fini le blocage sur « connexion… »"), L.T("Si la liaison avec Stremio n'aboutit pas, StremioWT réessaie tout seul au lieu de rester bloqué.")),
            ("🛡️", L.T("Lancé en administrateur ? Ça marche"), L.T("StremioWT trouve de nouveau Stremio 5 quand il est lancé en administrateur.")),
        };
    }
}
