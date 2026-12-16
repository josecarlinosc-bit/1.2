package com.allenmod.allen;

import java.util.Locale;

/**
 * Emoções do Allen. Cada emoção carrega os parâmetros que o cliente usa para
 * posicionar as antenas 3D (curvatura, abertura, balanço, cor da ponta...).
 * Os olhos e a boca são desenhados por código no renderer, escolhendo o "formato" por emoção.
 */
public enum Emotion {
	//          prioridade curl  lean  splay sway  speed jitter  R    G    B   blush
	NEUTRAL    (0,         5f,   6f,  14f,   4f, 0.10f, 0f,   189, 255,  78, 0.00f),
	HAPPY      (2,        -4f,   4f,  22f,   9f, 0.22f, 0f,   248, 255,  96, 0.20f),
	EXCITED    (3,       -10f,  10f,  28f,  14f, 0.45f, 2f,   120, 255, 230, 0.30f),
	LOVE       (3,         8f,  10f, -10f,   6f, 0.15f, 0f,   255, 120, 190, 0.60f),
	SAD        (2,        60f, -10f,  40f,   2f, 0.05f, 0f,   110, 156, 203, 0.00f),
	ANGRY      (4,        -6f,  24f,   6f,   1f, 0.60f, 3f,   255,  60,  40, 0.15f),
	SCARED     (5,        30f, -30f,  35f,   3f, 1.20f, 6f,   240, 240, 180, 0.00f),
	SLEEPY     (1,        45f,  -6f,  30f,   2f, 0.04f, 0f,   120, 150,  90, 0.00f),
	EMBARRASSED(3,        30f,   0f,   0f,   5f, 0.50f, 2f,   255,  90, 110, 1.00f),
	HOT        (1,        50f,  -8f,  34f,   3f, 0.06f, 0f,   255, 160,  60, 0.50f),
	/** susto (ex.: tapa surpresa): antenas disparam pra cima e tremem. */
	SURPRISED  (6,       -22f,  -4f,  18f,   2f, 1.40f, 9f,   255, 255, 255, 0.35f),
	/** "N-não que eu tenha gostado!": brava e vermelha. */
	TSUNDERE   (5,        -4f,  16f,   8f,   2f, 0.90f, 2.5f, 255,  80,  95, 1.00f);

	public final int priority;
	/** Quanto as antenas "caem" (graus, total na cadeia). Negativo = esticadas pra trás/arco. */
	public final float curl;
	/** Inclinação pra frente (graus). */
	public final float lean;
	/** Abertura lateral (graus). Negativo = antenas se cruzando. */
	public final float splay;
	public final float swayAmp;
	public final float swaySpeed;
	public final float jitter;
	public final int tipR, tipG, tipB;
	public final float blush;

	Emotion(int priority, float curl, float lean, float splay, float swayAmp, float swaySpeed,
			float jitter, int r, int g, int b, float blush) {
		this.priority = priority;
		this.curl = curl;
		this.lean = lean;
		this.splay = splay;
		this.swayAmp = swayAmp;
		this.swaySpeed = swaySpeed;
		this.jitter = jitter;
		this.tipR = r;
		this.tipG = g;
		this.tipB = b;
		this.blush = blush;
	}

	public static Emotion byId(int id) {
		Emotion[] v = values();
		return id >= 0 && id < v.length ? v[id] : NEUTRAL;
	}

	public static Emotion byName(String name) {
		for (Emotion e : values()) {
			if (e.name().equalsIgnoreCase(name)) return e;
		}
		return null;
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}
}
