package com.stremiowt.android;

import android.service.notification.NotificationListenerService;

// Vide : Android ne laisse lire les sessions média des autres applis (ici Stremio) qu'à une appli qui a
// l'accès aux notifications. Ce service sert seulement à demander cet accès ; aucune notification n'est lue.
public class Listener extends NotificationListenerService {
}
