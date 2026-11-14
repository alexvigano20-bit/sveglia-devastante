package it.vigano.svegliadevastante;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Impostazioni: SOLO orario, giorni (domenica compresa) e spegnimento con calcolo.
 * COLORI FISSI: bianco #FFFFFF, blu elettrico #0066FF, ghiaccio #7FE0FF, nero.
 */
public class AttivitaPrincipale extends Activity {

    private static final int BIANCO = 0xFFFFFFFF;
    private static final int BLU = 0xFF0066FF;
    private static final int GHIACCIO = 0xFF7FE0FF;
    private static final int NERO = 0xFF000000;

    private static final int[] GIORNI = {
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
            Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
    };
    private static final String[] LETTERE = {"L", "M", "M", "G", "V", "S", "D"};

    private TextView tvOrario;
    private TextView tvCalcolo;
    private TextView tvProssima;
    private final TextView[] tastiGiorno = new TextView[7];
    private LinearLayout avvisi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        costruisci();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        aggiorna();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        aggiorna();
    }

    // ---------------------------------------------------------------- interfaccia

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics()));
    }

    private TextView testo(String s, float sp, int colore, boolean grassetto) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(colore);
        t.setTypeface(grassetto ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        return t;
    }

    private GradientDrawable fondo(int riempimento, int bordo, int raggioDp, int bordoDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(riempimento);
        g.setCornerRadius(dp(raggioDp));
        if (bordoDp > 0) g.setStroke(dp(bordoDp), bordo);
        return g;
    }

    private LinearLayout blocco(LinearLayout padre, String etichetta) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackground(fondo(BIANCO, NERO, 18, 4));
        b.setPadding(dp(16), dp(14), dp(16), dp(16));
        if (etichetta != null) {
            TextView e = testo(etichetta, 13, NERO, true);
            e.setLetterSpacing(0.15f);
            b.addView(e);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        padre.addView(b, lp);
        return b;
    }

    private void costruisci() {
        ScrollView scorri = new ScrollView(this);
        scorri.setBackgroundColor(BIANCO);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(20), dp(20), dp(28));
        scorri.addView(col);

        col.addView(testo("SVEGLIA", 36, BLU, true));
        col.addView(testo("DEVASTANTE", 36, NERO, true));

        // Orario
        LinearLayout bOrario = blocco(col, "ORARIO");
        tvOrario = testo("", 64, NERO, true);
        tvOrario.setGravity(Gravity.CENTER);
        tvOrario.setOnClickListener(v -> scegliOrario());
        bOrario.addView(tvOrario);

        // Giorni
        LinearLayout bGiorni = blocco(col, "GIORNI");
        LinearLayout riga = new LinearLayout(this);
        riga.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 7; i++) {
            final int giorno = GIORNI[i];
            TextView t = testo(LETTERE[i], 20, NERO, true);
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v -> {
                int g = Impostazioni.giorni(this) ^ Impostazioni.bit(giorno);
                Impostazioni.salvaGiorni(this, g);
                aggiorna();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
            lp.setMargins(dp(3), dp(10), dp(3), 0);
            riga.addView(t, lp);
            tastiGiorno[i] = t;
        }
        bGiorni.addView(riga);

        // Calcolo
        LinearLayout bCalcolo = blocco(col, null);
        LinearLayout rc = new LinearLayout(this);
        rc.setOrientation(LinearLayout.HORIZONTAL);
        rc.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout testi = new LinearLayout(this);
        testi.setOrientation(LinearLayout.VERTICAL);
        testi.addView(testo("Spegnimento con calcolo", 19, NERO, true));
        testi.addView(testo("Per spegnerla devi risolvere un'operazione", 14, NERO, false));
        rc.addView(testi, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvCalcolo = testo("", 18, BIANCO, true);
        tvCalcolo.setGravity(Gravity.CENTER);
        tvCalcolo.setOnClickListener(v -> {
            Impostazioni.salvaCalcolo(this, !Impostazioni.calcolo(this));
            aggiorna();
        });
        rc.addView(tvCalcolo, new LinearLayout.LayoutParams(dp(78), dp(46)));
        bCalcolo.addView(rc);

        // Prossima sveglia
        tvProssima = testo("", 18, BIANCO, true);
        tvProssima.setGravity(Gravity.CENTER);
        tvProssima.setPadding(dp(14), dp(18), dp(14), dp(18));
        tvProssima.setBackground(fondo(BLU, BLU, 18, 0));
        LinearLayout.LayoutParams lpp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpp.topMargin = dp(16);
        col.addView(tvProssima, lpp);

        // Avvisi sui permessi (compaiono solo se manca qualcosa)
        avvisi = new LinearLayout(this);
        avvisi.setOrientation(LinearLayout.VERTICAL);
        col.addView(avvisi);

        setContentView(scorri);
    }

    private void scegliOrario() {
        new TimePickerDialog(this, (view, ora, minuto) -> {
            Impostazioni.salvaOrario(this, ora, minuto);
            aggiorna();
        }, Impostazioni.ora(this), Impostazioni.minuto(this), true).show();
    }

    private void aggiorna() {
        tvOrario.setText(String.format(Locale.ITALY, "%02d:%02d",
                Impostazioni.ora(this), Impostazioni.minuto(this)));

        int g = Impostazioni.giorni(this);
        for (int i = 0; i < 7; i++) {
            boolean on = (g & Impostazioni.bit(GIORNI[i])) != 0;
            tastiGiorno[i].setBackground(on ? fondo(BLU, BLU, 12, 3) : fondo(BIANCO, NERO, 12, 3));
            tastiGiorno[i].setTextColor(on ? BIANCO : NERO);
        }

        boolean calc = Impostazioni.calcolo(this);
        tvCalcolo.setText(calc ? "SÌ" : "NO");
        tvCalcolo.setTextColor(calc ? BIANCO : NERO);
        tvCalcolo.setBackground(calc ? fondo(BLU, BLU, 23, 3) : fondo(BIANCO, NERO, 23, 3));

        Calendar n = Pianificatore.pianifica(this);
        if (n == null) {
            tvProssima.setText("Nessun giorno scelto: la sveglia è spenta");
        } else {
            String s = new SimpleDateFormat("EEEE d MMMM 'alle' HH:mm", Locale.ITALIAN)
                    .format(n.getTime());
            tvProssima.setText("Prossima sveglia:\n" + s);
        }
        aggiornaAvvisi();
    }

    // ---------------------------------------------------------------- permessi

    private void aggiornaAvvisi() {
        avvisi.removeAllViews();
        String pkg = getPackageName();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
            avviso("Consenti le notifiche, servono per far comparire la sveglia.",
                    new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, pkg));
        }
        if (Build.VERSION.SDK_INT >= 34) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (!nm.canUseFullScreenIntent()) {
                avviso("Consenti le notifiche a schermo intero, servono per accendere lo schermo.",
                        new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:" + pkg)));
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = getSystemService(AlarmManager.class);
            if (!am.canScheduleExactAlarms()) {
                avviso("Consenti sveglie e promemoria, serve per suonare all'orario esatto.",
                        new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + pkg)));
            }
        }
        PowerManager pm = getSystemService(PowerManager.class);
        if (!pm.isIgnoringBatteryOptimizations(pkg)) {
            avviso("Togli il risparmio batteria per questa app, così il telefono non la blocca di notte.",
                    new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + pkg)));
        }
    }

    private void avviso(String messaggio, Intent azione) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackground(fondo(GHIACCIO, GHIACCIO, 16, 0));
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        b.addView(testo(messaggio, 15, NERO, true));
        TextView bottone = testo("SISTEMA ORA", 16, BIANCO, true);
        bottone.setGravity(Gravity.CENTER);
        bottone.setPadding(0, dp(12), 0, dp(12));
        bottone.setBackground(fondo(NERO, NERO, 12, 0));
        bottone.setOnClickListener(v -> apri(azione));
        LinearLayout.LayoutParams lpb = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lpb.topMargin = dp(10);
        b.addView(bottone, lpb);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        avvisi.addView(b, lp);
    }

    private void apri(Intent i) {
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        }
    }
}
