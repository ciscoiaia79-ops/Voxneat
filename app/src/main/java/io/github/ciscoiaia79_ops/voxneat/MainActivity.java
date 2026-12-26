package io.github.ciscoiaia79_ops.voxneat;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.database.Cursor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.kaleyra.noise_filter.dispatcher.StandardDispatchers;
import com.kaleyra.noise_filter.model_loader.DeepFilterModelLoader;
import com.rikorose.deepfilternet.NativeDeepFilterNet;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Voxneat - Opcion B: todo en una pantalla.
 * Solo escoger un WAV ya grabado, limpiarlo en el telefono sin conexion
 * (DeepFilterNet via libreria Kaleyra), escuchar antes/despues y compartir
 * el WAV limpio. Entra WAV y sale WAV. No graba. El original nunca se toca.
 * Diseno: azul noche, naranja y turquesa, letra grande, sin pestanas.
 */
public class MainActivity extends Activity {

    private static final int REQ_OPEN = 42;
    private static final int BG = Color.parseColor("#0D0D1A");
    private static final int CARD = Color.parseColor("#1B1B2E");
    private static final int CARD2 = Color.parseColor("#23233A");
    private static final int BORDE = Color.parseColor("#6C5CE7");
    private static final int ORANGE = Color.parseColor("#FF7A1A");
    private static final int TEAL = Color.parseColor("#2ED3B7");
    private static final int TEAL_OSCURO = Color.parseColor("#0E4A3E");
    private static final int TEXT = Color.parseColor("#FFFFFF");
    private static final int MUTED = Color.parseColor("#A9A9C3");
    private static final int ONDA_ANTES = Color.parseColor("#9B8FE0");

    private LinearLayout vistaEscoger;
    private LinearLayout vistaTrabajo;
    private LinearLayout listaRecientes;
    private TextView estado;
    private TextView archivoNombre;
    private TextView archivoInfo;
    private OndaView ondaAntes;
    private OndaView ondaDespues;
    private Button btnLimpiar;
    private Button btnOriginal;
    private Button btnLimpio;
    private Button btnCompartir;
    private SeekBar intensidad;
    private TextView intensidadValor;
    // Bilingue ES/EN
    private boolean enIngles;
    private TextView tvSubtitulo, tvEscoge, tvSubEscoge, tvRecientes, pie1, pie2;
    private TextView cambiar, labAntes, labDespues, labIntensidad, suave, maxima;
    private TextView nota1, nota2;
    private Button btnEscoger, btnIdiomaEs, btnIdiomaEn;
    private String estadoTipo = "listo";
    private String estadoExtra = "";

    private short[] originalPcm;   // mono 48 kHz
    private short[] limpioPcm;
    private String nombreArchivo = "audio";
    private File archivoOriginal;
    private File archivoLimpio;
    private MediaPlayer player;
    private float escala = 1f; // ajuste proporcional a la pantalla, sin scroll

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Sin scroll: todo cabe en cualquier pantalla escalando proporcional.
        float altoDp = getResources().getDisplayMetrics().heightPixels
                / getResources().getDisplayMetrics().density;
        // El diseno completo (cabecera + trabajo + pie) mide ~740dp sin
        // escalar; dividir entre 820 deja margen para barras del sistema
        // y para que el pie se vea entero, sin scroll, en cualquier
        // telefono. Si el usuario agrando la letra del sistema, se
        // compensa para que nada quede cortado abajo.
        escala = Math.max(0.60f, Math.min(1.05f, altoDp / 820f));
        float fontScale = getResources().getConfiguration().fontScale;
        if (fontScale > 1f) escala /= 1f + (fontScale - 1f) * 0.7f;
        SharedPreferences prefs = getSharedPreferences("voxneat", MODE_PRIVATE);
        if (prefs.contains("idioma")) {
            enIngles = "en".equals(prefs.getString("idioma", "es"));
        } else {
            enIngles = !"es".equals(java.util.Locale.getDefault().getLanguage());
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(20), dp(18), dp(20), dp(20));

