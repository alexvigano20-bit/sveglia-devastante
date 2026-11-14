package it.vigano.svegliadevastante;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

/**
 * Schermata che compare sopra il blocco schermo mentre suona.
 * COLORI FISSI: lampeggio a 2 Hz tra bianco puro e azzurro ghiaccio, luminosita' al massimo.
 * (sotto i 3 lampi al secondo, la soglia di sicurezza per la luce lampeggiante)
 */
public class AttivitaSveglia extends Activity {

    static final int BIANCO = 0xFFFFFFFF;
    static final int GHIACCIO = 0xFF7FE0FF;
    static final int NERO = 0xFF000000;
    static final int BLU = 0xFF0066FF;

    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private FrameLayout radice;
    private LinearLayout colonna;
    private boolean chiaro = true;
    private boolean spenta = false;

    private int soluzione;
    private final StringBuilder digitato = new StringBuilder();
    private TextView tvConto;
    private TextView tvRisposta;

    private final Runnable lampo = new Runnable() {
        @Override
        public void run() {
            chiaro = !chiaro;
            radice.setBackgroundColor(chiaro ? BIANCO : GHIACCIO);
            h.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 1f; // luminosita' al massimo
        getWindow().setAttributes(lp);

        if (!ServizioSveglia.inCorso) {
            finish();
            return;
        }
        costruisci();
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics()));
    }

    private TextView testo(String s, float sp, int colore) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(colore);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private GradientDrawable fondo(int riempimento, int bordo) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(riempimento);
        g.setCornerRadius(dp(16));
        g.setStroke(dp(4), bordo);
        return g;
    }

    private void costruisci() {
        radice = new FrameLayout(this);
        radice.setBackgroundColor(BIANCO);
        colonna = new LinearLayout(this);
        colonna.setOrientation(LinearLayout.VERTICAL);
        colonna.setGravity(Gravity.CENTER_HORIZONTAL);
        colonna.setPadding(dp(20), dp(20), dp(20), dp(20));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        radice.addView(colonna, flp);

        colonna.addView(testo("SVEGLIA!", 56, NERO));
        Calendar ora = Calendar.getInstance();
        colonna.addView(testo(String.format(Locale.ITALY, "%02d:%02d",
                ora.get(Calendar.HOUR_OF_DAY), ora.get(Calendar.MINUTE)), 40, NERO));
        spazio(colonna, 24);

        if (Impostazioni.calcolo(this)) {
            costruisciCalcolo();
        } else {
            TextView spegni = testo("SPEGNI", 34, BIANCO);
            spegni.setBackground(fondo(NERO, NERO));
            spegni.setPadding(0, dp(30), 0, dp(30));
            spegni.setOnClickListener(v -> spegni());
            colonna.addView(spegni, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        setContentView(radice);
    }

    private void spazio(LinearLayout l, int altezzaDp) {
        View v = new View(this);
        l.addView(v, new LinearLayout.LayoutParams(1, dp(altezzaDp)));
    }

    private void costruisciCalcolo() {
        tvConto = testo("", 46, NERO);
        colonna.addView(tvConto);
        spazio(colonna, 8);

        tvRisposta = testo("", 46, NERO);
        tvRisposta.setBackground(fondo(BIANCO, NERO));
        tvRisposta.setMinHeight(dp(76));
        colonna.addView(tvRisposta, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        spazio(colonna, 12);

        GridLayout tastiera = new GridLayout(this);
        tastiera.setColumnCount(3);
        String[] tasti = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "CANC", "0", "OK"};
        for (String k : tasti) {
            boolean ok = k.equals("OK");
            TextView b = testo(k, k.equals("CANC") ? 18 : 30, ok ? BIANCO : NERO);
            b.setBackground(fondo(ok ? NERO : BIANCO, NERO));
            b.setPadding(0, dp(14), 0, dp(14));
            b.setOnClickListener(v -> premi(k));
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            glp.width = 0;
            glp.setMargins(dp(4), dp(4), dp(4), dp(4));
            tastiera.addView(b, glp);
        }
        colonna.addView(tastiera, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        nuovoConto();
    }

    private int tra(int a, int b) {
        return a + rnd.nextInt(b - a + 1);
    }

    private void nuovoConto() {
        int a, b;
        String t;
        switch (rnd.nextInt(3)) {
            case 0:
                a = tra(13, 49); b = tra(12, 39); soluzione = a + b; t = a + " + " + b; break;
            case 1:
                a = tra(31, 89); b = tra(11, 29); soluzione = a - b; t = a + " − " + b; break;
            default:
                a = tra(3, 9); b = tra(4, 9); soluzione = a * b; t = a + " × " + b; break;
        }
        tvConto.setText(t + " =");
        digitato.setLength(0);
        tvRisposta.setText("");
    }

    private void premi(String k) {
        if (spenta) return;
        if (k.equals("CANC")) {
            if (digitato.length() > 0) digitato.setLength(digitato.length() - 1);
        } else if (k.equals("OK")) {
            if (digitato.length() > 0 && Integer.parseInt(digitato.toString()) == soluzione) {
                spegni();
                return;
            }
            // sbagliato: la sveglia continua e arriva una nuova operazione
            ObjectAnimator.ofFloat(tvRisposta, "translationX", 0, -40, 40, -40, 40, 0)
                    .setDuration(300).start();
            h.postDelayed(this::nuovoConto, 320);
            return;
        } else if (digitato.length() < 3) {
            digitato.append(k);
        }
        tvRisposta.setText(digitato.toString());
    }

    private void spegni() {
        if (spenta) return;
        spenta = true;
        stopService(new Intent(this, ServizioSveglia.class));
        h.removeCallbacks(lampo);
        radice.setBackgroundColor(BIANCO);
        colonna.removeAllViews();
        colonna.addView(testo("BUONGIORNO", 46, BLU));
        h.postDelayed(this::finish, 2500);
    }

    private void nascondiBarre() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (radice != null && !spenta) {
            h.removeCallbacks(lampo);
            h.post(lampo);
        }
        nascondiBarre();
    }

    @Override
    protected void onPause() {
        super.onPause();
        h.removeCallbacks(lampo);
    }

    @Override
    public void onBackPressed() {
        // il tasto indietro non spegne la sveglia
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // i tasti del volume non abbassano la sveglia
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP
                || keyCode == KeyEvent.KEYCODE_VOLUME_MUTE) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
