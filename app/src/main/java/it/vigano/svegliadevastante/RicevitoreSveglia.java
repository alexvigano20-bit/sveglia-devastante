package it.vigano.svegliadevastante;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Scatta all'orario: avvia il suono e programma gia' la sveglia successiva. */
public class RicevitoreSveglia extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        c.startForegroundService(new Intent(c, ServizioSveglia.class));
        Pianificatore.pianifica(c, System.currentTimeMillis() + 60_000L);
    }
}
