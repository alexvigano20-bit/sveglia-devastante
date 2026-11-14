package it.vigano.svegliadevastante;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Dopo un riavvio, un cambio d'ora o un aggiornamento dell'app, riprogramma la sveglia. */
public class RicevitoreAvvio extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Pianificatore.pianifica(c);
    }
}
