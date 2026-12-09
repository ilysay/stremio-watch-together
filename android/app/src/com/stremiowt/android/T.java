package com.stremiowt.android;

import java.util.Locale;

// Textes de l'appli : français si le téléphone est en français, anglais sinon.
final class T {
    static final boolean FR = "fr".equals(Locale.getDefault().getLanguage());

    static String t(String fr, String en) { return FR ? fr : en; }

    static String f(String fr, String en, Object... args) { return String.format(t(fr, en), args); }

    private T() { }
}
