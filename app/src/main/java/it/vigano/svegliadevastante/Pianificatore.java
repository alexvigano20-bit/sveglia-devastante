package it.vigano.svegliadevastante;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;

/** Programma la prossima sveglia nel sistema: suona anche a telefono bloccato e app chiusa. */
final class Pianificatore {

    private Pianificatore() { }

    /** Prossimo istante valido dopo "da", oppure null se nessun giorno e' scelto. */
    static Calendar prossima(Context c, long da) {
        int giorni = Impostazioni.giorni(c);
        if (giorni == 0) return null;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(da);
        cal.set(Calendar.HOUR_OF_DAY, Impostazioni.ora(c));
        cal.set(Calendar.MINUTE, Impostazioni.minuto(c));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i < 8; i++) {
            if (cal.getTimeInMillis() > da
                    && (giorni & Impostazioni.bit(cal.get(Calendar.DAY_OF_WEEK))) != 0) {
                return cal;
            }
            cal.add(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, Impostazioni.ora(c));
            cal.set(Calendar.MINUTE, Impostazioni.minuto(c));
        }
        return null;
    }

    static Calendar pianifica(Context c) {
        return pianifica(c, System.currentTimeMillis());
    }

    static Calendar pianifica(Context c, long da) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent scatto = PendingIntent.getBroadcast(c, 1,
                new Intent(c, RicevitoreSveglia.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Calendar n = prossima(c, da);
        if (n == null) {
            am.cancel(scatto);
            return null;
        }
        PendingIntent mostra = PendingIntent.getActivity(c, 2,
                new Intent(c, AttivitaPrincipale.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            // setAlarmClock: la modalita' piu' affidabile, ignora il risparmio energetico
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(n.getTimeInMillis(), mostra), scatto);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.getTimeInMillis(), scatto);
        }
        return n;
    }
}
