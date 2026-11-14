package it.vigano.svegliadevastante;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Suona la sveglia in primo piano: funziona a schermo bloccato e con l'app chiusa.
 * Volume sveglia forzato al massimo ogni secondo, vibrazione continua,
 * schermata a tutto schermo sopra il blocco.
 */
public class ServizioSveglia extends Service {

    static volatile boolean inCorso = false;

    private static final String CANALE = "sveglia_devastante";
    private static final int ID_NOTIFICA = 1;
    private static final int RIPETI_DA_MS = 15_000; // dopo il primo giro si ripete dalla fase 2

    private final Handler h = new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private Ringtone riserva;
    private Vibrator vibratore;
    private PowerManager.WakeLock wakeLock;
    private AudioManager audio;
    private int volumePrecedente = -1;

    private final Runnable volumeAlMassimo = new Runnable() {
        @Override
        public void run() {
            alzaVolume();
            h.postDelayed(this, 1000);
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        avviaInPrimoPiano();
        if (inCorso) return START_STICKY;
        inCorso = true;

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "svegliadevastante:suona");
        wakeLock.acquire(60L * 60L * 1000L);

        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        volumePrecedente = audio.getStreamVolume(AudioManager.STREAM_ALARM);
        h.post(volumeAlMassimo);

        suona(scegliSuoneria());
        vibra();

        try {
            startActivity(new Intent(this, AttivitaSveglia.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION));
        } catch (Exception ignorata) {
            // ci pensa la notifica a tutto schermo
        }
        return START_STICKY;
    }

    private void avviaInPrimoPiano() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel canale = new NotificationChannel(CANALE, "Sveglia",
                NotificationManager.IMPORTANCE_HIGH);
        canale.setSound(null, null);
        canale.enableVibration(false);
        canale.setBypassDnd(true);
        canale.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(canale);

        PendingIntent schermata = PendingIntent.getActivity(this, 3,
                new Intent(this, AttivitaSveglia.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(this, CANALE)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("SVEGLIA!")
                .setContentText("Tocca per spegnere")
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setFullScreenIntent(schermata, true)
                .setContentIntent(schermata)
                .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(ID_NOTIFICA, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(ID_NOTIFICA, n);
        }
    }

    /** Scelta casuale tra le 6, MAI la stessa della volta precedente. */
    private String scegliSuoneria() {
        String ultima = Impostazioni.ultimaSuoneria(this);
        List<String> possibili = new ArrayList<>();
        for (String s : Impostazioni.SUONERIE) {
            if (!s.equals(ultima)) possibili.add(s);
        }
        String scelta = possibili.get(new Random().nextInt(possibili.size()));
        Impostazioni.salvaUltimaSuoneria(this, scelta);
        return scelta;
    }

    private AudioAttributes attributiSveglia() {
        return new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
    }

    private void suona(String nome) {
        try {
            AssetFileDescriptor fd = getAssets().openFd("suonerie/" + nome + ".mp3");
            player = new MediaPlayer();
            player.setAudioAttributes(attributiSveglia());
            player.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            fd.close();
            player.setOnCompletionListener(mp -> {
                mp.seekTo(RIPETI_DA_MS);
                mp.start();
            });
            player.setOnErrorListener((mp, what, extra) -> {
                suonoDiRiserva();
                return true;
            });
            player.prepare();
            player.start();
        } catch (Exception e) {
            suonoDiRiserva();
        }
    }

    /** Se il file non parte, usa comunque la suoneria sveglia di sistema. */
    private void suonoDiRiserva() {
        if (riserva != null) return;
        Uri u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        riserva = RingtoneManager.getRingtone(this, u);
        if (riserva != null) {
            riserva.setAudioAttributes(attributiSveglia());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) riserva.setLooping(true);
            riserva.play();
        }
    }

    private void vibra() {
        vibratore = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibratore == null || !vibratore.hasVibrator()) return;
        long[] schema = {0, 900, 150, 900, 150, 900, 500};
        vibratore.vibrate(VibrationEffect.createWaveform(schema, 0), attributiSveglia());
    }

    private void alzaVolume() {
        if (audio == null) return;
        try {
            audio.setStreamVolume(AudioManager.STREAM_ALARM,
                    audio.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
        } catch (SecurityException ignorata) {
            // "Non disturbare" puo' bloccarlo: il suono resta comunque attivo
        }
    }

    @Override
    public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (player != null) {
            try { player.stop(); } catch (Exception ignorata) { }
            player.release();
            player = null;
        }
        if (riserva != null) {
            riserva.stop();
            riserva = null;
        }
        if (vibratore != null) vibratore.cancel();
        if (audio != null && volumePrecedente >= 0) {
            try {
                audio.setStreamVolume(AudioManager.STREAM_ALARM, volumePrecedente, 0);
            } catch (SecurityException ignorata) { }
        }
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        inCorso = false;
        super.onDestroy();
    }
}
