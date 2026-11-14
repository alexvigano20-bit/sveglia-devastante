package it.vigano.svegliadevastante;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/** Le uniche cose modificabili: orario, giorni, spegnimento con calcolo. */
final class Impostazioni {

    /** Suonerie fisse (non modificabili). */
    static final String[] SUONERIE = {
            "1_devastatore", "2_sirena", "3_martello", "4_clacson", "5_sciame", "6_terremoto"
    };

    /** Un bit per ogni Calendar.DAY_OF_WEEK (1 = domenica ... 7 = sabato). Di partenza: lunedi'-sabato. */
    static final int GIORNI_PREDEFINITI = bit(Calendar.MONDAY) | bit(Calendar.TUESDAY)
            | bit(Calendar.WEDNESDAY) | bit(Calendar.THURSDAY) | bit(Calendar.FRIDAY)
            | bit(Calendar.SATURDAY);

    private Impostazioni() { }

    static int bit(int giornoSettimana) {
        return 1 << giornoSettimana;
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("sveglia", Context.MODE_PRIVATE);
    }

    static int ora(Context c) { return p(c).getInt("ora", 6); }
    static int minuto(Context c) { return p(c).getInt("minuto", 0); }
    static int giorni(Context c) { return p(c).getInt("giorni", GIORNI_PREDEFINITI); }
    static boolean calcolo(Context c) { return p(c).getBoolean("calcolo", false); }
    static String ultimaSuoneria(Context c) { return p(c).getString("ultimaSuoneria", ""); }

    static void salvaOrario(Context c, int ora, int minuto) {
        p(c).edit().putInt("ora", ora).putInt("minuto", minuto).apply();
    }

    static void salvaGiorni(Context c, int giorni) {
        p(c).edit().putInt("giorni", giorni).apply();
    }

    static void salvaCalcolo(Context c, boolean attivo) {
        p(c).edit().putBoolean("calcolo", attivo).apply();
    }

    static void salvaUltimaSuoneria(Context c, String nome) {
        p(c).edit().putString("ultimaSuoneria", nome).commit();
    }
}