        // Cabecera: titulo a la izquierda, selector ES/EN a la derecha
        LinearLayout cabecera = new LinearLayout(this);
        cabecera.setOrientation(LinearLayout.HORIZONTAL);
        cabecera.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout colTitulo = new LinearLayout(this);
        colTitulo.setOrientation(LinearLayout.VERTICAL);
        colTitulo.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        SpannableString titulo = new SpannableString("Voxneat");
        titulo.setSpan(new ForegroundColorSpan(ORANGE), 3, 7,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView tvTitulo = texto("", 30, TEXT, true);
        tvTitulo.setText(titulo);
        colTitulo.addView(tvTitulo);
        tvSubtitulo = texto(t("Todo en una pantalla", "All on one screen"), 16, MUTED, false);
        colTitulo.addView(tvSubtitulo);
        cabecera.addView(colTitulo);
        LinearLayout selector = new LinearLayout(this);
        selector.setOrientation(LinearLayout.HORIZONTAL);
        selector.setBackground(redondeado(CARD, 14));
        selector.setPadding(dp(4), dp(4), dp(4), dp(4));
        btnIdiomaEs = botonIdioma("ES", false);
        btnIdiomaEn = botonIdioma("EN", true);
        selector.addView(btnIdiomaEs);
        selector.addView(btnIdiomaEn);
        cabecera.addView(selector);
        root.addView(cabecera);
        root.addView(espacio(12));

        vistaEscoger = construirVistaEscoger();
        vistaEscoger.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(vistaEscoger);
        vistaTrabajo = construirVistaTrabajo();
        vistaTrabajo.setVisibility(View.GONE);
        vistaTrabajo.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(vistaTrabajo);

        setContentView(root);
        aplicarIdioma();
        pintarRecientes();
        manejarCompartido(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        manejarCompartido(intent);
    }

    /** Audio compartido desde otra app (menu Compartir): cargarlo listo
     *  para limpiar en la unica pantalla. */
    private void manejarCompartido(Intent intent) {
        if (intent == null) return;
        String accion = intent.getAction();
        if (!Intent.ACTION_SEND.equals(accion)
                && !Intent.ACTION_SEND_MULTIPLE.equals(accion)) return;
        Uri uri = null;
        try {
            if (Intent.ACTION_SEND_MULTIPLE.equals(accion)) {
                java.util.ArrayList<Uri> lista =
                        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (lista != null && !lista.isEmpty()) uri = lista.get(0);
            } else {
                uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            }
        } catch (Exception ignored) {}
        if (uri == null && intent.getClipData() != null
                && intent.getClipData().getItemCount() > 0) {
            uri = intent.getClipData().getItemAt(0).getUri();
        }
        if (uri == null) return;
        boolean persistente = false;
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
            persistente = true;
        } catch (Exception ignored) {}
        cargar(uri, persistente);
    }

    // ---------- Vista 1: escoger ----------
    private LinearLayout construirVistaEscoger() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(20), dp(36), dp(20), dp(36));
        GradientDrawable fondo = redondeado(CARD, 22);
        fondo.setStroke(dp(2), BORDE);
        card.setBackground(fondo);
        card.setClickable(true);
        card.setOnClickListener(x -> abrirSelector());
        card.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));

        CarpetaView carpeta = new CarpetaView(this);
        carpeta.setLayoutParams(new LinearLayout.LayoutParams(dp(96), dp(72)));
        card.addView(carpeta);
        card.addView(espacio(18));
        tvEscoge = texto(t("Escoge tu audio", "Pick your audio"), 28, TEXT, true); TextView escoge = tvEscoge;
        escoge.setGravity(Gravity.CENTER);
        card.addView(escoge);
        tvSubEscoge = texto(t("WAV ya grabado", "Already-recorded WAV"), 17, MUTED, false); TextView sub = tvSubEscoge;
        sub.setGravity(Gravity.CENTER);
        card.addView(sub);
        v.addView(card);

        v.addView(espacio(18));
        btnEscoger = boton(t("ESCOGER ARCHIVO", "PICK FILE"), ORANGE, Color.WHITE);
        btnEscoger.setOnClickListener(x -> abrirSelector());
        v.addView(btnEscoger);

        v.addView(espacio(24));
        tvRecientes = texto(t("Recientes", "Recent"), 20, TEXT, true); v.addView(tvRecientes);
        v.addView(espacio(8));
        listaRecientes = new LinearLayout(this);
        listaRecientes.setOrientation(LinearLayout.VERTICAL);
        v.addView(listaRecientes);

        v.addView(espacio(26));
        pie1 = texto(t("Sin conexión · sin cuenta", "Offline · no account"), 15, MUTED, false);
        pie1.setGravity(Gravity.CENTER);
        v.addView(pie1);
        pie2 = texto(t("El original nunca se toca", "Your original is never touched"), 15, MUTED, false);
        pie2.setGravity(Gravity.CENTER);
        v.addView(pie2);
        return v;
    }

    // ---------- Vista 2: trabajar (misma pantalla) ----------
    private LinearLayout construirVistaTrabajo() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);

        // Tarjeta del archivo + Cambiar
        LinearLayout cardArchivo = new LinearLayout(this);
        cardArchivo.setOrientation(LinearLayout.HORIZONTAL);
        cardArchivo.setGravity(Gravity.CENTER_VERTICAL);
        cardArchivo.setPadding(dp(14), dp(10), dp(14), dp(10));
        cardArchivo.setBackground(redondeado(CARD, 16));

        TextView icono = texto("♪", 26, Color.WHITE, true);
        icono.setGravity(Gravity.CENTER);
        icono.setBackground(redondeado(ORANGE, 12));
        icono.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        cardArchivo.addView(icono);
        cardArchivo.addView(new View(this), new LinearLayout.LayoutParams(dp(12), 1));

        LinearLayout colNombre = new LinearLayout(this);
        colNombre.setOrientation(LinearLayout.VERTICAL);
        colNombre.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        archivoNombre = texto("audio.wav", 19, TEXT, true);
        archivoNombre.setSingleLine(true);
        colNombre.addView(archivoNombre);
        archivoInfo = texto("00:00 · WAV", 15, MUTED, false);
        colNombre.addView(archivoInfo);
        cardArchivo.addView(colNombre);

        cambiar = texto(t("Cambiar", "Change"), 17, TEAL, true);
        cambiar.setPadding(dp(8), dp(10), dp(4), dp(10));
        cambiar.setClickable(true);
        cambiar.setOnClickListener(x -> abrirSelector());
        cardArchivo.addView(cambiar);
        v.addView(cardArchivo);

        // Ondas antes / despues
        v.addView(espacio(10));
        LinearLayout cardOndas = new LinearLayout(this);
        cardOndas.setOrientation(LinearLayout.VERTICAL);
        cardOndas.setPadding(dp(16), dp(12), dp(16), dp(12));
        cardOndas.setBackground(redondeado(CARD, 16));
        labAntes = texto(t("ANTES", "BEFORE"), 14, MUTED, true); cardOndas.addView(labAntes);
        ondaAntes = new OndaView(this, ONDA_ANTES);
        ondaAntes.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48)));
        cardOndas.addView(ondaAntes);
        cardOndas.addView(espacio(4));
        labDespues = texto(t("DESPUÉS", "AFTER"), 14, TEAL, true); cardOndas.addView(labDespues);
        ondaDespues = new OndaView(this, TEAL);
        ondaDespues.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48)));
        cardOndas.addView(ondaDespues);
        v.addView(cardOndas);

        // Original / Limpio
        v.addView(espacio(10));
        LinearLayout filaAB = new LinearLayout(this);
        filaAB.setOrientation(LinearLayout.HORIZONTAL);
        btnOriginal = boton("▶  " + t("Original", "Original"), CARD2, TEXT);
        btnOriginal.setTextSize(18 * escala);
        btnOriginal.setLayoutParams(new LinearLayout.LayoutParams(0, dp(56), 1f));
        btnOriginal.setOnClickListener(x -> reproducir(archivoOriginal));
        filaAB.addView(btnOriginal);
        filaAB.addView(new View(this), new LinearLayout.LayoutParams(dp(12), 1));
        btnLimpio = boton("▶  " + t("Limpio", "Clean"), TEAL_OSCURO, TEAL);
        btnLimpio.setTextSize(18 * escala);
        btnLimpio.setLayoutParams(new LinearLayout.LayoutParams(0, dp(56), 1f));
        btnLimpio.setEnabled(false);
        btnLimpio.setAlpha(0.45f);
        btnLimpio.setOnClickListener(x -> reproducir(archivoLimpio));
        filaAB.addView(btnLimpio);
        v.addView(filaAB);

        // Intensidad
        v.addView(espacio(14));
        LinearLayout filaInt = new LinearLayout(this);
        filaInt.setOrientation(LinearLayout.HORIZONTAL);
        labIntensidad = texto(t("Intensidad", "Strength"), 20, TEXT, true); TextView labInt = labIntensidad;
        labInt.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        filaInt.addView(labInt);
        intensidadValor = texto("80%", 26, TEAL, true);
        filaInt.addView(intensidadValor);
        v.addView(filaInt);

        intensidad = new SeekBar(this);
        intensidad.setMax(100);
        intensidad.setProgress(80);
        intensidad.setProgressTintList(ColorStateList.valueOf(TEAL));
        intensidad.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        intensidad.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(36)));
        intensidad.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                intensidadValor.setText(p + "%");
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        v.addView(intensidad);
        LinearLayout filaSuave = new LinearLayout(this);
        suave = texto(t("Suave", "Gentle"), 15, MUTED, false);
        suave.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        filaSuave.addView(suave);
        maxima = texto(t("Máxima", "Max"), 15, MUTED, false); filaSuave.addView(maxima);
        v.addView(filaSuave);

        // Limpiar / Compartir
        v.addView(espacio(12));
        btnLimpiar = boton("✦  " + t("LIMPIAR AUDIO", "CLEAN AUDIO"), TEAL, Color.parseColor("#04241C"));
        btnLimpiar.setOnClickListener(x -> limpiar());
        v.addView(btnLimpiar);

        v.addView(espacio(10));
        btnCompartir = boton(t("COMPARTIR LIMPIO", "SHARE CLEAN"), ORANGE, Color.WHITE);
        btnCompartir.setEnabled(false);
        btnCompartir.setAlpha(0.45f);
        btnCompartir.setOnClickListener(x -> compartir());
        v.addView(btnCompartir);

        v.addView(espacio(10));
        estado = texto("", 15, TEXT, false);
        estado.setGravity(Gravity.CENTER);
        v.addView(estado);
        nota1 = texto(t("Se guarda en Descargas/Voxneat", "Saved to Downloads/Voxneat"), 15, MUTED, false);
        nota1.setGravity(Gravity.CENTER);
        v.addView(nota1);
        nota2 = texto(t("WAV 48 kHz · listo para radio", "WAV 48 kHz · radio-ready"), 16, TEAL, true);
        nota2.setGravity(Gravity.CENTER);
        v.addView(nota2);
        return v;
    }

    // ---------- Recientes ----------
    private void pintarRecientes() {
        listaRecientes.removeAllViews();
        List<String[]> rec = leerRecientes();
        if (rec.isEmpty()) {
            listaRecientes.addView(texto(t("Todavía no hay audios recientes.", "No recent audios yet."), 16, MUTED, false));
            return;
        }
        for (String[] r : rec.subList(0, Math.min(2, rec.size()))) {
            final String uriStr = r[0];
            LinearLayout fila = new LinearLayout(this);
            fila.setOrientation(LinearLayout.HORIZONTAL);
            fila.setGravity(Gravity.CENTER_VERTICAL);
            fila.setPadding(dp(16), dp(12), dp(16), dp(12));
            fila.setBackground(redondeado(CARD, 14));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(10);
            fila.setLayoutParams(lp);
            fila.setClickable(true);
            fila.setOnClickListener(x -> cargar(Uri.parse(uriStr)));

            TextView nota = texto("♪", 24, BORDE, true);
            fila.addView(nota);
            fila.addView(new View(this), new LinearLayout.LayoutParams(dp(14), 1));
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView nom = texto(r[1], 18, TEXT, true);
            nom.setSingleLine(true);
            col.addView(nom);
            col.addView(texto(r[2], 15, MUTED, false));
            fila.addView(col);
            listaRecientes.addView(fila);
        }
    }

    private List<String[]> leerRecientes() {
        List<String[]> out = new ArrayList<>();
        String s = getSharedPreferences("voxneat", MODE_PRIVATE)
                .getString("recientes", "");
        if (s == null || s.isEmpty()) return out;
        for (String linea : s.split("\n")) {
            String[] p = linea.split("\t", -1);
            if (p.length >= 3) out.add(p);
        }
        return out;
    }

    private void guardarReciente(Uri uri, String nombre, String duracion) {
        List<String[]> rec = leerRecientes();
        rec.removeIf(r -> r[0].equals(uri.toString()));
        rec.add(0, new String[]{uri.toString(), nombre, duracion});
        while (rec.size() > 5) rec.remove(rec.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (String[] r : rec) sb.append(r[0]).append('\t').append(r[1])
                .append('\t').append(r[2]).append('\n');
        getSharedPreferences("voxneat", MODE_PRIVATE).edit()
                .putString("recientes", sb.toString()).apply();
    }

    // ---------- Flujo ----------
    private void abrirSelector() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("audio/x-wav");
        i.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"audio/x-wav", "audio/wav", "audio/vnd.wave"});
        startActivityForResult(i, REQ_OPEN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_OPEN || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}
        cargar(uri);
    }

    private void cargar(Uri uri) { cargar(uri, true); }

    private void cargar(Uri uri, boolean guardarEnRecientes) {
        vistaEscoger.setVisibility(View.GONE);
        vistaTrabajo.setVisibility(View.VISIBLE);
        ponerEstado("leyendo", "");
        btnLimpiar.setEnabled(false);
        btnLimpiar.setAlpha(0.45f);
        btnLimpio.setEnabled(false);
        btnLimpio.setAlpha(0.45f);
        btnCompartir.setEnabled(false);
        btnCompartir.setAlpha(0.45f);
        ondaDespues.setPicos(null);
        new Thread(() -> {
            try {
                byte[] bytes = leerTodo(uri);
                Wav wav = parseWav(bytes);
                originalPcm = aMono48k(wav);
                limpioPcm = null;
                archivoLimpio = null;
                nombreArchivo = nombreDe(uri);
                archivoOriginal = new File(getCacheDir(), "original.wav");
                escribirWav(archivoOriginal, originalPcm);
                String dur = duracion(originalPcm.length);
                if (guardarEnRecientes) guardarReciente(uri, nombreArchivo + ".wav", dur);
                runOnUiThread(() -> {
                    archivoNombre.setText(nombreArchivo + ".wav");
                    archivoInfo.setText(dur + " · WAV");
                    ondaAntes.setPicos(picos(originalPcm));
                    ponerEstado("listo", "");
                    btnLimpiar.setEnabled(true);
                    btnLimpiar.setAlpha(1f);
                    pintarRecientes();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    ponerEstado("errorLeer", "");
                    Toast.makeText(this, t("Ese archivo no es un WAV válido", "That file is not a valid WAV"),
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void limpiar() {
        if (originalPcm == null) return;
        btnLimpiar.setEnabled(false);
        btnLimpiar.setAlpha(0.45f);
        ponerEstado("limpiando", "");
        final int pct = intensidad.getProgress();
        new Thread(() -> {
            NativeDeepFilterNet dfn = null;
            try {
                long t0 = System.currentTimeMillis();
                dfn = new NativeDeepFilterNet(this, 30f,
                        StandardDispatchers.INSTANCE, new ModeloOficialLoader());
                CountDownLatch listo = new CountDownLatch(1);
                dfn.onModelLoaded(d -> { listo.countDown(); return kotlin.Unit.INSTANCE; });
                if (!listo.await(30, TimeUnit.SECONDS))
                    throw new Exception("el modelo no cargó");
                // Intensidad: 0% = 6 dB de atenuacion, 100% = 40 dB
                dfn.setAttenuationLimit(6f + 34f * pct / 100f);
                int frame = (int) dfn.getFrameLength();
                if (frame <= 0) frame = 960;
                ByteBuffer buf = ByteBuffer.allocateDirect(frame);
                buf.order(ByteOrder.LITTLE_ENDIAN);
                int hop = frame / 2; // bytes -> muestras PCM16
                // Modelo oficial DeepFilterNet3 con lookahead de 2 cuadros
                // (20 ms): la salida viene retardada. Como se procesa un
                // archivo ya grabado, se antepone silencio (calienta el
                // modelo y absorbe el retardo) y se anade silencio al final
                // para vaciar la cola; luego se recorta el tramo util,
                // descontando los 960 muestras (20 ms) del lookahead.
                int antes = 5760;   // 120 ms de silencio inicial
                int despues = 4800; // 100 ms para vaciar la cola
                int total = antes + originalPcm.length + despues;
                short[] extendido = new short[total];
                for (int pos = 0; pos < total; pos += hop) {
                    buf.clear();
                    for (int j = 0; j < hop; j++) {
                        int idx = pos + j - antes;
                        buf.putShort(idx >= 0 && idx < originalPcm.length
                                ? originalPcm[idx] : 0);
                    }
                    buf.rewind();
                    dfn.processFrame(buf);
                    buf.rewind();
                    for (int j = 0; j < hop && pos + j < total; j++) {
                        extendido[pos + j] = buf.getShort();
                    }
                }
                short[] out = new short[originalPcm.length];
                // Recorte descontando el lookahead (2 cuadros = 960 muestras)
                System.arraycopy(extendido, antes + 960, out, 0, out.length);
                limpioPcm = out;
                archivoLimpio = new File(getCacheDir(), nombreArchivo + "-limpio.wav");
                escribirWav(archivoLimpio, limpioPcm);
                long ms = System.currentTimeMillis() - t0;
                runOnUiThread(() -> {
                    ondaDespues.setPicos(picos(limpioPcm));
ponerEstado("hecho", String.format("%.1f", ms / 1000f));
                    btnLimpiar.setEnabled(true);
                    btnLimpiar.setAlpha(1f);
                    btnLimpio.setEnabled(true);
                    btnLimpio.setAlpha(1f);
                    btnCompartir.setEnabled(true);
                    btnCompartir.setAlpha(1f);
                });
            } catch (Throwable e) {
                runOnUiThread(() -> {
                    ponerEstado("fallo", String.valueOf(e.getMessage()));
                    btnLimpiar.setEnabled(true);
                    btnLimpiar.setAlpha(1f);
                });
            } finally {
                if (dfn != null) try { dfn.release(); } catch (Throwable ignored) {}
            }
        }).start();
    }

    /**
     * Carga el modelo oficial DeepFilterNet3 de Rikorose (lookahead de
     * 2 cuadros = 20 ms, df_lookahead=2 y conv_lookahead=2 en su
     * config.ini), en vez del modelo causal (lookahead 0) que trae la
     * libreria Kaleyra para llamadas en vivo. Voxneat procesa archivos
     * ya grabados, asi que el retardo extra no importa y limpia mejor.
     * La interfaz es una funcion suspend de Kotlin; desde Java basta
     * devolver los bytes directamente.
     */
    private class ModeloOficialLoader implements DeepFilterModelLoader {
        @Override
        public Object load(android.content.Context ctx,
                           kotlin.coroutines.Continuation<? super byte[]> cont) {
            try (InputStream in = ctx.getResources()
                    .openRawResource(R.raw.deepfilternet3_oficial);
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                byte[] tmp = new byte[65536];
                int n;
                while ((n = in.read(tmp)) > 0) bos.write(tmp, 0, n);
                return bos.toByteArray();
            } catch (Exception e) {
                throw new RuntimeException("no pude leer el modelo oficial", e);
            }
        }
    }

    private void reproducir(File f) {
        if (f == null) return;
        try {
            if (player != null) { player.stop(); player.release(); }
            player = new MediaPlayer();
            player.setDataSource(f.getAbsolutePath());
            player.prepare();
            player.start();
        } catch (Exception e) {
            Toast.makeText(this, t("No pude reproducir", "Could not play it"), Toast.LENGTH_SHORT).show();
        }
    }

    /** Nombre seguro para el WAV limpio: sin espacios, comas ni puntos
     *  intermedios y terminando siempre en .wav. Un nombre como
     *  "26 dic, 8.46 a. m.-limpio.wav (1)" hace que WhatsApp lo reciba
     *  como BIN generico en vez de audio. */
    private String nombreLimpioSeguro() {
        String base = java.text.Normalizer.normalize(nombreArchivo,
                java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("(?i)\\.wav$", "")
                .replaceAll("[^A-Za-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.isEmpty()) base = "audio";
        if (!base.toLowerCase().endsWith("-limpio")) base += "-limpio";
        return base + ".wav";
    }

    private void compartir() {
        if (archivoLimpio == null) return;
        new Thread(() -> {
            try {
                String nombre = nombreLimpioSeguro();
                // 1) Guardar copia en Descargas/Voxneat con MIME WAV
                //    canonico de Android (audio/x-wav). Si ya existe una
                //    con el mismo nombre se borra antes, para que
                //    MediaStore no renombre a "...wav (1)" (eso rompe la
                //    extension y WhatsApp lo ve como BIN).
                try (Cursor c = getContentResolver().query(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        new String[]{MediaStore.Downloads._ID},
                        MediaStore.Downloads.DISPLAY_NAME + "=? AND "
                                + MediaStore.Downloads.RELATIVE_PATH + "=?",
                        new String[]{nombre, "Download/Voxneat/"}, null)) {
                    if (c != null) {
                        while (c.moveToNext()) {
                            Uri viejo = Uri.withAppendedPath(
                                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                                    String.valueOf(c.getLong(0)));
                            try { getContentResolver().delete(viejo, null, null); }
                            catch (Exception ignored) {}
                        }
                    }
                } catch (Exception ignored) {}
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, nombre);
                cv.put(MediaStore.Downloads.MIME_TYPE, CompartirProvider.MIME_WAV);
                cv.put(MediaStore.Downloads.RELATIVE_PATH, "Download/Voxneat");
                cv.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uriDescargas = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uriDescargas != null) {
                    try (InputStream in = new java.io.FileInputStream(archivoLimpio);
                         OutputStream out = getContentResolver().openOutputStream(uriDescargas)) {
                        byte[] b = new byte[8192]; int n;
                        while ((n = in.read(b)) > 0) out.write(b, 0, n);
                    }
                    ContentValues listo = new ContentValues();
                    listo.put(MediaStore.Downloads.IS_PENDING, 0);
                    getContentResolver().update(uriDescargas, listo, null, null);
                }
                // 2) Compartir desde nuestro proveedor: tipo audio/x-wav,
                //    nombre .wav limpio y permiso de lectura, para que
                //    WhatsApp lo reciba como audio WAV y no como BIN.
                File dir = new File(getCacheDir(), "compartir");
                if (!dir.exists()) dir.mkdirs();
                File copia = new File(dir, nombre);
                try (InputStream in = new java.io.FileInputStream(archivoLimpio);
                     OutputStream out = new FileOutputStream(copia)) {
                    byte[] b = new byte[8192]; int n;
                    while ((n = in.read(b)) > 0) out.write(b, 0, n);
                }
                Uri uri = new Uri.Builder()
                        .scheme("content")
                        .authority(CompartirProvider.AUTHORITY)
                        .appendPath(nombre)
                        .build();
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType(CompartirProvider.MIME_WAV);
                send.putExtra(Intent.EXTRA_STREAM, uri);
                send.putExtra(Intent.EXTRA_TITLE, nombre);
                send.setClipData(ClipData.newUri(getContentResolver(), nombre, uri));
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                runOnUiThread(() -> {
                    ponerEstado("guardado", "");
                    startActivity(Intent.createChooser(send, t("Compartir audio limpio", "Share clean audio")));
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        t("No pude compartir: ", "Could not share: ") + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    // ---------- Ondas ----------
    private float[] picos(short[] pcm) {
        int barras = 64;
        float[] out = new float[barras];
        if (pcm == null || pcm.length == 0) return out;
        int porBarra = Math.max(1, pcm.length / barras);
        for (int i = 0; i < barras; i++) {
            int max = 0;
            int desde = i * porBarra;
            int hasta = Math.min(pcm.length, desde + porBarra);
            for (int j = desde; j < hasta; j += Math.max(1, porBarra / 64)) {
                int a = Math.abs(pcm[j]);
                if (a > max) max = a;
            }
            out[i] = Math.min(1f, max / 32768f);
        }
        return out;
    }

    private String duracion(int muestras) {
        int seg = Math.round(muestras / 48000f);
        return String.format("%02d:%02d", seg / 60, seg % 60);
    }

    /** Onda de barras como la del boceto. */
    private class OndaView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float[] picos;
        OndaView(android.content.Context c, int color) {
            super(c);
            paint.setColor(color);
            paint.setStrokeCap(Paint.Cap.ROUND);
        }
        void setPicos(float[] p) { picos = p; invalidate(); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            float centro = h / 2f;
            if (picos == null) {
                paint.setStrokeWidth(dp(3));
                canvas.drawLine(0, centro, w, centro, paint);
                return;
            }
            float paso = w / (float) picos.length;
            paint.setStrokeWidth(Math.max(dp(2), paso * 0.55f));
            for (int i = 0; i < picos.length; i++) {
                float x = paso * i + paso / 2f;
                float alto = Math.max(dp(2), picos[i] * (h - dp(6)));
                canvas.drawLine(x, centro - alto / 2f, x, centro + alto / 2f, paint);
            }
        }
    }

    /** Carpeta naranja de contorno, como la del boceto. */
    private class CarpetaView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        CarpetaView(android.content.Context c) {
            super(c);
            paint.setColor(ORANGE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(4));
            paint.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float m = dp(4);
            android.graphics.Path p = new android.graphics.Path();
            p.moveTo(m, h * 0.22f);
            p.lineTo(w * 0.42f, h * 0.22f);
            p.lineTo(w * 0.52f, h * 0.36f);
            p.lineTo(w - m, h * 0.36f);
            p.lineTo(w - m, h - m);
            p.lineTo(m, h - m);
            p.close();
            canvas.drawPath(p, paint);
            canvas.drawLine(m, h * 0.36f, w - m, h * 0.36f, paint);
        }
    }

    // ---------- WAV ----------
    private static class Wav {
        int sampleRate, channels, bits;
        short[] samples; // intercalado
    }

    private byte[] leerTodo(Uri uri) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0) bos.write(b, 0, n);
            return bos.toByteArray();
        }
    }

    private Wav parseWav(byte[] d) throws Exception {
        if (d.length < 44 || !new String(d, 0, 4, StandardCharsets.US_ASCII).equals("RIFF"))
            throw new Exception("no es WAV");
        Wav w = new Wav();
        int pos = 12;
        while (pos + 8 <= d.length) {
            String id = new String(d, pos, 4, StandardCharsets.US_ASCII);
            int size = leInt(d, pos + 4);
            if (id.equals("fmt ")) {
                int formato = leShort(d, pos + 8);
                if (formato != 1 && formato != 3) throw new Exception("formato " + formato);
                w.channels = leShort(d, pos + 10);
                w.sampleRate = leInt(d, pos + 12);
                w.bits = leShort(d, pos + 22);
            } else if (id.equals("data")) {
                int bytesPorMuestra = w.bits / 8;
                int total = size / bytesPorMuestra;
                w.samples = new short[total];
                for (int i = 0; i < total; i++) {
                    int p = pos + 8 + i * bytesPorMuestra;
                    if (w.bits == 16) w.samples[i] = (short) leShort(d, p);
                    else if (w.bits == 8) w.samples[i] = (short) ((d[p] & 0xFF) - 128 << 8);
                    else if (w.bits == 32) w.samples[i] = (short) (leInt(d, p) >> 16);
                    else throw new Exception("bits " + w.bits);
                }
                return w;
            }
            pos += 8 + size + (size % 2);
        }
        throw new Exception("sin datos");
    }

    private short[] aMono48k(Wav w) {
        int frames = w.samples.length / Math.max(1, w.channels);
        float[] mono = new float[frames];
        for (int i = 0; i < frames; i++) {
            long s = 0;
            for (int c = 0; c < w.channels; c++) s += w.samples[i * w.channels + c];
            mono[i] = s / (float) Math.max(1, w.channels);
        }
        if (w.sampleRate == 48000) {
            short[] out = new short[frames];
            for (int i = 0; i < frames; i++) out[i] = (short) mono[i];
            return out;
        }
        int outLen = (int) ((long) frames * 48000 / w.sampleRate);
        short[] out = new short[outLen];
        for (int i = 0; i < outLen; i++) {
            double src = i * (double) w.sampleRate / 48000.0;
            int i0 = (int) src;
            double frac = src - i0;
            float a = mono[Math.min(i0, frames - 1)];
            float b = mono[Math.min(i0 + 1, frames - 1)];
            out[i] = (short) (a + (b - a) * frac);
        }
        return out;
    }

    private void escribirWav(File f, short[] pcm) throws Exception {
        try (FileOutputStream out = new FileOutputStream(f)) {
            int dataLen = pcm.length * 2;
            out.write("RIFF".getBytes(StandardCharsets.US_ASCII));
            escribirLeInt(out, 36 + dataLen);
            out.write("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
            escribirLeInt(out, 16);
            escribirLeShort(out, 1);      // PCM
            escribirLeShort(out, 1);      // mono
            escribirLeInt(out, 48000);
            escribirLeInt(out, 96000);
            escribirLeShort(out, 2);
            escribirLeShort(out, 16);
            out.write("data".getBytes(StandardCharsets.US_ASCII));
            escribirLeInt(out, dataLen);
            ByteBuffer bb = ByteBuffer.allocate(dataLen).order(ByteOrder.LITTLE_ENDIAN);
            for (short s : pcm) bb.putShort(s);
            out.write(bb.array());
        }
    }

    private String nombreDe(Uri uri) {
        String n = null;
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) n = c.getString(0);
        } catch (Exception ignored) {}
        if (n == null || n.isEmpty()) n = uri.getLastPathSegment();
        if (n == null) return "audio";
        n = n.substring(n.lastIndexOf('/') + 1);
        int dot = n.lastIndexOf('.');
        if (dot > 0) n = n.substring(0, dot);
        return n.isEmpty() ? "audio" : n;
    }

    private static int leInt(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8) |
                ((d[p + 2] & 0xFF) << 16) | ((d[p + 3] & 0xFF) << 24);
    }
    private static int leShort(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8);
    }
    private static void escribirLeInt(OutputStream o, int v) throws Exception {
        o.write(v & 0xFF); o.write((v >> 8) & 0xFF);
        o.write((v >> 16) & 0xFF); o.write((v >> 24) & 0xFF);
    }
    private static void escribirLeShort(OutputStream o, int v) throws Exception {
        o.write(v & 0xFF); o.write((v >> 8) & 0xFF);
    }

    // ---------- Bilingue ES/EN ----------
    private String t(String es, String en) { return enIngles ? en : es; }

    private Button botonIdioma(String etiqueta, final boolean ingles) {
        Button b = new Button(this);
        b.setText(etiqueta);
        b.setTextSize(17 * escala);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setPadding(dp(14), dp(6), dp(14), dp(6));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(48)));
        b.setOnClickListener(x -> {
            if (enIngles == ingles) return;
            enIngles = ingles;
            getSharedPreferences("voxneat", MODE_PRIVATE).edit()
                    .putString("idioma", ingles ? "en" : "es").apply();
            aplicarIdioma();
            pintarRecientes();
        });
        return b;
    }

    private void aplicarIdioma() {
        btnIdiomaEs.setBackground(redondeado(enIngles ? CARD : ORANGE, 10));
        btnIdiomaEs.setTextColor(enIngles ? MUTED : Color.WHITE);
        btnIdiomaEn.setBackground(redondeado(enIngles ? ORANGE : CARD, 10));
        btnIdiomaEn.setTextColor(enIngles ? Color.WHITE : MUTED);
        tvSubtitulo.setText(t("Todo en una pantalla", "All on one screen"));
        tvEscoge.setText(t("Escoge tu audio", "Pick your audio"));
        tvSubEscoge.setText(t("WAV ya grabado", "Already-recorded WAV"));
        btnEscoger.setText(t("ESCOGER ARCHIVO", "PICK FILE"));
        tvRecientes.setText(t("Recientes", "Recent"));
        pie1.setText(t("Sin conexión · sin cuenta", "Offline · no account"));
        pie2.setText(t("El original nunca se toca", "Your original is never touched"));
        cambiar.setText(t("Cambiar", "Change"));
        labAntes.setText(t("ANTES", "BEFORE"));
        labDespues.setText(t("DESPUÉS", "AFTER"));
        btnOriginal.setText("▶  " + t("Original", "Original"));
        btnLimpio.setText("▶  " + t("Limpio", "Clean"));
        labIntensidad.setText(t("Intensidad", "Strength"));
        suave.setText(t("Suave", "Gentle"));
        maxima.setText(t("Máxima", "Max"));
        btnLimpiar.setText("✦  " + t("LIMPIAR AUDIO", "CLEAN AUDIO"));
        btnCompartir.setText(t("COMPARTIR LIMPIO", "SHARE CLEAN"));
        nota1.setText(t("Se guarda en Descargas/Voxneat", "Saved to Downloads/Voxneat"));
        nota2.setText(t("WAV 48 kHz · listo para radio", "WAV 48 kHz · radio-ready"));
        pintarEstado();
    }

    private void ponerEstado(String tipo, String extra) {
        estadoTipo = tipo;
        estadoExtra = extra;
        pintarEstado();
    }

    private void pintarEstado() {
        if (estado == null) return;
        String s;
        switch (estadoTipo) {
            case "leyendo": s = t("Leyendo archivo…", "Reading file…"); break;
            case "limpiando": s = t("Limpiando en el teléfono…", "Cleaning on your phone…"); break;
            case "hecho": s = t("¡Listo! Limpio en " + estadoExtra + " s.",
                    "Done! Cleaned in " + estadoExtra + " s."); break;
            case "guardado": s = t("Guardado en Descargas/Voxneat.", "Saved to Downloads/Voxneat."); break;
            case "errorLeer": s = t("No pude leer ese archivo. Debe ser WAV ya grabado.",
                    "Could not read that file. It must be an already-recorded WAV."); break;
            case "fallo": s = t("Falló la limpieza: ", "Cleaning failed: ") + estadoExtra; break;
            default: s = t("Listo. Toca LIMPIAR AUDIO.", "Ready. Tap CLEAN AUDIO.");
        }
        estado.setText(s);
    }

    // ---------- UI helpers ----------
    private int dp(int v) { return Math.round(v * escala * getResources().getDisplayMetrics().density); }

    private TextView texto(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp * escala);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(2), 0, dp(2));
        return t;
    }

    private Button boton(String s, int fondo, int colorTexto) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(20 * escala);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(colorTexto);
        b.setAllCaps(false);
        b.setBackground(redondeado(fondo, 16));
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(62)));
        return b;
    }

    private GradientDrawable redondeado(int color, int radioDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radioDp));
        return g;
    }

    private View espacio(int altoDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(altoDp)));
        return v;
    }

    @Override
    protected void onDestroy() {
        if (player != null) player.release();
        super.onDestroy();
    }
}
